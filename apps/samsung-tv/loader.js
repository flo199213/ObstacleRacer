/* ObstacleRacer – Hülle für Samsung Smart TV (Tizen).
 * Bewusst ohne eigene Bedienlogik: Sie lädt nur die Web-App und reicht ein paar Befehle durch (window.ObstacleShell).
 *   1. online: neuestes manifest.json + Seite von GitHub Pages (höchstens 4 s warten), die Seite wird für offline gemerkt
 *   2. offline: gemerkte Seite, wenn ihre übrigen Dateien zur mitgelieferten Kopie passen, sonst die mitgelieferte Kopie (web/)
 * Die Seite wird per document.write in DIESES Dokument geschrieben (mit <base href> auf die Quelle). So bleibt der
 * Speicher (localStorage: Strecke, Einstellungen) immer derselbe, egal ob die Seite online oder lokal kam.
 * ES5, damit auch ältere Fernseher den Lader ausführen. */
(function () {
  'use strict';
  var SHELL_VERSION = 1, DEF_BASE = 'https://flo199213.github.io/ObstacleRacer/', WAIT = 4000;
  var LS = window.localStorage, SS = window.sessionStorage;
  var K_BASE = 'orShell.base', K_PAGES = 'orShell.pages', K_MAN = 'orShell.man', K_PAGE = 'orShell.page';
  function get(url, timeout, cb) {
    var x = new XMLHttpRequest(), done = false, fin = function (t) { if (!done) { done = true; cb(t); } };
    try { x.open('GET', url, true); x.timeout = timeout; } catch (e) { fin(null); return; }
    x.onload = function () { fin((x.status >= 200 && x.status < 300) || (x.status === 0 && x.responseText) ? x.responseText : null); };
    x.onerror = x.ontimeout = function () { fin(null); };
    setTimeout(function () { try { x.abort(); } catch (e) {} fin(null); }, timeout + 200);
    try { x.send(); } catch (e) { fin(null); }
  }
  function parse(t) { try { return JSON.parse(t); } catch (e) { return null; } }
  function base() { return LS.getItem(K_BASE) || DEF_BASE; }
  function hashes(m) { var h = {}; if (m && m.files) for (var i = 0; i < m.files.length; i++) h[m.files[i].path] = m.files[i].sha256; return h; }
  function q(s) { return JSON.stringify(s == null ? null : s); }

  var page = SS.getItem(K_PAGE) || 'index.html'; SS.removeItem(K_PAGE);
  if (!/^[a-z0-9_-]+\.html$/i.test(page)) page = 'index.html';

  function bridge(src, ver, b) {
    return 'window.ObstacleShell={' +
      'info:function(){return JSON.stringify({platform:"tizen",shell:' + SHELL_VERSION + ',web:' + q(ver) + ',source:' + q(src) +
        ',pending:null,publicUrl:' + q(DEF_BASE) + ',updateUrl:' + q(b) + '});},' +
      'restart:function(){location.reload();},' +
      'setOrientation:function(){},' +
      'setUpdateUrl:function(u){try{if(u)localStorage.setItem(' + q(K_BASE) + ',String(u).replace(/\\/?$/,"/"));else localStorage.removeItem(' + q(K_BASE) + ');return "";}catch(e){return String(e);}},' +
      'exit:function(){try{tizen.application.getCurrentApplication().exit();}catch(e){window.close();}},' +
      'openPage:function(p){sessionStorage.setItem(' + q(K_PAGE) + ',p);location.reload();},' +
      'keys:function(){try{tizen.tvinputdevice.registerKeyBatch(["ChannelUp","ChannelDown","MediaPlayPause","MediaPlay","MediaPause","ColorF0Red"]);}catch(e){}}' +
      '};';
  }
  function boot(html, b, src, ver) {
    var inj = '<base href="' + b + '"><script>' + bridge(src, ver, base()) + '<\/script>';
    html = /<head[^>]*>/i.test(html) ? html.replace(/<head[^>]*>/i, function (m) { return m + inj; }) : inj + html;
    document.open(); document.write(html); document.close();
  }
  function local(bundled) {
    var man = parse(LS.getItem(K_MAN)), pages = parse(LS.getItem(K_PAGES)) || {}, txt = pages[page];
    if (man && txt && bundled) {   // gemerkte (neuere) Seite nur, wenn alle anderen Dateien gleich sind wie in web/
      var a = hashes(man), c = hashes(bundled), ok = true;
      for (var p in a) if (p !== page && /\.html$/.test(p) === false && a[p] !== c[p]) { ok = false; break; }
      if (ok) { boot(txt, 'web/', 'cache', man.version); return; }
    }
    get('web/' + page, 3000, function (t) {
      if (t) boot(t, 'web/', 'bundled', bundled ? bundled.version : null);
      else document.body.innerHTML = '<p style="color:#fff;font:20px sans-serif;padding:40px">ObstacleRacer konnte nicht geladen werden.</p>';
    });
  }
  get('web/manifest.json', 3000, function (bt) {
    var bundled = parse(bt), b = base(), t0 = Date.now();
    get(b + 'manifest.json?t=' + t0, WAIT, function (mt) {
      var m = parse(mt);
      if (!m || !m.files || (m.minShell || 1) > SHELL_VERSION) { local(bundled); return; }
      get(b + page + '?v=' + encodeURIComponent(m.version), Math.max(1500, WAIT + 3000 - (Date.now() - t0)), function (t) {
        if (!t) { local(bundled); return; }
        try { var pages = parse(LS.getItem(K_PAGES)) || {}; pages[page] = t; LS.setItem(K_PAGES, JSON.stringify(pages)); LS.setItem(K_MAN, JSON.stringify(m)); } catch (e) {}
        boot(t, b, 'online', m.version);
      });
    });
  });
})();
