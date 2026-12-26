package org.natity.mychat;

import android.graphics.Bitmap;
import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Data {
    public static final String VERSION = "5.2.3";
    public static final String PACKAGE = "org.natity.mychat";
    public static String UID = "----";       // 256 位（64 位十六进制）
    public static String CID = "----";       // 由 UID 计算：SHA-256(UID) 前 64 位
    public static String DEVICE_NAME = (Build.MODEL == null || Build.MODEL.trim().isEmpty()) ? "我的设备" : Build.MODEL.trim();
    public static String DEVICE = DEVICE_NAME + " · Android " + Build.VERSION.RELEASE;
    public static final String SELF_ID = "self";
    public static String MY_IP = "未连接网络";
    public static String PUBLIC_IP = "";
    public static String PAIR_CODE = "";
    public static String PHONE = "";

    public static final List<Contact> contacts = new ArrayList<>();
    public static final ChatBg[] BGS = new ChatBg[]{
            new ChatBg(0, "纯黑"),
            new ChatBg(1, "深蓝"),
            new ChatBg(2, "极光"),
            new ChatBg(3, "细网格"),
            new ChatBg(4, "点阵")
    };

    // 会话、消息、闪照与自定义背景仅保存在当前进程内存；仅登录态由 LoginStore 以 AES-256-GCM 加密保险箱写入私有文件。
    public static int chatBg = 0;              // 0-4 预设，5 自定义图片
    public static Bitmap customBg = null;      // 仅内存，退出即回收
    public static boolean antiScreenshot = true;
    public static boolean wipeOnExit = true;
    public static boolean antiFraud = true;   // 本地防诈骗保护
    public static int flashSeconds = 0;       // 0 普通消息；>0 闪消息默认消失秒数
    public static SecCore.Identity secIdentity = null;      // 仅内存的临时 P-256 身份
    public static SecCore.SelfTestResult secSelfTest = null; // SEC v2 内核自测结果
    public static final boolean SECURITY_MODE = true;   // 安全模式强制开启
    public static final boolean DOUBLE_RECALL = true;   // 双撤回始终开启

    private static boolean inited = false;

    public static void init() {
        if (inited) return;
        inited = true;
        initSecKernel();
        setupIdentity();
        ensureSelfContact();
        // 正式版不预置任何演示联系人或消息；默认只保留“自己”这台设备，其他联系人由用户添加。
    }

    /** 默认会话里的“自己”：名称就是本机设备名称，仅保存在本机内存。 */
    public static Contact ensureSelfContact() {
        for (Contact c : contacts) if (SELF_ID.equals(c.id)) { c.name = DEVICE_NAME; c.self = true; return c; }
        Contact me = new Contact();
        me.id = SELF_ID;
        me.self = true;
        me.name = DEVICE_NAME;
        me.initial = DEVICE_NAME.substring(0, 1).toUpperCase(Locale.US);
        me.status = "direct";
        me.statusText = "本机在线";
        me.time = nowTime();
        me.preview = "本机设备 · 仅保存在此设备内存";
        me.ip = MY_IP;
        me.device = DEVICE;
        me.root = UID;
        me.myPair = PAIR_CODE;
        me.peerPair = "";
        me.connected = true;
        me.unread = false;
        me.mode = "normal";
        me.avatarColors = new int[]{ 0xFF7D8EA8, 0xFF3F4C60 };
        contacts.add(0, me);
        return me;
    }

    private static void setupIdentity() {
        UID = randomHex(8).toUpperCase(Locale.US);
        CID = cidFromUid(UID);
        String pc = randomHex(4);
        PAIR_CODE = (pc.substring(0, 4) + "-" + pc.substring(4, 8)).toUpperCase(Locale.US);
        String ip = localIpv4();
        MY_IP = ip == null ? "未连接网络" : ip + ":28443";
    }

    /** 从加密登录保险箱恢复本机身份（UID / CID / 配对码），保证二次启动不换身份、不用二次登录。 */
    public static void applyIdentity(String uid, String cid, String pair) {
        if (uid != null && !uid.trim().isEmpty()) UID = uid.trim();
        if (cid != null && !cid.trim().isEmpty()) CID = cid.trim();
        else CID = cidFromUid(UID);
        if (pair != null && !pair.trim().isEmpty()) PAIR_CODE = pair.trim();
        Contact me = ensureSelfContact();
        me.root = UID;
        me.myPair = PAIR_CODE;
    }

    /** 新的短 UID 纯信息串：MC2|UID|CID|PAIR|IP|IF|PHONE，仅用 UID 即可扫码或粘贴加好友。 */
    public static String uidString(String ip, String port, String phone) {
        String addr = ip == null ? "" : ip.trim();
        String p = port == null || port.trim().isEmpty() ? "28443" : port.trim();
        return "MC2|" + UID + "|" + CID + "|" + PAIR_CODE + "|" + addr + "|" + p + "|" + (phone == null ? "" : phone.trim());
    }

    public static String uidString() {
        String ip = MY_IP == null ? "" : MY_IP;
        String host = ip, port = "28443";
        int cut = ip.lastIndexOf(':');
        if (cut > 0 && !ip.startsWith("未连接")) { host = ip.substring(0, cut); port = ip.substring(cut + 1); }
        return uidString(host, port, PHONE);
    }

    /** 旧版长 UID 迁移为新的短 UID（保留手机号等登录信息，重新生成 16 位 UID / CID 种子 / 配对码）。 */
    public static void regenerateShortIdentity() {
        UID = randomHex(8).toUpperCase(Locale.US);
        CID = cidFromUid(UID);
        String pc = randomHex(4);
        PAIR_CODE = (pc.substring(0, 4) + "-" + pc.substring(4, 8)).toUpperCase(Locale.US);
        Contact me = ensureSelfContact();
        me.root = UID;
        me.myPair = PAIR_CODE;
    }

    /** CID 种子由短 UID 计算：SHA-256(UID) 前 8 字节（16 位十六进制），不公开传输，用于 SPX 密钥派生。 */
    public static String cidFromUid(String uid) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(uid.getBytes(StandardCharsets.UTF_8));
            return SecCore.hex(h, 8).toUpperCase(Locale.US);
        } catch (Throwable t) {
            return "----------------";
        }
    }

    /** 将 64 位 UID 按 4 位分组，便于在身份证页面阅读。 */
    public static String formatUid(String uid) {
        if (uid == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < uid.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(uid.charAt(i));
        }
        return sb.toString();
    }

    /** 后台线程调用：通过 HTTPS 获取当前公网 IP，失败返回 null。 */
    public static String fetchPublicIp() {
        String[] urls = new String[]{
                "https://ipv4.icanhazip.com",
                "https://ipinfo.io/ip",
                "https://api.ip.sb/ip",
                "https://myip.ipip.net"
        };
        for (String u : urls) {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(u).openConnection();
                conn.setConnectTimeout(2500);
                conn.setReadTimeout(2500);
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "MyChat/" + VERSION);
                conn.setRequestProperty("Accept", "text/plain, */*");
                if (conn.getResponseCode() != 200) continue;
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null && sb.length() < 400) sb.append(line).append(' ');
                }
                String ip = extractIpv4(sb.toString());
                if (ip != null && !ip.startsWith("0.")) return ip;
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    private static String extractIpv4(String raw) {
        if (raw == null) return null;
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)")
                    .matcher(raw);
            if (m.find()) return m.group(0);
        } catch (Throwable ignored) { }
        return null;
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        return SecCore.hex(b, bytes);
    }

    private static String localIpv4() {
        try {
            java.util.Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            String fallback = null;
            while (nis != null && nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                java.util.Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        if (addr.isSiteLocalAddress()) return addr.getHostAddress();
                        if (fallback == null) fallback = addr.getHostAddress();
                    }
                }
            }
            return fallback;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 隐私对话强制双方进入：同一对联系人只有一条独立的隐私会话，开启时新建而不是改写普通会话。 */
    public static Contact normalPeer(Contact c) {
        if (c != null && c.isPrivacy() && c.privacyOf != null) {
            Contact b = find(c.privacyOf);
            if (b != null) return b;
        }
        return c;
    }

    public static Contact privacyThreadFor(Contact peer) {
        Contact base = normalPeer(peer);
        if (base == null) return null;
        for (Contact c : contacts) {
            if (c.isPrivacy() && base.id.equals(c.privacyOf)) return c;
        }
        return null;
    }

    public static Contact ensurePrivacyThread(Contact peer) {
        Contact base = normalPeer(peer);
        if (base == null) return null;
        Contact p = privacyThreadFor(base);
        if (p == null) {
            p = new Contact();
            p.id = "p_" + base.id;
            p.privacyOf = base.id;
            p.mode = "privacy";
            p.name = base.name;
            p.initial = base.initial;
            p.status = "wait";
            p.statusText = "隐私对话 · 待 SEC 握手";
            p.time = nowTime();
            p.preview = "独立隐私对话 · 双方强制进入";
            p.device = base.device;
            p.avatarColors = base.avatarColors;
            p.connected = false;
            p.unread = false;
            int at = contacts.indexOf(base);
            contacts.add(at >= 0 ? at + 1 : contacts.size(), p);
        }
        p.ip = base.ip;
        p.root = base.root;
        p.myPair = base.myPair;
        p.peerPair = base.peerPair;
        if (base.avatarColors != null) p.avatarColors = base.avatarColors;
        if (base.name != null && !base.name.trim().isEmpty()) { p.name = base.name; p.initial = base.initial; }
        return p;
    }

    public static Contact findByRootUid(String uid) {
        if (uid == null) return null;
        for (Contact c : contacts) if (uid.equalsIgnoreCase(c.root)) return c;
        return null;
    }

    public static String newContactId() {
        return "c" + Long.toHexString(System.currentTimeMillis());
    }

    public static Contact find(String id) {
        for (Contact c : contacts) if (c.id.equals(id)) return c;
        return null;
    }

    public static String nowTime() {
        return new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
    }

    /** 初始化 SEC v2 密码学内核：生成本机临时身份并跑完整回环自测。 */
    public static void initSecKernel() {
        try {
            if (secIdentity == null) secIdentity = SecCore.generateIdentity();
        } catch (Throwable t) {
            secIdentity = null;
        }
        secSelfTest = SecCore.selfTest();
    }

    /** 擦除已到期的闪消息正文，返回本次消失的条数。 */
    public static int expireFlashes(long now) {
        int count = 0;
        for (Contact c : contacts) {
            for (Msg m : c.messages) {
                if (!m.photoFlash && m.flashSeconds > 0 && !m.recalled && !m.expired && m.expiresAt > 0 && now >= m.expiresAt) {
                    m.expired = true;
                    m.expiresAt = 0;
                    m.text = null;
                    m.note = null;
                    if (m.voice != null) { m.voice = null; m.voiceDestroyed = true; }
                    if (m.fileName != null) { m.fileName = null; m.fileDestroyed = true; }
                    count++;
                }
            }
        }
        return count;
    }

    public static int activeFlashCount() {
        int count = 0;
        for (Contact c : contacts) {
            for (Msg m : c.messages) {
                if (m.flashSeconds > 0 && !m.recalled && !m.expired && m.expiresAt > 0) count++;
            }
        }
        return count;
    }

    public static void wipeSensitive() {
        for (Contact c : contacts) {
            for (Msg m : c.messages) {
                m.text = null; m.note = null; m.expiresAt = 0;
                m.voice = null; m.fileName = null;
                if (m.photo != null && !m.photo.isRecycled()) m.photo.recycle();
                m.photo = null;
            }
            c.messages.clear();
        }
        if (customBg != null && !customBg.isRecycled()) customBg.recycle();
        customBg = null;
        chatBg = 0;
    }
}
