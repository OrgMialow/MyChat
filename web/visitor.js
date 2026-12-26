(function () {
  'use strict';

  var API = '/mychat/api';
  var STORE_TOKEN = 'mychat_device_token';
  var POLL_VISIBLE_MS = 1500;
  var POLL_HIDDEN_MS = 5000;

  var state = {
    token: '',
    visitor: null,
    messages: [],
    seen: Object.create(null),
    lastId: 0,
    lastDateKey: '',
    lastRecallId: 0,
    fingerprint: '',
    meta: null,
    ownerOnline: false,
    connected: false,
    blocked: false,
    sending: false,
    polling: false,
    pollTimer: null,
    booted: false
  };

  var $ = function (id) { return document.getElementById(id); };
  var els = {
    messages: $('messages'),
    empty: $('emptyState'),
    composer: $('composer'),
    input: $('input'),
    sendBtn: $('sendBtn'),
    connBanner: $('connBanner'),
    onlineDot: $('onlineDot'),
    onlineText: $('onlineText'),
    nicknameLine: $('nicknameLine'),
    nickBtn: $('nickBtn'),
    footCode: $('footDeviceCode'),
    sideCode: $('sideDeviceCode'),
    nickDialog: $('nickDialog'),
    nickInput: $('nickInput'),
    nickCancel: $('nickCancel'),
    nickSave: $('nickSave')
  };

  function storeGet(key) {
    try { return window.localStorage.getItem(key) || ''; } catch (e) { return ''; }
  }
  function storeSet(key, val) {
    try { window.localStorage.setItem(key, val); } catch (e) { /* ignore */ }
  }

  function randomId() {
    try {
      if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
    } catch (e) {}
    var s = '';
    for (var i = 0; i < 24; i++) s += 'abcdef0123456789'[Math.floor(Math.random() * 16)];
    return 'm' + s;
  }

  function fnvHex(str, seed) {
    var h = seed >>> 0;
    for (var i = 0; i < str.length; i++) {
      h ^= str.charCodeAt(i);
      h = Math.imul(h, 16777619) >>> 0;
    }
    return ('00000000' + h.toString(16)).slice(-8);
  }

  async function sha256Hex(str) {
    try {
      if (window.crypto && crypto.subtle) {
        var buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(str));
        return Array.prototype.map.call(new Uint8Array(buf), function (b) {
          return ('0' + b.toString(16)).slice(-2);
        }).join('');
      }
    } catch (e) {}
    return fnvHex(str, 2166136261) + fnvHex(str, 2246822519) +
      fnvHex(str, 3266489917) + fnvHex(str, 668265263);
  }

  async function computeDevice() {
    var parts = [];
    var nav = window.navigator || {};
    var scr = window.screen || {};
    var tz = '';
    try {
      tz = Intl.DateTimeFormat().resolvedOptions().timeZone || '';
    } catch (e) {}
    var sw = Math.min(scr.width || 0, scr.height || 0);
    var sh = Math.max(scr.width || 0, scr.height || 0);
    var meta = {
      platform: [nav.platform || '', nav.vendor || '', nav.maxTouchPoints || 0].join(' / '),
      screen: sw + 'x' + sh + '@' + (window.devicePixelRatio || 1),
      timezone: tz,
      language: (nav.languages && nav.languages.join(',')) || nav.language || ''
    };
    parts.push(nav.userAgent || '');
    parts.push(nav.platform || '');
    parts.push(nav.language || '');
    parts.push((nav.languages || []).join(','));
    parts.push(String(nav.hardwareConcurrency || ''));
    parts.push(String(nav.deviceMemory || ''));
    parts.push(String(nav.maxTouchPoints || ''));
    parts.push(meta.screen, meta.timezone, meta.platform);

    // Canvas 指纹
    try {
      var c = document.createElement('canvas');
      c.width = 280; c.height = 64;
      var ctx = c.getContext('2d');
      if (ctx) {
        ctx.textBaseline = 'top';
        ctx.font = '15px Arial';
        ctx.fillStyle = '#f60';
        ctx.fillRect(0, 0, 280, 64);
        ctx.fillStyle = '#069';
        ctx.fillText('TiuTiu mychat 访客设备 0123456789', 4, 8);
        var grad = ctx.createLinearGradient(0, 0, 280, 64);
        grad.addColorStop(0, '#4c8dff');
        grad.addColorStop(1, '#d96767');
        ctx.fillStyle = grad;
        ctx.fillRect(4, 38, 220, 12);
        ctx.strokeStyle = 'rgba(255,255,255,.7)';
        ctx.beginPath();
        ctx.arc(245, 44, 10, 0, Math.PI * 2);
        ctx.stroke();
        parts.push(c.toDataURL());
      } else {
        parts.push('no-2d');
      }
    } catch (e) { parts.push('canvas-err'); }

    // WebGL 渲染器信息
    try {
      var c2 = document.createElement('canvas');
      var gl = c2.getContext('webgl') || c2.getContext('experimental-webgl');
      if (gl) {
        var ext = gl.getExtension('WEBGL_debug_renderer_info');
        if (ext) {
          parts.push(String(gl.getParameter(ext.UNMASKED_VENDOR_WEBGL) || ''));
          parts.push(String(gl.getParameter(ext.UNMASKED_RENDERER_WEBGL) || ''));
        } else {
          parts.push(String(gl.getParameter(gl.VENDOR) || ''));
          parts.push(String(gl.getParameter(gl.RENDERER) || ''));
        }
      } else {
        parts.push('no-webgl');
      }
    } catch (e) { parts.push('webgl-err'); }

    state.meta = meta;
    state.fingerprint = await sha256Hex(parts.join('|'));
  }

  async function api(path, opts) {
    opts = opts || {};
    var headers = { 'Accept': 'application/json' };
    if (opts.body) headers['Content-Type'] = 'application/json';
    if (state.token) headers['X-Device-Token'] = state.token;
    var res;
    try {
      res = await fetch(API + path, {
        method: opts.method || 'GET',
        headers: headers,
        body: opts.body ? JSON.stringify(opts.body) : undefined,
        credentials: 'same-origin',
        cache: 'no-store'
      });
    } catch (e) {
      var err = new Error('网络连接失败');
      err.status = 0;
      throw err;
    }
    var data = null;
    try { data = await res.json(); } catch (e) {}
    if (!res.ok) {
      var e2 = new Error((data && data.error) || ('请求失败 (' + res.status + ')'));
      e2.status = res.status;
      e2.code = data && data.code;
      throw e2;
    }
    return data || {};
  }

  function setConnected(ok) {
    state.connected = ok;
    els.connBanner.classList.toggle('show', !ok);
    updateComposer();
  }

  function setOwnerOnline(on) {
    state.ownerOnline = !!on;
    els.onlineDot.classList.toggle('on', !!on);
    if (state.busyVisit) {
      els.onlineText.textContent = '正在连接…';
    } else {
      els.onlineText.textContent = on ? '站长在线' : '站长不在线，留言后看到会回复';
    }
  }

  function updateVisitor(v) {
    if (!v) return;
    state.visitor = v;
    state.blocked = !!v.blocked;
    var code = v.device_code || '—';
    els.footCode.textContent = code;
    els.sideCode.textContent = code;
    els.nicknameLine.textContent = v.nickname ? ('· ' + v.nickname) : '';
    els.nickBtn.style.display = v.blocked ? 'none' : '';
    updateComposer();
  }

  function updateComposer() {
    var hasVisitor = !!state.visitor;
    els.input.disabled = !hasVisitor || state.blocked;
    if (state.blocked) {
      els.input.placeholder = '你已被限制发送消息';
    } else {
      els.input.placeholder = window.innerWidth <= 640
        ? '输入消息…'
        : '输入消息，Enter 发送，Shift+Enter 换行';
    }
    els.sendBtn.disabled = !hasVisitor || state.blocked || state.sending || !els.input.value.trim();
  }

  function dateKey(ts) {
    var d = new Date(ts * 1000);
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
  }

  function dateLabel(ts) {
    var d = new Date(ts * 1000);
    var now = new Date();
    var k = dateKey(ts);
    if (k === dateKey(now.getTime() / 1000)) return '今天';
    var y = new Date(now.getTime() - 86400000);
    if (k === dateKey(y.getTime() / 1000)) return '昨天';
    return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日';
  }

  function timeHM(ts) {
    var d = new Date(ts * 1000);
    return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  }

  function buildMessageEl(m) {
    var row = document.createElement('div');
    row.className = 'mc-msg ' + (m.sender === 'owner' ? 'owner' : 'visitor');
    row.dataset.id = String(m.id);

    if (m.sender === 'owner') {
      var av = document.createElement('div');
      av.className = 'mc-msg-avatar';
      av.textContent = 'T';
      av.setAttribute('aria-hidden', 'true');
      row.appendChild(av);
    }
    var main = document.createElement('div');
    main.className = 'mc-msg-main';
    var bubble = document.createElement('div');
    bubble.className = 'mc-bubble';
    bubble.textContent = m.text;
    var meta = document.createElement('div');
    meta.className = 'mc-msg-meta';
    var time = document.createElement('span');
    time.textContent = timeHM(m.created_at);
    meta.appendChild(time);
    if (m.sender === 'visitor') {
      var recallBtn = document.createElement('button');
      recallBtn.type = 'button';
      recallBtn.className = 'mc-recall-btn';
      recallBtn.textContent = '撤回';
      recallBtn.title = '撤回后双方和服务器都会删除这条消息';
      recallBtn.addEventListener('click', function (e) {
        e.stopPropagation();
        recallMessage(m.id);
      });
      meta.appendChild(recallBtn);
    }
    main.appendChild(bubble);
    main.appendChild(meta);
    row.appendChild(main);
    return row;
  }

  function cleanupOrphanDays() {
    var days = els.messages.querySelectorAll('.mc-day');
    for (var i = 0; i < days.length; i++) {
      var next = days[i].nextElementSibling;
      if (!next || !next.classList || !next.classList.contains('mc-msg')) {
        days[i].remove();
      }
    }
  }

  function removeMessage(id) {
    delete state.seen[id];
    state.messages = state.messages.filter(function (x) { return x.id !== id; });
    var el = els.messages.querySelector('.mc-msg[data-id="' + id + '"]');
    if (el) el.remove();
    cleanupOrphanDays();
    if (!els.messages.querySelector('.mc-msg') && els.empty) {
      els.empty.style.display = '';
    }
  }

  function applyRecalls(list) {
    if (!list || !list.length) return;
    for (var i = 0; i < list.length; i++) {
      var ev = list[i];
      if (ev && ev.message_id) removeMessage(ev.message_id);
    }
  }

  async function recallMessage(id) {
    if (!window.confirm('撤回这条消息？\n撤回后你和站长那边都会删除，服务器上也不会保留。')) return;
    try {
      await api('/recall', { method: 'POST', body: { message_id: id } });
      removeMessage(id);
      schedulePoll(400);
    } catch (e) {
      if (e.status === 401) {
        await recoverVisit();
      } else if (e.status === 404) {
        removeMessage(id);
      } else {
        window.alert(e.message || '撤回失败，请稍后重试');
      }
    }
  }

  function isNearBottom() {
    var el = els.messages;
    return el.scrollHeight - el.scrollTop - el.clientHeight < 120;
  }

  function scrollToBottom(force) {
    var el = els.messages;
    if (force || isNearBottom()) {
      requestAnimationFrame(function () { el.scrollTop = el.scrollHeight; });
    }
  }

  function appendMessages(list) {
    if (!list || !list.length) return;
    var wasNear = isNearBottom();
    var appended = false;
    for (var i = 0; i < list.length; i++) {
      var m = list[i];
      if (state.seen[m.id]) continue;
      state.seen[m.id] = true;
      state.messages.push(m);
      if (m.id > state.lastId) state.lastId = m.id;
      var dk = dateKey(m.created_at);
      if (dk !== state.lastDateKey) {
        var day = document.createElement('div');
        day.className = 'mc-day';
        day.textContent = dateLabel(m.created_at);
        els.messages.appendChild(day);
        state.lastDateKey = dk;
      }
      els.messages.appendChild(buildMessageEl(m));
      appended = true;
    }
    if (!appended) return;
    if (els.empty) els.empty.style.display = 'none';
    if (wasNear) scrollToBottom(true);
  }

  function resetMessages(list) {
    state.messages = [];
    state.seen = Object.create(null);
    state.lastId = 0;
    state.lastDateKey = '';
    state.lastRecallId = 0;
    els.messages.textContent = '';
    // 重建空状态节点（保持简单）
    var empty = document.createElement('div');
    empty.className = 'mc-empty';
    empty.id = 'emptyState';
    empty.innerHTML = '<div class="mc-empty-icon" aria-hidden="true"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M21 11.5a8.38 8.38 0 0 1-8.5 8.5 8.5 8.5 0 0 1-3.8-.9L3 21l1.9-5.7A8.5 8.5 0 1 1 21 11.5z"/><path d="M8.5 11.5h.01M12 11.5h.01M15.5 11.5h.01"/></svg></div><h2>有什么想说的？</h2><p>直接留言就行，不用注册账号。<br>站长回复后会出现在这里，只有你和站长能看到。</p>';
    els.messages.appendChild(empty);
    els.empty = empty;
    if (list && list.length) {
      els.empty.style.display = 'none';
      appendMessages(list);
      scrollToBottom(true);
    } else {
      empty.style.display = '';
    }
  }

  async function ensureVisit() {
    if (!state.fingerprint) await computeDevice();
    var oldToken = state.token || storeGet(STORE_TOKEN);
    state.token = oldToken || '';
    state.busyVisit = true;
    setOwnerOnline(false);
    var data = await api('/visit', {
      method: 'POST',
      body: { fingerprint: state.fingerprint, meta: state.meta }
    });
    state.busyVisit = false;
    if (data.token) {
      state.token = data.token;
      storeSet(STORE_TOKEN, data.token);
    }
    updateVisitor(data);
    setOwnerOnline(data.owner_online);
    return data;
  }

  async function loadAllMessages() {
    var data = await api('/poll?after=0');
    if (data.visitor) updateVisitor(data.visitor);
    state.blocked = !!data.blocked;
    setOwnerOnline(!!data.owner_online);
    resetMessages(data.messages || []);
    state.lastRecallId = data.recall_cursor || 0;
    if (data.messages && data.messages.length) scrollToBottom(true);
  }

  async function recoverVisit() {
    try {
      await ensureVisit();
      await loadAllMessages();
      setConnected(true);
    } catch (e) {
      setConnected(false);
    }
  }

  function schedulePoll(delay) {
    clearTimeout(state.pollTimer);
    var ms = typeof delay === 'number' ? delay : (document.hidden ? POLL_HIDDEN_MS : POLL_VISIBLE_MS);
    state.pollTimer = setTimeout(pollOnce, ms);
  }

  async function pollOnce() {
    if (state.polling) return;
    state.polling = true;
    var ok = false;
    try {
      var data = await api('/poll?after=' + state.lastId + '&after_event=' + state.lastRecallId);
      if (data.recalls && data.recalls.length) applyRecalls(data.recalls);
      if (data.recall_cursor && data.recall_cursor > state.lastRecallId) state.lastRecallId = data.recall_cursor;
      if (data.visitor) updateVisitor(data.visitor);
      state.blocked = !!data.blocked;
      setOwnerOnline(!!data.owner_online);
      appendMessages(data.messages || []);
      ok = true;
      setConnected(true);
    } catch (e) {
      if (e.status === 401) {
        await recoverVisit();
        ok = state.connected;
      } else {
        setConnected(false);
      }
    } finally {
      state.polling = false;
      schedulePoll(ok ? undefined : 3000);
    }
  }

  async function sendCurrent() {
    if (state.sending || !state.visitor || state.blocked) return;
    var text = els.input.value.trim();
    if (!text) return;
    state.sending = true;
    updateComposer();
    var sentText = els.input.value;
    try {
      var data;
      try {
        data = await api('/send', {
          method: 'POST',
          body: { text: text, client_id: randomId() }
        });
      } catch (e) {
        if (e.status === 401) {
          await ensureVisit();
          data = await api('/send', {
            method: 'POST',
            body: { text: text, client_id: randomId() }
          });
        } else {
          throw e;
        }
      }
      if (data.token) {
        state.token = data.token;
        storeSet(STORE_TOKEN, data.token);
      }
      if (data.visitor) updateVisitor(data.visitor);
      if (els.input.value === sentText) {
        els.input.value = '';
        autoGrow();
      }
      if (data.message) appendMessages([data.message]);
      scrollToBottom(true);
      setConnected(true);
      schedulePoll(600);
    } catch (e) {
      if (e.status === 403 && e.code === 'blocked') {
        state.blocked = true;
        updateComposer();
      } else {
        window.alert(e.message || '发送失败，请稍后重试');
      }
    } finally {
      state.sending = false;
      updateComposer();
      try { els.input.focus(); } catch (e) {}
    }
  }

  function autoGrow() {
    els.input.style.height = 'auto';
    els.input.style.height = Math.min(140, Math.max(44, els.input.scrollHeight)) + 'px';
  }

  function initEvents() {
    els.composer.addEventListener('submit', function (e) {
      e.preventDefault();
      sendCurrent();
    });
    els.input.addEventListener('input', function () {
      autoGrow();
      updateComposer();
    });
    els.input.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
        e.preventDefault();
        sendCurrent();
      }
    });
    document.addEventListener('visibilitychange', function () {
      if (!document.hidden) {
        clearTimeout(state.pollTimer);
        pollOnce();
      } else {
        schedulePoll(POLL_HIDDEN_MS);
      }
    });
    els.nickBtn.addEventListener('click', function () {
      if (!state.visitor) return;
      els.nickInput.value = state.visitor.nickname || '';
      if (els.nickDialog.showModal) els.nickDialog.showModal();
      else els.nickDialog.setAttribute('open', '');
      setTimeout(function () { els.nickInput.focus(); els.nickInput.select(); }, 30);
    });
    els.nickCancel.addEventListener('click', function () {
      if (els.nickDialog.close) els.nickDialog.close();
      else els.nickDialog.removeAttribute('open');
    });
    els.nickSave.addEventListener('click', async function () {
      var nick = els.nickInput.value.trim();
      if (!nick) return;
      try {
        var data = await api('/nickname', { method: 'POST', body: { nickname: nick } });
        if (data.visitor) updateVisitor(data.visitor);
        if (els.nickDialog.close) els.nickDialog.close();
        else els.nickDialog.removeAttribute('open');
      } catch (e) {
        window.alert(e.message || '保存失败');
      }
    });
    els.nickInput.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') {
        e.preventDefault();
        els.nickSave.click();
      }
    });
  }

  async function connect() {
    try {
      await computeDevice();
      await ensureVisit();
      await loadAllMessages();
      setConnected(true);
      state.booted = true;
      schedulePoll(1000);
      updateComposer();
    } catch (e) {
      setConnected(false);
      setTimeout(connect, 3000);
    }
  }

  function boot() {
    initEvents();
    connect();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();