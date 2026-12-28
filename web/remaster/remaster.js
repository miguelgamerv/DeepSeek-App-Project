/* ==========================================================================
   DeepSeek App Remaster — Runtime Controller & Appearance Bottom Sheet
   Served locally via LocalAssetServer from /remaster/remaster.js
   ========================================================================== */
(function () {
  if (window.__DSH_REMASTER_LOADED__) return;
  window.__DSH_REMASTER_LOADED__ = true;

  var STORAGE_KEY = 'dsh_remaster_prefs_v1';

  var SURFACES = [
    { id: 'system', label: 'System', icon: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 3v18a9 9 0 0 0 0-18z" fill="currentColor"/></svg>' },
    { id: 'light',  label: 'Light',  icon: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"/></svg>' },
    { id: 'dark',   label: 'Dark',   icon: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>' },
    { id: 'amoled', label: 'AMOLED', icon: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"/></svg>' }
  ];

  var ACCENTS = [
    { id: 'blue',    name: 'Blue',    hex: '#4D6BFE' },
    { id: 'violet',  name: 'Violet',  hex: '#8B5CF6' },
    { id: 'emerald', name: 'Emerald', hex: '#10B981' },
    { id: 'amber',   name: 'Amber',   hex: '#F59E0B' },
    { id: 'rose',    name: 'Rose',    hex: '#F43F5E' },
    { id: 'cyan',    name: 'Cyan',    hex: '#06B6D4' }
  ];

  var FONT_SCALES = [
    { id: 's', label: 'S', textPx: '13px', codePx: '11.5px', termPx: '12px' },
    { id: 'm', label: 'M', textPx: '14.5px', codePx: '12.5px', termPx: '13px' },
    { id: 'l', label: 'L', textPx: '16px', codePx: '14px', termPx: '14.5px' }
  ];

  var DEFAULT_PREFS = {
    surface: 'system',
    accent: 'blue',
    fontScale: 'm',
    smoothAnimations: true,
    comfortableButtons: true
  };

  function normalizePrefs(raw) {
    var p = Object.assign({}, DEFAULT_PREFS, raw || {});
    if (['system', 'light', 'dark', 'amoled'].indexOf(p.surface) < 0) p.surface = 'system';
    if (['blue', 'violet', 'emerald', 'amber', 'rose', 'cyan'].indexOf(p.accent) < 0) p.accent = 'blue';
    if (['s', 'm', 'l'].indexOf(p.fontScale) < 0) p.fontScale = 'm';
    p.smoothAnimations = p.smoothAnimations !== false;
    p.comfortableButtons = p.comfortableButtons !== false;
    return p;
  }

  function loadInitialPrefs() {
    if (window.__DSH_REMASTER_INIT__ && typeof window.__DSH_REMASTER_INIT__ === 'object') {
      return normalizePrefs(window.__DSH_REMASTER_INIT__);
    }
    try {
      if (window.Android && typeof window.Android.getRemasterPrefs === 'function') {
        var json = window.Android.getRemasterPrefs();
        if (json) return normalizePrefs(JSON.parse(json));
      }
    } catch (e) {}
    try {
      var saved = localStorage.getItem(STORAGE_KEY);
      if (saved) return normalizePrefs(JSON.parse(saved));
    } catch (e) {}
    return normalizePrefs(null);
  }

  var state = loadInitialPrefs();
  var applyingDarkAttr = false;

  function resolveIsDark(surface) {
    if (surface === 'dark' || surface === 'amoled') return true;
    if (surface === 'light') return false;
    if (window.__AG_RESOLVED_THEME__ === 'dark') return true;
    if (window.__AG_RESOLVED_THEME__ === 'light') return false;
    try {
      return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    } catch (e) {
      return true;
    }
  }

  function applyPrefsToDom() {
    var root = document.documentElement;
    var body = document.body;
    var isDark = resolveIsDark(state.surface);
    var effectiveSurface = state.surface === 'system' ? (isDark ? 'dark' : 'light') : state.surface;

    root.setAttribute('data-dsh-remaster-surface', effectiveSurface);
    root.setAttribute('data-dsh-remaster-accent', state.accent);
    root.setAttribute('data-dsh-remaster-font', state.fontScale);
    root.setAttribute('data-dsh-remaster-anim', state.smoothAnimations ? 'on' : 'off');
    root.setAttribute('data-dsh-remaster-touch', state.comfortableButtons ? 'on' : 'off');
    root.style.colorScheme = isDark ? 'dark' : 'light';

    if (body) {
      applyingDarkAttr = true;
      try {
        if (isDark) {
          if (!body.hasAttribute('data-ds-dark-theme')) {
            body.setAttribute('data-ds-dark-theme', 'dark');
          }
        } else {
          if (body.hasAttribute('data-ds-dark-theme')) {
            body.removeAttribute('data-ds-dark-theme');
          }
        }
        var scaleObj = FONT_SCALES[1];
        for (var i = 0; i < FONT_SCALES.length; i++) {
          if (FONT_SCALES[i].id === state.fontScale) {
            scaleObj = FONT_SCALES[i];
            break;
          }
        }
        body.style.setProperty('--dsh-content-font-size', scaleObj.textPx);
        body.style.setProperty('--dsh-code-font-size', scaleObj.codePx);
        body.style.setProperty('--dsh-terminal-font-size', scaleObj.termPx);
        body.style.setProperty('--dsh-font-family-text', "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif");
        body.style.setProperty('--dsh-font-family-code', "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace");
        body.style.setProperty('--dsh-font-family-terminal', "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace");
      } finally {
        applyingDarkAttr = false;
      }
    }

    syncSheetUi();
  }

  function persistPrefs() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (e) {}
    try {
      if (window.Android && typeof window.Android.setRemasterPrefs === 'function') {
        window.Android.setRemasterPrefs(JSON.stringify(state));
      }
    } catch (e) {}
  }

  function updateState(patch) {
    state = normalizePrefs(Object.assign({}, state, patch));
    applyPrefsToDom();
    persistPrefs();
  }

  window.__dshRemasterSync = function (incoming) {
    if (incoming && typeof incoming === 'object') {
      state = normalizePrefs(incoming);
      applyPrefsToDom();
    }
  };

  /* Keep explicit Light/Dark/AMOLED choice intact if upstream script mutates body */
  function installThemeGuard() {
    if (!document.body || typeof MutationObserver === 'undefined') return;
    var observer = new MutationObserver(function () {
      if (applyingDarkAttr) return;
      if (state.surface === 'system') return;
      var wantDark = resolveIsDark(state.surface);
      var hasDark = document.body.hasAttribute('data-ds-dark-theme');
      if (wantDark !== hasDark) {
        applyPrefsToDom();
      }
    });
    observer.observe(document.body, { attributes: true, attributeFilter: ['data-ds-dark-theme'] });
  }

  /* React to system dark/light changes when Surface is set to System */
  try {
    if (window.matchMedia) {
      var mq = window.matchMedia('(prefers-color-scheme: dark)');
      var onMqChange = function () {
        if (state.surface === 'system') applyPrefsToDom();
      };
      if (mq.addEventListener) mq.addEventListener('change', onMqChange);
      else if (mq.addListener) mq.addListener(onMqChange);
    }
  } catch (e) {}

  /* ========================================================================
     Build Palette Trigger Button + Appearance & Theme Bottom Sheet
     ======================================================================== */
  var sheetOpen = false;
  var backdropEl = null;
  var sheetEl = null;

  function setSheetOpen(open) {
    sheetOpen = !!open;
    if (backdropEl) backdropEl.classList.toggle('open', sheetOpen);
    if (sheetEl) {
      sheetEl.classList.toggle('open', sheetOpen);
      sheetEl.setAttribute('aria-hidden', sheetOpen ? 'false' : 'true');
      if (!sheetOpen && document.activeElement && sheetEl.contains(document.activeElement)) {
        try { document.activeElement.blur(); } catch (e) {}
      }
    }
  }

  window.__dshOpenAppearanceSheet = function () {
    ensureUiMounted();
    setSheetOpen(true);
  };

  function syncSheetUi() {
    if (!sheetEl) return;
    var pills = sheetEl.querySelectorAll('[data-rm-surface]');
    for (var i = 0; i < pills.length; i++) {
      pills[i].classList.toggle('active', pills[i].getAttribute('data-rm-surface') === state.surface);
    }
    var swatches = sheetEl.querySelectorAll('[data-rm-accent]');
    for (var j = 0; j < swatches.length; j++) {
      var active = swatches[j].getAttribute('data-rm-accent') === state.accent;
      swatches[j].classList.toggle('active', active);
      var check = swatches[j].querySelector('.dsh-rm-check');
      if (check) check.style.display = active ? 'block' : 'none';
    }
    var segs = sheetEl.querySelectorAll('[data-rm-font]');
    for (var k = 0; k < segs.length; k++) {
      segs[k].classList.toggle('active', segs[k].getAttribute('data-rm-font') === state.fontScale);
    }
    var animSw = sheetEl.querySelector('#dsh-rm-sw-anim');
    if (animSw) {
      animSw.classList.toggle('on', state.smoothAnimations);
      animSw.setAttribute('aria-checked', state.smoothAnimations ? 'true' : 'false');
    }
    var touchSw = sheetEl.querySelector('#dsh-rm-sw-touch');
    if (touchSw) {
      touchSw.classList.toggle('on', state.comfortableButtons);
      touchSw.setAttribute('aria-checked', state.comfortableButtons ? 'true' : 'false');
    }
  }

  function ensureUiMounted() {
    if (!document.body || document.getElementById('dsh-rm-fab')) return;

    /* 1. Header-aligned Palette Trigger Button */
    var fab = document.createElement('button');
    fab.id = 'dsh-rm-fab';
    fab.type = 'button';
    fab.setAttribute('aria-label', 'Appearance and Theme');
    fab.title = 'Appearance & Theme';
    fab.innerHTML =
      '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">' +
      '<circle cx="13.5" cy="6.5" r=".6" fill="currentColor"/>' +
      '<circle cx="17.5" cy="10.5" r=".6" fill="currentColor"/>' +
      '<circle cx="8.5" cy="7.5" r=".6" fill="currentColor"/>' +
      '<circle cx="6.5" cy="12.5" r=".6" fill="currentColor"/>' +
      '<path d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.9 0 1.6-.7 1.6-1.6 0-.4-.2-.8-.4-1.1-.3-.3-.4-.7-.4-1.1 0-.9.7-1.6 1.6-1.6H16c3.3 0 6-2.7 6-6 0-4.9-4.5-8.6-10-8.6z"/>' +
      '</svg><span class="dsh-rm-fab-dot"></span>';
    fab.addEventListener('click', function (e) {
      e.preventDefault();
      e.stopPropagation();
      setSheetOpen(!sheetOpen);
    });
    document.body.appendChild(fab);

    /* 2. Non-blocking Dim Scrim behind portaled dropdown menus */
    if (!document.getElementById('dsh-rm-menu-scrim')) {
      var menuScrim = document.createElement('div');
      menuScrim.id = 'dsh-rm-menu-scrim';
      menuScrim.setAttribute('aria-hidden', 'true');
      document.body.appendChild(menuScrim);
    }

    /* 3. Translucent Backdrop */
    backdropEl = document.createElement('div');
    backdropEl.id = 'dsh-rm-backdrop';
    backdropEl.addEventListener('click', function () {
      setSheetOpen(false);
    });
    document.body.appendChild(backdropEl);

    /* 3. Bottom Sheet */
    sheetEl = document.createElement('div');
    sheetEl.id = 'dsh-rm-sheet';
    sheetEl.setAttribute('role', 'dialog');
    sheetEl.setAttribute('aria-modal', 'true');
    sheetEl.setAttribute('aria-label', 'Appearance and Theme');
    sheetEl.setAttribute('aria-hidden', 'true');

    var surfaceHtml = SURFACES.map(function (s) {
      return '<button type="button" class="dsh-rm-pill" data-rm-surface="' + s.id + '">' +
        s.icon + '<span>' + s.label + '</span></button>';
    }).join('');

    var accentHtml = ACCENTS.map(function (a) {
      return '<button type="button" class="dsh-rm-swatch-wrap" data-rm-accent="' + a.id + '">' +
        '<span class="dsh-rm-swatch" style="background:' + a.hex + ';">' +
        '<svg class="dsh-rm-check" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" style="display:none;"><polyline points="20 6 9 17 4 12"/></svg>' +
        '</span><span class="dsh-rm-swatch-name">' + a.name + '</span></button>';
    }).join('');

    var fontSegHtml = FONT_SCALES.map(function (f) {
      return '<button type="button" class="dsh-rm-seg-btn" data-rm-font="' + f.id + '">' + f.label + '</button>';
    }).join('');

    sheetEl.innerHTML =
      '<div class="dsh-rm-handle"></div>' +
      '<div class="dsh-rm-header">' +
        '<h2 class="dsh-rm-title">Appearance &amp; Theme</h2>' +
        '<button type="button" class="dsh-rm-close" id="dsh-rm-close" aria-label="Close">' +
          '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>' +
        '</button>' +
      '</div>' +
      '<div class="dsh-rm-section">' +
        '<div class="dsh-rm-label">Surface Theme</div>' +
        '<div class="dsh-rm-surfaces">' + surfaceHtml + '</div>' +
      '</div>' +
      '<div class="dsh-rm-section">' +
        '<div class="dsh-rm-label">Accent Color</div>' +
        '<div class="dsh-rm-accents">' + accentHtml + '</div>' +
      '</div>' +
      '<div class="dsh-rm-section">' +
        '<div class="dsh-rm-label">Typography</div>' +
        '<div class="dsh-rm-type-card">' +
          '<div class="dsh-rm-type-row">' +
            '<div class="dsh-rm-type-heading">Inter &mdash; Interface &amp; Reading</div>' +
            '<div class="dsh-rm-type-sample">The quick brown fox jumps over the lazy dog.</div>' +
          '</div>' +
          '<div class="dsh-rm-type-row">' +
            '<div class="dsh-rm-type-heading">JetBrains Mono &mdash; Code &amp; Terminal</div>' +
            '<div class="dsh-rm-type-code">const theme = &apos;remastered&apos;;</div>' +
          '</div>' +
          '<div class="dsh-rm-seg">' + fontSegHtml + '</div>' +
        '</div>' +
      '</div>' +
      '<div class="dsh-rm-section">' +
        '<div class="dsh-rm-label">Motion &amp; Layout</div>' +
        '<div class="dsh-rm-toggle-row">' +
          '<div><p class="dsh-rm-toggle-title">Smooth Animations</p><p class="dsh-rm-toggle-desc">Fluid transitions &amp; interface physics</p></div>' +
          '<button type="button" role="switch" id="dsh-rm-sw-anim" class="dsh-rm-switch"><span class="dsh-rm-switch-thumb"></span></button>' +
        '</div>' +
        '<div class="dsh-rm-toggle-row">' +
          '<div><p class="dsh-rm-toggle-title">Comfortable Touch Buttons</p><p class="dsh-rm-toggle-desc">Larger hit targets and generous padding</p></div>' +
          '<button type="button" role="switch" id="dsh-rm-sw-touch" class="dsh-rm-switch"><span class="dsh-rm-switch-thumb"></span></button>' +
        '</div>' +
      '</div>';

    document.body.appendChild(sheetEl);

    sheetEl.querySelector('#dsh-rm-close').addEventListener('click', function (e) {
      e.preventDefault();
      e.stopPropagation();
      setSheetOpen(false);
    });

    sheetEl.addEventListener('click', function (e) {
      if (e.target.closest('#dsh-rm-close')) {
        e.preventDefault();
        e.stopPropagation();
        setSheetOpen(false);
        return;
      }
      var surfBtn = e.target.closest('[data-rm-surface]');
      if (surfBtn) {
        updateState({ surface: surfBtn.getAttribute('data-rm-surface') });
        return;
      }
      var accBtn = e.target.closest('[data-rm-accent]');
      if (accBtn) {
        updateState({ accent: accBtn.getAttribute('data-rm-accent') });
        return;
      }
      var fontBtn = e.target.closest('[data-rm-font]');
      if (fontBtn) {
        updateState({ fontScale: fontBtn.getAttribute('data-rm-font') });
        return;
      }
      if (e.target.closest('#dsh-rm-sw-anim')) {
        updateState({ smoothAnimations: !state.smoothAnimations });
        return;
      }
      if (e.target.closest('#dsh-rm-sw-touch')) {
        updateState({ comfortableButtons: !state.comfortableButtons });
        return;
      }
    });

    /* Swipe-down gesture on handle/header to dismiss sheet */
    var startY = 0;
    sheetEl.addEventListener('touchstart', function (e) {
      if (sheetEl.scrollTop <= 0 && e.touches && e.touches.length === 1) {
        startY = e.touches[0].clientY;
      } else {
        startY = 0;
      }
    }, { passive: true });
    sheetEl.addEventListener('touchend', function (e) {
      if (startY > 0 && e.changedTouches && e.changedTouches.length === 1) {
        if (e.changedTouches[0].clientY - startY > 70) {
          setSheetOpen(false);
        }
      }
      startY = 0;
    }, { passive: true });

    document.addEventListener('keydown', function (e) {
      if (sheetOpen && e.key === 'Escape') {
        setSheetOpen(false);
      }
    });

    syncSheetUi();
  }

  function boot() {
    applyPrefsToDom();
    installThemeGuard();
    ensureUiMounted();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();
