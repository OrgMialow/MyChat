#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""mychat 本地端到端测试：启动临时服务，模拟两个设备和站长工作台。"""

import base64
import http.cookiejar
import sqlite3
import json
import os
import socket
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PORT = 18012
BASE = "http://127.0.0.1:{}".format(PORT)
OWNER_KEY = "test-owner-key-0123456789abcdef"
MSG_KEY = base64.urlsafe_b64encode(b"k" * 32).decode()


def free_port():
    s = socket.socket()
    s.bind(("127.0.0.1", 0))
    p = s.getsockname()[1]
    s.close()
    return p


class Client:
    def __init__(self, base=None):
        self.base = base or BASE
        self.jar = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.last_headers = {}

    def request(self, method, path, body=None, headers=None, token=None, key=None):
        h = {"Accept": "application/json"}
        if headers:
            h.update(headers)
        if token:
            h["X-Device-Token"] = token
        if key:
            h["X-Owner-Key"] = key
        data = None
        if body is not None:
            data = json.dumps(body, ensure_ascii=False).encode("utf-8")
            h["Content-Type"] = "application/json"
        req = urllib.request.Request(self.base + path, data=data, headers=h, method=method)
        try:
            with self.opener.open(req, timeout=10) as resp:
                raw = resp.read()
                self.last_headers = dict(resp.headers)
                ctype = resp.headers.get("Content-Type", "")
                if "json" in ctype:
                    return resp.status, json.loads(raw.decode("utf-8"))
                return resp.status, raw.decode("utf-8", "replace")
        except urllib.error.HTTPError as e:
            raw = e.read()
            self.last_headers = dict(e.headers)
            try:
                return e.code, json.loads(raw.decode("utf-8"))
            except Exception:
                return e.code, raw.decode("utf-8", "replace")


def expect(cond, msg):
    if not cond:
        raise AssertionError(msg)


def run():
    tmp = tempfile.mkdtemp(prefix="mychat-test-")
    db = os.path.join(tmp, "test.db")
    env = os.environ.copy()
    env.update({
        "MYCHAT_HOST": "127.0.0.1",
        "MYCHAT_PORT": str(PORT),
        "MYCHAT_DB": db,
        "MYCHAT_OWNER_KEY": OWNER_KEY,
        "MYCHAT_MSG_KEY": MSG_KEY,
        "MYCHAT_TRUST_PROXY": "0",
    })
    proc = subprocess.Popen([sys.executable, os.path.join(ROOT, "server.py")], env=env,
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    try:
        for _ in range(60):
            try:
                c = Client()
                st, d = c.request("GET", "/mychat/api/health")
                if st == 200 and d.get("ok"):
                    break
            except Exception:
                pass
            time.sleep(0.1)
        else:
            raise RuntimeError("server failed to start")

        # 静态页面
        st, html = Client().request("GET", "/mychat/")
        expect(st == 200 and "给站长留言" in html and "/mychat/visitor.js" in html, "visitor page")
        st, html = Client().request("GET", "/mychat/admin")
        expect(st == 200 and "站长工作台" in html and "/mychat/admin.js" in html, "admin page")
        st, css = Client().request("GET", "/mychat/style.css")
        expect(st == 200 and ".mc-card" in css, "style.css")

        # 访客 A（设备指纹 A）
        a = Client()
        fp_a = "a" * 40
        st, va = a.request("POST", "/mychat/api/visit", {"fingerprint": fp_a, "meta": {"platform": "Android", "screen": "1080x2400@3", "timezone": "Asia/Shanghai", "language": "zh-CN"}})
        expect(st == 200 and va["id"] == 1 and va["token"], "visitor A created")
        expect("mychat_device=" in a.last_headers.get("Set-Cookie", ""), "cookie set")
        expect("HttpOnly" in a.last_headers.get("Set-Cookie", ""), "cookie httponly")
        token_a = va["token"]
        expect(va["owner_online"] is False, "owner initially offline")

        st, p = a.request("GET", "/mychat/api/poll?after=0", token=token_a)
        expect(st == 200 and p["messages"] == [], "A no messages initially")

        # A 发消息
        st, r = a.request("POST", "/mychat/api/send", {"text": "你好站长，这是 A 的留言", "client_id": "client-a-0001"}, token=token_a)
        expect(st == 200 and r["message"]["id"] == 1 and r["message"]["sender"] == "visitor", "A send")
        # 幂等发送
        st, r2 = a.request("POST", "/mychat/api/send", {"text": "你好站长，这是 A 的留言", "client_id": "client-a-0001"}, token=token_a)
        expect(st == 200 and r2["message"]["id"] == 1, "A dedup client_id")

        # 数据库中不应存明文（AES-256-GCM 加密存储）
        conn = sqlite3.connect(db)
        stored = conn.execute("SELECT text FROM messages WHERE id=1").fetchone()[0]
        conn.close()
        expect(stored.startswith("enc:v1:") and "你好站长" not in stored, "message encrypted at rest")
        expect("你好站长".encode("utf-8") not in open(db, "rb").read(), "plaintext not in db file")

        # 访客 B（设备指纹 B）不能看到 A 的消息
        b = Client()
        fp_b = "b" * 40
        st, vb = b.request("POST", "/mychat/api/visit", {"fingerprint": fp_b, "meta": {"platform": "iPhone", "screen": "390x844@3"}})
        expect(st == 200 and vb["id"] == 2 and vb["token"], "visitor B created separately")
        token_b = vb["token"]
        st, pb = b.request("GET", "/mychat/api/poll?after=0", token=token_b)
        expect(st == 200 and pb["messages"] == [], "B cannot see A messages")
        st, sb = b.request("POST", "/mychat/api/send", {"text": "B 的消息"}, token=token_b)
        expect(st == 200 and sb["message"]["id"] == 2, "B send")

        # 站长鉴权
        st, denied = Client().request("GET", "/mychat/api/owner/threads")
        expect(st == 401, "owner requires key")
        st, denied = Client().request("GET", "/mychat/api/owner/threads", key="wrong-key-000000000000000000")
        expect(st == 401, "wrong key rejected")

        owner = Client()
        st, threads = owner.request("GET", "/mychat/api/owner/threads", key=OWNER_KEY)
        expect(st == 200 and threads["total_unread"] == 2, "owner sees 2 unread")
        expect(len(threads["threads"]) == 2, "two separate device threads")
        # 顺序按最近消息：B 在前
        expect([t["id"] for t in threads["threads"]] == [2, 1], "threads sorted by latest")
        ta = [t for t in threads["threads"] if t["id"] == 1][0]
        expect(ta["last_message"]["text"] == "你好站长，这是 A 的留言", "thread preview decrypted")

        # 站长查看 A 的记录
        st, ma = owner.request("GET", "/mychat/api/owner/messages?visitor=1&after=0", key=OWNER_KEY)
        expect(st == 200 and len(ma["messages"]) == 1 and ma["messages"][0]["text"].startswith("你好站长"), "owner reads A")
        expect(ma["visitor"]["fingerprint"] == fp_a, "owner sees fingerprint")
        expect(len(ma["visits"]) == 1 and ma["visits"][0]["matched_by"] == "new", "visit recorded")
        owner_recall_cursor_a = ma["recall_cursor"]

        # 站长回复 A
        st, rep = owner.request("POST", "/mychat/api/owner/send", {"visitor_id": 1, "text": "收到，A 你好", "client_id": "owner-a-0001"}, key=OWNER_KEY)
        expect(st == 200 and rep["message"]["sender"] == "owner", "owner reply A")

        # A 轮询收到回复；B 不受影响
        st, pa = a.request("GET", "/mychat/api/poll?after=1", token=token_a)
        expect(st == 200 and len(pa["messages"]) == 1 and pa["messages"][0]["text"] == "收到，A 你好", "A gets reply only")
        expect(pa["owner_online"] is True, "owner online after activity")
        a_recall_cursor = pa["recall_cursor"]
        st, pb = b.request("GET", "/mychat/api/poll?after=2", token=token_b)
        expect(st == 200 and pb["messages"] == [], "B gets no reply intended for A")

        # 同一设备：新浏览器（没有旧 token/cookie）只带相同指纹 => 回到 #0001
        a2 = Client()
        st, va2 = a2.request("POST", "/mychat/api/visit", {"fingerprint": fp_a, "meta": {"platform": "Android"}})
        expect(st == 200 and va2["id"] == 1, "same fingerprint maps to same visitor")
        expect(va2["matched_by"] == "fingerprint" and va2["visit_count"] == 2, "fingerprint match and visit count")
        expect(va2["token"] and va2["token"] != token_a, "new token issued for new browser")
        st, pa2 = a2.request("GET", "/mychat/api/poll?after=0", token=va2["token"])
        expect(st == 200 and len(pa2["messages"]) == 2, "new browser sees same conversation history")

        # 第三个不同设备
        c = Client()
        st, vc = c.request("POST", "/mychat/api/visit", {"fingerprint": "c" * 40})
        expect(st == 200 and vc["id"] == 3, "different device gets new id")

        # 昵称修改
        st, nick = a.request("POST", "/mychat/api/nickname", {"nickname": "小明"}, token=va2["token"])
        expect(st == 200 and nick["visitor"]["nickname"] == "小明", "nickname update")

        # 屏蔽 / 解除
        st, blk = owner.request("POST", "/mychat/api/owner/block", {"visitor_id": 2, "blocked": True}, key=OWNER_KEY)
        expect(st == 200 and blk["visitor"]["blocked"] is True, "block visitor B")
        st, err = b.request("POST", "/mychat/api/send", {"text": "被屏蔽后还能发吗"}, token=token_b)
        expect(st == 403 and err.get("code") == "blocked", "blocked visitor cannot send")
        st, blk2 = owner.request("POST", "/mychat/api/owner/block", {"visitor_id": 2, "blocked": False}, key=OWNER_KEY)
        expect(st == 200 and blk2["visitor"]["blocked"] is False, "unblock visitor B")
        st, ok = b.request("POST", "/mychat/api/send", {"text": "解除后恢复"}, token=token_b)
        expect(st == 200, "unblocked visitor can send")

        # 无效令牌不能直接读
        st, err = Client().request("GET", "/mychat/api/poll?after=0", token="x" * 32)
        expect(st == 401, "invalid token rejected")
        # 超长文本拒绝
        st, err = a.request("POST", "/mychat/api/send", {"text": "x" * 2001}, token=va2["token"])
        expect(st == 400, "too long message rejected")
        # XSS 文本原样保存
        st, xss = a.request("POST", "/mychat/api/send", {"text": "<script>alert(1)</script>"}, token=va2["token"])
        expect(st == 200 and xss["message"]["text"] == "<script>alert(1)</script>", "text stored as plain")

        # ===== 双向撤回：服务器物理删除 =====
        secret = "撤回测试-SECRET-RECALL-456-不应残留"
        st, sm = a.request("POST", "/mychat/api/send", {"text": secret, "client_id": "client-a-recall"}, token=va2["token"])
        expect(st == 200 and sm["message"]["text"] == secret, "recall candidate sent")
        mid = sm["message"]["id"]
        # B 不能撤回 A 的消息
        st, err = b.request("POST", "/mychat/api/recall", {"message_id": mid}, token=token_b)
        expect(st == 403, "visitor cannot recall another visitor message")
        # A 撤回自己的消息
        st, rec = a.request("POST", "/mychat/api/recall", {"message_id": mid}, token=va2["token"])
        expect(st == 200 and rec["ok"] and rec["recalled_id"] == mid and rec["recall"]["recalled_by"] == "visitor", "visitor recall own")
        # 数据库中该行已不存在
        conn = sqlite3.connect(db)
        left = conn.execute("SELECT COUNT(*) FROM messages WHERE id=?", (mid,)).fetchone()[0]
        conn.close()
        expect(left == 0, "recalled message deleted from SQLite")
        # 数据库文件 + WAL 不应残留明文
        raw_db = open(db, "rb").read()
        wal_path = db + "-wal"
        raw_wal = open(wal_path, "rb").read() if os.path.exists(wal_path) else b""
        needle = "SECRET-RECALL-456".encode("utf-8")
        expect(needle not in raw_db and needle not in raw_wal, "recalled plaintext removed from db/wal")
        # 站长增量轮询收到撤回事件，消息列表中不再有该消息
        st, ma2 = owner.request("GET", "/mychat/api/owner/messages?visitor=1&after=4&after_event={}".format(owner_recall_cursor_a), key=OWNER_KEY)
        expect(st == 200 and any(x["message_id"] == mid for x in ma2["recalls"]), "owner receives recall event")
        expect(all(x["id"] != mid for x in ma2["messages"]), "recalled message absent from owner messages")
        # A 的增量轮询也收到撤回事件
        st, pa3 = a.request("GET", "/mychat/api/poll?after={}&after_event={}".format(mid, a_recall_cursor), token=va2["token"])
        expect(st == 200 and any(x["message_id"] == mid for x in pa3["recalls"]), "visitor receives recall event")
        # 完整重新拉取也没有该消息
        st, ma_full = owner.request("GET", "/mychat/api/owner/messages?visitor=1&after=0", key=OWNER_KEY)
        expect(st == 200 and all(x["text"] != secret and x["id"] != mid for x in ma_full["messages"]), "full reload excludes recalled")

        # 站长撤回自己的回复：访客端收到事件
        st, omsg = owner.request("POST", "/mychat/api/owner/send", {"visitor_id": 1, "text": "站长要撤回的回复-SECRET-OWNER-789", "client_id": "owner-recall-1"}, key=OWNER_KEY)
        oid = omsg["message"]["id"]
        st, orec = owner.request("POST", "/mychat/api/owner/recall", {"message_id": oid}, key=OWNER_KEY)
        expect(st == 200 and orec["recalled_id"] == oid, "owner recalls own reply")
        st, pa4 = a.request("GET", "/mychat/api/poll?after={}&after_event={}".format(oid, pa3["recall_cursor"]), token=va2["token"])
        expect(st == 200 and any(x["message_id"] == oid for x in pa4["recalls"]), "visitor notified of owner recall")
        expect(all(x["id"] != oid for x in pa4["messages"]), "recalled owner reply not delivered")
        # 站长可以撤回访客消息（双向/管理）
        st, bmsg = b.request("POST", "/mychat/api/send", {"text": "站长可撤回的访客消息-SECRET-MOD-111"}, token=token_b)
        bmid = bmsg["message"]["id"]
        st, mod = owner.request("POST", "/mychat/api/owner/recall", {"message_id": bmid}, key=OWNER_KEY)
        expect(st == 200 and mod["recalled_id"] == bmid, "owner can recall visitor message")
        st, pb5 = b.request("GET", "/mychat/api/poll?after={}&after_event=0".format(bmid), token=token_b)
        expect(st == 200 and any(x["message_id"] == bmid for x in pb5["recalls"]), "visitor B receives owner recall event")
        # 访客不能撤回站长消息
        st, tmp_o = owner.request("POST", "/mychat/api/owner/send", {"visitor_id": 1, "text": "站长消息不可被访客撤回"}, key=OWNER_KEY)
        st, err = a.request("POST", "/mychat/api/recall", {"message_id": tmp_o["message"]["id"]}, token=va2["token"])
        expect(st == 403, "visitor cannot recall owner message")

        print("ALL MYCHAT TESTS PASSED")
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=5)
        except subprocess.TimeoutExpired:
            proc.kill()


if __name__ == "__main__":
    run()