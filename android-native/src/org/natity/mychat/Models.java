package org.natity.mychat;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.List;

class Msg {
    public String from;      // "me" or "them"
    public String text;
    public String time;
    public String note;      // queued SEC handshake note
    public boolean recalled;
    public boolean expired;
    public int flashSeconds;   // 0 = 普通消息；>0 = 闪消息，倒计时秒数
    public long expiresAt;     // 闪消息过期时间（毫秒时间戳）
    public Bitmap photo;       // 闪照：仅当前进程内存保存的 Bitmap
    public boolean photoFlash; // true = 闪照（QQ 风格：仅可查看一次，到时销毁）
    public boolean viewed;     // 闪照是否已打开查看
    public boolean photoDestroyed; // 闪照已销毁，不可再次查看
    public boolean flashRevealed;   // 闪消息 / 闪文件 / 闪语音：点击查看后才开始倒计时
    public String fileName;         // 文件消息：文件名（仅内存）
    public long fileSize;           // 文件消息：大小
    public boolean fileFlash;       // 闪文件
    public boolean fileDestroyed;   // 闪文件已销毁
    public byte[] voice;            // 语音消息：音频字节（仅内存）
    public int voiceSeconds;        // 语音时长（秒）
    public boolean voiceFlash;      // 闪语音
    public boolean voiceDestroyed;  // 闪语音已销毁
    public String voiceExt;         // 语音文件扩展名
    public boolean read;            // 我发出的消息：对方是否已读
    public Msg(String from, String text, String time) { this(from, text, time, null); }
    public Msg(String from, String text, String time, String note) {
        this.from = from; this.text = text; this.time = time; this.note = note;
    }
}

class Contact {
    public String id, name, initial, status, statusText, time, preview, ip, device, root, myPair, peerPair;
    public int[] avatarColors; // start, end
    public boolean connected, unread, self;
    public String mode = "normal"; // privacy = 隐私聊天（独立会话）；normal = 正常聊天
    public String privacyOf;       // 隐私对话：对应的正常会话 id
    public List<Msg> messages = new ArrayList<>();

    public boolean isPrivacy() { return "privacy".equals(mode); }
    public boolean isSelf() { return self || Data.SELF_ID.equals(id); }
    public String modeText() { return isPrivacy() ? "隐私聊天" : "正常聊天"; }
    public String lastPreview() {
        if (messages.isEmpty()) return preview == null ? "还没有消息" : preview;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Msg m = messages.get(i);
            if (m.expired) return "一条闪消息已自动消失";
            if (m.recalled) return "你撤回了一条消息 · 双撤回";
            if (m.photoFlash) return m.photoDestroyed ? "闪照已销毁 · 不可再次查看" : "闪照 · 点击查看一次";
            if (m.photo != null && !m.photoFlash) return "照片";
            if (m.voice != null || m.voiceDestroyed) return m.voiceDestroyed ? "闪语音已销毁" : (m.voiceFlash ? "闪语音 · 点击收听一次" : ("语音 · " + m.voiceSeconds + " 秒"));
            if (m.fileName != null || m.fileDestroyed) {
                if (m.fileDestroyed) return "闪文件已销毁";
                if (m.fileFlash && !m.flashRevealed) return "闪文件 · 点击查看";
                return "文件：" + m.fileName;
            }
            if (m.flashSeconds > 0 && !m.flashRevealed) return "闪消息 · 点击查看";
            if (m.flashSeconds > 0 && m.text != null) return "闪消息 · 即将自动消失";
            String t = m.text == null ? "" : m.text;
            if (m.note != null) return t;
            return t;
        }
        return "还没有消息";
    }
    public String lastTime() {
        if (messages.isEmpty()) return time;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Msg m = messages.get(i);
            if (!m.recalled && !m.expired && m.time != null) return m.time;
        }
        return time;
    }
    public String latestText() {
        if (messages.isEmpty()) return "";
        for (int i = messages.size() - 1; i >= 0; i--) {
            Msg m = messages.get(i);
            // 闪消息内容不进入首页搜索索引，避免残留可检索文本
            if (!m.recalled && !m.expired && !m.photoFlash && m.photo == null && m.voice == null && m.fileName == null && m.flashSeconds <= 0 && m.text != null) return m.text;
        }
        return "";
    }
}

class ChatBg {
    public final int mode;
    public final String name;
    ChatBg(int mode, String name) { this.mode = mode; this.name = name; }
}
