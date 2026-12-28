#!/usr/bin/env python3
"""
fetch_remaster_fonts.py - Downloads open-source Inter and JetBrains Mono WOFF2
font weights into web/remaster/fonts/ for 100% offline APK bundling.
"""
import argparse
import os
import sys
import time
import urllib.error
import urllib.request

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_OUT_DIR = os.path.join(PROJECT_ROOT, "web", "remaster", "fonts")

FONTS = [
    (
        "Inter-Regular.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/inter@5.1.1/files/inter-latin-400-normal.woff2",
            "https://unpkg.com/@fontsource/inter@5.1.1/files/inter-latin-400-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/inter/files/inter-latin-400-normal.woff2",
        ],
    ),
    (
        "Inter-Medium.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/inter@5.1.1/files/inter-latin-500-normal.woff2",
            "https://unpkg.com/@fontsource/inter@5.1.1/files/inter-latin-500-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/inter/files/inter-latin-500-normal.woff2",
        ],
    ),
    (
        "Inter-SemiBold.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/inter@5.1.1/files/inter-latin-600-normal.woff2",
            "https://unpkg.com/@fontsource/inter@5.1.1/files/inter-latin-600-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/inter/files/inter-latin-600-normal.woff2",
        ],
    ),
    (
        "Inter-Bold.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/inter@5.1.1/files/inter-latin-700-normal.woff2",
            "https://unpkg.com/@fontsource/inter@5.1.1/files/inter-latin-700-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/inter/files/inter-latin-700-normal.woff2",
        ],
    ),
    (
        "JetBrainsMono-Regular.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/jetbrains-mono@5.1.1/files/jetbrains-mono-latin-400-normal.woff2",
            "https://unpkg.com/@fontsource/jetbrains-mono@5.1.1/files/jetbrains-mono-latin-400-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/jetbrains-mono/files/jetbrains-mono-latin-400-normal.woff2",
        ],
    ),
    (
        "JetBrainsMono-Medium.woff2",
        [
            "https://cdn.jsdelivr.net/npm/@fontsource/jetbrains-mono@5.1.1/files/jetbrains-mono-latin-500-normal.woff2",
            "https://unpkg.com/@fontsource/jetbrains-mono@5.1.1/files/jetbrains-mono-latin-500-normal.woff2",
            "https://cdn.jsdelivr.net/npm/@fontsource/jetbrains-mono/files/jetbrains-mono-latin-500-normal.woff2",
        ],
    ),
]

LICENSE_TEXT = """Bundled Web Fonts Licenses (SIL Open Font License 1.1)

1. Inter (https://rsms.me/inter/)
   Copyright 2020 The Inter Project Authors
   Licensed under the SIL Open Font License, Version 1.1.

2. JetBrains Mono (https://www.jetbrains.com/lp/mono/)
   Copyright 2020 JetBrains s.r.o.
   Licensed under the SIL Open Font License, Version 1.1.
"""


def is_valid_woff2(path: str) -> bool:
    try:
        with open(path, "rb") as f:
            header = f.read(4)
        return header == b"wOF2" and os.path.getsize(path) > 1024
    except OSError:
        return False


def download_file(urls: list[str], dest: str) -> bool:
    headers = {"User-Agent": "DeepSeek-App-Build/1.1.0"}
    for url in urls:
        for attempt in range(1, 4):
            try:
                req = urllib.request.Request(url, headers=headers)
                with urllib.request.urlopen(req, timeout=25) as resp:
                    data = resp.read()
                if len(data) > 1024 and data[:4] == b"wOF2":
                    tmp = dest + ".tmp"
                    with open(tmp, "wb") as f:
                        f.write(data)
                    os.replace(tmp, dest)
                    print(f"[OK] Fetched {os.path.basename(dest)} ({len(data)} bytes) from {url}")
                    return True
                print(f"[WARN] Invalid WOFF2 payload from {url} (len={len(data)})")
            except (urllib.error.URLError, TimeoutError, OSError) as exc:
                print(f"[WARN] Attempt {attempt}/3 failed for {url}: {exc}")
                if attempt < 3:
                    time.sleep(2 * attempt)
    return False


def main() -> int:
    parser = argparse.ArgumentParser(description="Fetch Inter & JetBrains Mono WOFF2 fonts for APK bundling.")
    parser.add_argument("--out-dir", default=DEFAULT_OUT_DIR, help="Output directory for .woff2 files")
    parser.add_argument("--allow-offline", action="store_true", help="Exit 0 with warning if fonts cannot be fetched")
    args = parser.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    failures = []
    for filename, urls in FONTS:
        dest = os.path.join(args.out_dir, filename)
        if is_valid_woff2(dest):
            print(f"[OK] Cached {filename} ({os.path.getsize(dest)} bytes)")
            continue
        if not download_file(urls, dest):
            failures.append(filename)

    license_path = os.path.join(args.out_dir, "OFL-LICENSES.txt")
    with open(license_path, "w", encoding="utf-8") as f:
        f.write(LICENSE_TEXT)

    if failures:
        msg = f"Failed to fetch font files: {', '.join(failures)}"
        if args.allow_offline:
            print(f"[WARN] {msg} (continuing due to --allow-offline)")
            return 0
        print(f"[ERROR] {msg}", file=sys.stderr)
        return 1

    print(f"[OK] All {len(FONTS)} remaster font files ready in {args.out_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
