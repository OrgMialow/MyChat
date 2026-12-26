#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
mychat — tt.natity.org/mychat/ 的免登录匿名留言/即时聊天服务。

特点：
  - 访客不用注册登录，只会进入「与站长」的唯一会话，看不到其他访客。
  - 站长工作台需要独立密钥（X-Owner-Key），可查看每位访客及设备识别信息。
  - 同一设备识别：优先 HttpOnly Cookie / localStorage 设备令牌，丢失后按设备指纹回退。
  - 纯标准库，SQLite 持久化，无第三方依赖。

运行环境变量：
  MYCHAT_HOST       默认 127.0.0.1
  MYCHAT_PORT       默认 8012
  MYCHAT_DB         默认 ./mychat.db
  MYCHAT_OWNER_KEY  必填，站长工作台密钥
  MYCHAT_WEB        默认 ./web（仅本地预览时用于静态文件）
  MYCHAT_TRUST_PROXY=1 时读取 X-Real-IP
"""

import base64
import hashlib
import hmac
import json
import logging
import os
import re
import secrets
import sqlite3
import threading
import time
from collections import defaultdict, deque
from http import cookies
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, unquote, urlparse

from cryptography.hazmat.primitives.ciphers.aead import AESGCM

BASE = os.path.dirname(os.path.abspath(__file__))
HOST = os.environ.get("MYCHAT_HOST", "127.0.0.1")
PORT = int(os.environ.get("MYCHAT_PORT", "8012"))
DB_PATH = os.environ.get("MYCHAT_DB", os.path.join(BASE, "mychat.db"))
WEB_DIR = os.environ.get("MYCHAT_WEB", os.path.join(BASE, "web"))
OWNER_KEY = (os.environ.get("MYCHAT_OWNER_KEY") or "").strip()
MSG_KEY_B64 = (os.environ.get("MYCHAT_MSG_KEY") or "").strip()
TRUST_PROXY = os.environ.get("MYCHAT_TRUST_PROXY", "1") == "1"
MSG_KEY = None
try:
    if MSG_KEY_B64:
        _raw = base64.urlsafe_b64decode(MSG_KEY_B64 + "=" * (-len(MSG_KEY_B64) % 4))
        if len(_raw) == 32:
            MSG_KEY = _raw
except Exception:
    MSG_KEY = None

API_ROOT = "/mychat/api"
MAX_BODY = 32 * 1024
MAX_TEXT = 2000
MAX_NICK = 24
OWNER_ONLINE_WINDOW = 25
VISITOR_ONLINE_WINDOW = 35
TOKEN_RE = re.compile(r"^[A-Za-z0-9_-]{20,160}$")
FP_RE = re.compile(r"^[0-9a-f]{16,128}$")
CLIENT_ID_RE = re.compile(r"^[A-Za-z0-9_.:-]{6,80}$")

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s %(message)s",
)
log = logging.getLogger("mychat")


class ApiError(Exception):
    def __init__(self, status, message, code="error"):
        super().__init__(message)
        self.status = status
        self.message = message
        self.code = code


class RateLimiter:
    def __init__(self):
        self.events = defaultdict(deque)
        self.lock = threading.Lock()

    def hit(self, key, limit, window):
        now = time.monotonic()
        with self.lock:
            q = self.events[key]
            while q and now - q[0] > window:
                q.popleft()
            if len(q) >= limit:
                return False
            q.append(now)
            # 防止内存无限增长
            if len(self.events) > 5000:
                for k in list(self.events.keys())[:1000]:
                    if not self.events[k]:
                        del self.events[k]
            return True


LIMITER = RateLimiter()


def now_ts():
    return round(time.time(), 3)


def clean_text(raw, max_len=MAX_TEXT, allow_newlines=True):
    if not isinstance(raw, str):
        raise ApiError(400, "消息内容格式不正确")
    text = raw.replace("\r\n", "\n").replace("\r", "\n")
    # 去掉除换行/制表以外的控制字符
    text = "".join(ch for ch in text if ch == "\n" or ch == "\t" or ord(ch) >= 32)
    if not allow_newlines:
        text = text.replace("\n", " ").replace("\t", " ")
    text = text.strip()
    if not text:
        raise ApiError(400, "内容不能为空")
    if len(text) > max_len:
        raise ApiError(400, "内容过长，最多 {} 个字符".format(max_len))
    return text


def clean_nickname(raw):
    if not isinstance(raw, str):
        raise ApiError(400, "昵称格式不正确")
    nick = "".join(ch for ch in raw if ord(ch) >= 32).strip()
    if not nick:
        raise ApiError(400, "昵称不能为空")
    if len(nick) > MAX_NICK:
        raise ApiError(400, "昵称最多 {} 个字符".format(MAX_NICK))
    return nick


def normalize_fingerprint(raw):
    s = str(raw or "").strip().lower()
    if not s:
        return ""
    if not FP_RE.fullmatch(s):
        return ""
    return s


def token_digest(token):
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def msg_aad(visitor_id):
    return "mychat:v1:{}".format(int(visitor_id)).encode("utf-8")


def encrypt_text(visitor_id, plaintext):
    if MSG_KEY is None:
        raise ApiError(500, "消息加密密钥未配置")
    nonce = os.urandom(12)
    ct = AESGCM(MSG_KEY).encrypt(nonce, plaintext.encode("utf-8"), msg_aad(visitor_id))
    return "enc:v1:" + base64.urlsafe_b64encode(nonce + ct).decode("ascii")


def decrypt_text(visitor_id, stored):
    if not isinstance(stored, str):
        return ""
    if not stored.startswith("enc:v1:"):
        return stored
    if MSG_KEY is None:
        return "[消息无法解密]"
    try:
        raw = base64.urlsafe_b64decode(stored[7:] + "=" * (-len(stored[7:]) % 4))
        plain = AESGCM(MSG_KEY).decrypt(raw[:12], raw[12:], msg_aad(visitor_id))
        return plain.decode("utf-8")
    except Exception:
        log.exception("decrypt failed for visitor %s", visitor_id)
        return "[消息无法解密]"


def db_connect():
    conn = sqlite3.connect(DB_PATH, timeout=15)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys=ON")
    conn.execute("PRAGMA busy_timeout=15000")
    conn.execute("PRAGMA secure_delete=ON")
    return conn


def init_db():
    os.makedirs(os.path.dirname(os.path.abspath(DB_PATH)), exist_ok=True)
    conn = sqlite3.connect(DB_PATH, timeout=15)
    try:
        conn.execute("PRAGMA journal_mode=WAL")
        conn.execute("PRAGMA secure_delete=ON")
        conn.executescript(
            """
            CREATE TABLE IF NOT EXISTS visitors(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nickname TEXT NOT NULL,
                fingerprint TEXT,
                first_seen REAL NOT NULL,
                last_seen REAL NOT NULL,
                visit_count INTEGER NOT NULL DEFAULT 0,
                ip_first TEXT,
                ip_last TEXT,
                ua TEXT,
                matched_by TEXT,
                platform TEXT,
                screen TEXT,
                timezone TEXT,
                language TEXT,
                blocked INTEGER NOT NULL DEFAULT 0
            );
            CREATE INDEX IF NOT EXISTS idx_visitors_fp ON visitors(fingerprint, last_seen);

            CREATE TABLE IF NOT EXISTS tokens(
                token_hash TEXT PRIMARY KEY,
                visitor_id INTEGER NOT NULL REFERENCES visitors(id) ON DELETE CASCADE,
                created_at REAL NOT NULL,
                last_seen REAL NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_tokens_visitor ON tokens(visitor_id);

            CREATE TABLE IF NOT EXISTS messages(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                visitor_id INTEGER NOT NULL REFERENCES visitors(id) ON DELETE CASCADE,
                sender TEXT NOT NULL CHECK(sender IN ('visitor','owner')),
                text TEXT NOT NULL,
                created_at REAL NOT NULL,
                read_at REAL,
                client_id TEXT
            );
            CREATE INDEX IF NOT EXISTS idx_messages_visitor ON messages(visitor_id, id);
            CREATE INDEX IF NOT EXISTS idx_messages_unread ON messages(visitor_id, sender, read_at);

            CREATE TABLE IF NOT EXISTS visits(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                visitor_id INTEGER NOT NULL REFERENCES visitors(id) ON DELETE CASCADE,
                ts REAL NOT NULL,
                ip TEXT,
                matched_by TEXT,
                fingerprint TEXT,
                ua TEXT
            );
            CREATE INDEX IF NOT EXISTS idx_visits_visitor ON visits(visitor_id, ts DESC);

            CREATE TABLE IF NOT EXISTS recalls(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                visitor_id INTEGER NOT NULL REFERENCES visitors(id) ON DELETE CASCADE,
                message_id INTEGER NOT NULL,
                recalled_by TEXT NOT NULL CHECK(recalled_by IN ('visitor','owner')),
                created_at REAL NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_recalls_visitor ON recalls(visitor_id, id);

            CREATE TABLE IF NOT EXISTS meta(
                key TEXT PRIMARY KEY,
                value TEXT
            );
            """
        )
        conn.commit()
    finally:
        conn.close()


def set_meta(conn, key, value):
    conn.execute(
        "INSERT INTO meta(key, value) VALUES(?, ?) ON CONFLICT(key) DO UPDATE SET value=excluded.value",
        (key, str(value)),
    )


def get_meta(conn, key, default=None):
    row = conn.execute("SELECT value FROM meta WHERE key=?", (key,)).fetchone()
    return row["value"] if row else default


def device_code(visitor_id):
    return "#{:04d}".format(visitor_id)


def visitor_public(row):
    return {
        "id": row["id"],
        "device_code": device_code(row["id"]),
        "nickname": row["nickname"],
        "fingerprint_short": (row["fingerprint"] or "")[:12],
        "visit_count": row["visit_count"],
        "first_seen": row["first_seen"],
        "last_seen": row["last_seen"],
        "matched_by": row["matched_by"] or "new",
        "blocked": bool(row["blocked"]),
        "is_returning": row["visit_count"] > 1,
    }


def visitor_admin(row):
    d = visitor_public(row)
    d.update(
        {
            "fingerprint": row["fingerprint"] or "",
            "ip_first": row["ip_first"] or "",
            "ip_last": row["ip_last"] or "",
            "ua": row["ua"] or "",
            "platform": row["platform"] or "",
            "screen": row["screen"] or "",
            "timezone": row["timezone"] or "",
            "language": row["language"] or "",
            "same_device_visits": max(0, int(row["visit_count"] or 0) - 1),
        }
    )
    return d


def msg_public(row):
    return {
        "id": row["id"],
        "visitor_id": row["visitor_id"],
        "sender": row["sender"],
        "text": decrypt_text(row["visitor_id"], row["text"]),
        "created_at": row["created_at"],
        "read_at": row["read_at"],
        "client_id": row["client_id"] or "",
    }


def max_recall_id(conn, visitor_id):
    row = conn.execute(
        "SELECT COALESCE(MAX(id), 0) AS m FROM recalls WHERE visitor_id=?", (visitor_id,)
    ).fetchone()
    return int(row["m"] or 0)


def recalls_after(conn, visitor_id, after_event):
    rows = conn.execute(
        """SELECT id, message_id, recalled_by, created_at FROM recalls
           WHERE visitor_id=? AND id>? ORDER BY id ASC LIMIT 200""",
        (visitor_id, after_event),
    ).fetchall()
    return [dict(r) for r in rows]


def secure_purge(conn):
    """撤回后真正清理 SQLite 空闲页与 WAL，避免已删除内容残留在磁盘。"""
    try:
        conn.execute("PRAGMA wal_checkpoint(TRUNCATE)")
        conn.execute("VACUUM")
        conn.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    except Exception:
        log.exception("secure purge failed")


def recall_message(conn, message_id, recalled_by, visitor_id=None):
    try:
        mid = int(message_id)
    except (TypeError, ValueError):
        raise ApiError(400, "消息 ID 不正确")
    row = conn.execute("SELECT * FROM messages WHERE id=?", (mid,)).fetchone()
    if not row:
        raise ApiError(404, "消息不存在或已被撤回", "not_found")
    if recalled_by == "visitor":
        if row["visitor_id"] != visitor_id or row["sender"] != "visitor":
            raise ApiError(403, "只能撤回自己的消息", "forbidden")
    ts = now_ts()
    conn.execute("DELETE FROM messages WHERE id=?", (mid,))
    cur = conn.execute(
        "INSERT INTO recalls(visitor_id, message_id, recalled_by, created_at) VALUES(?,?,?,?)",
        (row["visitor_id"], mid, recalled_by, ts),
    )
    event = {
        "id": cur.lastrowid,
        "message_id": mid,
        "recalled_by": recalled_by,
        "created_at": ts,
    }
    conn.commit()
    # 删除提交后立刻做安全清理：覆盖页 + 重建数据库 + 清空 WAL
    secure_purge(conn)
    return {
        "ok": True,
        "recalled_id": mid,
        "recall": event,
        "recall_cursor": max_recall_id(conn, row["visitor_id"]),
    }


def owner_online(conn):
    last = float(get_meta(conn, "owner_last_seen", "0") or 0)
    return (now_ts() - last) <= OWNER_ONLINE_WINDOW


def touch_owner(conn):
    set_meta(conn, "owner_last_seen", now_ts())


def find_by_token(conn, token):
    if not token or not TOKEN_RE.fullmatch(token):
        return None
    row = conn.execute(
        """SELECT v.* FROM tokens t JOIN visitors v ON v.id=t.visitor_id
           WHERE t.token_hash=?""",
        (token_digest(token),),
    ).fetchone()
    if row:
        conn.execute(
            "UPDATE tokens SET last_seen=? WHERE token_hash=?",
            (now_ts(), token_digest(token)),
        )
    return row


def extract_meta(data):
    meta = data.get("meta") if isinstance(data, dict) else None
    if not isinstance(meta, dict):
        meta = {}

    def s(key, limit):
        v = meta.get(key, "")
        if not isinstance(v, str):
            v = str(v)
        return "".join(ch for ch in v if ord(ch) >= 32)[:limit]

    return {
        "platform": s("platform", 80),
        "screen": s("screen", 40),
        "timezone": s("timezone", 60),
        "language": s("language", 40),
    }


def identify(conn, data, ip, ua, token_hint="", count_visit=True):
    """返回 (visitor_row, raw_token, matched_by, issued_new_token)。

    识别优先级：有效设备令牌 -> 设备指纹 -> 新建访客。
    这样同一个浏览器换 Cookie/清 localStorage 后，指纹相同仍回到同一会话。
    """
    token = (token_hint or "").strip()
    if not TOKEN_RE.fullmatch(token):
        token = ""
    row = find_by_token(conn, token) if token else None
    matched = "token" if row else None

    fp = normalize_fingerprint(data.get("fingerprint")) if isinstance(data, dict) else ""
    if row is None and fp:
        row = conn.execute(
            "SELECT * FROM visitors WHERE fingerprint=? ORDER BY last_seen DESC LIMIT 1",
            (fp,),
        ).fetchone()
        if row:
            matched = "fingerprint"

    issued = False
    ts = now_ts()
    meta = extract_meta(data if isinstance(data, dict) else {})
    if row is None:
        cur = conn.execute(
            """INSERT INTO visitors(nickname, fingerprint, first_seen, last_seen, visit_count,
                                    ip_first, ip_last, ua, matched_by, platform, screen, timezone, language)
               VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)""",
            (
                "访客",
                fp or None,
                ts,
                ts,
                0,
                ip,
                ip,
                ua,
                "new",
                meta["platform"],
                meta["screen"],
                meta["timezone"],
                meta["language"],
            ),
        )
        vid = cur.lastrowid
        nick = "访客 {}".format(device_code(vid))
        conn.execute("UPDATE visitors SET nickname=? WHERE id=?", (nick, vid))
        row = conn.execute("SELECT * FROM visitors WHERE id=?", (vid,)).fetchone()
        matched = "new"
    else:
        # 已有令牌但指纹更新了：同步最新指纹，便于之后再次识别同一设备
        new_fp = fp or row["fingerprint"] or None
        conn.execute(
            """UPDATE visitors SET last_seen=?, fingerprint=?, ip_last=?, ua=?,
                   matched_by=?, platform=COALESCE(NULLIF(?, ''), platform),
                   screen=COALESCE(NULLIF(?, ''), screen),
                   timezone=COALESCE(NULLIF(?, ''), timezone),
                   language=COALESCE(NULLIF(?, ''), language)
               WHERE id=?""",
            (
                ts,
                new_fp,
                ip,
                ua or row["ua"],
                matched,
                meta["platform"],
                meta["screen"],
                meta["timezone"],
                meta["language"],
                row["id"],
            ),
        )

    if row is None:
        raise ApiError(500, "访客创建失败")

    if matched != "token":
        token = secrets.token_urlsafe(32)
        conn.execute(
            "INSERT INTO tokens(token_hash, visitor_id, created_at, last_seen) VALUES(?,?,?,?)",
            (token_digest(token), row["id"], ts, ts),
        )
        issued = True

    if count_visit:
        conn.execute(
            "UPDATE visitors SET visit_count=visit_count+1, last_seen=? WHERE id=?",
            (ts, row["id"]),
        )
        conn.execute(
            "INSERT INTO visits(visitor_id, ts, ip, matched_by, fingerprint, ua) VALUES(?,?,?,?,?,?)",
            (row["id"], ts, ip, matched, fp, ua),
        )
    else:
        conn.execute("UPDATE visitors SET last_seen=? WHERE id=?", (ts, row["id"]))

    row = conn.execute("SELECT * FROM visitors WHERE id=?", (row["id"],)).fetchone()
    return row, token, matched, issued


def token_from_request(handler):
    header = handler.headers.get("X-Device-Token", "").strip()
    if header:
        return header
    c = cookies.SimpleCookie()
    try:
        c.load(handler.headers.get("Cookie", ""))
        if "mychat_device" in c:
            return c["mychat_device"].value.strip()
    except Exception:
        pass
    qs = parse_qs(urlparse(handler.path).query)
    return (qs.get("token") or [""])[0].strip()


def require_owner(handler):
    supplied = handler.headers.get("X-Owner-Key", "").strip()
    if not supplied or not OWNER_KEY or not hmac.compare_digest(supplied, OWNER_KEY):
        raise ApiError(401, "站长密钥不正确或缺失", "unauthorized")


def get_visitor_by_token_or_401(conn, token):
    row = find_by_token(conn, token)
    if row:
        conn.execute("UPDATE visitors SET last_seen=? WHERE id=?", (now_ts(), row["id"]))
        return row
    raise ApiError(401, "设备身份已失效，请刷新页面重新连接", "no_device")


def get_owner_messages(conn, vid, after=0, limit=500):
    rows = conn.execute(
        """SELECT * FROM (
               SELECT * FROM messages
               WHERE visitor_id=? AND id>?
               ORDER BY id DESC LIMIT ?
           ) ORDER BY id ASC""",
        (vid, after, limit),
    ).fetchall()
    return [msg_public(r) for r in rows]


def api_visit(conn, data, ip, ua, token_hint):
    if not LIMITER.hit("visit:" + ip, 120, 60):
        raise ApiError(429, "访问过于频繁，请稍后再试")
    row, token, matched, issued = identify(conn, data, ip, ua, token_hint, count_visit=True)
    conn.commit()
    pub = visitor_public(row)
    pub.update(
        {
            "owner_online": owner_online(conn),
            "token": token,
            "token_issued": issued,
            "server_time": now_ts(),
        }
    )
    return pub


def api_poll(conn, handler, qs):
    row = get_visitor_by_token_or_401(conn, token_from_request(handler))
    try:
        after = max(0, int((qs.get("after") or ["0"])[0]))
    except ValueError:
        after = 0
    after_event_raw = qs.get("after_event")
    conn.commit()  # 先提交令牌/在线状态更新，再开启一致读快照
    conn.execute("BEGIN")
    try:
        rows = conn.execute(
            """SELECT * FROM (
                   SELECT * FROM messages
                   WHERE visitor_id=? AND id>?
                   ORDER BY id DESC LIMIT 200
               ) ORDER BY id ASC""",
            (row["id"], after),
        ).fetchall()
        msgs = [msg_public(r) for r in rows]
        all_recall_max = max_recall_id(conn, row["id"])
        recalls = []
        if after_event_raw is None:
            recall_cursor = all_recall_max
        else:
            try:
                after_event = max(0, int(after_event_raw[0]))
            except ValueError:
                after_event = 0
            recalls = recalls_after(conn, row["id"], after_event)
            recall_cursor = recalls[-1]["id"] if recalls else all_recall_max
        if msgs:
            max_id = max(m["id"] for m in msgs)
            conn.execute(
                """UPDATE messages SET read_at=?
                   WHERE visitor_id=? AND sender='owner' AND read_at IS NULL AND id<=?""",
                (now_ts(), row["id"], max_id),
            )
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    return {
        "messages": msgs,
        "recalls": recalls,
        "recall_cursor": recall_cursor,
        "owner_online": owner_online(conn),
        "blocked": bool(row["blocked"]),
        "visitor": visitor_public(row),
        "server_time": now_ts(),
    }


def api_send(conn, data, ip, ua, token_hint):
    row = get_visitor_by_token_or_401(conn, data.get("_token") or token_hint)
    if row["blocked"]:
        raise ApiError(403, "你已被限制发送消息", "blocked")
    if not LIMITER.hit("send:v:{}".format(row["id"]), 15, 10) or not LIMITER.hit("send:ip:" + ip, 60, 60):
        raise ApiError(429, "发送太快了，请稍等几秒再试")
    text = clean_text(data.get("text"))
    client_id = str(data.get("client_id") or "").strip()
    if client_id and not CLIENT_ID_RE.fullmatch(client_id):
        client_id = ""
    ts = now_ts()
    if client_id:
        dup = conn.execute(
            "SELECT * FROM messages WHERE visitor_id=? AND client_id=? LIMIT 1",
            (row["id"], client_id),
        ).fetchone()
        if dup:
            return {"message": msg_public(dup), "visitor": visitor_public(row), "dedup": True}
    cur = conn.execute(
        """INSERT INTO messages(visitor_id, sender, text, created_at, client_id)
           VALUES(?,?,?,?,?)""",
        (row["id"], "visitor", encrypt_text(row["id"], text), ts, client_id or None),
    )
    conn.execute("UPDATE visitors SET last_seen=? WHERE id=?", (ts, row["id"]))
    conn.commit()
    msg = conn.execute("SELECT * FROM messages WHERE id=?", (cur.lastrowid,)).fetchone()
    return {"message": msg_public(msg), "visitor": visitor_public(row)}


def api_nickname(conn, data, token_hint):
    row = get_visitor_by_token_or_401(conn, token_hint)
    nick = clean_nickname(data.get("nickname"))
    conn.execute("UPDATE visitors SET nickname=? WHERE id=?", (nick, row["id"]))
    conn.commit()
    row = conn.execute("SELECT * FROM visitors WHERE id=?", (row["id"],)).fetchone()
    return {"visitor": visitor_public(row)}


def api_owner_threads(conn, qs):
    touch_owner(conn)
    conn.commit()
    rows = conn.execute(
        """SELECT v.*,
                  (SELECT COUNT(*) FROM messages m
                    WHERE m.visitor_id=v.id AND m.sender='visitor' AND m.read_at IS NULL) AS unread,
                  (SELECT id FROM messages m WHERE m.visitor_id=v.id ORDER BY id DESC LIMIT 1) AS last_msg_id,
                  (SELECT text FROM messages m WHERE m.visitor_id=v.id ORDER BY id DESC LIMIT 1) AS last_text,
                  (SELECT sender FROM messages m WHERE m.visitor_id=v.id ORDER BY id DESC LIMIT 1) AS last_sender,
                  (SELECT created_at FROM messages m WHERE m.visitor_id=v.id ORDER BY id DESC LIMIT 1) AS last_at
           FROM visitors v
           ORDER BY COALESCE(last_at, v.last_seen) DESC, v.id DESC"""
    ).fetchall()
    ts = now_ts()
    threads = []
    total_unread = 0
    for r in rows:
        unread = int(r["unread"] or 0)
        total_unread += unread
        d = visitor_public(r)
        d.update(
            {
                "unread": unread,
                "online": (ts - float(r["last_seen"] or 0)) <= VISITOR_ONLINE_WINDOW,
                "last_at": r["last_at"] or r["last_seen"],
                "last_message": (
                    {
                        "id": r["last_msg_id"],
                        "sender": r["last_sender"],
                        "text": decrypt_text(r["id"], r["last_text"]) if r["last_text"] else "",
                    }
                    if r["last_msg_id"]
                    else None
                ),
            }
        )
        threads.append(d)
    return {"threads": threads, "total_unread": total_unread, "server_time": ts, "owner_online": True}


def api_owner_messages(conn, qs):
    touch_owner(conn)
    try:
        vid = int((qs.get("visitor") or ["0"])[0])
        after = max(0, int((qs.get("after") or ["0"])[0]))
    except ValueError:
        raise ApiError(400, "参数不正确")
    row = conn.execute("SELECT * FROM visitors WHERE id=?", (vid,)).fetchone()
    if not row:
        raise ApiError(404, "会话不存在")
    after_event_raw = qs.get("after_event")
    ts = now_ts()
    conn.commit()
    conn.execute("BEGIN")
    try:
        # 站长打开会话即视为已读
        conn.execute(
            """UPDATE messages SET read_at=?
               WHERE visitor_id=? AND sender='visitor' AND read_at IS NULL""",
            (ts, vid),
        )
        msgs = get_owner_messages(conn, vid, after=after, limit=500)
        visits = conn.execute(
            "SELECT ts, ip, matched_by, fingerprint, ua FROM visits WHERE visitor_id=? ORDER BY ts DESC LIMIT 20",
            (vid,),
        ).fetchall()
        all_recall_max = max_recall_id(conn, vid)
        recalls = []
        if after_event_raw is None:
            recall_cursor = all_recall_max
        else:
            try:
                after_event = max(0, int(after_event_raw[0]))
            except ValueError:
                after_event = 0
            recalls = recalls_after(conn, vid, after_event)
            recall_cursor = recalls[-1]["id"] if recalls else all_recall_max
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    return {
        "visitor": visitor_admin(row),
        "messages": msgs,
        "recalls": recalls,
        "recall_cursor": recall_cursor,
        "visits": [dict(v) for v in visits],
        "server_time": ts,
    }


def api_recall(conn, data, token_hint):
    row = get_visitor_by_token_or_401(conn, token_hint)
    return recall_message(conn, data.get("message_id"), "visitor", row["id"])


def api_owner_recall(conn, data):
    touch_owner(conn)
    return recall_message(conn, data.get("message_id"), "owner")


def api_owner_send(conn, data):
    touch_owner(conn)
    try:
        vid = int(data.get("visitor_id"))
    except (TypeError, ValueError):
        raise ApiError(400, "会话 ID 不正确")
    if not LIMITER.hit("send:owner", 120, 60):
        raise ApiError(429, "发送太快了，请稍后再试")
    row = conn.execute("SELECT * FROM visitors WHERE id=?", (vid,)).fetchone()
    if not row:
        raise ApiError(404, "会话不存在")
    text = clean_text(data.get("text"))
    client_id = str(data.get("client_id") or "").strip()
    if client_id and not CLIENT_ID_RE.fullmatch(client_id):
        client_id = ""
    if client_id:
        dup = conn.execute(
            "SELECT * FROM messages WHERE visitor_id=? AND client_id=? AND sender='owner' LIMIT 1",
            (vid, client_id),
        ).fetchone()
        if dup:
            return {"message": msg_public(dup), "dedup": True}
    cur = conn.execute(
        """INSERT INTO messages(visitor_id, sender, text, created_at, client_id)
           VALUES(?, 'owner', ?, ?, ?)""",
        (vid, encrypt_text(vid, text), now_ts(), client_id or None),
    )
    conn.commit()
    msg = conn.execute("SELECT * FROM messages WHERE id=?", (cur.lastrowid,)).fetchone()
    return {"message": msg_public(msg)}


def api_owner_block(conn, data):
    try:
        vid = int(data.get("visitor_id"))
    except (TypeError, ValueError):
        raise ApiError(400, "会话 ID 不正确")
    blocked = 1 if data.get("blocked") else 0
    cur = conn.execute("UPDATE visitors SET blocked=? WHERE id=?", (blocked, vid))
    if cur.rowcount == 0:
        raise ApiError(404, "会话不存在")
    conn.commit()
    row = conn.execute("SELECT * FROM visitors WHERE id=?", (vid,)).fetchone()
    return {"visitor": visitor_admin(row)}


def api_owner_rename(conn, data):
    try:
        vid = int(data.get("visitor_id"))
    except (TypeError, ValueError):
        raise ApiError(400, "会话 ID 不正确")
    nick = clean_nickname(data.get("nickname"))
    cur = conn.execute("UPDATE visitors SET nickname=? WHERE id=?", (nick, vid))
    if cur.rowcount == 0:
        raise ApiError(404, "会话不存在")
    conn.commit()
    row = conn.execute("SELECT * FROM visitors WHERE id=?", (vid,)).fetchone()
    return {"visitor": visitor_admin(row)}


def static_file_for(path):
    """本地 dev 预览时直接提供静态文件；生产由 Nginx 提供。"""
    if path in ("/", "/mychat", "/mychat/"):
        rel = "index.html"
    elif path in ("/mychat/admin", "/mychat/admin/"):
        rel = "admin.html"
    elif path == "/mychat/style.css":
        rel = "style.css"
    elif path == "/mychat/visitor.js":
        rel = "visitor.js"
    elif path == "/mychat/admin.js":
        rel = "admin.js"
    elif path.startswith("/mychat/"):
        name = path[len("/mychat/"):]
        if "/" in name or not name or name.startswith("."):
            return None
        rel = name
    else:
        return None
    full = os.path.realpath(os.path.join(WEB_DIR, rel))
    root = os.path.realpath(WEB_DIR)
    if not (full == root or full.startswith(root + os.sep)):
        return None
    return full if os.path.isfile(full) else None


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        # 保持日志简洁，避免记录消息内容或密钥
        return

    def client_ip(self):
        if TRUST_PROXY:
            xr = self.headers.get("X-Real-IP", "").strip()
            if xr:
                return xr[:64]
            xff = self.headers.get("X-Forwarded-For", "").split(",")[0].strip()
            if xff:
                return xff[:64]
        return (self.client_address[0] if self.client_address else "")[:64]

    def user_agent(self):
        return (self.headers.get("User-Agent") or "")[:300]

    def send_bytes(self, status, body, ctype, extra_headers=None):
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "same-origin")
        if extra_headers:
            for k, v in extra_headers:
                self.send_header(k, v)
        self.end_headers()
        try:
            self.wfile.write(body)
        except (BrokenPipeError, ConnectionResetError):
            pass

    def send_json(self, obj, status=200, extra_headers=None):
        body = json.dumps(obj, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        headers = [("Cache-Control", "no-store")]
        if extra_headers:
            headers.extend(extra_headers)
        self.send_bytes(status, body, "application/json; charset=utf-8", headers)

    def read_json(self):
        try:
            length = int(self.headers.get("Content-Length") or "0")
        except ValueError:
            raise ApiError(400, "请求格式不正确")
        if length < 0 or length > MAX_BODY:
            raise ApiError(413, "请求体过大")
        if length == 0:
            return {}
        raw = self.rfile.read(length)
        try:
            data = json.loads(raw.decode("utf-8"))
        except Exception:
            raise ApiError(400, "JSON 格式不正确")
        if not isinstance(data, dict):
            raise ApiError(400, "请求格式不正确")
        return data

    def api_route(self, method):
        parsed = urlparse(self.path)
        path = parsed.path
        if path.startswith(API_ROOT):
            route = path[len(API_ROOT):] or "/"
        elif path.startswith("/api/"):
            route = path[4:]
        else:
            raise ApiError(404, "Not found")
        qs = parse_qs(parsed.query)
        conn = db_connect()
        try:
            if method == "GET":
                if route == "/health":
                    return self.send_json(
                        {"ok": True, "service": "mychat", "time": now_ts(), "db": os.path.basename(DB_PATH)}
                    )
                if route == "/poll":
                    return self.send_json(api_poll(conn, self, qs))
                if route == "/owner/threads":
                    require_owner(self)
                    return self.send_json(api_owner_threads(conn, qs))
                if route == "/owner/messages":
                    require_owner(self)
                    return self.send_json(api_owner_messages(conn, qs))
                if route == "/owner/ping":
                    require_owner(self)
                    touch_owner(conn)
                    conn.commit()
                    return self.send_json({"ok": True, "owner_online": True, "time": now_ts()})
                raise ApiError(404, "接口不存在")

            if method == "POST":
                data = self.read_json()
                ip = self.client_ip()
                ua = self.user_agent()
                token_hint = token_from_request(self)
                if route == "/visit":
                    resp = api_visit(conn, data, ip, ua, token_hint)
                    token = resp["token"]
                    cookie_val = "mychat_device={}; Path=/mychat; Max-Age=31536000; HttpOnly; SameSite=Lax".format(token)
                    if (self.headers.get("X-Forwarded-Proto") or "").lower() == "https":
                        cookie_val += "; Secure"
                    return self.send_json(resp, extra_headers=[("Set-Cookie", cookie_val)])
                if route == "/send":
                    if not token_hint:
                        token_hint = ""
                    row = find_by_token(conn, token_hint)
                    if row is None:
                        data["_token"] = token_hint
                        # 允许令牌失效时按指纹恢复
                        row2, token, matched, issued = identify(conn, data, ip, ua, token_hint, count_visit=False)
                        conn.commit()
                        token_hint = token
                    data["_token"] = token_hint
                    resp = api_send(conn, data, ip, ua, token_hint)
                    if row is None:
                        resp["token"] = token_hint
                    return self.send_json(resp)
                if route == "/nickname":
                    return self.send_json(api_nickname(conn, data, token_hint))
                if route == "/recall":
                    return self.send_json(api_recall(conn, data, token_hint))
                if route == "/owner/send":
                    require_owner(self)
                    return self.send_json(api_owner_send(conn, data))
                if route == "/owner/recall":
                    require_owner(self)
                    return self.send_json(api_owner_recall(conn, data))
                if route == "/owner/block":
                    require_owner(self)
                    return self.send_json(api_owner_block(conn, data))
                if route == "/owner/rename":
                    require_owner(self)
                    return self.send_json(api_owner_rename(conn, data))
                raise ApiError(404, "接口不存在")

            raise ApiError(405, "Method not allowed")
        except ApiError as e:
            try:
                conn.rollback()
            except Exception:
                pass
            self.send_json({"ok": False, "error": e.message, "code": e.code}, status=e.status)
        except Exception:
            log.exception("API error on %s %s", method, path)
            try:
                conn.rollback()
            except Exception:
                pass
            self.send_json({"ok": False, "error": "服务暂时不可用，请稍后再试", "code": "server_error"}, status=500)
        finally:
            conn.close()

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path.startswith(API_ROOT) or parsed.path.startswith("/api/"):
            return self.api_route("GET")
        if parsed.path == "/mychat":
            return self.send_bytes(
                301,
                b"",
                "text/plain",
                [("Location", "/mychat/")],
            )
        full = static_file_for(parsed.path)
        if not full:
            return self.send_bytes(404, b"Not Found", "text/plain; charset=utf-8")
        ext = os.path.splitext(full)[1].lower()
        ctype = {
            ".html": "text/html; charset=utf-8",
            ".css": "text/css; charset=utf-8",
            ".js": "application/javascript; charset=utf-8",
            ".png": "image/png",
            ".svg": "image/svg+xml",
            ".ico": "image/x-icon",
        }.get(ext, "application/octet-stream")
        with open(full, "rb") as f:
            body = f.read()
        return self.send_bytes(200, body, ctype, [("Cache-Control", "no-cache")])

    def do_POST(self):
        parsed = urlparse(self.path)
        if parsed.path.startswith(API_ROOT) or parsed.path.startswith("/api/"):
            return self.api_route("POST")
        return self.send_json({"ok": False, "error": "Not found", "code": "not_found"}, status=404)

    def do_OPTIONS(self):
        self.send_bytes(204, b"", "text/plain", [("Allow", "GET, POST, OPTIONS")])


class Server(ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = True


def main():
    if not OWNER_KEY or len(OWNER_KEY) < 16:
        raise SystemExit("MYCHAT_OWNER_KEY 未设置或过短（至少 16 位）")
    if MSG_KEY is None:
        raise SystemExit("MYCHAT_MSG_KEY 未设置或格式不正确（需为 32 字节密钥的 base64url 编码）")
    init_db()
    log.info("mychat listening on %s:%s db=%s", HOST, PORT, DB_PATH)
    srv = Server((HOST, PORT), Handler)
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()