package org.natity.mychat;

import android.content.Context;
import android.provider.Settings;
import android.util.Base64;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 登录态持久化保险箱（超级加密版）。
 * 登录成功后把 UID / CID / 配对码 / 登录地址 / 接口 / 手机号写入应用私有目录 mc_vault.dat。
 * 文件本身是一份带随机“文种子”的保险箱：
 *   - 随机 256 位文种子（SEED，十六进制文本）与随机盐（SALT）、随机 IV
 *   - PBKDF2-HMAC-SHA256（30000 轮）+ 本机 ANDROID_ID 派生 AES-256 密钥
 *   - AES-256-GCM 认证加密，附加数据绑定包名与本机指纹
 *   - 入口另附 SHA-256 完整性校验，篡改、换机、删除文种子都会直接失效并回到登录页
 * 退出登录会立即删除保险箱，下次启动回到登录页。
 */
public class LoginStore {
    private static final String FILE_NAME = "mc_vault.dat";
    private static final String HEADER = "MCVAULT1";
    private static final int ITERATIONS = 30000;
    private static final int GCM_TAG_BITS = 128;

    public static class Session {
        public String uid = "";
        public String cid = "";
        public String pair = "";
        public String ip = "";
        public String port = "28443";
        public String phone = "";
    }

    public static boolean save(Context ctx, String uid, String cid, String pair, String ip, String port, String phone) {
        try {
            byte[] seed = new byte[32];
            byte[] salt = new byte[16];
            byte[] iv = new byte[12];
            SecureRandom rnd = new SecureRandom();
            rnd.nextBytes(seed);
            rnd.nextBytes(salt);
            rnd.nextBytes(iv);
            String seedHex = hex(seed);
            String saltHex = hex(salt);
            String ivHex = hex(iv);

            String payload = "UID=" + nz(uid) + "\n"
                    + "CID=" + nz(cid) + "\n"
                    + "PAIR=" + nz(pair) + "\n"
                    + "IP=" + nz(ip) + "\n"
                    + "PORT=" + nz(port) + "\n"
                    + "PHONE=" + nz(phone) + "\n"
                    + "TS=" + System.currentTimeMillis();
            byte[] key = deriveKey(seed, salt, ctx);
            byte[] ct = encryptGcm(payload.getBytes(StandardCharsets.UTF_8), key, iv, aad(ctx));
            java.util.Arrays.fill(key, (byte) 0);

            String ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP);
            String sha = sha256Hex(seedHex + "|" + saltHex + "|" + ivHex + "|" + ctB64);
            String file = HEADER + "\n"
                    + "ALG=AES-256-GCM+PBKDF2-HMAC-SHA256+" + ITERATIONS + "\n"
                    + "SEED=" + seedHex + "\n"
                    + "SALT=" + saltHex + "\n"
                    + "IV=" + ivHex + "\n"
                    + "SHA=" + sha + "\n"
                    + "CT=" + ctB64 + "\n";
            File out = new File(ctx.getFilesDir(), FILE_NAME);
            File tmp = new File(ctx.getFilesDir(), FILE_NAME + ".tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            try {
                fos.write(file.getBytes(StandardCharsets.UTF_8));
                fos.flush();
                fos.getFD().sync();
            } finally {
                fos.close();
            }
            if (out.exists()) out.delete();
            return tmp.renameTo(out);
        } catch (Throwable t) {
            return false;
        }
    }

    public static Session load(Context ctx) {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        if (!f.exists() || f.length() == 0 || f.length() > 64 * 1024) return null;
        try {
            byte[] raw = new byte[(int) f.length()];
            FileInputStream fis = new FileInputStream(f);
            try {
                int off = 0, r;
                while (off < raw.length && (r = fis.read(raw, off, raw.length - off)) > 0) off += r;
                if (off != raw.length) return null;
            } finally {
                fis.close();
            }
            String[] lines = new String(raw, StandardCharsets.UTF_8).split("\n");
            if (lines.length < 7 || !HEADER.equals(lines[0].trim())) return null;
            String seedHex = "", saltHex = "", ivHex = "", sha = "", ctB64 = "";
            for (String line : lines) {
                if (line.startsWith("SEED=")) seedHex = line.substring(5).trim();
                else if (line.startsWith("SALT=")) saltHex = line.substring(5).trim();
                else if (line.startsWith("IV=")) ivHex = line.substring(3).trim();
                else if (line.startsWith("SHA=")) sha = line.substring(4).trim();
                else if (line.startsWith("CT=")) ctB64 = line.substring(3).trim();
            }
            if (seedHex.length() != 64 || saltHex.length() != 32 || ivHex.length() != 24 || sha.length() != 64 || ctB64.isEmpty()) {
                clear(ctx);
                return null;
            }
            String mine = sha256Hex(seedHex + "|" + saltHex + "|" + ivHex + "|" + ctB64);
            if (!MessageDigest.isEqual(mine.getBytes(StandardCharsets.UTF_8), sha.getBytes(StandardCharsets.UTF_8))) {
                clear(ctx);
                return null;
            }
            byte[] seed = unhex(seedHex);
            byte[] salt = unhex(saltHex);
            byte[] iv = unhex(ivHex);
            byte[] ct = Base64.decode(ctB64, Base64.NO_WRAP);
            byte[] key = deriveKey(seed, salt, ctx);
            byte[] plain = decryptGcm(ct, key, iv, aad(ctx));
            java.util.Arrays.fill(key, (byte) 0);
            if (plain == null) { clear(ctx); return null; }

            Session s = new Session();
            for (String line : new String(plain, StandardCharsets.UTF_8).split("\n")) {
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = line.substring(0, eq), v = line.substring(eq + 1).trim();
                if ("UID".equals(k)) s.uid = v;
                else if ("CID".equals(k)) s.cid = v;
                else if ("PAIR".equals(k)) s.pair = v;
                else if ("IP".equals(k)) s.ip = v;
                else if ("PORT".equals(k)) s.port = v;
                else if ("PHONE".equals(k)) s.phone = v;
            }
            if (s.uid.length() < 8 || !s.uid.matches("[0-9A-Fa-f]+")) { clear(ctx); return null; }
            if (s.cid.isEmpty()) s.cid = Data.cidFromUid(s.uid);
            if (s.pair.isEmpty()) { clear(ctx); return null; }
            if (s.port.isEmpty()) s.port = "28443";
            return s;
        } catch (Throwable t) {
            clear(ctx);
            return null;
        }
    }

    public static void clear(Context ctx) {
        try {
            File f = new File(ctx.getFilesDir(), FILE_NAME);
            if (f.exists()) f.delete();
            File tmp = new File(ctx.getFilesDir(), FILE_NAME + ".tmp");
            if (tmp.exists()) tmp.delete();
        } catch (Throwable ignored) {}
    }

    public static boolean hasVault(Context ctx) {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        return f.exists() && f.length() > 0;
    }

    private static byte[] aad(Context ctx) {
        return ("org.natity.mychat|" + deviceId(ctx)).getBytes(StandardCharsets.UTF_8);
    }

    private static String deviceId(Context ctx) {
        try {
            String id = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (id != null && !id.trim().isEmpty()) return id.trim();
        } catch (Throwable ignored) {}
        return BuildFallback.fingerprint();
    }

    private static final class BuildFallback {
        static String fingerprint() {
            return "dev-" + android.os.Build.MODEL + "-" + android.os.Build.BRAND;
        }
    }

    private static byte[] deriveKey(byte[] seed, byte[] salt, Context ctx) throws Exception {
        byte[] device = deviceId(ctx).getBytes(StandardCharsets.UTF_8);
        byte[] fullSalt = new byte[salt.length + device.length];
        System.arraycopy(salt, 0, fullSalt, 0, salt.length);
        System.arraycopy(device, 0, fullSalt, salt.length, device.length);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(seed, "HmacSHA256"));
        byte[] block = new byte[fullSalt.length + 4];
        System.arraycopy(fullSalt, 0, block, 0, fullSalt.length);
        block[fullSalt.length] = 0; block[fullSalt.length + 1] = 0;
        block[fullSalt.length + 2] = 0; block[fullSalt.length + 3] = 1;
        byte[] u = mac.doFinal(block);
        byte[] t = u.clone();
        for (int i = 1; i < ITERATIONS; i++) {
            u = mac.doFinal(u);
            for (int j = 0; j < t.length; j++) t[j] ^= u[j];
        }
        return t;
    }

    private static byte[] encryptGcm(byte[] plain, byte[] key, byte[] iv, byte[] aad) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        c.updateAAD(aad);
        return c.doFinal(plain);
    }

    private static byte[] decryptGcm(byte[] ct, byte[] key, byte[] iv, byte[] aad) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            c.updateAAD(aad);
            return c.doFinal(ct);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.replace("\n", "").replace("\r", "").trim();
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x & 0xFF));
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static String sha256Hex(String s) throws Exception {
        byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        return hex(h);
    }
}