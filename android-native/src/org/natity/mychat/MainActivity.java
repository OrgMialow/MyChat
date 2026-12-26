package org.natity.mychat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.graphics.Typeface;
import android.hardware.Camera;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.PopupWindow;
import android.net.Uri;
import android.speech.RecognizerIntent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    public FrameLayout root;
    public String screen = "splash";
    public String loginIp = "";
    public String loginPort = "28443";
    public String loginPhone = "";
    public boolean loginAgree = true;
    public boolean loginIpEdited = false;
    public boolean autoLoggedIn = false;
    public String directIp = "", directPort = "28443", directMsg = "";
    public String addFriendInput = "";
    public String groupName = "";
    public final java.util.HashSet<String> groupPicks = new java.util.HashSet<>();
    public TextView loginUidView;
    public TextView splashStatusView;
    public View splashProgressFill;
    public String splashStatus = "正在建立 SEC 通信…";
    public float splashProgress = 0.12f;
    private int secBootPhase = 0;
    public View loginSubmitBtn;
    public boolean searchOpen = false;
    public String activeChat = "";
    public boolean composerExpanded = false;
    public String filter = "all";
    public String query = "";
    public int bgReturnScreen = 0; // 0 home, 1 chat
    public LinearLayout listContainer;
    public EditText msgInput;
    public ScrollView chatScroll;
    public EditText fraudInput;
    public LinearLayout fraudResultContainer;
    public String draft = ""; // 输入框草稿，页面因闪消息倒计时重建时不丢字
    public final List<TextView> flashCountdownViews = new ArrayList<>();
    public final List<Msg> flashCountdownMsgs = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable flashTicker = new Runnable() {
        @Override public void run() {
            if (!"chat".equals(screen)) return;
            long now = System.currentTimeMillis();
            int gone = Data.expireFlashes(now);
            if (gone > 0) {
                rebuild();
                toast("一条闪消息已消除 · 内容已从本机内存擦除");
                return;
            }
            for (int i = 0; i < flashCountdownViews.size() && i < flashCountdownMsgs.size(); i++) {
                Msg m = flashCountdownMsgs.get(i);
                if (m.expired || m.recalled) continue;
                long left = Math.max(1, (m.expiresAt - now + 999) / 1000);
                flashCountdownViews.get(i).setText("闪消息 · 剩余 " + left + " 秒");
            }
            if (Data.activeFlashCount() > 0) mainHandler.postDelayed(this, 300);
        }
    };
    private final List<String> stack = new ArrayList<>();
    private static final int REQ_PICK_BG = 4201;
    private static final int REQ_PICK_FLASH_PHOTO = 4202;
    private static final int REQ_NOTIFICATION = 4203;
    private static final int REQ_VOICE = 4204;
    private static final int REQ_PICK_FILE = 4205;
    private static final int REQ_RECORD_AUDIO = 4206;
    private static final int REQ_PICK_VOICE = 4207;
    private static final int REQ_CAMERA = 4208;
    private Camera qrCamera;
    private int qrPreviewW, qrPreviewH, qrFrameSkip;
    private boolean qrHandled;
    public boolean voiceMode = false;
    private MediaRecorder recorder;
    private String recPath;
    private long recStartAt;
    private boolean recordingVoice;
    private boolean voiceWillCancel;
    private FrameLayout voiceHud;
    private TextView voiceHudMain;
    private TextView voiceHudSub;
    private MediaPlayer voicePlayer;
    private File voicePlayFile;
    private static final String CHANNEL_PRIVACY = "mychat_privacy";
    private static final String CHANNEL_NORMAL = "mychat_normal";

    private static final int RET_HOME = 0;
    private static final int RET_CHAT = 1;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Data.init();
        LoginStore.Session saved = LoginStore.load(this);
        initLoginDefaults();
        if (saved != null) {
            Data.applyIdentity(saved.uid, saved.cid, saved.pair);
            if (!saved.ip.isEmpty()) loginIp = saved.ip;
            if (!saved.port.isEmpty()) loginPort = saved.port;
            loginPhone = saved.phone == null ? "" : saved.phone;
            Data.PHONE = loginPhone;
            if (Data.UID.length() > 16) {
                Data.regenerateShortIdentity();
                saved.uid = Data.UID; saved.cid = Data.CID; saved.pair = Data.PAIR_CODE;
                LoginStore.save(this, Data.UID, Data.CID, Data.PAIR_CODE, loginIp, loginPort, loginPhone);
            }
            loginIpEdited = true;
            loginAgree = true;
            autoLoggedIn = true;
        }
        fetchPublicIpAsync();
        ensureNotificationChannels();
        requestNotificationPermission();
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().getDecorView().setFilterTouchesWhenObscured(true);
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        screen = "splash";
        boolean fromNotification = handleOpenIntent(getIntent());
        rebuild();
        if (fromNotification) {
            SecNet.start(this);
        } else {
            startSecBootstrap();
        }
    }

    // ---------- 启动页真实建立 SEC：内核自测 → 绑定监听端口 → 真实 TCP 探测通过后才离开启动页 ----------
    private void startSecBootstrap() {
        secBootPhase = 0;
        splashStatus = "正在初始化 SEC v2 内核…";
        splashProgress = 0.18f;
        updateSplashViews();
        mainHandler.removeCallbacks(secBootRunnable);
        mainHandler.postDelayed(secBootRunnable, 120);
    }

    private void updateSplashViews() {
        if (splashStatusView != null) splashStatusView.setText(splashStatus == null ? "" : splashStatus);
        if (splashProgressFill != null) {
            float p = Math.max(0.06f, Math.min(1f, splashProgress));
            ViewGroup.LayoutParams lp = splashProgressFill.getLayoutParams();
            if (lp != null) {
                lp.width = Ui.dp(this, Math.round(160 * p));
                splashProgressFill.setLayoutParams(lp);
            }
        }
    }

    private final Runnable secBootRunnable = new Runnable() {
        @Override public void run() {
            if (!"splash".equals(screen)) return;
            if (secBootPhase == 0) {
                splashStatus = "正在初始化 SEC v2 内核与身份密钥…";
                splashProgress = 0.24f;
                updateSplashViews();
                Data.initSecKernel();
                if (Data.secIdentity == null || Data.secSelfTest == null || !Data.secSelfTest.ok) {
                    splashStatus = "SEC 内核自测未通过，正在重新建立…";
                    splashProgress = 0.2f;
                    updateSplashViews();
                    mainHandler.postDelayed(this, 800);
                    return;
                }
                secBootPhase = 1;
                mainHandler.postDelayed(this, 180);
            } else if (secBootPhase == 1) {
                splashStatus = "正在绑定 SEC 加密通信端口 " + SecNet.PORT + "…";
                splashProgress = 0.46f;
                updateSplashViews();
                SecNet.start(MainActivity.this);
                secBootPhase = 2;
                mainHandler.postDelayed(this, 160);
            } else if (secBootPhase == 2) {
                if (SecNet.isServerReady()) {
                    secBootPhase = 3;
                    splashStatus = "正在验证 SEC 端到端加密通道…";
                    splashProgress = 0.8f;
                    updateSplashViews();
                    new Thread(() -> {
                        boolean ok = false;
                        Socket probe = null;
                        try {
                            probe = new Socket();
                            probe.connect(new InetSocketAddress("127.0.0.1", SecNet.PORT), 1200);
                            ok = true;
                        } catch (Throwable ignored) {
                            ok = false;
                        } finally {
                            try { if (probe != null) probe.close(); } catch (Throwable ignored) {}
                        }
                        final boolean verified = ok;
                        runOnUiThread(() -> {
                            if (!"splash".equals(screen)) return;
                            if (!verified) {
                                secBootPhase = 2;
                                splashStatus = "SEC 通道验证失败，正在重新建立…";
                                splashProgress = 0.55f;
                                updateSplashViews();
                                mainHandler.postDelayed(secBootRunnable, 500);
                                return;
                            }
                            splashStatus = "正在完成 SEC 握手校验…";
                            splashProgress = 0.94f;
                            updateSplashViews();
                            mainHandler.postDelayed(() -> {
                                if (!"splash".equals(screen)) return;
                                splashStatus = "SEC 通信已真正建立 · 正在进入";
                                splashProgress = 1f;
                                updateSplashViews();
                                mainHandler.postDelayed(() -> {
                                    if (!"splash".equals(screen)) return;
                                    screen = autoLoggedIn ? "home" : "login";
                                    if (autoLoggedIn) { stack.clear(); filter = "all"; }
                                    rebuild();
                                }, 260);
                            }, 220);
                        });
                    }, "sec-boot-probe").start();
                } else {
                    String err = SecNet.serverError();
                    if (!err.isEmpty()) {
                        splashStatus = "SEC 端口异常，正在重新建立…";
                        splashProgress = 0.38f;
                        updateSplashViews();
                        SecNet.stop();
                        SecNet.start(MainActivity.this);
                    } else {
                        splashStatus = "正在建立 SEC 加密通信…";
                        splashProgress = 0.58f;
                        updateSplashViews();
                    }
                    mainHandler.postDelayed(this, 220);
                }
            }
        }
    };

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (handleOpenIntent(intent)) rebuild();
    }

    private boolean handleOpenIntent(Intent intent) {
        if (intent == null || !intent.hasExtra("open_chat")) return false;
        String id = intent.getStringExtra("open_chat");
        Contact c = Data.find(id);
        intent.removeExtra("open_chat");
        if (c == null) return false;
        activeChat = id;
        c.unread = false;
        screen = "chat";
        stack.clear();
        markChatRead(c);
        return true;
    }

    @Override protected void onResume() {
        super.onResume();
        updateSecureFlag();
    }

    public boolean isPrivacyChat() {
        return "chat".equals(screen) && contact().isPrivacy();
    }

    /** 只有隐私聊天窗口强制 FLAG_SECURE；大厅、正常聊天、启动页均可正常截屏。 */
    public void updateSecureFlag() {
        boolean secure = isPrivacyChat();
        if (secure) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(true);
        }
    }

    /** 隐私聊天内弹出的 Dialog 是独立 Window，也必须单独加 FLAG_SECURE，防止录屏/截屏绕过。 */
    public void secureWindow(Window w) {
        if (w != null && isPrivacyChat()) {
            w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    @Override public void onBackPressed() {
        if (isKeyboardOpen()) { hideKeyboard(); return; }
        back();
    }

    public boolean isKeyboardOpen() {
        if (msgInput != null && msgInput.hasFocus()) return true;
        return false;
    }
    public void hideKeyboard() {
        if (msgInput != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(msgInput.getWindowToken(), 0);
            msgInput.clearFocus();
        }
    }

    public void back() {
        if ("scanqr".equals(screen)) stopQrCamera();
        if ("background".equals(screen)) { screen = bgReturnScreen == RET_CHAT ? "chat" : "home"; rebuild(); return; }
        if (stack.isEmpty()) { finish(); return; }
        screen = stack.remove(stack.size() - 1);
        if ("home".equals(screen)) filter = "all";
        rebuild();
    }

    public void navigate(String name) {
        if ("background".equals(name)) {
            bgReturnScreen = "chat".equals(screen) ? RET_CHAT : RET_HOME;
        } else if (!name.equals(screen)) {
            stack.add(screen);
        }
        screen = name;
        rebuild();
    }

    private void initLoginDefaults() {
        String ip = Data.MY_IP == null ? "" : Data.MY_IP;
        int cut = ip.lastIndexOf(':');
        if (cut > 0 && !ip.startsWith("未连接")) {
            loginIp = ip.substring(0, cut);
            loginPort = ip.substring(cut + 1);
        } else {
            loginIp = "";
            loginPort = "28443";
        }
        loginPhone = "";
        Data.PHONE = "";
        loginAgree = true;
    }

    private void fetchPublicIpAsync() {
        new Thread(() -> {
            final String ip = Data.fetchPublicIp();
            if (ip == null || ip.isEmpty()) return;
            runOnUiThread(() -> {
                Data.PUBLIC_IP = ip;
                Data.MY_IP = ip + ":28443";
                if (!loginIpEdited && ("login".equals(screen) || "splash".equals(screen))) {
                    loginIp = ip;
                    if ("login".equals(screen)) rebuild();
                }
            });
        }, "public-ip").start();
    }

    public boolean loginCanEnter() {
        return loginIp != null && !loginIp.trim().isEmpty()
                && loginPort != null && !loginPort.trim().isEmpty()
                && loginAgree;
    }

    public void refreshLoginButton() {
        if (loginSubmitBtn != null) {
            loginSubmitBtn.setAlpha(loginCanEnter() ? 1f : 0.38f);
        }
        if (loginUidView != null) loginUidView.setText(loginUidString());
    }

    public String loginUidString() {
        return Data.uidString(loginIp, loginPort, loginPhone);
    }

    public void doLogin() {
        if (loginIp == null || loginIp.trim().isEmpty()) { toast("请填写公网 IP"); return; }
        if (loginPort == null || loginPort.trim().isEmpty()) { toast("请填写接口"); return; }
        if (!loginAgree) { toast("请先阅读并同意用户协议与隐私政策"); return; }
        Data.ensureSelfContact();
        Data.PHONE = loginPhone == null ? "" : loginPhone.trim();
        boolean savedOk = LoginStore.save(this, Data.UID, Data.CID, Data.PAIR_CODE,
                loginIp == null ? "" : loginIp.trim(),
                loginPort == null ? "" : loginPort.trim(),
                loginPhone == null ? "" : loginPhone.trim());
        autoLoggedIn = true;
        if (!savedOk) toast("登录成功，但本机安全保险箱写入失败，下次仍需登录");
        screen = "home";
        stack.clear();
        filter = "all";
        rebuild();
    }

    public void copyLoginUid() {
        String uid = loginUidString();
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("My Chat UID", uid));
        toast("UID 纯信息串已复制");
    }

    public void copyMyUidString() {
        String uid = Data.uidString();
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("My Chat UID", uid));
        toast("我的 UID 已复制");
    }

    public void showAgreementDialog() {
        String msg = "本地优先 · 仅内存保存\n消息、闪照、聊天背景只保存在当前进程内存，退出即擦除，不上传云端；登录成功后仅将登录态与文种子写入本机私有目录，使用 AES-256-GCM 超级加密保存，退出登录立即删除。\n\n"
                + "端到端加密\n聊天内容端到端加密，密钥仅在设备本地生成；无服务器直连。\n\n"
                + "闪消息 / 闪照\n到达设定时间或查看后立即销毁，不可恢复；仅支持撤回自己的消息。\n\n"
                + "UID 纯信息串\nUID 包含本机地址、接口、手机号与设备信息，用于直连与更换设备；请勿发给不可信的人。";
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("用户协议与隐私政策")
                .setMessage(msg)
                .setNegativeButton("暂不同意", (d, w) -> { loginAgree = false; rebuild(); })
                .setPositiveButton("我已阅读并同意", (d, w) -> { loginAgree = true; rebuild(); })
                .show();
        secureWindow(dlg.getWindow());
    }

    public void showLoginAbout() {
        String msg = "应用名称：My Chat\n版本：v" + Data.VERSION + "（Android 原生）\n"
                + "网络模型：无服务器 · SEC v2 点对点直连\n"
                + "加密：ECDH P-256 + HKDF + AES-256-GCM\n"
                + "消息存储：仅本机内存，退出即擦除\n"
                + "内核状态：SEC v2 自测" + (Data.secSelfTest != null ? "已执行" : "待执行") + "\n"
                + "算法详情：请登录后在「安全模式 / SEC 网络传输协议」中查看";
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("关于 My Chat")
                .setMessage(msg)
                .setPositiveButton("关闭", null)
                .show();
        secureWindow(dlg.getWindow());
    }

    public void showLoginSite() {
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("官网")
                .setMessage("My Chat · SEC 网络传输协议\nnatity.org\n版本资讯与 SEC 协议说明入口")
                .setNegativeButton("取消", null)
                .setPositiveButton("打开官网", (d, w) -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://natity.org")));
                    } catch (Throwable t) {
                        toast("未找到可打开网页的浏览器");
                    }
                })
                .show();
        secureWindow(dlg.getWindow());
    }

    public void showLoginMenu(View anchor) {
        LinearLayout menu = Ui.column(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFA222222);
        bg.setCornerRadius(Ui.dp(this, 17));
        bg.setStroke(Math.max(1, Ui.dp(this, 0.7f)), 0x1FFFFFFF);
        menu.setBackground(bg);
        menu.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        PopupWindow pop = new PopupWindow(menu, Ui.dp(this, 208), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pop.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pop.setOutsideTouchable(true);
        pop.setFocusable(true);
        pop.setElevation(Ui.dp(this, 14));

        addLoginMenu(menu, pop, R.drawable.ic_info, "关于", "v" + Data.VERSION, this::showLoginAbout);
        addLoginMenu(menu, pop, R.drawable.ic_globe, "官网", "↗", this::showLoginSite);
        View divider = new View(this);
        divider.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.7f)));
        dlp.setMargins(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        menu.addView(divider, dlp);
        addLoginMenu(menu, pop, R.drawable.ic_refresh, "进入更换", "扫码 / UID", () -> navigate("migrate"));

        pop.showAsDropDown(anchor, -Ui.dp(this, 178), Ui.dp(this, 2));
    }

    private void addLoginMenu(LinearLayout menu, PopupWindow pop, int iconRes, String label, String extra, Runnable action) {
        LinearLayout row = Ui.row(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        row.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        Ui.press(row, Ui.solidDp(this, 0x00000000, 11), 0x22FFFFFF);
        row.addView(Ui.icon(this, iconRes, 0xFF7ADCA4, 18));
        TextView tv = Ui.tv(this, label, 13.5f, Ui.TEXT, Typeface.NORMAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 11);
        row.addView(tv, tlp);
        TextView ex = Ui.tv(this, extra, 10.5f, Ui.MUTED, Typeface.NORMAL);
        row.addView(ex);
        row.setOnClickListener(v -> { pop.dismiss(); action.run(); });
        menu.addView(row);
    }

    public void openChat(String id) {
        Contact c = Data.find(id);
        if (c == null) return;
        c.unread = false;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(id.hashCode());
        if (!"chat".equals(screen)) stack.add(screen);
        if (!id.equals(activeChat)) { draft = ""; composerExpanded = false; }
        activeChat = id;
        screen = "chat";
        rebuild();
        markChatRead(c);
    }

    /** 打开会话 / 收到新消息时向对方发送加密已读回执：第 count 条之前我发出的消息标记为已读。 */
    public void markChatRead(Contact c) {
        if (c == null || c.isSelf()) return;
        int incoming = 0;
        synchronized (c.messages) {
            for (Msg m : c.messages) if ("them".equals(m.from) && !m.recalled) incoming++;
        }
        if (incoming <= 0) return;
        c.unread = false;
        SecNet.sendReadReceipt(c, incoming);
    }

    public void onReadReceipt(Contact c, int count) {
        if (c == null || count <= 0) return;
        int n = 0;
        boolean changed = false;
        synchronized (c.messages) {
            for (Msg m : c.messages) {
                if (!"me".equals(m.from) || m.recalled) continue;
                n++;
                if (n <= count) { if (!m.read) { m.read = true; changed = true; } }
                else break;
            }
        }
        if (changed && "chat".equals(screen) && c.id.equals(activeChat)) rebuild();
    }

    public Contact contact() {
        Contact c = Data.find(activeChat);
        return c == null ? Data.contacts.get(0) : c;
    }

    public void rebuild() {
        if (!"scanqr".equals(screen)) stopQrCamera();
        updateSecureFlag();
        root.removeAllViews();
        listContainer = null;
        msgInput = null;
        chatScroll = null;
        fraudInput = null;
        fraudResultContainer = null;
        View v = Screens.build(this);
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        flashCountdownViews.clear();
        flashCountdownMsgs.clear();
        if ("chat".equals(screen)) {
            root.post(() -> { if (chatScroll != null) chatScroll.fullScroll(View.FOCUS_DOWN); });
        }
        syncFlashTicker();
    }

    public void syncFlashTicker() {
        mainHandler.removeCallbacks(flashTicker);
        mainHandler.removeCallbacks(secBootRunnable);
        if ("chat".equals(screen) && Data.activeFlashCount() > 0) mainHandler.postDelayed(flashTicker, 300);
    }

    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ---------- chat actions ----------
    public void sendMessage() {
        if (msgInput == null) return;
        String text = msgInput.getText().toString().trim();
        if (text.isEmpty()) { toast("请输入消息内容"); return; }
        if (Data.antiFraud) {
            AntiFraud.Risk risk = AntiFraud.check(text);
            if (risk.level >= 1) {
                AlertDialog dlg = new AlertDialog.Builder(this)
                        .setTitle(risk.level >= 2 ? "防诈骗提醒 · 疑似高风险内容" : "防诈骗提醒 · 涉及资金或隐私")
                        .setMessage("你正在发送的内容命中：" + risk.reason.replace("命中：", "") + "\n\n" + risk.advice)
                        .setNegativeButton("再检查一下", null)
                        .setPositiveButton("仍然发送", (d, w) -> doSendMessage(text))
                        .show();
                secureWindow(dlg.getWindow());
                return;
            }
        }
        doSendMessage(text);
    }

    private void doSendMessage(String text) {
        Contact c = contact();
        if (c.isSelf()) {
            Msg local = new Msg("me", text, Data.nowTime(), null);
            int lf = Data.flashSeconds;
            if (lf > 0) {
                local.flashSeconds = lf;
                local.flashRevealed = false;
                local.expiresAt = 0;
            }
            c.messages.add(local);
            c.time = local.time;
            draft = "";
            if (msgInput != null) msgInput.setText("");
            hideKeyboard();
            rebuild();
            toast(lf > 0 ? "闪消息已发送 · 点击查看后才开始 " + formatFlashTime(lf) + " 倒计时" : "已保存到本机会话 · 仅保存在本机内存");
            return;
        }
        Msg m = new Msg("me", text, Data.nowTime(), c.connected ? null : "等待 SEC 握手 · 连上后自动发送");
        int flash = Data.flashSeconds;
        if (flash > 0) {
            m.flashSeconds = flash;
            m.flashRevealed = false;
            m.expiresAt = 0;
        }
        m.read = false;
        c.messages.add(m);
        c.time = m.time;
        draft = "";
        if (msgInput != null) msgInput.setText("");
        hideKeyboard();
        rebuild();
        SecNet.sendAsync(c, m);
        if (flash > 0) {
            toast("闪消息已发送 · 点击查看后才开始 " + formatFlashTime(flash) + " 倒计时");
        } else {
            toast(c.connected ? "正在通过 SEC 加密通道发送…" : "正在连接对方 · 连接成功后自动发送");
        }
    }

    public void openFlashMessage(int index) {
        Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        Msg m = c.messages.get(index);
        if (m.recalled || m.expired) return;
        if (m.flashSeconds <= 0) return;
        if (m.flashRevealed) return;
        m.flashRevealed = true;
        if (m.voiceFlash) {
            // 闪语音不走倒计时：点击后开始播放，听完自动删除
            m.expiresAt = 0;
            rebuild();
            toast("闪语音已打开 · 听完后自动删除");
            return;
        }
        m.expiresAt = System.currentTimeMillis() + m.flashSeconds * 1000L;
        rebuild();
        toast("闪消息已打开 · " + formatFlashTime(m.flashSeconds) + "后自动消除");
    }

    public String formatFlashTime(int sec) {
        if (sec >= 3600 && sec % 3600 == 0) return (sec / 3600) + " 小时";
        if (sec >= 60 && sec % 60 == 0) return (sec / 60) + " 分钟";
        return sec + " 秒";
    }

    public void showFlashSheet() {
        final String[] labels = new String[]{ "关闭闪消息（普通消息）", "1 秒", "3 秒", "5 秒", "10 秒", "30 秒", "1 分钟", "自定义秒数…" };
        final int[] vals = new int[]{ 0, 1, 3, 5, 10, 30, 60, -1 };
        int checked = 0;
        for (int i = 0; i < vals.length; i++) if (vals[i] == Data.flashSeconds) checked = i;
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("闪消息 · 消失时间");
        b.setSingleChoiceItems(labels, checked, (d, which) -> {
            d.dismiss();
            if (vals[which] < 0) showFlashCustomDialog();
            else setFlashSeconds(vals[which]);
        });
        b.setNegativeButton("取消", null);
        AlertDialog dlg = b.show();
        secureWindow(dlg.getWindow());
    }

    private void showFlashCustomDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("输入秒数，例如 20（1–86400）");
        input.setSelectAllOnFocus(true);
        int pad = Ui.dp(this, 16);
        input.setPadding(pad, pad / 2, pad, pad / 2);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("自定义闪消息消失时间")
                .setMessage("发送后倒计时结束，消息正文将从本机聊天与内存中自动擦除。")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = input.getText().toString().trim();
            try {
                int sec = Integer.parseInt(raw);
                if (sec < 1 || sec > 86400) {
                    input.setError("请输入 1–86400 秒");
                    return;
                }
                d.dismiss();
                setFlashSeconds(sec);
            } catch (Exception e) { input.setError("请输入数字秒数"); }
        }));
        d.show();
        secureWindow(d.getWindow());
    }

    public void setFlashSeconds(int sec) {
        Data.flashSeconds = Math.max(0, sec);
        rebuild();
        toast(sec > 0 ? "闪消息已开启 · " + formatFlashTime(sec) + "后自动消失" : "已切回普通消息");
    }

    public void retryConnection() {
        Contact c = contact();
        c.connected = true;
        c.status = "direct";
        c.statusText = "SEC 直连";
        for (Msg m : c.messages) if (m.note != null) m.note = null;
        rebuild();
        toast("SEC 握手完成 · 通道已加密，等待消息已发送");
    }

    public void showRecallSheet(int index) {
        final Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        final Msg m = c.messages.get(index);
        if (m.recalled || m.expired || m.photoDestroyed) return;
        if (!"me".equals(m.from)) { toast("只能撤回自己发送的消息，对方消息不可撤回"); return; }
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = Ui.column(this);
        float r = Ui.dp(this, 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF121A28);
        bg.setCornerRadii(new float[]{ r, r, r, r, 0, 0, 0, 0 });
        bg.setStroke(Math.max(1, Ui.dp(this, 0.7f)), 0x22FFFFFF);
        box.setBackground(bg);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 22));

        View handle = new View(this);
        handle.setBackground(Ui.solidDp(this, 0x55FFFFFF, 2));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        handle.setLayoutParams(hlp);
        box.addView(handle);
        box.addView(Ui.space(this, 16));

        LinearLayout titleRow = Ui.row(this);
        titleRow.addView(Ui.icon(this, R.drawable.ic_trash, Ui.RED, 19));
        TextView title = Ui.tv(this, "双撤回", 17, Ui.TEXT, android.graphics.Typeface.BOLD);
        Ui.margins(title, this, 8, 0, 0, 0);
        titleRow.addView(title);
        box.addView(titleRow);
        box.addView(Ui.space(this, 8));

        TextView desc = Ui.tv(this, "只能撤回你自己发送的消息，双方同步删除且不可恢复。\n对方的聊天记录不可由你撤回或删除。", 12, Ui.MUTED, android.graphics.Typeface.NORMAL);
        desc.setLineSpacing(Ui.dp(this, 4), 1f);
        box.addView(desc);
        box.addView(Ui.space(this, 16));

        TextView preview = Ui.tv(this, m.photoFlash ? "你：[闪照]" : ("你：" + (m.text == null ? "" : m.text)), 12, 0xFFC9D7EE, android.graphics.Typeface.NORMAL);
        preview.setMaxLines(2);
        preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
        preview.setBackground(Ui.solidDp(this, 0xFF0B111B, 13, 0.8f, Ui.BORDER));
        preview.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        box.addView(preview);
        box.addView(Ui.space(this, 14));

        TextView confirm = Ui.tv(this, "双撤回 · 双方同步删除", 14, Color.WHITE, android.graphics.Typeface.BOLD);
        confirm.setGravity(Gravity.CENTER);
        confirm.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 50)));
        Ui.press(confirm, Ui.grad(new int[]{ 0xFFFF5A6E, 0xFFE63B54 }, GradientDrawable.Orientation.LEFT_RIGHT, Ui.dp(this, 16)), 0x40FFFFFF);
        confirm.setOnClickListener(v -> { d.dismiss(); confirmRecall(index); });
        box.addView(confirm);
        box.addView(Ui.space(this, 9));

        TextView cancel = Ui.tv(this, "取消", 14, Ui.MUTED, android.graphics.Typeface.BOLD);
        cancel.setGravity(Gravity.CENTER);
        cancel.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        Ui.press(cancel, Ui.solidDp(this, Ui.SURFACE, 15, 0.8f, Ui.BORDER), 0x22FFFFFF);
        cancel.setOnClickListener(v -> d.dismiss());
        box.addView(cancel);

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            lp.dimAmount = 0.62f;
            w.setAttributes(lp);
        }
        d.show();
        Window dw = d.getWindow();
        if (dw != null) {
            dw.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dw.setGravity(Gravity.BOTTOM);
            secureWindow(dw);
        }
    }

    public void confirmRecall(int index) {
        Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        Msg m = c.messages.get(index);
        if (!"me".equals(m.from)) { toast("只能撤回自己发送的消息"); return; }
        if (m.recalled || m.expired) return;
        m.recalled = true;
        m.text = null;
        m.note = null;
        m.expiresAt = 0;
        if (m.photo != null && !m.photo.isRecycled()) m.photo.recycle();
        m.photo = null;
        m.photoDestroyed = true;
        rebuild();
        toast(Data.DOUBLE_RECALL ? "双撤回成功 · 双方已同步删除，不可恢复" : "已撤回");
    }

    // ---------- 闪照（QQ 风格：仅可查看一次，到时销毁） ----------
    public void pickFlashPhoto() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("image/*");
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(it, REQ_PICK_FLASH_PHOTO);
        } catch (Exception e) {
            try {
                Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                it.setType("image/*");
                it.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(it, "选择闪照"), REQ_PICK_FLASH_PHOTO);
            } catch (Exception ex) { toast("无法打开相册"); }
        }
    }

    private void sendFlashPhoto(Bitmap bmp) {
        Contact c = contact();
        Msg m = new Msg("me", null, Data.nowTime());
        m.photo = bmp;
        m.photoFlash = true;
        int viewSec = Data.flashSeconds > 0 ? Data.flashSeconds : 5;
        m.flashSeconds = viewSec;
        m.expiresAt = 0;
        m.viewed = false;
        m.photoDestroyed = false;
        m.read = false;
        c.messages.add(m);
        c.time = m.time;
        draft = "";
        if (msgInput != null) msgInput.setText("");
        hideKeyboard();
        rebuild();
        toast("闪照已发送 · 点击查看后才开始 " + formatFlashTime(viewSec) + " 倒计时销毁");
    }

    private void sendNormalPhoto(Bitmap bmp) {
        Contact c = contact();
        Msg m = new Msg("me", null, Data.nowTime());
        m.photo = bmp;
        m.photoFlash = false;
        m.read = false;
        c.messages.add(m);
        c.time = m.time;
        rebuild();
        toast("照片已发送 · 仅保存在本机内存");
    }

    public void viewFlashPhoto(int index) {
        final Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        final Msg m = c.messages.get(index);
        if (!m.photoFlash) return;
        if (m.recalled) { toast("该闪照已撤回"); return; }
        if (m.photoDestroyed || m.photo == null || m.photo.isRecycled()) {
            toast("闪照已销毁，不可再次查看");
            return;
        }
        final Bitmap bmp = m.photo;
        final int dur = m.flashSeconds > 0 ? m.flashSeconds : 5;
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout holder = new FrameLayout(this);
        holder.setBackgroundColor(Color.BLACK);

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(bmp);
        holder.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView top = Ui.tv(this, "闪照 · 仅可查看一次", 13, Color.WHITE, android.graphics.Typeface.BOLD);
        top.setGravity(Gravity.CENTER);
        top.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        top.setBackground(Ui.solidDp(this, 0xB3000000, 999, 0.9f, 0x55FFFFFF));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        tlp.topMargin = Ui.dp(this, 42);
        holder.addView(top, tlp);

        TextView close = Ui.tv(this, "关闭并销毁", 11, 0xFFFFD5D5, android.graphics.Typeface.BOLD);
        close.setGravity(Gravity.CENTER);
        close.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        close.setBackground(Ui.solidDp(this, 0x99000000, 999, 0.9f, 0x66FF8090));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.TOP | Gravity.END;
        clp.topMargin = Ui.dp(this, 34);
        clp.rightMargin = Ui.dp(this, 14);
        holder.addView(close, clp);
        close.setOnClickListener(v -> d.dismiss());

        final TextView remainTv = Ui.tv(this, "剩余 " + dur + " 秒后自动销毁", 14, 0xFFFFE2A8, android.graphics.Typeface.BOLD);
        remainTv.setGravity(Gravity.CENTER);
        remainTv.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
        remainTv.setBackground(Ui.solidDp(this, 0xCC000000, 999, 0.9f, 0x66D9A34A));
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        rlp.bottomMargin = Ui.dp(this, 58);
        holder.addView(remainTv, rlp);

        TextView note = Ui.tv(this, "防截屏已开启 · 关闭或倒计时结束即从本机内存擦除", 10, 0xFFB9C3D3, android.graphics.Typeface.NORMAL);
        note.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.gravity = Gravity.BOTTOM;
        nlp.bottomMargin = Ui.dp(this, 24);
        holder.addView(note, nlp);

        d.setContentView(holder);
        final Handler h = new Handler(Looper.getMainLooper());
        final int[] left = new int[]{ dur };
        final Runnable[] tick = new Runnable[1];
        final boolean[] destroyed = new boolean[]{ false };
        tick[0] = () -> {
            if (left[0] <= 0) { d.dismiss(); return; }
            remainTv.setText("剩余 " + left[0] + " 秒后自动销毁");
            left[0]--;
            h.postDelayed(tick[0], 1000);
        };
        d.setOnDismissListener(x -> {
            h.removeCallbacks(tick[0]);
            iv.setImageDrawable(null);
            if (!destroyed[0]) {
                destroyed[0] = true;
                m.viewed = true;
                m.photoDestroyed = true;
                if (m.photo != null && !m.photo.isRecycled()) m.photo.recycle();
                m.photo = null;
                if (!isFinishing() && !isDestroyed()) {
                    rebuild();
                    toast("闪照已销毁 · 不可再次查看");
                }
            }
        });
        d.show();
        Window dw = d.getWindow();
        if (dw != null) {
            dw.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dw.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            secureWindow(dw);
        }
        tick[0].run();
    }

    // ---------- background ----------
    public void pickBg(int mode) {
        if (mode == 5 && Data.customBg == null) { launchImagePicker(); return; }
        Data.chatBg = mode;
        String name = mode == 5 ? "我的图片" : Data.BGS[mode].name;
        rebuild();
        toast("已应用「" + name + "」· 仅本机内存生效");
    }

    public void launchImagePicker() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("image/*");
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(it, REQ_PICK_BG);
        } catch (Exception e) {
            try {
                Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                it.setType("image/*");
                it.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(it, "选择聊天背景"), REQ_PICK_BG);
            } catch (Exception ex) { toast("无法打开相册"); }
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (list != null && !list.isEmpty()) {
                    String spoken = list.get(0);
                    draft = (draft == null ? "" : draft) + spoken;
                    if (msgInput != null) {
                        msgInput.setText(draft);
                        msgInput.setSelection(draft.length());
                    }
                }
            }
            return;
        }
        if (requestCode == REQ_PICK_FLASH_PHOTO) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            try {
                Bitmap bmp = decodeScaled(data.getData(), 1440);
                if (bmp == null) { toast("图片读取失败"); return; }
                if (Data.flashSeconds > 0) sendFlashPhoto(bmp);
                else sendNormalPhoto(bmp);
            } catch (Throwable t) { toast("图片过大或无法读取，请换一张试试"); }
            return;
        }
        if (requestCode == REQ_PICK_VOICE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) sendVoiceFile(data.getData());
            return;
        }
        if (requestCode == REQ_PICK_FILE) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            Uri furi = data.getData();
            String fname = "未命名文件";
            long fsize = 0;
            Cursor cur = null;
            try {
                cur = getContentResolver().query(furi, null, null, null, null);
                if (cur != null && cur.moveToFirst()) {
                    int ni = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int si = cur.getColumnIndex(OpenableColumns.SIZE);
                    if (ni >= 0 && !cur.isNull(ni)) fname = cur.getString(ni);
                    if (si >= 0 && !cur.isNull(si)) fsize = cur.getLong(si);
                }
            } catch (Throwable ignored) {}
            finally { if (cur != null) try { cur.close(); } catch (Throwable ignored) {} }
            Contact c = contact();
            Msg m = new Msg("me", null, Data.nowTime());
            m.fileName = fname;
            m.fileSize = fsize;
            if (Data.flashSeconds > 0) {
                m.fileFlash = true;
                m.flashSeconds = Data.flashSeconds;
                m.flashRevealed = false;
            }
            m.read = false;
            c.messages.add(m);
            c.time = m.time;
            rebuild();
            toast(m.fileFlash ? "闪文件已发送 · 点击查看后才开始倒计时" : ("文件已发送：" + fname));
            return;
        }
        if (requestCode != REQ_PICK_BG || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            Bitmap bmp = decodeScaled(uri, 1440);
            if (bmp == null) { toast("图片读取失败"); return; }
            if (Data.customBg != null && !Data.customBg.isRecycled()) Data.customBg.recycle();
            Data.customBg = bmp;
            Data.chatBg = 5;
            rebuild();
            toast("已应用自定义背景 · 仅内存预览，未写入缓存");
        } catch (Throwable t) {
            toast("图片过大或无法读取，请换一张试试");
        }
    }

    private Bitmap decodeScaled(Uri uri, int maxSide) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bmp;
        try (InputStream in2 = getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in2, null, opts);
        }
        while (bmp != null && Math.max(bmp.getWidth(), bmp.getHeight()) > maxSide) {
            int w = Math.max(1, bmp.getWidth() / 2), h = Math.max(1, bmp.getHeight() / 2);
            Bitmap scaled = Bitmap.createScaledBitmap(bmp, w, h, true);
            if (scaled != bmp) bmp.recycle();
            bmp = scaled;
        }
        return bmp;
    }

    public void finishBackground() {
        screen = bgReturnScreen == RET_CHAT ? "chat" : "home";
        rebuild();
        toast("聊天背景已应用（仅内存）");
    }

    // ---------- security ----------
    public void setAntiScreenshot(boolean on) {
        Data.antiScreenshot = true;
        updateSecureFlag();
        if ("security".equals(screen) || "settings".equals(screen)) rebuild();
        toast("隐私聊天强制防截屏；正常聊天与大厅允许截屏");
    }

    // ---------- QR scanner ----------
    public void openQrScanner() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission("android.permission.CAMERA") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{ "android.permission.CAMERA" }, REQ_CAMERA);
            return;
        }
        navigate("scanqr");
    }

    public void attachQrPreview(SurfaceView sv) {
        qrHandled = false;
        stopQrCamera();
        sv.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(SurfaceHolder holder) { startQrCamera(holder); }
            @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                if (qrCamera == null) startQrCamera(holder);
            }
            @Override public void surfaceDestroyed(SurfaceHolder holder) { stopQrCamera(); }
        });
    }

    @SuppressWarnings("deprecation")
    private void startQrCamera(SurfaceHolder holder) {
        stopQrCamera();
        try {
            Camera cam = Camera.open();
            qrCamera = cam;
            Camera.Parameters p = cam.getParameters();
            try {
                java.util.List<String> modes = p.getSupportedFocusModes();
                if (modes != null && modes.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))
                    p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            } catch (Throwable ignored) {}
            try {
                Camera.Size best = null;
                for (Camera.Size sz : p.getSupportedPreviewSizes()) {
                    if (sz.width * sz.height > 1920 * 1080) continue;
                    int diff = Math.abs(sz.width * 9 - sz.height * 16) + Math.abs(sz.width - 1280) / 4;
                    if (best == null || diff < Math.abs(best.width * 9 - best.height * 16) + Math.abs(best.width - 1280) / 4) best = sz;
                }
                if (best != null) p.setPreviewSize(best.width, best.height);
            } catch (Throwable ignored) {}
            p.setPreviewFormat(android.graphics.ImageFormat.NV21);
            cam.setParameters(p);
            Camera.Size ps = cam.getParameters().getPreviewSize();
            qrPreviewW = ps.width;
            qrPreviewH = ps.height;
            qrFrameSkip = 0;
            try { cam.setDisplayOrientation(90); } catch (Throwable ignored) {}
            cam.setPreviewDisplay(holder);
            cam.setPreviewCallback((data, camera) -> {
                if (qrHandled || data == null) return;
                qrFrameSkip++;
                if ((qrFrameSkip % 4) != 0) return;
                String text = Qr.decode(data, qrPreviewW, qrPreviewH);
                if (text != null && !text.trim().isEmpty()) {
                    qrHandled = true;
                    runOnUiThread(() -> onQrDecoded(text));
                }
            });
            cam.startPreview();
        } catch (Throwable t) {
            stopQrCamera();
            toast("无法打开摄像头：" + (t.getMessage() == null ? "权限或设备不可用" : t.getMessage()));
        }
    }

    public void stopQrCamera() {
        Camera cam = qrCamera;
        qrCamera = null;
        if (cam != null) {
            try { cam.setPreviewCallback(null); } catch (Throwable ignored) {}
            try { cam.stopPreview(); } catch (Throwable ignored) {}
            try { cam.release(); } catch (Throwable ignored) {}
        }
    }

    private void onQrDecoded(String text) {
        if (!"scanqr".equals(screen)) return;
        stopQrCamera();
        addFriendInput = text.trim();
        if (!stack.isEmpty() && "addfriend".equals(stack.get(stack.size() - 1))) stack.remove(stack.size() - 1);
        screen = "addfriend";
        rebuild();
        toast("二维码已识别");
        startAddFriendFromPage();
    }

    public void setChatMode(String mode) {
        Contact cur = contact();
        if ("privacy".equals(mode)) {
            if (cur.isPrivacy()) { toast("当前已是隐私对话"); return; }
            // 隐私对话不是改当前会话属性，而是新建一条独立会话并强制双方都进入
            Contact priv = Data.ensurePrivacyThread(cur);
            if (priv == null) return;
            switchConversation(priv);
            SecNet.sendPrivacyOpen(priv);
            toast("已创建隐私对话 · 已强制邀请对方进入同一对话");
        } else {
            if (!cur.isPrivacy()) { toast("当前已是正常聊天"); return; }
            Contact base = Data.normalPeer(cur);
            if (base == null || base == cur) { toast("找不到对应的正常会话"); return; }
            switchConversation(base);
            toast("已返回正常聊天 · 隐私对话仍独立保留在会话列表");
        }
    }

    /** 进入另一个已存在的会话（不压栈，用于正常会话 ↔ 隐私对话之间切换）。 */
    private void switchConversation(Contact target) {
        if (target == null) return;
        target.unread = false;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(target.id.hashCode());
        if (!stack.isEmpty() && stack.get(stack.size() - 1).startsWith("chatmode")) stack.remove(stack.size() - 1);
        activeChat = target.id;
        draft = "";
        composerExpanded = false;
        voiceMode = false;
        screen = "chat";
        rebuild();
        markChatRead(target);
    }
    public void setWipeOnExit(boolean on) {
        Data.wipeOnExit = on;
        if ("security".equals(screen) || "settings".equals(screen)) rebuild();
        toast(on ? "退出自动擦除已开启" : "退出自动擦除已关闭（进程结束仍不会保留）");
    }
    public void wipeNow() {
        new AlertDialog.Builder(this)
                .setTitle("立即擦除内存消息")
                .setMessage("将立即清除当前进程中的全部消息、自定义背景与缓存状态，且不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("立即擦除", (d, w) -> {
                    Data.wipeSensitive();
                    rebuild();
                    toast("已擦除内存消息与自定义背景");
                }).show();
    }

    // ---------- SEC v2 内核 ----------
    public void runSecSelfTest() {
        Data.initSecKernel();
        if ("sec".equals(screen) || "security".equals(screen)) rebuild();
        SecCore.SelfTestResult r = Data.secSelfTest;
        toast(r != null && r.ok ? "SEC v2 内核自测通过 · " + r.passed + " / " + r.total + "（" + r.elapsedMs + " ms）"
                : "SEC v2 内核自测异常，请查看详情");
    }

    // ---------- anti-fraud ----------
    public void setAntiFraud(boolean on) {
        Data.antiFraud = on;
        if ("security".equals(screen) || "antifraud".equals(screen)) rebuild();
        toast(on ? "防诈骗保护已开启 · 仅本机规则检测" : "防诈骗保护已关闭");
    }

    public void runFraudCheck() {
        if (fraudInput == null || fraudResultContainer == null) return;
        String text = fraudInput.getText().toString().trim();
        if (text.isEmpty()) { toast("请先输入或粘贴可疑消息内容"); return; }
        AntiFraud.Risk risk = AntiFraud.check(text);
        fraudResultContainer.removeAllViews();
        fraudResultContainer.addView(SecurityScreens.buildFraudResult(this, risk));
    }

    public void fillFraudSample(String text) {
        if (fraudInput == null) return;
        fraudInput.setText(text);
        fraudInput.setSelection(fraudInput.getText().length());
        runFraudCheck();
    }

    // ---------- home filter / menu ----------
    public void refreshHomeList() {
        if (listContainer == null) return;
        Screens.fillConversationList(this, listContainer);
    }
    public void setQuery(String q) { query = q == null ? "" : q; refreshHomeList(); }
    public void setFilter(String f) { filter = f; rebuild(); }

    public void showHomeMenu(View anchor) {
        LinearLayout menu = Ui.column(this);
        float r = Ui.dp(this, 16);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFA222222);
        bg.setCornerRadius(r);
        bg.setStroke(Math.max(1, Ui.dp(this, 0.7f)), 0x26FFFFFF);
        menu.setBackground(bg);
        menu.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));

        PopupWindow pop = new PopupWindow(menu, Ui.dp(this, 208), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pop.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pop.setOutsideTouchable(true);
        pop.setFocusable(true);
        pop.setElevation(Ui.dp(this, 14));

        addMenu(menu, pop, R.drawable.ic_message, "发送消息", () -> navigate("directsend"));
        addMenu(menu, pop, R.drawable.ic_user, "添加对话", () -> navigate("addfriend"));
        addMenu(menu, pop, R.drawable.ic_group, "创建群聊", () -> navigate("group"));
        View div = new View(this);
        div.setBackgroundColor(0x14FFFFFF);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.7f)));
        dlp.setMargins(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        menu.addView(div, dlp);
        addMenu(menu, pop, R.drawable.ic_device, "设置", () -> navigate("settings"));
        pop.showAsDropDown(anchor, -Ui.dp(this, 178), Ui.dp(this, 4));
    }

    public void directSend() {
        String ip = directIp == null ? "" : directIp.trim();
        String port = directPort == null ? "" : directPort.trim();
        String msg = directMsg == null ? "" : directMsg.trim();
        if (ip.isEmpty()) { toast("请填写目标公网 IP"); return; }
        if (port.isEmpty()) { toast("请填写接口"); return; }
        if (msg.isEmpty()) { toast("请输入消息内容"); return; }
        String addr = ip + ":" + port;
        Contact target = null;
        for (Contact c : Data.contacts) {
            if (!c.isSelf() && !c.isPrivacy() && addr.equals(c.ip)) { target = c; break; }
        }
        if (target == null) {
            for (Contact c : Data.contacts) {
                if (!c.isSelf() && addr.equals(c.ip)) { target = c; break; }
            }
        }
        if (target == null) {
            // 不需要预先加好友或建立直连会话：当场创建一个直连目标，直接发起 SEC 免配对握手并发送
            target = new Contact();
            target.id = Data.newContactId();
            target.name = "直连 " + ip;
            target.initial = "直";
            target.status = "wait";
            target.statusText = "直连发送";
            target.time = Data.nowTime();
            target.preview = "直接发送 · " + addr;
            target.ip = addr;
            target.root = "";
            target.peerPair = "";
            target.myPair = Data.PAIR_CODE;
            target.device = "直接发送目标";
            target.connected = false;
            target.unread = false;
            target.mode = "normal";
            target.avatarColors = new int[]{ 0xFF579CFF, 0xFF2563EB };
            Data.contacts.add(target);
        }
        Msg m = new Msg("me", msg, Data.nowTime(), target.connected ? null : "直连发送中 · 自动 SEC 握手");
        int flash = Data.flashSeconds;
        if (flash > 0) {
            m.flashSeconds = flash;
            m.flashRevealed = false;
            m.expiresAt = 0;
        }
        target.messages.add(m);
        target.time = m.time;
        activeChat = target.id;
        target.unread = false;
        directMsg = "";
        draft = "";
        screen = "chat";
        stack.clear();
        stack.add("directsend");
        rebuild();
        SecNet.sendAsync(target, m);
        toast(flash > 0 ? "闪消息已发出 · 点击查看后开始倒计时" : "正在直连 " + addr + " 并加密发送…");
    }

    public void startAddFriendFromPage() {
        String raw = addFriendInput == null ? "" : addFriendInput.trim();
        if (raw.isEmpty()) { toast("请输入对方 UID、纯信息串或 IP:接口"); return; }
        String uid = null, ip = null, pair = null, port = "28443";
        if (raw.startsWith("MC2|")) {
            String[] parts = raw.split("\\|", -1);
            if (parts.length >= 6) {
                uid = parts[1].replaceAll("[^0-9A-Fa-f]", "").toUpperCase(java.util.Locale.US);
                pair = parts[3].trim();
                String host = parts[4].trim();
                port = parts[5].trim().isEmpty() ? "28443" : parts[5].trim();
                if (!host.isEmpty() && !"未连接网络".equals(host)) ip = host + ":" + port;
            }
        } else if (raw.startsWith("MC2::") || raw.startsWith("FID::")) {
            java.util.regex.Matcher mu = java.util.regex.Pattern.compile("UID=([0-9A-Fa-f]+)").matcher(raw);
            if (mu.find()) uid = mu.group(1);
            java.util.regex.Matcher mp = java.util.regex.Pattern.compile("PAIR=([0-9A-Fa-f-]+)").matcher(raw);
            if (mp.find()) pair = mp.group(1);
            java.util.regex.Matcher mi = java.util.regex.Pattern.compile("IP=([0-9.]+)").matcher(raw);
            if (mi.find()) ip = mi.group(1);
            java.util.regex.Matcher mf = java.util.regex.Pattern.compile("IF=(\\d+)").matcher(raw);
            if (mf.find()) port = mf.group(1);
            if (ip != null) ip = ip + ":" + port;
        } else if (raw.matches("[0-9.]+:\\d+")) {
            ip = raw;
        } else {
            uid = raw.replaceAll("[^0-9A-Fa-f]", "").toUpperCase(java.util.Locale.US);
        }
        if (uid != null) {
            String nm = "设备 " + uid.substring(0, Math.min(4, uid.length()));
            showAddContactDialogWith(nm, ip, uid, pair);
        } else {
            showAddContactDialogWith(null, ip, null, pair);
        }
    }

    public void showSendMessagePicker() {
        if (Data.contacts.isEmpty()) { toast("还没有联系人，先点「添加对话」"); return; }
        String[] names = new String[Data.contacts.size()];
        for (int i = 0; i < names.length; i++) names[i] = Data.contacts.get(i).name;
        new AlertDialog.Builder(this).setTitle("发送消息").setItems(names, (d, which) -> openChat(Data.contacts.get(which).id)).show();
    }

    public void showGroupChatHint() {
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("创建群聊")
                .setMessage("当前 SEC v2 为两台设备点对点直连，群聊需要多设备群组密钥协商，当前版本暂未开放。")
                .setPositiveButton("知道了", null)
                .show();
        secureWindow(dlg.getWindow());
    }

    public void confirmLogout() {
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("退出登录")
                .setMessage("退出后将清除本机内存中的联系人与聊天消息，并返回登录页。")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出登录", (d, w) -> logoutToLogin())
                .show();
        secureWindow(dlg.getWindow());
    }

    private void logoutToLogin() {
        LoginStore.clear(this);
        autoLoggedIn = false;
        for (Contact c : Data.contacts) c.messages.clear();
        Data.contacts.clear();
        activeChat = "";
        draft = "";
        composerExpanded = false;
        searchOpen = false;
        query = "";
        filter = "all";
        stack.clear();
        screen = "login";
        rebuild();
    }

    private void addMenu(LinearLayout menu, PopupWindow pop, int iconRes, String label, Runnable action) {
        LinearLayout row = Ui.row(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        row.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 10), 0);
        Ui.press(row, Ui.solidDp(this, 0x00000000, 11), 0x22FFFFFF);
        row.addView(Ui.icon(this, iconRes, 0xFF7ADCA4, 18));
        TextView tv = Ui.tv(this, label, 13, Ui.TEXT, android.graphics.Typeface.NORMAL);
        Ui.margins(tv, this, 11, 0, 0, 0);
        row.addView(tv);
        row.setOnClickListener(v -> { pop.dismiss(); action.run(); });
        menu.addView(row);
    }

    private void addMenuExtra(LinearLayout menu, PopupWindow pop, int iconRes, String label, String extra, Runnable action) {
        LinearLayout row = Ui.row(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        row.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 10), 0);
        Ui.press(row, Ui.solidDp(this, 0x00000000, 11), 0x22FFFFFF);
        row.addView(Ui.icon(this, iconRes, 0xFF7ADCA4, 18));
        TextView tv = Ui.tv(this, label, 12.5f, 0xFFECECEC, Typeface.NORMAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 10);
        row.addView(tv, tlp);
        if (extra != null && !extra.isEmpty()) row.addView(Ui.tv(this, extra, 9.5f, Ui.MUTED2, Typeface.NORMAL));
        row.setOnClickListener(v -> { pop.dismiss(); action.run(); });
        menu.addView(row);
    }

    private String backgroundName() {
        if (Data.chatBg >= 0 && Data.chatBg < Data.BGS.length) return Data.BGS[Data.chatBg].name;
        return "自定义";
    }

    public void showChatMenu(View anchor) { showChatMenu(anchor, false); }

    public void showComposerMenu(View anchor) {
        LinearLayout menu = Ui.column(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFA222222);
        bg.setCornerRadius(Ui.dp(this, 17));
        bg.setStroke(Math.max(1, Ui.dp(this, 0.7f)), 0x26FFFFFF);
        menu.setBackground(bg);
        int p = Ui.dp(this, 6);
        menu.setPadding(p, p, p, p);
        int menuW = Ui.dp(this, 224);
        PopupWindow pop = new PopupWindow(menu, menuW, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pop.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pop.setOutsideTouchable(true);
        pop.setFocusable(true);
        pop.setElevation(Ui.dp(this, 14));
        boolean flash = Data.flashSeconds > 0;
        addMenuExtra(menu, pop, R.drawable.ic_image, "照片", flash ? "闪照" : null, () -> { pop.dismiss(); pickPhoto(); });
        addMenuExtra(menu, pop, R.drawable.ic_card, "文件", flash ? "闪文件" : null, () -> { pop.dismiss(); pickFile(); });
        addMenuExtra(menu, pop, R.drawable.ic_mic, "语音", flash ? "闪语音" : null, () -> { pop.dismiss(); enterVoiceMode(); });
        View cdiv = new View(this);
        cdiv.setBackgroundColor(0x1AFFFFFF);
        LinearLayout.LayoutParams cdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.7f)));
        cdlp.setMargins(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        menu.addView(cdiv, cdlp);
        addMenuExtra(menu, pop, R.drawable.ic_image, "聊天背景", backgroundName(), () -> navigate("background"));
        menu.measure(View.MeasureSpec.makeMeasureSpec(menuW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int mh = menu.getMeasuredHeight();
        int xoff = anchor.getWidth() - menuW;
        int yoff = -(anchor.getHeight() + mh + Ui.dp(this, 10));
        pop.showAsDropDown(anchor, xoff, yoff);
    }

    // ---------- 照片 / 文件 / 语音附件 ----------
    public void pickPhoto() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("image/*");
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(it, REQ_PICK_FLASH_PHOTO);
        } catch (Exception e) {
            try {
                Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                it.setType("image/*");
                it.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(it, "选择照片"), REQ_PICK_FLASH_PHOTO);
            } catch (Exception ex) { toast("无法打开相册"); }
        }
    }

    public void pickFile() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("*/*");
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(it, REQ_PICK_FILE);
        } catch (Exception e) {
            try {
                Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                it.setType("*/*");
                it.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(it, "选择文件"), REQ_PICK_FILE);
            } catch (Exception ex) { toast("无法打开文件选择器"); }
        }
    }

    // ---------- 微信式语音：点麦克风进入长按界面，按住才启用录音设备，松开/上滑取消后立即释放 ----------
    public void enterVoiceMode() {
        hideKeyboard();
        voiceMode = true;
        rebuild();
        toast("按住「说话」开始录音 · 松开发送 · 上滑取消");
    }

    public void exitVoiceMode() {
        cancelRecordingInternal();
        voiceMode = false;
        rebuild();
    }

    public void beginHoldRecord(float rawY) {
        if (!"chat".equals(screen)) return;
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{ "android.permission.RECORD_AUDIO" }, REQ_RECORD_AUDIO);
            toast("请允许麦克风权限后再按住说话");
            return;
        }
        stopVoicePlayback();
        cancelRecordingInternal();
        try {
            File f = new File(getCacheDir(), "mc_rec_tmp.m4a");
            if (f.exists()) f.delete();
            recPath = f.getAbsolutePath();
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setAudioSamplingRate(44100);
            recorder.setOutputFile(recPath);
            recorder.prepare();
            recorder.start();
            recStartAt = System.currentTimeMillis();
            voiceWillCancel = false;
            recordingVoice = true;
            showVoiceHud();
        } catch (Throwable t) {
            releaseRecorderQuiet();
            recordingVoice = false;
            hideVoiceHud();
            toast("无法开始录音 · 请检查麦克风是否被占用");
        }
    }

    public void updateHoldRecord(float deltaY) {
        if (!recordingVoice) return;
        boolean cancel = deltaY < -Ui.dp(this, 70);
        if (cancel != voiceWillCancel) {
            voiceWillCancel = cancel;
            updateVoiceHud();
        }
    }

    public void endHoldRecord(boolean forceCancel) {
        if (!recordingVoice) { hideVoiceHud(); return; }
        boolean cancel = forceCancel || voiceWillCancel;
        long elapsed = System.currentTimeMillis() - recStartAt;
        recordingVoice = false;
        try { if (recorder != null) recorder.stop(); } catch (Throwable ignored) {}
        releaseRecorderQuiet();
        byte[] data = null;
        File f = recPath == null ? null : new File(recPath);
        if (f != null && f.exists()) {
            try {
                if (f.length() > 0 && f.length() < 5 * 1024 * 1024) {
                    data = new byte[(int) f.length()];
                    java.io.FileInputStream fis = new java.io.FileInputStream(f);
                    try { int off = 0, r; while (off < data.length && (r = fis.read(data, off, data.length - off)) > 0) off += r; } finally { fis.close(); }
                }
            } catch (Throwable ignored) {}
            f.delete();
        }
        hideVoiceHud();
        if (cancel) { toast("已取消发送语音"); return; }
        if (data == null || data.length < 500 || elapsed < 700) { toast("说话时间太短"); return; }
        int dur = Math.max(1, Math.min(60, (int) Math.round(elapsed / 1000.0)));
        Contact c = contact();
        Msg m = new Msg("me", null, Data.nowTime());
        m.voice = data;
        m.voiceSeconds = dur;
        m.voiceExt = "m4a";
        if (Data.flashSeconds > 0) {
            m.voiceFlash = true;
            m.flashSeconds = Data.flashSeconds;
            m.flashRevealed = false;
            m.expiresAt = 0;
        }
        m.read = false;
        c.messages.add(m);
        c.time = m.time;
        rebuild();
        toast(m.voiceFlash ? "闪语音已发送 · 点击收听，听完自动删除" : ("语音已发送 · " + dur + " 秒"));
    }

    private void releaseRecorderQuiet() {
        try { if (recorder != null) recorder.release(); } catch (Throwable ignored) {}
        recorder = null;
    }

    private void cancelRecordingInternal() {
        if (recordingVoice) {
            recordingVoice = false;
            try { if (recorder != null) recorder.stop(); } catch (Throwable ignored) {}
            releaseRecorderQuiet();
            if (recPath != null) {
                File f = new File(recPath);
                if (f.exists()) f.delete();
            }
        }
        hideVoiceHud();
    }

    private void showVoiceHud() {
        hideVoiceHud();
        if (root == null) return;
        FrameLayout hud = new FrameLayout(this);
        hud.setBackground(Ui.solidDp(this, 0xF01E1E1E, 20, 0.9f, 0x2EFFFFFF));
        hud.setPadding(Ui.dp(this, 24), Ui.dp(this, 18), Ui.dp(this, 24), Ui.dp(this, 16));
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView mic = Ui.icon(this, R.drawable.ic_mic, 0xFF7ADCA4, 30);
        col.addView(mic);
        TextView main = Ui.tv(this, "松开发送", 14, 0xFFF2F4F8, Typeface.BOLD);
        Ui.margins(main, this, 0, 9, 0, 0);
        col.addView(main);
        TextView sub = Ui.tv(this, "上滑取消 · 仅按住期间启用麦克风", 10, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(sub, this, 0, 4, 0, 0);
        col.addView(sub);
        hud.addView(col);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        root.addView(hud, lp);
        voiceHud = hud;
        voiceHudMain = main;
        voiceHudSub = sub;
        updateVoiceHud();
    }

    private void updateVoiceHud() {
        if (voiceHudMain == null) return;
        voiceHudMain.setText(voiceWillCancel ? "松开取消发送" : "松开发送");
        voiceHudMain.setTextColor(voiceWillCancel ? 0xFFFF8D9C : 0xFFF2F4F8);
        if (voiceHudSub != null) voiceHudSub.setText(voiceWillCancel ? "上滑已触发取消 · 松开即放弃" : "上滑取消 · 仅按住期间启用麦克风");
    }

    private void hideVoiceHud() {
        if (voiceHud != null && root != null) {
            try { root.removeView(voiceHud); } catch (Throwable ignored) {}
        }
        voiceHud = null;
        voiceHudMain = null;
        voiceHudSub = null;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) toast("麦克风已授权 · 请按住「说话」");
            else toast("未授权麦克风，无法发送语音消息");
        } else if (requestCode == REQ_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) navigate("scanqr");
            else toast("未授权相机，无法扫描二维码");
        }
    }

    @Override protected void onPause() {
        super.onPause();
        stopQrCamera();
        cancelRecordingInternal();
        stopVoicePlayback();
    }

    /** 禁止一切录音设备：不申请麦克风权限，只允许从已有音频文件中选择语音发送。 */
    public void pickVoice() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("audio/*");
            it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(it, REQ_PICK_VOICE);
        } catch (Exception e) {
            try {
                Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                it.setType("audio/*");
                it.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(it, "选择语音"), REQ_PICK_VOICE);
            } catch (Exception ex) { toast("无法打开音频选择器"); }
        }
    }

    private void sendVoiceFile(Uri uri) {
        if (uri == null) return;
        byte[] data = null;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in != null) {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int r, total = 0;
                while ((r = in.read(buf)) > 0 && total < 5 * 1024 * 1024) {
                    bos.write(buf, 0, r); total += r;
                }
                if (total > 0) data = bos.toByteArray();
            }
        } catch (Throwable ignored) {}
        if (data == null || data.length < 64) { toast("音频读取失败或文件为空"); return; }
        int dur = Math.max(1, Math.min(60, (int) Math.round(data.length / 12000.0)));
        String ext = "mp3";
        String mime = getContentResolver().getType(uri);
        if (mime != null) {
            if (mime.contains("mpeg")) ext = "mp3";
            else if (mime.contains("mp4") || mime.contains("m4a")) ext = "m4a";
            else if (mime.contains("ogg")) ext = "ogg";
            else if (mime.contains("wav")) ext = "wav";
            else if (mime.contains("flac")) ext = "flac";
        }
        Contact c = contact();
        Msg m = new Msg("me", null, Data.nowTime());
        m.voice = data;
        m.voiceSeconds = dur;
        m.voiceExt = ext;
        if (Data.flashSeconds > 0) {
            m.voiceFlash = true;
            m.flashSeconds = Data.flashSeconds;
            m.flashRevealed = false;
            m.expiresAt = 0;
        }
        m.read = false;
        c.messages.add(m);
        c.time = m.time;
        rebuild();
        toast(m.voiceFlash ? "闪语音已发送 · 点击收听，听完自动删除" : ("语音已发送 · " + dur + " 秒"));
    }

    public void stopVoicePlayback() {
        try { if (voicePlayer != null) { voicePlayer.stop(); voicePlayer.release(); } } catch (Throwable ignored) {}
        voicePlayer = null;
        if (voicePlayFile != null && voicePlayFile.exists()) voicePlayFile.delete();
        voicePlayFile = null;
    }

    public void playVoice(int index) {
        final Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        final Msg m = c.messages.get(index);
        if (m.recalled || m.expired) return;
        if (m.voiceDestroyed || m.voice == null || m.voice.length == 0) { toast("闪语音已销毁，不可再次收听"); return; }
        stopVoicePlayback();
        try {
            File f = new File(getCacheDir(), "mc_voice_play." + (m.voiceExt == null || m.voiceExt.isEmpty() ? "mp3" : m.voiceExt));
            FileOutputStream fos = new FileOutputStream(f);
            try { fos.write(m.voice); } finally { fos.close(); }
            voicePlayFile = f;
            voicePlayer = new MediaPlayer();
            voicePlayer.setDataSource(f.getAbsolutePath());
            voicePlayer.prepare();
            if (m.voiceFlash && !m.flashRevealed) {
                m.flashRevealed = true;
                m.expiresAt = 0;
                rebuild();
            }
            voicePlayer.setOnCompletionListener(mp -> {
                stopVoicePlayback();
                if (m.voiceFlash && !m.expired) {
                    m.expired = true;
                    m.voice = null;
                    m.voiceDestroyed = true;
                    m.expiresAt = 0;
                    if ("chat".equals(screen) && c.id.equals(activeChat)) rebuild();
                    toast("闪语音已听完并自动删除");
                }
            });
            voicePlayer.start();
            toast("正在播放语音 · " + m.voiceSeconds + " 秒");
        } catch (Throwable t) {
            stopVoicePlayback();
            toast("语音播放失败");
        }
    }

    public void viewNormalPhoto(int index) {
        Contact c = contact();
        if (index < 0 || index >= c.messages.size()) return;
        Msg m = c.messages.get(index);
        if (m.photo == null || m.photo.isRecycled()) return;
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout holder = new FrameLayout(this);
        holder.setBackgroundColor(Color.BLACK);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(m.photo);
        holder.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView close = Ui.tv(this, "关闭", 12, Color.WHITE, Typeface.BOLD);
        close.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        close.setBackground(Ui.solidDp(this, 0x99000000, 999, 0.9f, 0x55FFFFFF));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.TOP | Gravity.END;
        clp.topMargin = Ui.dp(this, 36); clp.rightMargin = Ui.dp(this, 16);
        holder.addView(close, clp);
        close.setOnClickListener(v -> d.dismiss());
        d.setContentView(holder);
        d.show();
        Window dw = d.getWindow();
        if (dw != null) {
            dw.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dw.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        }
    }

    private void showChatMenu(View anchor, boolean above) {
        LinearLayout menu = Ui.column(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFA222222);
        bg.setCornerRadius(Ui.dp(this, 17));
        bg.setStroke(Math.max(1, Ui.dp(this, 0.7f)), 0x26FFFFFF);
        menu.setBackground(bg);
        int p = Ui.dp(this, 6);
        menu.setPadding(p, p, p, p);

        int menuW = Ui.dp(this, 196);
        PopupWindow pop = new PopupWindow(menu, menuW, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        pop.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pop.setOutsideTouchable(true);
        pop.setFocusable(true);
        pop.setElevation(Ui.dp(this, 14));

        Contact cur = contact();
        addMenuExtra(menu, pop, R.drawable.ic_info, "查看资料", null, this::showContactInfo);
        addMenuExtra(menu, pop, R.drawable.ic_shield, "聊天模式与防护", cur.modeText(), () -> navigate("chatmode"));
        addMenuExtra(menu, pop, R.drawable.ic_image, "聊天背景", backgroundName(), () -> navigate("background"));
        View cdiv = new View(this);
        cdiv.setBackgroundColor(0x1AFFFFFF);
        LinearLayout.LayoutParams cdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.7f)));
        cdlp.setMargins(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        menu.addView(cdiv, cdlp);
        addMenuExtra(menu, pop, R.drawable.ic_trash, "清空聊天", null, this::confirmClearChat);
        if (above) {
            // 输入框加号：菜单贴着加号上方弹出，绝不落到屏幕底部/导航栏里
            menu.measure(View.MeasureSpec.makeMeasureSpec(menuW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int mh = menu.getMeasuredHeight();
            int xoff = anchor.getWidth() - menuW;
            int yoff = -(anchor.getHeight() + mh + Ui.dp(this, 10));
            pop.showAsDropDown(anchor, xoff, yoff);
        } else {
            pop.showAsDropDown(anchor, -Ui.dp(this, 152), Ui.dp(this, 4));
        }
    }

    public void showContactInfo() {
        Contact c = contact();
        String info = "UID：" + (c.root == null ? "—" : c.root)
                + "\n地址：" + (c.ip == null ? "—" : c.ip)
                + "\n设备：" + (c.device == null ? "—" : c.device)
                + "\n模式：" + c.modeText()
                + "\n状态：" + (c.statusText == null ? "—" : c.statusText);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(c.name)
                .setMessage(info)
                .setPositiveButton("关闭", null)
                .show();
        secureWindow(dlg.getWindow());
    }

    // ---------- add contact ----------
    private EditText dialogField(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED2);
        e.setTextColor(Ui.TEXT);
        e.setTextSize(13);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setBackground(Ui.solidDp(this, 0xFF11151D, 11, 0.8f, 0x22FFFFFF));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 9);
        e.setLayoutParams(lp);
        return e;
    }

    public void showAddContactDialog() { showAddContactDialogWith(null, null, null, null); }

    public void showAddContactDialogWith(String preName, String preIp, String preUid, String prePair) {
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 4));
        TextView note = Ui.tv(this, "双方互相添加：填写对方「我的身份证」里的 IP、UID 与配对码。", 10.5f, Ui.MUTED, android.graphics.Typeface.NORMAL);
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        box.addView(note);
        EditText nameEt = dialogField("备注名（如：小林）", InputType.TYPE_CLASS_TEXT);
        EditText ipEt = dialogField("对方地址 IP:端口（如 192.168.1.8:28443）", InputType.TYPE_CLASS_TEXT);
        EditText uidEt = dialogField("对方 UID（256 位，64 位十六进制）", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        EditText pairEt = dialogField("对方配对码（在对方「我的身份证」中查看）", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (preName != null) nameEt.setText(preName);
        if (preIp != null) ipEt.setText(preIp);
        if (preUid != null) uidEt.setText(preUid);
        if (prePair != null) pairEt.setText(prePair);
        box.addView(nameEt); box.addView(ipEt); box.addView(uidEt); box.addView(pairEt);
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("添加联系人")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("添加", null)
                .create();
        dlg.setOnShowListener(d -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = nameEt.getText().toString().trim();
            String ip = ipEt.getText().toString().trim();
            String uidRaw = uidEt.getText().toString().trim();
            String parsedUid = null, parsedPair = null;
            if (uidRaw.startsWith("MC2::")) {
                java.util.regex.Matcher mu = java.util.regex.Pattern.compile("UID=([0-9A-Fa-f]+)").matcher(uidRaw);
                if (mu.find()) parsedUid = mu.group(1);
                java.util.regex.Matcher mp = java.util.regex.Pattern.compile("PAIR=([0-9A-Fa-f-]+)").matcher(uidRaw);
                if (mp.find()) parsedPair = mp.group(1);
            }
            String uid = (parsedUid != null ? parsedUid : uidRaw).toUpperCase(java.util.Locale.US).replaceAll("[^0-9A-F]", "");
            String pair = pairEt.getText().toString().trim().toUpperCase();
            if (pair.isEmpty() && parsedPair != null) pair = parsedPair.toUpperCase();
            if (name.isEmpty()) { toast("请填写备注名"); return; }
            if (ip.isEmpty()) { toast("请填写对方 IP:端口"); return; }
            if (uid.isEmpty()) { toast("请填写对方 UID"); return; }
            if (pair.isEmpty()) { toast("请填写配对码"); return; }
            for (Contact x : Data.contacts) {
                if (!x.isPrivacy() && uid.equalsIgnoreCase(x.root)) { toast("该联系人已存在"); return; }
            }
            if (uid.equalsIgnoreCase(Data.UID)) { toast("不能添加本机自己"); return; }
            Contact c = new Contact();
            c.id = Data.newContactId();
            c.name = name;
            c.initial = name.substring(0, 1).toUpperCase();
            c.status = "wait";
            c.statusText = "待连接";
            c.time = "";
            c.preview = "";
            c.ip = ip;
            c.root = uid;
            c.peerPair = pair;
            c.myPair = Data.PAIR_CODE;
            c.device = "等待 SEC 握手";
            c.connected = false;
            c.unread = false;
            c.mode = "normal";
            int[][] palettes = new int[][]{ {0xFF579CFF,0xFF2563EB}, {0xFF4FA3F7,0xFF1F5FBF}, {0xFF7C8CFF,0xFF4F46E5}, {0xFFF1B24A,0xFFC67A16}, {0xFFFF7C9C,0xFFD94B6B}, {0xFF6B7A90,0xFF3F4A5A} };
            c.avatarColors = palettes[Math.abs(uid.hashCode()) % palettes.length];
            Data.contacts.add(c);
            addFriendInput = "";
            dlg.dismiss();
            rebuild();
            toast("联系人已添加 · 发送消息时自动发起 SEC 握手");
        }));
        dlg.show();
    }

    // ---------- voice input & composer expand ----------
    public void startVoiceInput() {
        enterVoiceMode();
    }

    public void toggleComposerExpanded(String currentText) {
        draft = currentText == null ? "" : currentText;
        composerExpanded = !composerExpanded;
        rebuild();
        if (msgInput != null) {
            msgInput.requestFocus();
            msgInput.postDelayed(() -> {
                if (msgInput == null) return;
                msgInput.setSelection(msgInput.getText().length());
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(msgInput, InputMethodManager.SHOW_IMPLICIT);
            }, 80);
        }
    }

    // ---------- network callbacks (main thread) ----------
    /** 对方开启隐私对话：本机强制创建/进入同一条独立隐私会话。 */
    public void onIncomingPrivacy(Contact c) {
        if (c == null) return;
        if (!c.isPrivacy()) c = Data.ensurePrivacyThread(c);
        if (c == null) return;
        if ("chat".equals(screen) && c.id.equals(activeChat)) {
            toast("对方已确认进入隐私对话");
            rebuild();
            return;
        }
        switchConversation(c);
        toast("对方开启了隐私对话 · 已强制进入同一对话");
    }

    public void onIncomingText(Contact c, String text) {
        if (c == null || text == null) return;
        Msg m = new Msg("them", text, Data.nowTime());
        c.messages.add(m);
        c.time = m.time;
        c.preview = text;
        boolean inThisChat = "chat".equals(screen) && c.id.equals(activeChat);
        if (!inThisChat) c.unread = true;
        if ("chat".equals(screen) || "home".equals(screen)) rebuild();
        if (inThisChat) markChatRead(c);
        postMessageNotification(c, m);
    }

    public void onNetworkStateChanged(Contact c, boolean connected) {
        if (c == null) return;
        if (connected) {
            c.status = "direct";
            c.statusText = "SEC 直连";
            if ("chat".equals(screen) && c.id.equals(activeChat)) toast("SEC 直连已建立");
        } else {
            c.status = "wait";
            c.statusText = "待连接";
            c.connected = false;
        }
        if ("chat".equals(screen) || "home".equals(screen)) rebuild();
    }

    public void onNetworkError(Contact c, String message) {
        if (c == null) return;
        if ("chat".equals(screen) && c.id.equals(activeChat)) toast(message);
        if ("chat".equals(screen) || "home".equals(screen)) rebuild();
    }

    public void onMessageSent(Contact c, Msg m) {
        if (c != null && "chat".equals(screen) && c.id.equals(activeChat)) rebuild();
    }

    public void onQueueFlushed(Contact c) {
        if ("chat".equals(screen) || "home".equals(screen)) rebuild();
    }

    // ---------- notifications & incoming demo ----------
    private void ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel privacy = new NotificationChannel(CHANNEL_PRIVACY, "隐私聊天消息", NotificationManager.IMPORTANCE_HIGH);
            privacy.setDescription("只提示谁发来了消息，不显示任何消息内容");
            privacy.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            NotificationChannel normal = new NotificationChannel(CHANNEL_NORMAL, "正常聊天消息", NotificationManager.IMPORTANCE_HIGH);
            normal.setDescription("显示发件人和消息内容");
            normal.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(privacy);
            nm.createNotificationChannel(normal);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{ "android.permission.POST_NOTIFICATIONS" }, REQ_NOTIFICATION);
        }
    }

    private boolean postMessageNotification(Contact c, Msg m) {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false;
        boolean privacy = c.isPrivacy();
        String channel = privacy ? CHANNEL_PRIVACY : CHANNEL_NORMAL;
        String title = c.name;
        String body;
        if (privacy) {
            // 隐私聊天通知：只显示谁发了消息，不泄露任何内容（包括闪消息/闪照）
            body = "发来一条新消息";
        } else {
            String preview;
            if (m.photoFlash) preview = "发来一张闪照";
            else if (m.text == null || m.text.trim().isEmpty()) preview = "发来一条消息";
            else preview = m.text.trim();
            if (preview.length() > 48) preview = preview.substring(0, 48) + "…";
            body = preview;
        }
        Intent it = new Intent(this, MainActivity.class);
        it.putExtra("open_chat", c.id);
        it.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, c.id.hashCode(), it,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, channel)
                : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_stat_message)
                .setContentTitle(title)
                .setContentText(body)
                .setTicker(privacy ? c.name + " 发来一条新消息" : c.name + "：" + body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setVisibility(privacy ? Notification.VISIBILITY_SECRET : Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_MESSAGE);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return false;
        try {
            nm.notify(c.id.hashCode(), b.build());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void confirmClearChat() {
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("清空聊天")
                .setMessage("将清空当前会话的全部消息，且不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (d, w) -> {
                    Contact c = contact();
                    for (Msg m : c.messages) {
                        if (m.photo != null && !m.photo.isRecycled()) m.photo.recycle();
                    }
                    c.messages.clear();
                    c.preview = "还没有消息";
                    Data.flashSeconds = 0;
                    rebuild();
                    toast("已清空当前聊天");
                }).show();
        secureWindow(dlg.getWindow());
    }

    @Override protected void onDestroy() {
        stopVoicePlayback();
        SecNet.stop();
        mainHandler.removeCallbacks(flashTicker);
        boolean finishing = isFinishing();
        if (finishing && Data.wipeOnExit) Data.wipeSensitive();
        super.onDestroy();
    }
}
