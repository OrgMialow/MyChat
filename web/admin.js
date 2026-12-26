(function () {
  'use strict';

  var API = '/mychat/api';
  var KEY_STORE = 'mychat_owner_key';
  var SOUND_STORE = 'mychat_sound';
  var THREAD_POLL_MS = 1600;
  var ACTIVE_POLL_MS = 1300;

  var state = {
    key: '',
    threads: [],
    totalUnread: 0,
    activeId: null,
    active: null,
    visits: [],
    messages: [],
    seen: Object.create(null),
    lastId: 0,
    lastDateKey: '',
    lastRecallId: 0,
    filter: 'all',
    search: '',
    sending: false,
    pollingThreads: false,
    pollingActive: false,
    threadTimer: null,
    activeTimer: null,
    prevUnreadMap: Object.create(null),
    firstThreads: true,
    serverTime: Date.now() / 1000,
    soundOn: true,
    audioCtx: null
  };

  var $ = function (id) { return document.getElementById(id); };
  var els = {
    gate: $('gate'),
    gateKey: $('gateKey'),
    gateEnter: $('gateEnter'),
    gateErr: $('gateErr'),
    lockBtn: $('lockBtn'),
    soundBtn: $('soundBtn'),
    soundLabel: $('soundLabel'),
    unreadPill: $('unreadPill'),
    searchInput: $('searchInput'),
    threadList: $('threadList'),
    chatPanel: $('chatPanel'),
    backBtn: $('backBtn'),
    chatAvatar: $('chatAvatar'),
    chatName: $('chatName'),
    chatCode: $('chatCode'),
    chatOnlineDot: $('chatOnlineDot'),
    chatMetaLine: $('chatMetaLine'),
    infoBtn: $('infoBtn'),
    renameBtn: $('renameBtn'),
    blockBtn: $('blockBtn'),
    deviceStrip: $('deviceStrip'),
    deviceMore: $('deviceMore'),
    deviceDetail: $('deviceDetail'),
    devMatch: $('devMatch'),
    devVisits: $('devVisits'),
    devFirst: $('devFirst'),
    devIp: $('devIp'),
    visitList: $('visitList'),
    messages: $('adminMessages'),
    blockedTip: $('blockedTip'),
    composer: $('adminComposer'),
    input: $('adminInput'),
    sendBtn: $('adminSend'),
    renameDialog: $('renameDialog'),
    renameInput: $('renameInput'),
    renameCancel: $('renameCancel'),
    renameSave: $('renameSave')
  };

  function storeGet(key) {
    try { return window.localStorage.getItem(key) || ''; } catch (e) { return ''; }
  }
  function storeSet(key, val) {
    try { window.localStorage.setItem(key, val); } catch (e) {}
  }
  function storeRemove(key) {
    try { window.localStorage.removeItem(key); } catch (e) {}
  }

  function randomId() {
    try {
      if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
    } catch (e) {}
    var s = '';
    for (var i = 0; i < 24; i++) s += 'abcdef0123456789'[Math.floor(Math.random() * 16)];
    return 'o' + s;
  }

  function readHashKey() {
    var h = window.location.hash || '';
    var m = h.match(/(?:^#|&)key=([^&]+)/);
    if (!m) return '';
    try { return decodeURIComponent(m[1]); } catch (e) { return m[1]; }
  }

  function clearHash() {
    try {
      window.history.replaceState(null, '', window.location.pathname + window.location.search);
    } catch (e) {}
  }

  function gateVisible() {
    return els.gate.classList.contains('show');
  }

  function showGate(message) {
    els.gate.classList.add('show');
    els.gateErr.textContent = message || '';
    state.key = '';
    storeRemove(KEY_STORE);
    setTimeout(function () { try { els.gateKey.focus(); } catch (e) {} }, 40);
  }

  function hideGate() {
    els.gate.classList.remove('show');
    els.gateErr.textContent = '';
  }

  async function api(path, opts) {
    opts = opts || {};
    var headers = { 'Accept': 'application/json', 'X-Owner-Key': state.key };
    if (opts.body) headers['Content-Type'] = 'application/json';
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
      var netErr = new Error('网络连接失败');
      netErr.status = 0;
      throw netErr;
    }
    var data = null;
    try { data = await res.json(); } catch (e) {}
    if (!res.ok) {
      var err = new Error((data && data.error) || ('请求失败 (' + res.status + ')'));
      err.status = res.status;
      err.code = data && data.code;
      throw err;
    }
    return data || {};
  }

  function pad(n) { return String(n).padStart(2, '0'); }

  function dateKey(ts) {
    var d = new Date(ts * 1000);
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  }

  function dateLabel(ts) {
    var d = new Date(ts * 1000);
    var now = new Date();
    var k = dateKey(ts);
    if (k === dateKey(now.getTime() / 1000)) return '今天';
    if (k === dateKey(now.getTime() / 1000 - 86400)) return '昨天';
    return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日';
  }

  function timeHM(ts) {
    var d = new Date(ts * 1000);
    return pad(d.getHours()) + ':' + pad(d.getMinutes());
  }

  function dateTime(ts) {
    if (!ts) return '—';
    var d = new Date(ts * 1000);
    return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }

  function threadTime(ts) {
    if (!ts) return '';
    var d = new Date(ts * 1000);
    var now = new Date();
    if (dateKey(ts) === dateKey(now.getTime() / 1000)) return pad(d.getHours()) + ':' + pad(d.getMinutes());
    if (dateKey(ts) === dateKey(now.getTime() / 1000 - 86400)) return '昨天';
    return (d.getMonth() + 1) + '/' + d.getDate();
  }

  function initialOf(nickname) {
    var s = (nickname || '').trim();
    if (!s) return '访';
    if (s.indexOf('访客') === 0) return '访';
    return s.charAt(0).toUpperCase();
  }

  function matchLabel(m) {
    if (m === 'token') return '本机令牌';
    if (m === 'fingerprint') return '设备指纹';
    if (m === 'new') return '首次识别';
    return m || '—';
  }

  function truncate(s, n) {
    s = String(s || '');
    return s.length > n ? s.slice(0, n - 1) + '…' : s;
  }

  function ensureAudio() {
    try {
      if (!state.audioCtx) {
        var AC = window.AudioContext || window.webkitAudioContext;
        if (AC) state.audioCtx = new AC();
      }
      if (state.audioCtx && state.audioCtx.state === 'suspended') state.audioCtx.resume();
    } catch (e) {}
  }

  function beep() {
    if (!state.soundOn) return;
    try {
      ensureAudio();
      if (!state.audioCtx) return;
      var ctx = state.audioCtx;
      var t = ctx.currentTime;
      [0, 0.13].forEach(function (offset) {
        var o = ctx.createOscillator();
        var g = ctx.createGain();
        o.type = 'sine';
        o.frequency.value = offset === 0 ? 880 : 1040;
        g.gain.setValueAtTime(0.0001, t + offset);
        g.gain.exponentialRampToValueAtTime(0.07, t + offset + 0.02);
        g.gain.exponentialRampToValueAtTime(0.0001, t + offset + 0.1);
        o.connect(g);
        g.connect(ctx.destination);
        o.start(t + offset);
        o.stop(t + offset + 0.12);
      });
    } catch (e) {}
  }

  function updateSoundUI() {
    els.soundLabel.textContent = state.soundOn ? '提示音 开' : '提示音 关';
    els.soundBtn.classList.toggle('off', !state.soundOn);
  }

  function updateUnreadUI() {
    var n = state.totalUnread || 0;
    els.unreadPill.textContent = '未读 ' + n;
    document.title = (n > 0 ? '(' + n + ') ' : '') + '站长工作台 · TiuTiu 私信';
  }

  function recomputeUnread() {
    var total = 0;
    for (var i = 0; i < state.threads.length; i++) total += state.threads[i].unread || 0;
    state.totalUnread = total;
    updateUnreadUI();
  }

  function checkNewMessageSound() {
    var changed = false;
    var map = state.prevUnreadMap;
    for (var i = 0; i < state.threads.length; i++) {
      var t = state.threads[i];
      var prev = map[t.id] || 0;
      if ((t.unread || 0) > prev) {
        changed = true;
        if (!state.firstThreads && (t.id !== state.activeId || document.hidden)) beep();
      }
    }
    var next = Object.create(null);
    for (var j = 0; j < state.threads.length; j++) next[state.threads[j].id] = state.threads[j].unread || 0;
    state.prevUnreadMap = next;
    if (state.firstThreads) {
      state.firstThreads = false;
      state.prevUnreadMap = next;
    }
  }

  function filteredThreads() {
    var q = state.search.trim().toLowerCase();
    return state.threads.filter(function (t) {
      if (state.filter === 'unread' && !(t.unread > 0)) return false;
      if (state.filter === 'online' && !t.online) return false;
      if (!q) return true;
      var hay = [t.nickname, t.device_code, t.ip_last, t.fingerprint_short].join(' ').toLowerCase();
      return hay.indexOf(q) >= 0;
    });
  }

  function renderThreads() {
    var list = filteredThreads();
    els.threadList.textContent = '';
    if (!list.length) {
      var empty = document.createElement('div');
      empty.className = 'adm-list-empty';
      if (state.threads.length && (state.search || state.filter !== 'all')) {
        empty.textContent = '没有匹配的会话';
      } else if (state.threads.length) {
        empty.textContent = '没有符合条件的会话';
      } else {
        empty.textContent = '还没有访客留言。把访客页面链接发给别人，或自己先打开 /mychat/ 试一下。';
      }
      els.threadList.appendChild(empty);
      return;
    }
    list.forEach(function (t) {
      var item = document.createElement('div');
      item.className = 'adm-thread' + (t.id === state.activeId ? ' active' : '');
      item.dataset.id = String(t.id);
      item.setAttribute('role', 'button');
      item.tabIndex = 0;

      var av = document.createElement('div');
      av.className = 'adm-t-avatar';
      av.textContent = initialOf(t.nickname);
      if (t.online) {
        var dot = document.createElement('span');
        dot.className = 'adm-dot-online';
        dot.style.position = 'absolute';
        dot.style.right = '-1px';
        dot.style.bottom = '-1px';
        dot.style.boxShadow = '0 0 0 2px var(--panel)';
        av.appendChild(dot);
      }

      var body = document.createElement('div');
      body.className = 'adm-t-body';

      var top = document.createElement('div');
      top.className = 'adm-t-top';
      var name = document.createElement('span');
      name.className = 'adm-t-name';
      name.textContent = t.nickname;
      var time = document.createElement('span');
      time.className = 'adm-t-time';
      time.textContent = threadTime(t.last_at);
      top.appendChild(name);
      top.appendChild(time);

      var preview = document.createElement('div');
      preview.className = 'adm-t-preview';
      if (t.last_message) {
        if (t.last_message.sender === 'owner') {
          var b = document.createElement('b');
          b.textContent = '我：';
          preview.appendChild(b);
        }
        preview.appendChild(document.createTextNode(truncate(t.last_message.text.replace(/\n/g, ' '), 42)));
      } else {
        preview.textContent = '还没有消息';
      }

      var sub = document.createElement('div');
      sub.className = 'adm-t-sub';
      var code = document.createElement('code');
      code.textContent = t.device_code;
      sub.appendChild(code);
      if (t.ip_last) {
        var ip = document.createElement('span');
        ip.textContent = '· ' + t.ip_last;
        sub.appendChild(ip);
      }
      if (t.visit_count > 1) {
        var same = document.createElement('span');
        same.textContent = '· 同设备回访 ' + (t.visit_count - 1) + ' 次';
        sub.appendChild(same);
      }
      if (t.blocked) {
        var blk = document.createElement('span');
        blk.textContent = '· 已屏蔽';
        blk.style.color = 'var(--danger)';
        sub.appendChild(blk);
      }

      body.appendChild(top);
      body.appendChild(preview);
      body.appendChild(sub);
      item.appendChild(av);
      item.appendChild(body);

      if (t.unread > 0) {
        var badge = document.createElement('span');
        badge.className = 'adm-badge-unread';
        badge.textContent = String(t.unread > 99 ? '99+' : t.unread);
        item.appendChild(badge);
      }
      els.threadList.appendChild(item);
    });
  }

  function findThread(id) {
    for (var i = 0; i < state.threads.length; i++) {
      if (state.threads[i].id === id) return state.threads[i];
    }
    return null;
  }

  function setActiveThreadHeaderFromThread(t) {
    if (!t) return;
    els.chatName.textContent = t.nickname;
    els.chatCode.textContent = t.device_code;
    els.chatAvatar.textContent = initialOf(t.nickname);
    els.chatOnlineDot.classList.toggle('on', !!t.online);
    els.chatMetaLine.textContent = '正在读取会话与设备记录…';
    els.devMatch.textContent = matchLabel(t.matched_by);
    els.devVisits.textContent = t.visit_count + ' 次';
    els.devFirst.textContent = dateTime(t.first_seen);
    els.devIp.textContent = t.ip_last || '—';
    els.deviceDetail.textContent = '';
    els.visitList.textContent = '';
    els.blockedTip.classList.toggle('show', !!t.blocked);
    els.blockBtn.textContent = t.blocked ? '解除屏蔽' : '屏蔽';
    els.blockBtn.classList.toggle('on', !!t.blocked);
  }

  function detailRow(label, value) {
    var row = document.createElement('div');
    row.className = 'adm-device-row';
    var s = document.createElement('span');
    s.textContent = label;
    var b = document.createElement('b');
    b.textContent = value || '—';
    row.appendChild(s);
    row.appendChild(b);
    return row;
  }

  function updateHeaderAndDevice(v, visits) {
    if (!v) return;
    state.active = v;
    state.visits = visits || [];
    var online = (state.serverTime - v.last_seen) <= 35;
    els.chatName.textContent = v.nickname;
    els.chatCode.textContent = v.device_code;
    els.chatAvatar.textContent = initialOf(v.nickname);
    els.chatOnlineDot.classList.toggle('on', online);
    els.chatMetaLine.textContent = '首次访问 ' + dateTime(v.first_seen) + ' · 最近访问 ' + dateTime(v.last_seen) + ' · 共访问 ' + v.visit_count + ' 次';
    els.devMatch.textContent = matchLabel(v.matched_by);
    els.devVisits.textContent = v.visit_count + ' 次' + (v.same_device_visits > 0 ? '（同设备回访 ' + v.same_device_visits + ' 次）' : '');
    els.devFirst.textContent = dateTime(v.first_seen);
    els.devIp.textContent = v.ip_last || '—';
    els.blockedTip.classList.toggle('show', !!v.blocked);
    els.blockBtn.textContent = v.blocked ? '解除屏蔽' : '屏蔽';
    els.blockBtn.classList.toggle('on', !!v.blocked);

    els.deviceDetail.textContent = '';
    els.deviceDetail.appendChild(detailRow('访客编号', v.device_code + '（ID ' + v.id + '）'));
    els.deviceDetail.appendChild(detailRow('设备指纹', v.fingerprint || '未获取到（浏览器限制）'));
    els.deviceDetail.appendChild(detailRow('识别依据', matchLabel(v.matched_by)));
    els.deviceDetail.appendChild(detailRow('首次 IP', v.ip_first || '—'));
    els.deviceDetail.appendChild(detailRow('最近 IP', v.ip_last || '—'));
    els.deviceDetail.appendChild(detailRow('平台', v.platform || '—'));
    els.deviceDetail.appendChild(detailRow('屏幕', v.screen || '—'));
    els.deviceDetail.appendChild(detailRow('时区', v.timezone || '—'));
    els.deviceDetail.appendChild(detailRow('语言', v.language || '—'));
    els.deviceDetail.appendChild(detailRow('User-Agent', v.ua || '—'));

    els.visitList.textContent = '';
    if (!state.visits.length) {
      var none = document.createElement('div');
      none.className = 'adm-list-empty';
      none.style.padding = '8px 0';
      none.textContent = '暂无访问记录';
      els.visitList.appendChild(none);
    } else {
      state.visits.slice(0, 10).forEach(function (x) {
        var row = document.createElement('div');
        row.className = 'adm-visit-row';
        var t = document.createElement('i');
        t.textContent = dateTime(x.ts);
        var rest = document.createElement('span');
        rest.textContent = (x.ip || '—') + ' · ' + matchLabel(x.matched_by) +
          (x.fingerprint ? ' · 指纹 ' + x.fingerprint.slice(0, 10) : '');
        row.appendChild(t);
        row.appendChild(rest);
        els.visitList.appendChild(row);
      });
    }
  }

  function isNearBottom() {
    var el = els.messages;
    return el.scrollHeight - el.scrollTop - el.clientHeight < 120;
  }

  function scrollBottom(force) {
    if (force || isNearBottom()) {
      requestAnimationFrame(function () { els.messages.scrollTop = els.messages.scrollHeight; });
    }
  }

  function buildMessageEl(m) {
    var row = document.createElement('div');
    // 视觉上：访客在左（深色气泡），站长在右（蓝色气泡）
    row.className = 'mc-msg ' + (m.sender === 'visitor' ? 'owner' : 'visitor');
    row.dataset.id = String(m.id);
    if (m.sender === 'visitor') {
      var av = document.createElement('div');
      av.className = 'mc-msg-avatar';
      av.textContent = '访';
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
    var sender = document.createElement('span');
    sender.textContent = m.sender === 'owner' ? '我' : '访客';
    var time = document.createElement('span');
    time.textContent = timeHM(m.created_at);
    meta.appendChild(sender);
    meta.appendChild(time);
    var recallBtn = document.createElement('button');
    recallBtn.type = 'button';
    recallBtn.className = 'mc-recall-btn';
    recallBtn.textContent = '撤回';
    recallBtn.title = '撤回后双方和服务器都会删除这条消息';
    recallBtn.addEventListener('click', function (e) {
      e.stopPropagation();
      recallAdminMessage(m.id);
    });
    meta.appendChild(recallBtn);
    main.appendChild(bubble);
    main.appendChild(meta);
    row.appendChild(main);
    return row;
  }

  function addNoMessagesTip() {
    if (els.messages.querySelector('.mc-msg')) return;
    if ($('noMessagesTip')) return;
    var none = document.createElement('div');
    none.className = 'adm-nomessages';
    none.id = 'noMessagesTip';
    none.textContent = '这位访客还没有留言。发一条消息，开始对话吧。';
    els.messages.appendChild(none);
  }

  function cleanupOrphanDaysAdmin() {
    var days = els.messages.querySelectorAll('.mc-day');
    for (var i = 0; i < days.length; i++) {
      var next = days[i].nextElementSibling;
      if (!next || !next.classList || !next.classList.contains('mc-msg')) {
        days[i].remove();
      }
    }
  }

  function removeMessageAdmin(id) {
    delete state.seen[id];
    state.messages = state.messages.filter(function (x) { return x.id !== id; });
    var el = els.messages.querySelector('.mc-msg[data-id="' + id + '"]');
    if (el) el.remove();
    cleanupOrphanDaysAdmin();
    addNoMessagesTip();
  }

  function applyAdminRecalls(list) {
    if (!list || !list.length) return;
    for (var i = 0; i < list.length; i++) {
      var ev = list[i];
      if (ev && ev.message_id) removeMessageAdmin(ev.message_id);
    }
  }

  async function recallAdminMessage(id) {
    if (!window.confirm('撤回这条消息？\n撤回后访客端和你这边都会删除，服务器上也不会保留。')) return;
    try {
      await api('/owner/recall', { method: 'POST', body: { message_id: id } });
      removeMessageAdmin(id);
      scheduleThreads(200);
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
      else if (e.status === 404) removeMessageAdmin(id);
      else window.alert(e.message || '撤回失败，请稍后重试');
    }
  }

  function resetMessages(list) {
    state.messages = [];
    state.seen = Object.create(null);
    state.lastId = 0;
    state.lastDateKey = '';
    els.messages.textContent = '';
    appendMessages(list || [], true);
  }

  function appendMessages(list, isReset) {
    if (!list || !list.length) {
      if (isReset) {
        var none = document.createElement('div');
        none.className = 'adm-nomessages';
        none.id = 'noMessagesTip';
        none.textContent = '这位访客还没有留言。发一条消息，开始对话吧。';
        els.messages.appendChild(none);
      }
      return;
    }
    var tip = $('noMessagesTip');
    if (tip) tip.remove();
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
    if (appended && (wasNear || isReset)) scrollBottom(true);
  }

  function clearThreadUnread(id) {
    var t = findThread(id);
    if (t && t.unread) {
      t.unread = 0;
      recomputeUnread();
      renderThreads();
    }
  }

  async function fetchActive(full) {
    if (!state.activeId) return;
    var id = state.activeId;
    try {
      var url = '/owner/messages?visitor=' + id + '&after=' + (full ? 0 : state.lastId);
      if (!full) url += '&after_event=' + state.lastRecallId;
      var data = await api(url);
      if (state.activeId !== id) return;
      state.serverTime = data.server_time || state.serverTime;
      if (full) {
        state.lastRecallId = data.recall_cursor || 0;
        resetMessages(data.messages || []);
      } else {
        if (data.recalls && data.recalls.length) applyAdminRecalls(data.recalls);
        if (data.recall_cursor && data.recall_cursor > state.lastRecallId) state.lastRecallId = data.recall_cursor;
        appendMessages(data.messages || [], false);
      }
      updateHeaderAndDevice(data.visitor, data.visits || []);
      clearThreadUnread(id);
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
    }
  }

  async function selectThread(id) {
    state.activeId = id;
    state.active = null;
    state.visits = [];
    state.messages = [];
    state.seen = Object.create(null);
    state.lastId = 0;
    state.lastDateKey = '';
    state.lastRecallId = 0;
    els.messages.textContent = '';
    document.body.classList.add('has-thread');
    els.chatPanel.classList.add('has-active');
    els.deviceMore.classList.remove('open');
    els.infoBtn.classList.remove('on');
    els.infoBtn.textContent = '设备记录';
    var t = findThread(id);
    setActiveThreadHeaderFromThread(t);
    renderThreads();
    updateComposer();
    clearTimeout(state.activeTimer);
    await fetchActive(true);
    scheduleActive(ACTIVE_POLL_MS);
    if (window.innerWidth > 820) {
      setTimeout(function () { try { els.input.focus(); } catch (e) {} }, 60);
    }
  }

  function closeThreadMobile() {
    clearTimeout(state.activeTimer);
    state.activeId = null;
    state.active = null;
    document.body.classList.remove('has-thread');
    renderThreads();
  }

  function scheduleThreads(delay) {
    clearTimeout(state.threadTimer);
    state.threadTimer = setTimeout(pollThreads, delay || THREAD_POLL_MS);
  }

  async function pollThreads() {
    if (gateVisible() || state.pollingThreads) return;
    state.pollingThreads = true;
    var ok = false;
    try {
      var data = await api('/owner/threads');
      state.threads = data.threads || [];
      state.totalUnread = data.total_unread || 0;
      state.serverTime = data.server_time || Date.now() / 1000;
      updateUnreadUI();
      checkNewMessageSound();
      renderThreads();
      ok = true;
      // 如果当前选中的会话不在列表里了（理论上不会），关闭它
      if (state.activeId && !findThread(state.activeId)) closeThreadMobile();
      if (state.activeId) {
        var t = findThread(state.activeId);
        if (t) {
          var online = (state.serverTime - t.last_seen) <= 35;
          els.chatOnlineDot.classList.toggle('on', online);
        }
      }
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
    } finally {
      state.pollingThreads = false;
      if (!gateVisible()) scheduleThreads(ok ? THREAD_POLL_MS : 3000);
    }
  }

  function scheduleActive(delay) {
    clearTimeout(state.activeTimer);
    if (!state.activeId || gateVisible()) return;
    state.activeTimer = setTimeout(pollActive, delay || ACTIVE_POLL_MS);
  }

  async function pollActive() {
    if (gateVisible() || state.pollingActive || !state.activeId) return;
    state.pollingActive = true;
    try {
      await fetchActive(false);
    } finally {
      state.pollingActive = false;
      if (!gateVisible()) scheduleActive(okDelay());
    }
  }

  function okDelay() { return ACTIVE_POLL_MS; }

  function updateComposer() {
    var hasActive = !!state.activeId;
    els.input.disabled = !hasActive;
    els.sendBtn.disabled = !hasActive || state.sending || !els.input.value.trim();
    if (hasActive && state.active && state.active.blocked) {
      els.input.placeholder = '该访客已被屏蔽，仍可回复，对方无法继续发送';
    } else {
      els.input.placeholder = window.innerWidth <= 820
        ? '回复访客…'
        : '回复访客，Enter 发送，Shift+Enter 换行';
    }
  }

  function autoGrow() {
    els.input.style.height = 'auto';
    els.input.style.height = Math.min(130, Math.max(40, els.input.scrollHeight)) + 'px';
  }

  async function sendReply() {
    if (state.sending || !state.activeId) return;
    var text = els.input.value.trim();
    if (!text) return;
    var id = state.activeId;
    state.sending = true;
    updateComposer();
    var sentVal = els.input.value;
    try {
      var data = await api('/owner/send', {
        method: 'POST',
        body: { visitor_id: id, text: text, client_id: randomId() }
      });
      if (state.activeId === id) {
        if (els.input.value === sentVal) {
          els.input.value = '';
          autoGrow();
        }
        if (data.message) appendMessages([data.message], false);
        scrollBottom(true);
      }
      scheduleThreads(400);
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
      else window.alert(e.message || '发送失败，请稍后重试');
    } finally {
      state.sending = false;
      updateComposer();
      if (window.innerWidth > 820) {
        try { els.input.focus(); } catch (e) {}
      }
    }
  }

  async function toggleBlock() {
    if (!state.active) return;
    var next = !state.active.blocked;
    try {
      var data = await api('/owner/block', {
        method: 'POST',
        body: { visitor_id: state.active.id, blocked: next }
      });
      updateHeaderAndDevice(data.visitor, state.visits);
      scheduleThreads(200);
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
      else window.alert(e.message || '操作失败');
    }
  }

  function openRename() {
    if (!state.active) return;
    els.renameInput.value = state.active.nickname || '';
    if (els.renameDialog.showModal) els.renameDialog.showModal();
    else els.renameDialog.setAttribute('open', '');
    setTimeout(function () { els.renameInput.focus(); els.renameInput.select(); }, 30);
  }

  function closeRename() {
    if (els.renameDialog.close) els.renameDialog.close();
    else els.renameDialog.removeAttribute('open');
  }

  async function saveRename() {
    if (!state.active) return;
    var nick = els.renameInput.value.trim();
    if (!nick) return;
    try {
      var data = await api('/owner/rename', {
        method: 'POST',
        body: { visitor_id: state.active.id, nickname: nick }
      });
      updateHeaderAndDevice(data.visitor, state.visits);
      closeRename();
      scheduleThreads(150);
    } catch (e) {
      if (e.status === 401) showGate('站长密钥不正确或已失效，请重新输入');
      else window.alert(e.message || '保存失败');
    }
  }

  function bindEvents() {
    els.gateEnter.addEventListener('click', submitGate);
    els.gateKey.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') { e.preventDefault(); submitGate(); }
    });

    els.lockBtn.addEventListener('click', function () {
      clearTimeout(state.threadTimer);
      clearTimeout(state.activeTimer);
      showGate('已锁定，请重新输入站长密钥');
    });

    els.soundBtn.addEventListener('click', function () {
      state.soundOn = !state.soundOn;
      storeSet(SOUND_STORE, state.soundOn ? '1' : '0');
      updateSoundUI();
      if (state.soundOn) { ensureAudio(); beep(); }
    });

    els.searchInput.addEventListener('input', function () {
      state.search = els.searchInput.value;
      renderThreads();
    });

    Array.prototype.forEach.call(document.querySelectorAll('.adm-filter'), function (btn) {
      btn.addEventListener('click', function () {
        state.filter = btn.dataset.filter || 'all';
        Array.prototype.forEach.call(document.querySelectorAll('.adm-filter'), function (b) {
          b.classList.toggle('on', b === btn);
        });
        renderThreads();
      });
    });

    els.threadList.addEventListener('click', function (e) {
      var item = e.target.closest ? e.target.closest('.adm-thread') : null;
      if (!item) return;
      var id = parseInt(item.dataset.id, 10);
      if (id) { ensureAudio(); selectThread(id); }
    });
    els.threadList.addEventListener('keydown', function (e) {
      if (e.key !== 'Enter' && e.key !== ' ') return;
      var item = e.target.closest ? e.target.closest('.adm-thread') : null;
      if (!item) return;
      e.preventDefault();
      var id = parseInt(item.dataset.id, 10);
      if (id) selectThread(id);
    });

    els.backBtn.addEventListener('click', closeThreadMobile);

    els.infoBtn.addEventListener('click', function () {
      var open = els.deviceMore.classList.toggle('open');
      els.infoBtn.classList.toggle('on', open);
      els.infoBtn.textContent = open ? '收起记录' : '设备记录';
    });

    els.renameBtn.addEventListener('click', openRename);
    els.renameCancel.addEventListener('click', closeRename);
    els.renameSave.addEventListener('click', saveRename);
    els.renameInput.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') { e.preventDefault(); saveRename(); }
    });

    els.blockBtn.addEventListener('click', toggleBlock);

    els.composer.addEventListener('submit', function (e) {
      e.preventDefault();
      sendReply();
    });
    els.input.addEventListener('input', function () {
      autoGrow();
      updateComposer();
    });
    els.input.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
        e.preventDefault();
        sendReply();
      }
    });

    document.addEventListener('visibilitychange', function () {
      if (!document.hidden && state.key && !gateVisible()) {
        clearTimeout(state.threadTimer);
        pollThreads();
        if (state.activeId) {
          clearTimeout(state.activeTimer);
          pollActive();
        }
      }
    });
  }

  async function submitGate() {
    var key = els.gateKey.value.trim();
    if (!key) {
      els.gateErr.textContent = '请输入站长密钥';
      return;
    }
    state.key = key;
    els.gateEnter.disabled = true;
    try {
      await api('/owner/ping');
      storeSet(KEY_STORE, key);
      hideGate();
      els.gateKey.value = '';
      startLoops();
    } catch (e) {
      state.key = '';
      els.gateErr.textContent = e.message || '密钥不正确，请重试';
    } finally {
      els.gateEnter.disabled = false;
    }
  }

  function startLoops() {
    state.firstThreads = true;
    state.prevUnreadMap = Object.create(null);
    clearTimeout(state.threadTimer);
    pollThreads();
    if (state.activeId) scheduleActive(ACTIVE_POLL_MS);
  }

  async function boot() {
    bindEvents();
    state.soundOn = storeGet(SOUND_STORE) !== '0';
    updateSoundUI();
    updateComposer();

    var hashKey = readHashKey();
    if (hashKey) clearHash();
    var key = hashKey || storeGet(KEY_STORE);
    if (!key) {
      showGate('');
      return;
    }
    state.key = key;
    try {
      await api('/owner/ping');
      storeSet(KEY_STORE, key);
      hideGate();
      startLoops();
    } catch (e) {
      showGate(e.status === 401 ? '站长密钥不正确或已失效，请重新输入' : (e.message || '暂时无法连接'));
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();