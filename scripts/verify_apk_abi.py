#!/usr/bin/env python3
"""
verify_apk_abi.py - Verify that an APK's bundled bootstrap and native addons match its target ABI.
"""
from __future__ import annotations

import argparse
import hashlib
import io
import json
import posixpath
import re
import shutil
import struct
import subprocess
import tarfile
import zipfile
from pathlib import Path

EM_ARM = 40
EM_AARCH64 = 183
EM_386 = 3
EM_X86_64 = 62

ANDROID_SYSTEM_LIBS = {
    "libc.so", "libm.so", "libdl.so", "liblog.so", "libandroid.so", "libz.so",
    "libstdc++.so", "libOpenSLES.so", "libEGL.so", "libGLESv1_CM.so",
    "libGLESv2.so", "libGLESv3.so", "libjnigraphics.so", "libmediandk.so",
    "libnativewindow.so", "libsync.so", "libvulkan.so", "libcamera2ndk.so",
    "libaaudio.so", "libamidi.so", "libbinder_ndk.so", "libneuralnetworks.so",
}

KEY_BOOTSTRAP_BINS = ("bin/node", "bin/bash", "bin/git", "bin/rg", "bin/sqlite3")
_TERMUX_PREFIX_RE = re.compile(r"^/data/(?:data|user/\d+)/[^/]+/+files/usr/(.+)$")


def elf_info(data: bytes) -> tuple[int, int] | None:
    if len(data) < 20 or data[:4] != b"\x7fELF":
        return None
    ei_class = data[4]  # 1 = ELF32, 2 = ELF64
    e_machine = struct.unpack_from("<H", data, 18)[0]
    return ei_class, e_machine


def _read_cstr(blob: bytes, off: int) -> str:
    if off < 0 or off >= len(blob):
        return ""
    end = blob.find(b"\x00", off)
    if end == -1:
        end = len(blob)
    return blob[off:end].decode("utf-8", errors="replace")


def elf_needed(data: bytes) -> list[str]:
    """Return DT_NEEDED sonames for a little-endian ELF32/ELF64 binary."""
    if len(data) < 52 or data[:4] != b"\x7fELF" or data[5] != 1:
        return []
    ei_class = data[4]
    if ei_class == 2:
        if len(data) < 64:
            return []
        e_shoff = struct.unpack_from("<Q", data, 40)[0]
        e_shentsize = struct.unpack_from("<H", data, 58)[0]
        e_shnum = struct.unpack_from("<H", data, 60)[0]
        dyn_fmt, dyn_step = "<QQ", 16
    elif ei_class == 1:
        e_shoff = struct.unpack_from("<I", data, 32)[0]
        e_shentsize = struct.unpack_from("<H", data, 46)[0]
        e_shnum = struct.unpack_from("<H", data, 48)[0]
        dyn_fmt, dyn_step = "<II", 8
    else:
        return []

    # Primary path: section headers (SHT_DYNAMIC -> sh_link .dynstr)
    if e_shoff and e_shnum and e_shentsize and e_shoff + e_shnum * e_shentsize <= len(data):
        needed: list[str] = []
        found_dyn = False
        for i in range(e_shnum):
            sh = e_shoff + i * e_shentsize
            sh_type = struct.unpack_from("<I", data, sh + 4)[0]
            if sh_type != 6:  # SHT_DYNAMIC
                continue
            found_dyn = True
            if ei_class == 2:
                sh_offset = struct.unpack_from("<Q", data, sh + 24)[0]
                sh_size = struct.unpack_from("<Q", data, sh + 32)[0]
                sh_link = struct.unpack_from("<I", data, sh + 40)[0]
            else:
                sh_offset = struct.unpack_from("<I", data, sh + 16)[0]
                sh_size = struct.unpack_from("<I", data, sh + 20)[0]
                sh_link = struct.unpack_from("<I", data, sh + 24)[0]
            if sh_link >= e_shnum:
                continue
            lsh = e_shoff + sh_link * e_shentsize
            if ei_class == 2:
                str_off = struct.unpack_from("<Q", data, lsh + 24)[0]
                str_sz = struct.unpack_from("<Q", data, lsh + 32)[0]
            else:
                str_off = struct.unpack_from("<I", data, lsh + 16)[0]
                str_sz = struct.unpack_from("<I", data, lsh + 20)[0]
            dynstr = data[str_off:str_off + str_sz]
            for pos in range(sh_offset, min(sh_offset + sh_size, len(data)) - dyn_step + 1, dyn_step):
                d_tag, d_val = struct.unpack_from(dyn_fmt, data, pos)
                if d_tag == 0:  # DT_NULL
                    break
                if d_tag == 1:  # DT_NEEDED
                    name = _read_cstr(dynstr, d_val)
                    if name:
                        needed.append(name)
        if found_dyn:
            return needed

    # Fallback path: program headers (PT_DYNAMIC + PT_LOAD vaddr->offset)
    if ei_class == 2:
        e_phoff = struct.unpack_from("<Q", data, 32)[0]
        e_phentsize = struct.unpack_from("<H", data, 54)[0]
        e_phnum = struct.unpack_from("<H", data, 56)[0]
    else:
        e_phoff = struct.unpack_from("<I", data, 28)[0]
        e_phentsize = struct.unpack_from("<H", data, 42)[0]
        e_phnum = struct.unpack_from("<H", data, 44)[0]
    if not (e_phoff and e_phnum and e_phentsize and e_phoff + e_phnum * e_phentsize <= len(data)):
        return []

    loads: list[tuple[int, int, int]] = []
    dyn_off = 0
    dyn_sz = 0
    for i in range(e_phnum):
        ph = e_phoff + i * e_phentsize
        p_type = struct.unpack_from("<I", data, ph)[0]
        if ei_class == 2:
            p_offset = struct.unpack_from("<Q", data, ph + 8)[0]
            p_vaddr = struct.unpack_from("<Q", data, ph + 16)[0]
            p_filesz = struct.unpack_from("<Q", data, ph + 32)[0]
        else:
            p_offset = struct.unpack_from("<I", data, ph + 4)[0]
            p_vaddr = struct.unpack_from("<I", data, ph + 8)[0]
            p_filesz = struct.unpack_from("<I", data, ph + 16)[0]
        if p_type == 1:  # PT_LOAD
            loads.append((p_vaddr, p_filesz, p_offset))
        elif p_type == 2:  # PT_DYNAMIC
            dyn_off, dyn_sz = p_offset, p_filesz
    if not dyn_sz:
        return []

    needed_offs: list[int] = []
    strtab_vaddr = None
    strtab_sz = None
    for pos in range(dyn_off, min(dyn_off + dyn_sz, len(data)) - dyn_step + 1, dyn_step):
        d_tag, d_val = struct.unpack_from(dyn_fmt, data, pos)
        if d_tag == 0:
            break
        if d_tag == 1:
            needed_offs.append(d_val)
        elif d_tag == 5:  # DT_STRTAB
            strtab_vaddr = d_val
        elif d_tag == 10:  # DT_STRSZ
            strtab_sz = d_val
    if strtab_vaddr is None:
        return []
    str_file_off = None
    seg_end = len(data)
    for vaddr, filesz, off in loads:
        if vaddr <= strtab_vaddr < vaddr + filesz:
            str_file_off = off + (strtab_vaddr - vaddr)
            seg_end = off + filesz
            break
    if str_file_off is None:
        return []
    end = min(str_file_off + strtab_sz, len(data)) if strtab_sz else min(seg_end, len(data))
    dynstr = data[str_file_off:end]
    return [name for n_off in needed_offs if (name := _read_cstr(dynstr, n_off))]


def verify_bootstrap_elf_deps(
    label: str,
    tar_entries: dict[str, tuple[str, str | None]],
    needed_map: dict[str, list[str]],
) -> None:
    def resolve_entry(path: str) -> str | None:
        cur = posixpath.normpath(path.lstrip("./"))
        for _ in range(16):
            entry = tar_entries.get(cur)
            if entry is None:
                return None
            kind, target = entry
            if kind == "file":
                return cur
            if kind == "sym" and target:
                m = _TERMUX_PREFIX_RE.match(target)
                if m:
                    cur = posixpath.normpath(m.group(1)).lstrip("./")
                elif target.startswith("/"):
                    return None
                else:
                    cur = posixpath.normpath(posixpath.join(posixpath.dirname(cur), target)).lstrip("./")
            else:
                return None
        return None

    for req_bin in ("bin/node", "bin/bash"):
        if resolve_entry(req_bin) is None:
            raise SystemExit(f"FAIL: {label}: required binary '{req_bin}' is missing or a broken symlink")

    queue: list[str] = []
    visited: set[str] = set()
    for b in KEY_BOOTSTRAP_BINS:
        if b not in tar_entries:
            continue
        real = resolve_entry(b)
        if real is None:
            raise SystemExit(f"FAIL: {label}: {b} is a broken symlink")
        if real not in visited:
            visited.add(real)
            queue.append(real)

    idx = 0
    while idx < len(queue):
        cur = queue[idx]
        idx += 1
        for soname in needed_map.get(cur, []):
            if soname in ANDROID_SYSTEM_LIBS:
                continue
            lib_real = resolve_entry(f"lib/{soname}")
            if lib_real is None:
                raise SystemExit(f"FAIL: {label}: {cur} needs missing shared library '{soname}'")
            if lib_real not in visited:
                visited.add(lib_real)
                queue.append(lib_real)

    print(f"[verify_apk_abi] {label}: verified ELF DT_NEEDED closure for {len(visited)} binaries/libs (0 missing)")


def scan_tar_bytes(raw: bytes, label: str) -> list[tuple[str, int, int]]:
    results: list[tuple[str, int, int]] = []
    check_deps = label.startswith("assets/env/bootstrap/")
    tar_entries: dict[str, tuple[str, str | None]] = {}
    needed_map: dict[str, list[str]] = {}

    def process_member(tf: tarfile.TarFile, m: tarfile.TarInfo) -> None:
        norm = m.name.lstrip("./")
        if check_deps and norm:
            if m.issym():
                tar_entries[norm] = ("sym", m.linkname)
            elif m.isfile():
                tar_entries[norm] = ("file", None)
        if not m.isfile() or m.size < 20:
            return
        f = tf.extractfile(m)
        if not f:
            return
        hdr = f.read(20)
        info = elf_info(hdr)
        if info:
            results.append((f"{label}:{m.name}", info[0], info[1]))
            if check_deps and (norm in KEY_BOOTSTRAP_BINS or norm.startswith("lib/")):
                full = hdr + f.read()
                needed_map[norm] = elf_needed(full)
                del full

    if label.endswith((".tar.zst", ".tzst")):
        zstd_bin = shutil.which("zstd")
        if not zstd_bin:
            raise RuntimeError(f"zstd binary required to scan {label}")
        proc = subprocess.Popen([zstd_bin, "-d", "-c"], stdin=subprocess.PIPE, stdout=subprocess.PIPE)
        assert proc.stdin is not None and proc.stdout is not None
        # Feed in a thread to avoid pipe deadlock on large archives
        import threading
        def feed():
            try:
                proc.stdin.write(raw)
                proc.stdin.close()
            except OSError:
                pass
        t = threading.Thread(target=feed, daemon=True)
        t.start()
        try:
            with tarfile.open(fileobj=proc.stdout, mode="r|") as tf:
                for m in tf:
                    process_member(tf, m)
        finally:
            t.join(timeout=30)
            rc = proc.wait()
            if rc != 0:
                raise RuntimeError(f"zstd failed scanning {label} (exit {rc})")
    else:
        with tarfile.open(fileobj=io.BytesIO(raw), mode="r:gz") as tf:
            for m in tf.getmembers():
                process_member(tf, m)

    if check_deps:
        verify_bootstrap_elf_deps(label, tar_entries, needed_map)
    return results


def sha256_zip_entry(zf: zipfile.ZipFile, name: str) -> str:
    h = hashlib.sha256()
    with zf.open(name) as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_manifests_and_zstd(zf: zipfile.ZipFile, names: set[str], arch: str) -> None:
    has_zst_asset = any(n.startswith("assets/") and n.endswith((".zst", ".tzst")) for n in names)
    if has_zst_asset:
        if arch in ("x86", "x86_64"):
            raise SystemExit(f"FAIL: .zst asset present in {arch} APK which has no libdsh_zstd.so")
        required_zstd_abis = {"arm64-v8a", "armeabi-v7a"} if arch == "universal" else {arch}
        for abi in sorted(required_zstd_abis):
            so_name = f"lib/{abi}/libdsh_zstd.so"
            if so_name not in names:
                raise SystemExit(f"FAIL: .zst asset present in APK but {so_name} is missing")
            if zf.getinfo(so_name).compress_type != zipfile.ZIP_STORED:
                raise SystemExit(f"FAIL: {so_name} must be ZIP_STORED in APK")

    runtime_entries = [n for n in names if n.startswith("assets/runtime/")]
    if runtime_entries:
        if "assets/runtime/manifest.json" not in names:
            raise SystemExit("FAIL: assets/runtime/ present without assets/runtime/manifest.json")
        rt_manifest = json.loads(zf.read("assets/runtime/manifest.json").decode("utf-8"))
        rt_files = rt_manifest.get("files", rt_manifest)
        for rel, expected_sha in rt_files.items():
            asset_name = f"assets/runtime/{rel}"
            if asset_name not in names:
                raise SystemExit(f"FAIL: runtime manifest entry missing from APK: {asset_name}")
            info = zf.getinfo(asset_name)
            if rel.endswith((".zst", ".tzst", ".gz", ".tgz")) and info.compress_type != zipfile.ZIP_STORED:
                raise SystemExit(f"FAIL: runtime archive {asset_name} must be ZIP_STORED")
            actual_sha = sha256_zip_entry(zf, asset_name)
            if expected_sha and actual_sha.lower() != expected_sha.lower():
                raise SystemExit(f"FAIL: sha256 mismatch for {asset_name}: got {actual_sha}, want {expected_sha}")

    if "assets/env/manifest.json" in names:
        env_manifest = json.loads(zf.read("assets/env/manifest.json").decode("utf-8"))
        bs_checks = (
            ("bootstrapSha256", "arm64", ("assets/env/bootstrap/bootstrap.tar.zst", "assets/env/bootstrap/bootstrap.tar.gz")),
            ("bootstrapArmSha256", "arm32", ("assets/env/bootstrap/bootstrap-arm.tar.zst", "assets/env/bootstrap/bootstrap-arm.tar.gz")),
            ("bootstrapX86Sha256", "x86", ("assets/env/bootstrap/bootstrap-x86.tar.gz",)),
            ("bootstrapX64Sha256", "x86_64", ("assets/env/bootstrap/bootstrap-x86_64.tar.gz",)),
        )
        for key, label, cands in bs_checks:
            if not env_manifest.get(key):
                continue
            cand = next((c for c in cands if c in names), None)
            if not cand:
                raise SystemExit(f"FAIL: env manifest declares {key} but {label} bootstrap is missing")
            if zf.getinfo(cand).compress_type != zipfile.ZIP_STORED:
                raise SystemExit(f"FAIL: {cand} must be ZIP_STORED")
            actual = sha256_zip_entry(zf, cand)
            if actual.lower() != env_manifest[key].lower():
                raise SystemExit(f"FAIL: sha256 mismatch for {cand}: got {actual}")


def verify_apk(apk_path: Path, arch: str) -> int:
    elfs: list[tuple[str, int, int]] = []
    jni_elfs: list[tuple[str, int, int]] = []

    with zipfile.ZipFile(apk_path, "r") as zf:
        names = set(zf.namelist())
        verify_manifests_and_zstd(zf, names, arch)
        has_arm64_bs = (
            "assets/env/bootstrap/bootstrap.tar.zst" in names
            or "assets/env/bootstrap/bootstrap.tar.gz" in names
        )
        has_arm32_bs = (
            "assets/env/bootstrap/bootstrap-arm.tar.zst" in names
            or "assets/env/bootstrap/bootstrap-arm.tar.gz" in names
        )
        has_x86_bs = "assets/env/bootstrap/bootstrap-x86.tar.gz" in names
        has_x64_bs = "assets/env/bootstrap/bootstrap-x86_64.tar.gz" in names

        for name in sorted(names):
            if name.startswith("lib/"):
                with zf.open(name) as f:
                    info = elf_info(f.read(20))
                    if info:
                        jni_elfs.append((name, info[0], info[1]))
                continue
            if not name.startswith("assets/"):
                continue
            if name in (
                "assets/env/bootstrap/bootstrap.tar.gz",
                "assets/env/bootstrap/bootstrap.tar.zst",
                "assets/env/bootstrap/bootstrap-arm.tar.gz",
                "assets/env/bootstrap/bootstrap-arm.tar.zst",
                "assets/env/bootstrap/bootstrap-x86.tar.gz",
                "assets/env/bootstrap/bootstrap-x86_64.tar.gz",
                "assets/runtime/dsh.tar.gz",
                "assets/runtime/dsh.tar.zst",
            ):
                elfs.extend(scan_tar_bytes(zf.read(name), name))
            else:
                with zf.open(name) as f:
                    info = elf_info(f.read(20))
                    if info:
                        elfs.append((name, info[0], info[1]))

    all_elfs = elfs + jni_elfs
    arm32_count = sum(1 for _, cls, mach in all_elfs if cls == 1 and mach == EM_ARM)
    arm64_count = sum(1 for _, cls, mach in all_elfs if cls == 2 and mach == EM_AARCH64)
    x86_count = sum(1 for _, cls, mach in all_elfs if cls == 1 and mach == EM_386)
    x64_count = sum(1 for _, cls, mach in all_elfs if cls == 2 and mach == EM_X86_64)
    print(f"[verify_apk_abi] {apk_path.name} ({arch}): arm32_elfs={arm32_count}, arm64_elfs={arm64_count}, jni={len(jni_elfs)}")

    if arch == "armeabi-v7a":
        if not has_arm32_bs or has_arm64_bs:
            raise SystemExit(f"FAIL: expected only bootstrap-arm (got arm32={has_arm32_bs}, arm64={has_arm64_bs})")
        if arm64_count > 0:
            bad = [p for p, c, m in all_elfs if c == 2 or m == EM_AARCH64][:10]
            raise SystemExit(f"FAIL: 64-bit ELFs found in armeabi-v7a APK: {bad}")
        if arm32_count == 0:
            raise SystemExit("FAIL: no 32-bit ARM ELFs found in armeabi-v7a APK")
        node_ok = any(p.endswith("bin/node") and c == 1 and m == EM_ARM for p, c, m in elfs)
        if not node_ok:
            raise SystemExit("FAIL: 32-bit ARM bin/node missing from armeabi-v7a APK")
    elif arch == "arm64-v8a":
        if not has_arm64_bs or has_arm32_bs:
            raise SystemExit(f"FAIL: expected only arm64 bootstrap (got arm32={has_arm32_bs}, arm64={has_arm64_bs})")
        if arm32_count > 0:
            bad = [p for p, c, m in all_elfs if c == 1 or m == EM_ARM][:10]
            raise SystemExit(f"FAIL: 32-bit ELFs found in arm64-v8a APK: {bad}")
        if arm64_count == 0:
            raise SystemExit("FAIL: no 64-bit ARM ELFs found in arm64-v8a APK")
        node_ok = any(p.endswith("bin/node") and c == 2 and m == EM_AARCH64 for p, c, m in elfs)
        if not node_ok:
            raise SystemExit("FAIL: 64-bit ARM bin/node missing from arm64-v8a APK")
    elif arch == "x86":
        if not has_x86_bs:
            raise SystemExit("FAIL: x86 APK must contain assets/env/bootstrap/bootstrap-x86.tar.gz")
        if has_arm64_bs or has_arm32_bs or has_x64_bs:
            raise SystemExit("FAIL: x86 APK must not bundle other ABIs' userspaces")
        if x86_count == 0:
            raise SystemExit("FAIL: no i386 ELFs found in x86 APK")
        node_ok = any(p.endswith("bin/node") and c == 1 and m == EM_386 for p, c, m in elfs)
        if not node_ok:
            raise SystemExit("FAIL: i386 bin/node missing from x86 APK")
    elif arch == "x86_64":
        if not has_x64_bs:
            raise SystemExit("FAIL: x86_64 APK must contain assets/env/bootstrap/bootstrap-x86_64.tar.gz")
        if has_arm64_bs or has_arm32_bs or has_x86_bs:
            raise SystemExit("FAIL: x86_64 APK must not bundle other ABIs' userspaces")
        if x64_count == 0:
            raise SystemExit("FAIL: no x86-64 ELFs found in x86_64 APK")
        node_ok = any(p.endswith("bin/node") and c == 2 and m == EM_X86_64 for p, c, m in elfs)
        if not node_ok:
            raise SystemExit("FAIL: x86-64 bin/node missing from x86_64 APK")
    elif arch == "universal":
        # The universal APK installs everywhere, so it must carry every userspace.
        missing_bs = [n for n, ok in (("arm64", has_arm64_bs), ("arm32", has_arm32_bs),
                                      ("x86", has_x86_bs), ("x86_64", has_x64_bs)) if not ok]
        if missing_bs:
            raise SystemExit(f"FAIL: universal APK missing userspaces: {missing_bs}")
        if arm32_count == 0 or arm64_count == 0:
            raise SystemExit("FAIL: universal APK missing either 32-bit or 64-bit ARM ELFs")
        if x86_count == 0 or x64_count == 0:
            raise SystemExit("FAIL: universal APK missing either x86 or x86_64 ELFs")

    print(f"[OK] {apk_path.name} passed ABI verification ({arch})")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--arch", required=True, choices=["universal", "arm64-v8a", "armeabi-v7a", "x86", "x86_64"])
    args = parser.parse_args()
    return verify_apk(args.apk, args.arch)


if __name__ == "__main__":
    raise SystemExit(main())
