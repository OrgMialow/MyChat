package org.natity.mychat;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.crypto.KeyAgreement;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * SEC v2 原生密码学内核：
 * - ECDH P-256 临时密钥协商
 * - HKDF-SHA256 双向会话密钥派生
 * - AES-256-GCM 认证加密
 * - 严格单调序列号防重放
 * - 安全码核对、会话销毁与内存清零
 *
 * 本类不依赖 Android API，可在普通 JVM 上运行自测。
 */
final class SecCore {
    static final String VERSION = "2.0.0";
    static final byte PROTOCOL_VERSION = 2;
    static final byte FRAME_TYPE_DATA = 1;
    static final byte[] MAGIC = new byte[]{ 'S', 'C', '2', 'F' };
    static final int HEADER_LEN = 4 + 1 + 1 + 2 + 8 + 12 + 4;
    static final int GCM_TAG_BITS = 128;
    static final int GCM_TAG_BYTES = 16;
    static final int MAX_PLAINTEXT = 4 * 1024 * 1024;
    private static final SecureRandom RNG = new SecureRandom();

    private SecCore() {}

    static final class Identity {
        final PrivateKey privateKey;
        final PublicKey publicKey;
        final byte[] publicEncoded;
        final byte[] nonce;
        final String fingerprint;

        Identity(PrivateKey privateKey, PublicKey publicKey, byte[] publicEncoded, byte[] nonce, String fingerprint) {
            this.privateKey = privateKey;
            this.publicKey = publicKey;
            this.publicEncoded = publicEncoded;
            this.nonce = nonce;
            this.fingerprint = fingerprint;
        }
    }

    static final class Session {
        private byte[] sendKey;
        private byte[] recvKey;
        private long sendSeq;
        private long recvSeq;
        private boolean closed;
        final String safetyCode;
        final String keyId;

        Session(byte[] sendKey, byte[] recvKey, String safetyCode, String keyId) {
            this.sendKey = sendKey;
            this.recvKey = recvKey;
            this.safetyCode = safetyCode;
            this.keyId = keyId;
        }

        synchronized boolean isClosed() { return closed; }
        synchronized long sendSeq() { return sendSeq; }
        synchronized long recvSeq() { return recvSeq; }

        synchronized byte[] seal(byte[] plaintext) throws Exception {
            if (closed) throw new IllegalStateException("SEC 会话已销毁");
            if (plaintext == null) plaintext = new byte[0];
            if (plaintext.length > MAX_PLAINTEXT) throw new IllegalArgumentException("明文超过单帧上限");
            long seq = sendSeq;
            byte[] nonce = new byte[12];
            RNG.nextBytes(nonce);
            int ctLen = plaintext.length + GCM_TAG_BYTES;
            ByteBuffer hb = ByteBuffer.allocate(HEADER_LEN);
            hb.put(MAGIC);
            hb.put(PROTOCOL_VERSION);
            hb.put(FRAME_TYPE_DATA);
            hb.putShort((short) 0);
            hb.putLong(seq);
            hb.put(nonce);
            hb.putInt(ctLen);
            byte[] header = hb.array();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(sendKey, "AES"), new GCMParameterSpec(GCM_TAG_BITS, nonce));
            cipher.updateAAD(header);
            byte[] ct = cipher.doFinal(plaintext);
            if (ct.length != ctLen) throw new IllegalStateException("GCM 密文长度异常");
            byte[] frame = new byte[HEADER_LEN + ctLen];
            System.arraycopy(header, 0, frame, 0, HEADER_LEN);
            System.arraycopy(ct, 0, frame, HEADER_LEN, ctLen);
            sendSeq = seq + 1;
            return frame;
        }

        synchronized byte[] open(byte[] frame) throws Exception {
            if (closed) throw new IllegalStateException("SEC 会话已销毁");
            if (frame == null || frame.length < HEADER_LEN + GCM_TAG_BYTES) throw new SecurityException("SEC 帧长度非法");
            if (frame.length > HEADER_LEN + MAX_PLAINTEXT + GCM_TAG_BYTES) throw new SecurityException("SEC 帧过大");
            ByteBuffer bb = ByteBuffer.wrap(frame);
            byte[] magic = new byte[4];
            bb.get(magic);
            if (!Arrays.equals(MAGIC, magic)) throw new SecurityException("SEC 魔数不匹配");
            byte ver = bb.get();
            byte type = bb.get();
            bb.getShort();
            long seq = bb.getLong();
            byte[] nonce = new byte[12];
            bb.get(nonce);
            int ctLen = bb.getInt();
            if (ver != PROTOCOL_VERSION) throw new SecurityException("SEC 协议版本不支持");
            if (type != FRAME_TYPE_DATA) throw new SecurityException("SEC 帧类型不支持");
            if (ctLen < GCM_TAG_BYTES || ctLen != frame.length - HEADER_LEN) throw new SecurityException("SEC 密文长度异常");
            if (seq < recvSeq) throw new SecurityException("SEC 防重放：已拒绝重复或过期序列号");
            if (seq > recvSeq) throw new SecurityException("SEC 序列号不连续：已拒绝乱序帧");
            byte[] header = Arrays.copyOf(frame, HEADER_LEN);
            byte[] ct = Arrays.copyOfRange(frame, HEADER_LEN, frame.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(recvKey, "AES"), new GCMParameterSpec(GCM_TAG_BITS, nonce));
            cipher.updateAAD(header);
            byte[] pt = cipher.doFinal(ct);
            recvSeq = seq + 1;
            return pt;
        }

        synchronized byte[] sealText(String text) throws Exception {
            return seal(text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8));
        }

        synchronized String openText(byte[] frame) throws Exception {
            return new String(open(frame), StandardCharsets.UTF_8);
        }

        synchronized void destroy() {
            if (closed) return;
            closed = true;
            if (sendKey != null) Arrays.fill(sendKey, (byte) 0);
            if (recvKey != null) Arrays.fill(recvKey, (byte) 0);
            sendKey = null;
            recvKey = null;
        }
    }

    static Identity generateIdentity() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
        gen.initialize(new ECGenParameterSpec("secp256r1"), RNG);
        KeyPair kp = gen.generateKeyPair();
        byte[] pub = kp.getPublic().getEncoded();
        byte[] nonce = new byte[32];
        RNG.nextBytes(nonce);
        byte[] fp = MessageDigest.getInstance("SHA-256").digest(pub);
        return new Identity(kp.getPrivate(), kp.getPublic(), pub, nonce, hex(fp, 16));
    }

    static Session handshake(Identity local, Identity remote, String pairCode, boolean initiator) throws Exception {
        if (local == null || remote == null) throw new IllegalArgumentException("身份不能为空");
        if (pairCode == null || pairCode.trim().isEmpty()) throw new SecurityException("缺少配对码");
        KeyAgreement ka = KeyAgreement.getInstance("ECDH");
        ka.init(local.privateKey);
        ka.doPhase(remote.publicKey, true);
        byte[] shared = ka.generateSecret();

        byte[] firstPub = compareBytes(local.publicEncoded, remote.publicEncoded) <= 0 ? local.publicEncoded : remote.publicEncoded;
        byte[] secondPub = firstPub == local.publicEncoded ? remote.publicEncoded : local.publicEncoded;
        byte[] firstNonce = compareBytes(local.nonce, remote.nonce) <= 0 ? local.nonce : remote.nonce;
        byte[] secondNonce = firstNonce == local.nonce ? remote.nonce : local.nonce;
        ByteArrayOutputStream tb = new ByteArrayOutputStream();
        tb.write(firstPub); tb.write(secondPub); tb.write(firstNonce); tb.write(secondNonce);
        tb.write(pairCode.getBytes(StandardCharsets.UTF_8));
        tb.write("SEC-v2-handshake".getBytes(StandardCharsets.UTF_8));
        byte[] transcript = MessageDigest.getInstance("SHA-256").digest(tb.toByteArray());

        byte[] prk = hmacSha256(transcript, shared);
        byte[] i2r = hkdfExpand(prk, "SEC2 initiator->responder", 32);
        byte[] r2i = hkdfExpand(prk, "SEC2 responder->initiator", 32);
        byte[] transcriptHash = MessageDigest.getInstance("SHA-256").digest(concat(transcript, shared));
        String safety = safetyCode(transcriptHash);
        String keyId = hex(MessageDigest.getInstance("SHA-256").digest(concat(prk, transcript)), 8);
        Arrays.fill(shared, (byte) 0);
        Arrays.fill(prk, (byte) 0);
        if (initiator) return new Session(i2r, r2i, safety, keyId);
        return new Session(r2i, i2r, safety, keyId);
    }

    private static String safetyCode(byte[] hash) {
        int n = (((hash[0] & 0xff) << 16) | ((hash[1] & 0xff) << 8) | (hash[2] & 0xff)) % 1000000;
        String s = String.format(Locale.US, "%06d", n);
        return s.substring(0, 3) + " " + s.substring(3);
    }

    private static byte[] hmacSha256(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] hkdfExpand(byte[] prk, String label, int len) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(prk, "HmacSHA256"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] prev = new byte[0];
        int counter = 1;
        byte[] labelBytes = label.getBytes(StandardCharsets.UTF_8);
        while (out.size() < len) {
            mac.reset();
            mac.update(prev);
            mac.update(labelBytes);
            mac.update((byte) counter++);
            prev = mac.doFinal();
            out.write(prev);
        }
        return Arrays.copyOf(out.toByteArray(), len);
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] r = new byte[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    private static int compareBytes(byte[] a, byte[] b) {
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = a[i] & 0xff, y = b[i] & 0xff;
            if (x != y) return x - y;
        }
        return a.length - b.length;
    }

    static String hex(byte[] data, int bytes) {
        StringBuilder sb = new StringBuilder();
        int n = Math.min(bytes, data.length);
        for (int i = 0; i < n; i++) sb.append(String.format(Locale.US, "%02X", data[i] & 0xff));
        return sb.toString();
    }

    static final class SelfTestResult {
        public final boolean ok;
        public final int passed;
        public final int total;
        public final long elapsedMs;
        public final String safetyCode;
        public final String[] checks;
        public final boolean[] checkOk;
        public final String keyId;

        SelfTestResult(boolean ok, int passed, int total, long elapsedMs, String safetyCode, String keyId, String[] checks, boolean[] checkOk) {
            this.ok = ok; this.passed = passed; this.total = total; this.elapsedMs = elapsedMs;
            this.safetyCode = safetyCode; this.keyId = keyId; this.checks = checks; this.checkOk = checkOk;
        }
    }

    static SelfTestResult selfTest() {
        long t0 = System.nanoTime();
        String[] names = new String[]{
                "临时身份 · ECDH P-256",
                "握手派生 · 安全码双方一致",
                "双向收发 · AES-256-GCM",
                "篡改检测 · GCM 认证失败",
                "防重放 · 旧序列号被拒绝",
                "错误密钥 · 无法解密",
                "会话销毁 · 拒绝继续通信"
        };
        boolean[] ok = new boolean[names.length];
        String safety = "-";
        String keyId = "-";
        try {
            Identity alice = generateIdentity();
            Identity bob = generateIdentity();
            ok[0] = alice.fingerprint.length() == 32 && bob.fingerprint.length() == 32 && !alice.fingerprint.equals(bob.fingerprint);

            Session a = handshake(alice, bob, "AX9K", true);
            Session b = handshake(bob, alice, "AX9K", false);
            safety = a.safetyCode;
            keyId = a.keyId;
            ok[1] = a.safetyCode.equals(b.safetyCode) && a.keyId.equals(b.keyId) && safety.matches("\\d{3} \\d{3}");

            byte[] f1 = a.sealText("SEC v2 你好，Bob");
            String p1 = b.openText(f1);
            byte[] f2 = b.sealText("SEC v2 收到，Alice");
            String p2 = a.openText(f2);
            ok[2] = "SEC v2 你好，Bob".equals(p1) && "SEC v2 收到，Alice".equals(p2) && b.sendSeq() == 1 && a.sendSeq() == 1;

            byte[] f3 = a.sealText("tamper-check");
            byte[] tampered = f3.clone();
            tampered[tampered.length - 1] ^= 0x5A;
            boolean tamperRejected = false;
            try { b.open(tampered); } catch (Exception e) { tamperRejected = true; }
            String p3 = b.openText(f3);
            ok[3] = tamperRejected && "tamper-check".equals(p3) && b.recvSeq() == 2;

            boolean replayRejected = false;
            try { b.open(f3); } catch (Exception e) { replayRejected = true; }
            ok[4] = replayRejected;

            Identity charlie = generateIdentity();
            Session a2 = handshake(alice, bob, "AX9K", true);
            Session c2 = handshake(alice, charlie, "AX9K", true);
            byte[] wrong = c2.sealText("wrong-key");
            boolean wrongRejected = false;
            try { a2.open(wrong); } catch (Exception e) { wrongRejected = true; }
            ok[5] = wrongRejected;

            a2.destroy();
            boolean closedRejected = false;
            try { a2.sealText("after-destroy"); } catch (IllegalStateException e) { closedRejected = a2.isClosed(); }
            ok[6] = closedRejected;

            a.destroy(); b.destroy(); c2.destroy();
        } catch (Throwable t) {
            // 失败项保留 false，由上层展示
        }
        int passed = 0;
        for (boolean x : ok) if (x) passed++;
        long ms = Math.max(0, (System.nanoTime() - t0) / 1000000L);
        return new SelfTestResult(passed == names.length, passed, names.length, ms, safety, keyId, names, ok);
    }
}