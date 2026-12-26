package org.natity.mychat;

import android.util.Base64;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** SEC v2 点对点传输层：TCP 直连 + ECDH P-256 / HKDF / AES-256-GCM 加密帧，无中心服务器。 */
final class SecNet {
    static final int PORT = 28443;
    private static final int MAX_JSON = 64 * 1024;
    private static final int MAX_FRAME = 5 * 1024 * 1024 + 128;

    private static final Map<String, Peer> peers = new ConcurrentHashMap<>();
    private static final Set<String> connecting = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    private static volatile boolean running = false;
    private static volatile boolean serverReady = false;
    private static volatile String serverError = "";
    private static ServerSocket serverSocket;
    private static volatile MainActivity appRef;

    private SecNet() {}

    static final class Peer {
        final String contactId;
        final Socket socket;
        final DataInputStream in;
        final DataOutputStream out;
        final SecCore.Session session;
        volatile boolean closed = false;

        Peer(String contactId, Socket socket, DataInputStream in, DataOutputStream out, SecCore.Session session) {
            this.contactId = contactId;
            this.socket = socket;
            this.in = in;
            this.out = out;
            this.session = session;
        }

        void send(String text) throws Exception {
            if (closed || session.isClosed()) throw new IllegalStateException("连接已断开");
            byte[] frame = session.sealText(text);
            synchronized (out) {
                out.writeInt(frame.length);
                out.write(frame);
                out.flush();
            }
        }

        void close() {
            if (closed) return;
            closed = true;
            try { session.destroy(); } catch (Throwable ignored) {}
            try { socket.close(); } catch (Throwable ignored) {}
        }
    }

    static void start(MainActivity app) {
        appRef = app;
        if (running) return;
        running = true;
        serverReady = false;
        serverError = "";
        Thread t = new Thread(() -> {
            try {
                ServerSocket ss = new ServerSocket();
                ss.setReuseAddress(true);
                ss.bind(new InetSocketAddress(PORT));
                serverSocket = ss;
                serverReady = true;
                serverError = "";
                while (running) {
                    Socket s = ss.accept();
                    Thread h = new Thread(() -> handleIncoming(s), "sec-accept");
                    h.setDaemon(true);
                    h.start();
                }
            } catch (Throwable ex) {
                if (running) {
                    serverError = ex.getMessage() == null ? "SEC 端口绑定失败" : ex.getMessage();
                }
                running = false;
                serverReady = false;
            }
        }, "sec-server");
        t.setDaemon(true);
        t.start();
    }

    static boolean isServerReady() { return running && serverReady; }
    static String serverError() { return serverError == null ? "" : serverError; }
    static int serverPort() { return PORT; }

    static void stop() {
        running = false;
        serverReady = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Throwable ignored) {}
        serverSocket = null;
        for (Peer p : peers.values()) p.close();
        peers.clear();
        connecting.clear();
        appRef = null;
    }

    static boolean isConnected(Contact c) {
        Peer p = peers.get(c.id);
        return p != null && !p.closed && !p.session.isClosed();
    }

    private static DataInputStream newIn(Socket s) throws Exception {
        return new DataInputStream(new BufferedInputStream(s.getInputStream()));
    }

    private static DataOutputStream newOut(Socket s) throws Exception {
        return new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
    }

    private static void writeJson(DataOutputStream out, JSONObject o) throws Exception {
        byte[] b = o.toString().getBytes(StandardCharsets.UTF_8);
        if (b.length > MAX_JSON) throw new SecurityException("握手数据过大");
        synchronized (out) {
            out.writeInt(b.length);
            out.write(b);
            out.flush();
        }
    }

    private static JSONObject readJson(DataInputStream in) throws Exception {
        int len = in.readInt();
        if (len <= 4 || len > MAX_JSON) throw new SecurityException("握手长度非法");
        byte[] b = new byte[len];
        in.readFully(b);
        return new JSONObject(new String(b, StandardCharsets.UTF_8));
    }

    private static byte[] hmac(String pairCode, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(pairCode.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static String proof(String pairCode, byte[] nonce) throws Exception {
        return SecCore.hex(hmac(pairCode == null ? "" : pairCode.trim(), nonce), 16);
    }

    private static boolean verifyProof(String pairCode, byte[] nonce, String got) {
        try {
            if (pairCode == null || pairCode.trim().isEmpty() || got == null) return false;
            return MessageDigest.isEqual(proof(pairCode, nonce).getBytes(StandardCharsets.UTF_8), got.getBytes(StandardCharsets.UTF_8));
        } catch (Throwable t) {
            return false;
        }
    }

    private static JSONObject ownHello() throws Exception {
        if (Data.secIdentity == null) throw new SecurityException("本机 SEC 身份不可用");
        JSONObject o = new JSONObject();
        o.put("v", SecCore.PROTOCOL_VERSION);
        o.put("uid", Data.UID);
        o.put("device", Data.DEVICE);
        o.put("pub", Base64.encodeToString(Data.secIdentity.publicEncoded, Base64.NO_WRAP));
        o.put("nonce", Base64.encodeToString(Data.secIdentity.nonce, Base64.NO_WRAP));
        return o;
    }

    private static SecCore.Identity remoteIdentity(JSONObject o) throws Exception {
        byte[] pubBytes = Base64.decode(o.getString("pub"), Base64.DEFAULT);
        byte[] nonce = Base64.decode(o.getString("nonce"), Base64.DEFAULT);
        if (pubBytes.length < 64 || pubBytes.length > 2048 || nonce.length != 32) throw new SecurityException("对方身份参数非法");
        PublicKey pub = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(pubBytes));
        byte[] fp = MessageDigest.getInstance("SHA-256").digest(pubBytes);
        return new SecCore.Identity(null, pub, pubBytes, nonce, SecCore.hex(fp, 16));
    }

    private static void attach(Contact c, Socket s, DataInputStream in, DataOutputStream out, SecCore.Session session, String device) {
        Peer p = new Peer(c.id, s, in, out, session);
        Peer prev = peers.put(c.id, p);
        if (prev != null) prev.close();
        if (device != null && !device.isEmpty()) c.device = device;
        c.connected = true;
        c.status = "direct";
        c.statusText = "SEC 直连";
        MainActivity app = appRef;
        if (app != null) app.runOnUiThread(() -> app.onNetworkStateChanged(c, true));
        Thread r = new Thread(() -> readLoop(c, p), "sec-read");
        r.setDaemon(true);
        r.start();
    }

    private static void readLoop(Contact c, Peer p) {
        try {
            while (running && !p.closed) {
                int len = p.in.readInt();
                if (len <= 0 || len > MAX_FRAME) throw new SecurityException("SEC 帧长度非法");
                byte[] frame = new byte[len];
                p.in.readFully(frame);
                String text = p.session.openText(frame);
                MainActivity app = appRef;
                if (text != null && text.startsWith("\u0001READ:")) {
                    int count;
                    try { count = Integer.parseInt(text.substring(6).trim()); } catch (Throwable t) { count = 0; }
                    final int rc = count;
                    if (app != null && rc > 0) app.runOnUiThread(() -> app.onReadReceipt(c, rc));
                } else if (text != null && text.startsWith("\u0001PRIV")) {
                    if (app != null) app.runOnUiThread(() -> app.onIncomingPrivacy(c));
                } else if (app != null) app.runOnUiThread(() -> app.onIncomingText(c, text));
            }
        } catch (EOFException ignored) {
        } catch (Throwable ignored) {
        } finally {
            detach(c, p);
        }
    }

    private static void detach(Contact c, Peer p) {
        p.close();
        boolean removed = peers.remove(c.id, p);
        if (!removed) return;
        c.connected = false;
        c.status = "wait";
        c.statusText = "待连接";
        MainActivity app = appRef;
        if (app != null) app.runOnUiThread(() -> app.onNetworkStateChanged(c, false));
    }

    private static void handleIncoming(Socket s) {
        try {
            s.setSoTimeout(12000);
            DataInputStream in = newIn(s);
            DataOutputStream out = newOut(s);
            JSONObject hello = readJson(in);
            if (hello.optInt("v", 0) != SecCore.PROTOCOL_VERSION) throw new SecurityException("SEC 协议版本不匹配");
            String uid = hello.optString("uid", "");
            boolean direct = hello.optBoolean("direct", false);
            boolean privacy = hello.optBoolean("privacy", false);
            Contact c = Data.findByRootUid(uid);
            if (c == null) {
                if (!direct) {
                    writeJson(out, new JSONObject().put("ok", false).put("error", "未添加该联系人"));
                    s.close();
                    return;
                }
                String rip = s.getInetAddress() == null ? "" : s.getInetAddress().getHostAddress();
                c = new Contact();
                c.id = Data.newContactId();
                c.name = "直连 " + rip;
                c.initial = "直";
                c.status = "wait";
                c.statusText = "直连握手中";
                c.time = Data.nowTime();
                c.preview = "通过「发送消息」直接发来消息";
                c.ip = rip + ":" + PORT;
                c.device = hello.optString("device", "SEC 直连设备");
                c.root = uid;
                c.peerPair = "";
                c.myPair = Data.PAIR_CODE;
                c.connected = false;
                c.unread = false;
                c.mode = "normal";
                c.avatarColors = new int[]{ 0xFF579CFF, 0xFF2563EB };
                Data.contacts.add(c);
            }
            // 隐私对话是独立的新会话：双方都挂到同一条隐私对话下，普通会话不受影响
            if (privacy) c = Data.ensurePrivacyThread(c);
            // 普通好友核对配对码；直连（发送消息页）走免配对握手，只做 ECDH 与空配对码校验
            String pairCode = direct ? "" : (Data.PAIR_CODE == null ? "" : Data.PAIR_CODE.trim());
            byte[] nonce = Base64.decode(hello.optString("nonce", ""), Base64.DEFAULT);
            boolean proofOk;
            if (direct) {
                String got = hello.optString("proof", "");
                proofOk = got != null && MessageDigest.isEqual(proof("", nonce).getBytes(StandardCharsets.UTF_8), got.getBytes(StandardCharsets.UTF_8));
            } else {
                proofOk = verifyProof(pairCode, nonce, hello.optString("proof", ""));
            }
            if (!proofOk) {
                writeJson(out, new JSONObject().put("ok", false).put("error", "配对码不匹配"));
                s.close();
                return;
            }
            SecCore.Identity remote = remoteIdentity(hello);
            SecCore.Session session = SecCore.handshake(Data.secIdentity, remote, pairCode, false);
            JSONObject reply = ownHello();
            reply.put("ok", true);
            reply.put("proof", proof(pairCode, Data.secIdentity.nonce));
            writeJson(out, reply);
            s.setSoTimeout(0);
            attach(c, s, in, out, session, hello.optString("device", ""));
        } catch (Throwable t) {
            try { s.close(); } catch (Throwable ignored) {}
        }
    }

    static void connectAsync(Contact c, MainActivity app) {
        if (c == null) return;
        if (isConnected(c)) return;
        if (c.ip == null || c.ip.trim().isEmpty()) {
            if (app != null) app.toast("联系人缺少 IP，请重新添加");
            return;
        }
        final boolean direct = c.root == null || c.root.trim().isEmpty()
                || c.peerPair == null || c.peerPair.trim().isEmpty();
        if (!connecting.add(c.id)) return;
        Thread t = new Thread(() -> {
            Socket s = null;
            try {
                String addr = c.ip.trim();
                int port = PORT;
                int idx = addr.lastIndexOf(':');
                if (idx > 0 && idx < addr.length() - 1) {
                    try { port = Integer.parseInt(addr.substring(idx + 1).trim()); } catch (Throwable ignored) {}
                    addr = addr.substring(0, idx).trim();
                }
                s = new Socket();
                s.connect(new InetSocketAddress(addr, port), 6000);
                s.setSoTimeout(12000);
                DataInputStream in = newIn(s);
                DataOutputStream out = newOut(s);
                String pairCode;
                if (direct) pairCode = "";
                else {
                    pairCode = c.peerPair == null ? "" : c.peerPair.trim();
                    if (pairCode.isEmpty()) throw new SecurityException("联系人缺少配对码");
                }
                JSONObject hello = ownHello();
                hello.put("direct", direct);
                hello.put("privacy", c.isPrivacy());
                hello.put("proof", proof(pairCode, Data.secIdentity.nonce));
                writeJson(out, hello);
                JSONObject reply = readJson(in);
                if (!reply.optBoolean("ok", true)) throw new SecurityException(reply.optString("error", "对方拒绝连接"));
                byte[] nonce = Base64.decode(reply.optString("nonce", ""), Base64.DEFAULT);
                String gotProof = reply.optString("proof", "");
                boolean proofOk = direct
                        ? (gotProof != null && MessageDigest.isEqual(proof("", nonce).getBytes(StandardCharsets.UTF_8), gotProof.getBytes(StandardCharsets.UTF_8)))
                        : verifyProof(pairCode, nonce, gotProof);
                if (!proofOk) throw new SecurityException("配对码不匹配");
                if (direct) {
                    String ruid = reply.optString("uid", "");
                    if (ruid.isEmpty()) throw new SecurityException("对方身份缺失");
                    c.root = ruid;
                    c.peerPair = "";
                    c.myPair = Data.PAIR_CODE;
                }
                SecCore.Identity remote = remoteIdentity(reply);
                SecCore.Session session = SecCore.handshake(Data.secIdentity, remote, pairCode, true);
                s.setSoTimeout(0);
                attach(c, s, in, out, session, reply.optString("device", ""));
                if (c.isPrivacy()) {
                    // 强制对方进入同一隐私对话：连接一建立就发 PRIV 控制帧
                    Peer pp = peers.get(c.id);
                    if (pp != null) pp.send("\u0001PRIV");
                }
                flushQueued(c);
            } catch (Throwable ex) {
                try { if (s != null) s.close(); } catch (Throwable ignored) {}
                String msg;
                if (ex instanceof SecurityException) msg = ex.getMessage() == null ? "SEC 握手失败" : ex.getMessage();
                else if (ex instanceof SocketTimeoutException) msg = "连接超时 · 请检查对方 IP 与网络";
                else if (ex instanceof ConnectException) msg = "对方未在线或拒绝连接";
                else msg = "无法连接对方 · 请检查 IP、端口与网络";
                MainActivity a = appRef != null ? appRef : app;
                if (a != null) a.runOnUiThread(() -> a.onNetworkError(c, msg));
            } finally {
                connecting.remove(c.id);
            }
        }, "sec-connect");
        t.setDaemon(true);
        t.start();
    }

    static void sendAsync(Contact c, Msg m) {
        if (c == null || m == null || m.photoFlash || m.recalled || m.expired || m.text == null) return;
        Peer p = peers.get(c.id);
        if (p == null || p.closed || p.session.isClosed()) {
            connectAsync(c, appRef);
            return;
        }
        Thread t = new Thread(() -> {
            try {
                p.send(m.text);
                m.note = null;
                MainActivity app = appRef;
                if (app != null) app.runOnUiThread(() -> app.onMessageSent(c, m));
            } catch (Throwable e) {
                detach(c, p);
                MainActivity app = appRef;
                if (app != null) app.runOnUiThread(() -> app.onNetworkError(c, "发送失败 · 连接已断开"));
            }
        }, "sec-send");
        t.setDaemon(true);
        t.start();
    }

    /** 开启隐私对话后立即建连并通知对方强制进入同一条新会话。 */
    static void sendPrivacyOpen(Contact c) {
        if (c == null || !c.isPrivacy()) return;
        Peer p = peers.get(c.id);
        if (p != null && !p.closed && !p.session.isClosed()) {
            Thread t = new Thread(() -> {
                try { p.send("\u0001PRIV"); } catch (Throwable e) { detach(c, p); connectAsync(c, appRef); }
            }, "sec-priv-open");
            t.setDaemon(true);
            t.start();
        } else {
            connectAsync(c, appRef);
        }
    }

    static void sendReadReceipt(Contact c, int count) {
        if (c == null || count <= 0 || c.isSelf()) return;
        final Peer p = peers.get(c.id);
        if (p == null || p.closed || p.session.isClosed()) return;
        final String ctrl = "\u0001READ:" + count;
        Thread t = new Thread(() -> {
            try { p.send(ctrl); } catch (Throwable ignored) {}
        }, "sec-read-receipt");
        t.setDaemon(true);
        t.start();
    }

    private static void flushQueued(Contact c) {
        Peer p = peers.get(c.id);
        if (p == null || p.closed) return;
        List<Msg> queued = new ArrayList<>();
        synchronized (c.messages) {
            for (Msg m : c.messages) {
                if ("me".equals(m.from) && m.note != null && m.text != null && !m.recalled && !m.expired && !m.photoFlash) queued.add(m);
            }
        }
        boolean changed = false;
        for (Msg m : queued) {
            if (p.closed) break;
            try {
                p.send(m.text);
                m.note = null;
                changed = true;
            } catch (Throwable e) {
                detach(c, p);
                break;
            }
        }
        if (changed) {
            MainActivity app = appRef;
            if (app != null) app.runOnUiThread(() -> app.onQueueFlushed(c));
        }
    }
}
