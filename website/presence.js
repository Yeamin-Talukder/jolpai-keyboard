// The "people on the site now" pill in the header. The other side is presence/worker.js.
// All it sends is the connection itself and the word "ping": no cookie, no id, nothing kept.
(() => {
  // The deployed Worker's address, e.g. 'wss://jolpai-presence.<name>.workers.dev' (see
  // presence/README.md). While empty, nothing is contacted and nothing is shown.
  const SERVER = '';
  if (!SERVER || !('WebSocket' in window)) return;

  const PING_MS = 30000;   // how often to say "still here" (the Worker allows 80 s)
  const SILENT_MS = 70000; // this long without an answer and the number is no longer true
  const AWAY_MS = 60000;   // a tab in the background stops counting after this

  // ---- the pill, after the brand in the header (a page without a header is only counted)
  const brand = document.querySelector('header .brand, header .bar > a');
  let pill = null;
  if (brand) {
    const style = document.createElement('style');
    style.textContent = `
      .jp-now { display: inline-flex; align-items: center; gap: 6px; flex: none; padding: 6px 10px; border: 1px solid var(--line, #313c25); border-radius: 999px; background: rgba(255,255,255,.03); color: var(--text, #eef2e2); font-size: 14px; font-weight: 600; line-height: 1; font-variant-numeric: tabular-nums; cursor: default; }
      .jp-now[hidden] { display: none; }
      .jp-now svg { width: 15px; height: 15px; color: var(--muted, #b4bea0); }
      .jp-now i { width: 7px; height: 7px; border-radius: 50%; background: var(--olive, #b5c94a); animation: jp-pulse 2.4s ease-out infinite; }
      @keyframes jp-pulse { 0% { box-shadow: 0 0 0 0 rgba(181,201,74,.55); } 70%, 100% { box-shadow: 0 0 0 6px rgba(181,201,74,0); } }
      @media (prefers-reduced-motion: reduce) { .jp-now i { animation: none; } }
      /* The home page's full row of links leaves little room: go bare, and close the links up */
      @media (min-width: 721px) and (max-width: 1200px) {
        header.top .jp-now { margin-left: -8px; padding: 6px 0; gap: 4px; border: 0; background: none; }
        header.top .jp-now svg { color: var(--olive, #b5c94a); }
        header.top .jp-now i { display: none; }
        header.top .jp-now:not([hidden]) ~ .nav-links { gap: 18px; }
      }
      @media (min-width: 721px) and (max-width: 940px) {
        header.top .jp-now:not([hidden]) ~ .nav-links { gap: 7px; }
      }`;
    document.head.append(style);
    pill = document.createElement('span');
    pill.className = 'jp-now';
    pill.setAttribute('role', 'img');
    pill.hidden = true;
    pill.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="8" r="4"/><path d="M4.5 20.5a7.5 7.5 0 0 1 15 0"/></svg><b></b><i></i>';
    brand.after(pill);
  }

  let count = 0; // 0 means unknown: the pill is hidden
  function show(n) {
    count = n;
    if (!pill) return;
    pill.hidden = !n;
    if (!n) return;
    const text = n === 1 ? '1 person on the site now' : `${n} people on the site now`;
    pill.querySelector('b').textContent = n.toLocaleString('en');
    pill.title = text;
    pill.setAttribute('aria-label', text);
  }

  // ---- one tab per browser holds the connection and tells the others, so tabs count once
  const tabs = 'BroadcastChannel' in window && navigator.locks ? new BroadcastChannel('jolpai-presence') : null;
  let joined = false; // this tab is in view (or only just left it)
  let leader = !tabs; // this tab holds the connection
  let abort = null, release = null;

  function tell(n) {
    show(n);
    tabs?.postMessage(n);
  }

  if (tabs) tabs.onmessage = ({ data }) => {
    if (data === 'ask') { if (leader && joined) tabs.postMessage(count); }
    else if (joined && !leader && Number.isInteger(data)) show(data);
  };

  // ---- the connection
  let socket = null, heard = 0, tries = 0, retry, beat, wait;

  function connect() {
    disconnect();
    const ws = socket = new WebSocket(SERVER);
    heard = Date.now();
    wait = setTimeout(lost, 10000);
    ws.onmessage = ({ data }) => {
      let n;
      try { n = JSON.parse(data).n; } catch { return; }
      if (!Number.isInteger(n) || n < 1) return;
      clearTimeout(wait);
      heard = Date.now();
      tries = 0;
      tell(n);
    };
    ws.onclose = lost;
    beat = setInterval(() => {
      if (Date.now() - heard > SILENT_MS) lost();
      else if (ws.readyState === WebSocket.OPEN) ws.send('ping');
    }, PING_MS);
  }

  function disconnect() {
    clearTimeout(retry);
    clearTimeout(wait);
    clearInterval(beat);
    if (!socket) return;
    socket.onmessage = socket.onclose = null;
    socket.close();
    socket = null;
  }

  // Unreachable: hide the number, and try again less and less often (2 s up to 5 min).
  function lost() {
    disconnect();
    tell(0);
    retry = setTimeout(connect, Math.min(300000, 2000 * 4 ** tries++));
  }

  // ---- in view or not
  function join() {
    if (joined) {
      // Back after a short absence: don't wait out a retry, or trust a connection that slept.
      if (leader && (!socket || Date.now() - heard > SILENT_MS)) { tries = 0; tell(0); connect(); }
      return;
    }
    joined = true;
    tries = 0;
    if (!tabs) { connect(); return; }
    tabs.postMessage('ask');
    abort = new AbortController();
    navigator.locks.request('jolpai-presence', { signal: abort.signal }, () => new Promise(done => {
      if (!joined || leader) { done(); return; } // the turn came too late to be needed
      leader = true;
      release = done;
      connect();
    })).catch(() => {}); // aborted while waiting for the turn
  }

  function leave() {
    if (!joined) return;
    joined = false;
    if (leader) disconnect();
    if (tabs) {
      if (release) { release(); release = null; } else abort.abort();
      leader = false;
    }
    show(0);
  }

  let away;
  document.addEventListener('visibilitychange', () => {
    clearTimeout(away);
    if (document.hidden) away = setTimeout(leave, AWAY_MS);
    else join();
  });
  addEventListener('pagehide', leave);
  addEventListener('pageshow', e => { if (e.persisted && !document.hidden) join(); });
  if (!document.hidden) join();
})();
