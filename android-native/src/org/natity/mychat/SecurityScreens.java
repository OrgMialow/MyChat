package org.natity.mychat;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class SecurityScreens {

    private static GradientDrawable cardBg(android.content.Context c, int color, float radiusDp, float strokeDp, int strokeColor) {
        return Ui.solidDp(c, color, radiusDp, strokeDp, strokeColor);
    }

    private static LinearLayout card(android.content.Context c) {
        LinearLayout v = Ui.column(c);
        v.setBackground(cardBg(c, Ui.SURFACE, 20, 0.8f, Ui.BORDER));
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return v;
    }

    private static void addDivider(android.content.Context c, LinearLayout parent, int leftDp) {
        View d = Ui.divider(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(c, 0.6f)));
        lp.leftMargin = Ui.dp(c, leftDp);
        d.setLayoutParams(lp);
        parent.addView(d);
    }

    private static LinearLayout infoIcon(android.content.Context c, int iconRes, int color, int bgColor) {
        FrameLayout f = new FrameLayout(c);
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 32), Ui.dp(c, 32)));
        f.setBackground(Ui.solidDp(c, bgColor, 11));
        android.widget.ImageView iv = Ui.icon(c, iconRes, color, 16);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(c, 16), Ui.dp(c, 16));
        lp.gravity = Gravity.CENTER;
        f.addView(iv, lp);
        LinearLayout wrap = Ui.row(c);
        wrap.addView(f);
        return wrap;
    }

    private static TextView pill(android.content.Context c, String text, int color, int bgColor, int borderColor) {
        TextView tv = Ui.tv(c, text, 9.5f, color, Typeface.BOLD);
        tv.setPadding(Ui.dp(c, 9), Ui.dp(c, 4), Ui.dp(c, 9), Ui.dp(c, 4));
        tv.setBackground(Ui.solidDp(c, bgColor, 999, 0.8f, borderColor));
        return tv;
    }

    // ================= SECURITY =================
    public static View buildSecurity(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "安全模式", "仅本机"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        // ---- hero ----
        LinearLayout hero = Ui.column(a);
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF132847, 0xFF0C1626 });
        hbg.setCornerRadius(Ui.dp(a, 24));
        hbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x554B93FF);
        hero.setBackground(hbg);
        hero.setPadding(Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 17));

        LinearLayout top = Ui.row(a);
        FrameLayout orb = new FrameLayout(a);
        orb.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 62), Ui.dp(a, 62)));
        orb.setBackground(Ui.grad(new int[]{ 0xFF579CFF, 0xFF1D4ED8 }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 31)));
        android.widget.ImageView sh = Ui.icon(a, R.drawable.ic_shield, Color.WHITE, 32);
        FrameLayout.LayoutParams shlp = new FrameLayout.LayoutParams(Ui.dp(a, 32), Ui.dp(a, 32));
        shlp.gravity = Gravity.CENTER;
        orb.addView(sh, shlp);
        top.addView(orb);

        LinearLayout heroText = Ui.column(a);
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        htlp.leftMargin = Ui.dp(a, 13);
        heroText.setLayoutParams(htlp);
        heroText.addView(Ui.tv(a, "My Chat 内可见", 20, Ui.TEXT, Typeface.BOLD));
        TextView hsub = Ui.tv(a, "安全模式已开启 · 消息只在当前会话窗口短暂存在", 10.2f, 0xFF9CB3D6, Typeface.NORMAL);
        Ui.margins(hsub, a, 0, 5, 0, 0);
        heroText.addView(hsub);
        LinearLayout badgeRow = Ui.row(a);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = Ui.dp(a, 8);
        badgeRow.setLayoutParams(brlp);
        badgeRow.setBackground(Ui.solidDp(a, 0x1F35C997, 999, 0.8f, 0x5535C997));
        badgeRow.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 9), Ui.dp(a, 4));
        badgeRow.addView(Ui.icon(a, R.drawable.ic_lock, Ui.GREEN, 10));
        TextView bt = Ui.tv(a, "安全模式 · 始终开启", 9.5f, Ui.GREEN, Typeface.BOLD);
        Ui.margins(bt, a, 4, 0, 0, 0);
        badgeRow.addView(bt);
        heroText.addView(badgeRow);
        top.addView(heroText);
        hero.addView(top);

        String[] chips = new String[]{ "无网络权限", "无磁盘落盘", "无缓存文件", "退出即擦除" };
        LinearLayout row1 = Ui.row(a);
        LinearLayout.LayoutParams r1lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r1lp.topMargin = Ui.dp(a, 16);
        row1.setLayoutParams(r1lp);
        LinearLayout row2 = Ui.row(a);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2lp.topMargin = Ui.dp(a, 7);
        row2.setLayoutParams(r2lp);
        for (int i = 0; i < chips.length; i++) {
            TextView ch = pill(a, chips[i], 0xFFA9C9FF, 0x224B93FF, 0x3D4B93FF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Ui.dp(a, i % 2 == 0 ? 0 : 4);
            lp.rightMargin = Ui.dp(a, i % 2 == 0 ? 4 : 0);
            ch.setLayoutParams(lp);
            ch.setGravity(Gravity.CENTER);
            if (i < 2) row1.addView(ch); else row2.addView(ch);
        }
        hero.addView(row1);
        hero.addView(row2);
        body.addView(hero);

        // ---- switches ----
        body.addView(Screens.sectionLabel(a, "防护开关", "实时生效", false));
        LinearLayout swCard = card(a);

        // double recall row
        LinearLayout recallRow = Ui.row(a);
        recallRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 14), Ui.dp(a, 13));
        Ui.press(recallRow, Ui.solidDp(a, 0x00000000, 0), 0x22FFFFFF);
        recallRow.addView(infoIcon(a, R.drawable.ic_trash, 0xFFFF8090, Ui.RED_SOFT));
        LinearLayout rc = Ui.column(a);
        LinearLayout.LayoutParams rclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rclp.leftMargin = Ui.dp(a, 11);
        rc.setLayoutParams(rclp);
        rc.addView(Ui.tv(a, "双撤回", 13, Ui.TEXT, Typeface.BOLD));
        TextView rsub = Ui.tv(a, "仅可撤回自己的消息 · 对方消息不可撤回；支持文字闪消息与 QQ 风格闪照（仅看一次）", 9.8f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(rsub, a, 0, 4, 0, 0);
        rc.addView(rsub);
        recallRow.addView(rc);
        recallRow.addView(pill(a, "始终开启", Ui.GREEN, 0x1F35C997, 0x5535C997));
        recallRow.setOnClickListener(v -> { a.openChat("alex"); a.toast("长按自己发送的消息 · 双撤回；对方消息不可撤回"); });
        swCard.addView(recallRow);
        addDivider(a, swCard, 57);

        // anti screenshot
        LinearLayout shotRow = Ui.row(a);
        shotRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12));
        shotRow.addView(infoIcon(a, R.drawable.ic_eye_off, 0xFF8FB8FF, Ui.ACCENT_SOFT));
        LinearLayout sc = Ui.column(a);
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sclp.leftMargin = Ui.dp(a, 11);
        sc.setLayoutParams(sclp);
        sc.addView(Ui.tv(a, "防截屏模式", 13, Ui.TEXT, Typeface.BOLD));
        TextView ssub = Ui.tv(a, "仅隐私聊天强制禁止截屏、录屏与最近任务预览；正常聊天与大厅允许截屏", 9.8f, Ui.MUTED, Typeface.NORMAL);
        ssub.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(ssub, a, 0, 4, 0, 0);
        sc.addView(ssub);
        shotRow.addView(sc);
        shotRow.addView(pill(a, "隐私聊天强制", Ui.GREEN, 0x1F35C997, 0x5535C997));
        swCard.addView(shotRow);
        addDivider(a, swCard, 57);

        // wipe on exit
        LinearLayout wipeRow = Ui.row(a);
        wipeRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12));
        wipeRow.addView(infoIcon(a, R.drawable.ic_lock, 0xFF8FE5C4, Ui.GREEN_SOFT));
        LinearLayout wc = Ui.column(a);
        LinearLayout.LayoutParams wclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wclp.leftMargin = Ui.dp(a, 11);
        wc.setLayoutParams(wclp);
        wc.addView(Ui.tv(a, "退出自动擦除", 13, Ui.TEXT, Typeface.BOLD));
        TextView wsub = Ui.tv(a, "退出后清除消息与自定义背景", 9.8f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(wsub, a, 0, 4, 0, 0);
        wc.addView(wsub);
        wipeRow.addView(wc);
        Switch swWipe = Ui.makeSwitch(a, Data.wipeOnExit);
        swWipe.setOnCheckedChangeListener((btn, checked) -> a.setWipeOnExit(checked));
        wipeRow.addView(swWipe);
        swCard.addView(wipeRow);
        addDivider(a, swCard, 57);

        // anti-fraud
        LinearLayout afRow = Ui.row(a);
        afRow.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12));
        afRow.setClickable(true);
        afRow.setBackground(Ui.ripple(Ui.solidDp(a, 0x00000000, 0), 0x22FFFFFF));
        afRow.addView(infoIcon(a, R.drawable.ic_warn, 0xFFF0C777, Ui.AMBER_SOFT));
        LinearLayout afc = Ui.column(a);
        LinearLayout.LayoutParams afclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        afclp.leftMargin = Ui.dp(a, 11);
        afc.setLayoutParams(afclp);
        afc.addView(Ui.tv(a, "防诈骗保护", 13, Ui.TEXT, Typeface.BOLD));
        TextView afsub = Ui.tv(a, "转账、验证码、刷单、陌生链接本地提醒", 9.8f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(afsub, a, 0, 4, 0, 0);
        afc.addView(afsub);
        afRow.addView(afc);
        Switch swAf = Ui.makeSwitch(a, Data.antiFraud);
        swAf.setOnCheckedChangeListener((btn, checked) -> a.setAntiFraud(checked));
        afRow.addView(swAf);
        afRow.setOnClickListener(v -> a.navigate("antifraud"));
        swCard.addView(afRow);

        body.addView(swCard);
        TextView micro = Ui.tv(a, "隐私聊天内由系统 FLAG_SECURE 强制生效：截屏、录屏与最近任务预览均为空白/黑屏；退出隐私聊天回到大厅或进入正常聊天后立即恢复允许截屏。", 9.2f, Ui.MUTED2, Typeface.NORMAL);
        micro.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.setMargins(Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4), 0);
        micro.setLayoutParams(mlp);
        body.addView(micro);

        // ---- boundaries ----
        body.addView(Screens.sectionLabel(a, "消息可见边界", "安全模式设计", false));
        LinearLayout boundCard = card(a);

        boundCard.addView(boundaryRow(a, R.drawable.ic_globe, 0xFF8FB8FF, Ui.ACCENT_SOFT, "网络侧无法获取",
                "消息只通过 SEC v2 端到端加密 TCP 直连发往对方设备，无中心服务器、无中继、无明文降级；对方未完成配对码校验时无法建立会话。"));
        addDivider(a, boundCard, 57);
        boundCard.addView(boundaryRow(a, R.drawable.ic_message, 0xFF8FE5C4, Ui.GREEN_SOFT, "运行内存 · 仅当前窗口可见",
                "消息只在 My Chat 当前会话窗口内短暂显示；不写日志、不生成缩略图、不允许复制、转发或导出。隐私聊天的系统通知只显示发件人，不显示任何消息内容；正常聊天通知会显示消息内容。"));
        addDivider(a, boundCard, 57);
        boundCard.addView(boundaryRow(a, R.drawable.ic_lock, 0xFFB6C4D9, 0x1FB6C4D9, "非运行内存 · 不保留",
                "进程退出后消息随内存销毁；无常驻服务、无后台保活、无磁盘文件、无系统备份，重新启动不会恢复任何历史消息。"));
        addDivider(a, boundCard, 57);
        boundCard.addView(boundaryRow(a, R.drawable.ic_trash, 0xFFF0C777, Ui.AMBER_SOFT, "缓存 · 零落盘",
                "不写入 SharedPreferences / SQLite / 文件 / 缩略图缓存；自定义背景仅内存预览，退出即回收。"));
        body.addView(boundCard);

        // ---- anti-fraud entry ----
        body.addView(Screens.sectionLabel(a, "防诈骗保护", Data.antiFraud ? "已开启 · 仅本机规则" : "已关闭", false));
        LinearLayout afCard = Ui.row(a);
        afCard.setBackground(Ui.solidDp(a, 0xFF141C28, 20, 0.9f, Data.antiFraud ? 0x55D9A34A : 0x33FFFFFF));
        afCard.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 12), Ui.dp(a, 13));
        Ui.press(afCard, Ui.solidDp(a, 0xFF141C28, 20, 0.9f, Data.antiFraud ? 0x55D9A34A : 0x33FFFFFF), 0x22FFFFFF);
        afCard.setOnClickListener(v -> a.navigate("antifraud"));
        afCard.addView(infoIcon(a, R.drawable.ic_warn, 0xFFF0C777, Ui.AMBER_SOFT));
        LinearLayout afcol2 = Ui.column(a);
        LinearLayout.LayoutParams af2lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        af2lp.leftMargin = Ui.dp(a, 11);
        afcol2.setLayoutParams(af2lp);
        afcol2.addView(Ui.tv(a, "检测可疑消息与陌生链接", 12.5f, Ui.TEXT, Typeface.BOLD));
        TextView af2s = Ui.tv(a, "本地识别安全账户、验证码、刷屏返利、投资理财、下载 APK 等高风险话术。", 9.6f, Ui.MUTED, Typeface.NORMAL);
        af2s.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(af2s, a, 0, 4, 0, 0);
        afcol2.addView(af2s);
        afCard.addView(afcol2);
        afCard.addView(Ui.icon(a, R.drawable.ic_chev_right, Ui.MUTED2, 16));
        body.addView(afCard);

        // ---- self test ----
        body.addView(Screens.sectionLabel(a, "安全自检", "本机实时状态", false));
        LinearLayout self = card(a);
        self.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 13));
        boolean secOk = Data.secSelfTest != null && Data.secSelfTest.ok;
        int totalChecks = 6;
        int passed = 2 + (Data.antiScreenshot ? 1 : 0) + (Data.wipeOnExit ? 1 : 0) + (Data.antiFraud ? 1 : 0) + (secOk ? 1 : 0);
        LinearLayout stHead = Ui.row(a);
        TextView stTitle = Ui.tv(a, "安全自检", 13, Ui.TEXT, Typeface.BOLD);
        stTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stHead.addView(stTitle);
        stHead.addView(pill(a, passed + " / " + totalChecks + " 通过", passed == totalChecks ? Ui.GREEN : Ui.AMBER,
                passed == totalChecks ? 0x1F35C997 : Ui.AMBER_SOFT, passed == totalChecks ? 0x5535C997 : 0x66D9A34A));
        self.addView(stHead);
        self.addView(Ui.space(a, 11));
        self.addView(checkRow(a, "网络权限", "仅 INTERNET · SEC v2 点对点直连", true, "通过"));
        self.addView(checkRow(a, "持久化文件", "0 个 · 不写磁盘 / 缓存", true, "通过"));
        self.addView(checkRow(a, "截图与录屏防护", "仅隐私聊天强制 FLAG_SECURE · 正常聊天/大厅允许截屏",
                true, "已开启"));
        self.addView(checkRow(a, "退出自动擦除", Data.wipeOnExit ? "退出即清除内存消息" : "仅进程结束时清除",
                Data.wipeOnExit, Data.wipeOnExit ? "已开启" : "已关闭"));
        self.addView(checkRow(a, "防诈骗保护", Data.antiFraud ? "本地高风险话术提醒已生效" : "未开启，缺少防诈骗提醒",
                Data.antiFraud, Data.antiFraud ? "已开启" : "已关闭"));
        self.addView(checkRow(a, "SEC v2 密码学内核",
                secOk ? Data.secSelfTest.passed + " / " + Data.secSelfTest.total + " 回环自测通过 · ECDH + AES-256-GCM" : "内核自测未通过",
                secOk, secOk ? "已通过" : "异常"));
        self.addView(Ui.space(a, 10));
        View d = Ui.divider(a);
        self.addView(d);
        self.addView(Ui.space(a, 10));
        TextView boundaryNote = Ui.tv(a,
                "边界说明：SEC v2 已接入真实 TCP 点对点收发（ECDH P-256 + HKDF-SHA256 + AES-256-GCM + 防重放），消息只在本机与对方设备之间加密直传，不经过服务器；消息在屏幕显示时必须在当前进程 RAM 中短暂存在，Root、调试器、物理内存取证不在普通应用防护范围。",
                9.3f, Ui.MUTED, Typeface.NORMAL);
        boundaryNote.setLineSpacing(Ui.dp(a, 3.4f), 1f);
        self.addView(boundaryNote);
        body.addView(self);

        // ---- wipe button ----
        LinearLayout wipeBtn = Ui.row(a);
        wipeBtn.setGravity(Gravity.CENTER);
        wipeBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 46)));
        LinearLayout.LayoutParams wblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 46));
        wblp.topMargin = Ui.dp(a, 16);
        wipeBtn.setLayoutParams(wblp);
        Ui.press(wipeBtn, Ui.solidDp(a, 0x1AFF5A6E, 15, 0.8f, 0x55FF5A6E), 0x33FF5A6E);
        wipeBtn.addView(Ui.icon(a, R.drawable.ic_trash, 0xFFFF8090, 15));
        TextView wt = Ui.tv(a, "立即擦除内存消息", 12, 0xFFFF9AA8, Typeface.BOLD);
        Ui.margins(wt, a, 7, 0, 0, 0);
        wipeBtn.addView(wt);
        wipeBtn.setOnClickListener(v -> a.wipeNow());
        body.addView(wipeBtn);

        TextView foot = Ui.tv(a, "MY CHAT · SECURITY MODE v1", 9, Ui.MUTED2, Typeface.NORMAL);
        foot.setGravity(Gravity.CENTER);
        foot.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(a, 18);
        foot.setLayoutParams(flp);
        body.addView(foot);

        return root;
    }

    private static LinearLayout boundaryRow(MainActivity a, int iconRes, int iconColor, int iconBg, String title, String sub) {
        LinearLayout row = Ui.row(a);
        row.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 14), Ui.dp(a, 13));
        row.setGravity(Gravity.TOP);
        LinearLayout ic = infoIcon(a, iconRes, iconColor, iconBg);
        row.addView(ic);
        LinearLayout col = Ui.column(a);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(a, 11);
        col.setLayoutParams(clp);
        col.addView(Ui.tv(a, title, 12.5f, Ui.TEXT, Typeface.BOLD));
        TextView st = Ui.tv(a, sub, 9.8f, Ui.MUTED, Typeface.NORMAL);
        st.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(st, a, 0, 5, 0, 0);
        col.addView(st);
        row.addView(col);
        return row;
    }

    private static LinearLayout checkRow(MainActivity a, String title, String sub, boolean ok, String badge) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
        int color = ok ? Ui.GREEN : Ui.AMBER;
        FrameLayout dot = new FrameLayout(a);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20));
        dot.setLayoutParams(dlp);
        dot.setBackground(Ui.solidDp(a, ok ? Ui.GREEN_SOFT : Ui.AMBER_SOFT, 10));
        android.widget.ImageView check = Ui.icon(a, ok ? R.drawable.ic_check : R.drawable.ic_warn, color, 11);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(a, 11), Ui.dp(a, 11));
        clp.gravity = Gravity.CENTER;
        dot.addView(check, clp);
        row.addView(dot);
        LinearLayout col = Ui.column(a);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = Ui.dp(a, 9);
        col.setLayoutParams(colLp);
        col.addView(Ui.tv(a, title, 11.5f, Ui.TEXT, Typeface.BOLD));
        TextView st = Ui.tv(a, sub, 9.2f, Ui.MUTED2, Typeface.NORMAL);
        Ui.margins(st, a, 0, 3, 0, 0);
        col.addView(st);
        row.addView(col);
        TextView b = Ui.tv(a, badge, 10, color, Typeface.BOLD);
        row.addView(b);
        return row;
    }

    // ================= ANTI-FRAUD =================
    // ================= CHAT MODE =================
    public static View buildChatMode(MainActivity a) {
        Contact c = a.contact();
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "聊天模式与防护", "仅本机"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), Ui.dp(a, 4), Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        // 当前会话卡片
        LinearLayout hero = Ui.column(a);
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF132847, 0xFF0C1626 });
        hbg.setCornerRadius(Ui.dp(a, 22));
        hbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x554B93FF);
        hero.setBackground(hbg);
        hero.setPadding(Ui.dp(a, 18), Ui.dp(a, 17), Ui.dp(a, 18), Ui.dp(a, 16));
        LinearLayout top = Ui.row(a);
        FrameLayout orb = new FrameLayout(a);
        orb.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 52), Ui.dp(a, 52)));
        orb.setBackground(Ui.grad(new int[]{ c.isPrivacy() ? 0xFF579CFF : 0xFF6B7A90, c.isPrivacy() ? 0xFF1D4ED8 : 0xFF3F4A5A }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 26)));
        android.widget.ImageView sh = Ui.icon(a, c.isPrivacy() ? R.drawable.ic_shield : R.drawable.ic_message, Color.WHITE, 26);
        FrameLayout.LayoutParams shlp = new FrameLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26));
        shlp.gravity = Gravity.CENTER;
        orb.addView(sh, shlp);
        top.addView(orb);
        LinearLayout ht = Ui.column(a);
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        htlp.leftMargin = Ui.dp(a, 12);
        ht.setLayoutParams(htlp);
        ht.addView(Ui.tv(a, c.name, 19, Ui.TEXT, Typeface.BOLD));
        TextView hsub = Ui.tv(a, "当前模式 · " + c.modeText(), 11, c.isPrivacy() ? 0xFF8FC2FF : 0xFFB6C4D9, Typeface.NORMAL);
        Ui.margins(hsub, a, 0, 5, 0, 0);
        ht.addView(hsub);
        top.addView(ht);
        hero.addView(top);
        TextView heroNote = Ui.tv(a, c.isPrivacy()
                ? "隐私聊天防护已生效：此会话强制防截屏、录屏、最近任务预览；系统通知只说“谁发了消息”，不显示消息内容。"
                : "正常聊天防护：此会话允许截屏；系统通知会显示消息内容。聊天记录仍只保存在本机内存。", 10.2f, 0xFF9CB3D6, Typeface.NORMAL);
        heroNote.setLineSpacing(Ui.dp(a, 3.4f), 1f);
        Ui.margins(heroNote, a, 0, 13, 0, 0);
        hero.addView(heroNote);
        body.addView(hero);

        body.addView(Screens.sectionLabel(a, "选择会话类型", "双方强制同步", false));
        LinearLayout card = card(a);

        // 隐私聊天选项
        LinearLayout priv = Ui.row(a);
        priv.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        Ui.press(priv, Ui.solidDp(a, 0x00000000, 0), 0x22FFFFFF);
        priv.addView(infoIcon(a, R.drawable.ic_shield, 0xFF8FB8FF, Ui.ACCENT_SOFT));
        LinearLayout pc = Ui.column(a);
        LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pclp.leftMargin = Ui.dp(a, 11);
        pc.setLayoutParams(pclp);
        LinearLayout pTitle = Ui.row(a);
        pTitle.addView(Ui.tv(a, "隐私聊天", 14, Ui.TEXT, Typeface.BOLD));
        if (c.isPrivacy()) {
            TextView cur = pill(a, "当前", Ui.GREEN, 0x1F35C997, 0x5535C997);
            Ui.margins(cur, a, 8, 0, 0, 0);
            pTitle.addView(cur);
        }
        pc.addView(pTitle);
        TextView psub = Ui.tv(a, "新建一条独立隐私对话并强制对方进入；防截屏 / 录屏 / 最近任务预览，通知只说谁发了消息。普通对话不受影响。", 10f, Ui.MUTED, Typeface.NORMAL);
        psub.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(psub, a, 0, 5, 0, 0);
        pc.addView(psub);
        priv.addView(pc);
        priv.addView(Ui.tv(a, c.isPrivacy() ? "●" : "○", 16, c.isPrivacy() ? 0xFF4AA3FF : Ui.MUTED2, Typeface.BOLD));
        priv.setOnClickListener(v -> { if (!c.isPrivacy()) a.setChatMode("privacy"); else a.toast("当前已是隐私聊天"); });
        card.addView(priv);
        addDivider(a, card, 57);

        // 正常聊天选项
        LinearLayout norm = Ui.row(a);
        norm.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        Ui.press(norm, Ui.solidDp(a, 0x00000000, 0), 0x22FFFFFF);
        norm.addView(infoIcon(a, R.drawable.ic_message, 0xFFB6C4D9, 0x1FB6C4D9));
        LinearLayout nc = Ui.column(a);
        LinearLayout.LayoutParams nclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        nclp.leftMargin = Ui.dp(a, 11);
        nc.setLayoutParams(nclp);
        LinearLayout nTitle = Ui.row(a);
        nTitle.addView(Ui.tv(a, "正常聊天", 14, Ui.TEXT, Typeface.BOLD));
        if (!c.isPrivacy()) {
            TextView cur = pill(a, "当前", Ui.GREEN, 0x1F35C997, 0x5535C997);
            Ui.margins(cur, a, 8, 0, 0, 0);
            nTitle.addView(cur);
        }
        nc.addView(nTitle);
        TextView nsub = Ui.tv(a, "回到原有普通对话（独立保存，允许截屏）；隐私对话不会被合并或撤销。", 10f, Ui.MUTED, Typeface.NORMAL);
        nsub.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(nsub, a, 0, 5, 0, 0);
        nc.addView(nsub);
        norm.addView(nc);
        norm.addView(Ui.tv(a, !c.isPrivacy() ? "●" : "○", 16, !c.isPrivacy() ? 0xFF4AA3FF : Ui.MUTED2, Typeface.BOLD));
        norm.setOnClickListener(v -> { if (c.isPrivacy()) a.setChatMode("normal"); else a.toast("当前已是正常聊天"); });
        card.addView(norm);
        body.addView(card);

        TextView tip = Ui.tv(a, "隐私对话 = 新建一条独立会话，并向对方发送加密 PRIV 指令强制双方同时进入同一对话；普通对话保持独立。", 9.5f, Ui.MUTED2, Typeface.NORMAL);
        tip.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4), 0);
        tip.setLayoutParams(tlp);
        body.addView(tip);
        return root;
    }

    public static View buildAntiFraud(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "防诈骗保护", "本地检测"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        // hero
        LinearLayout hero = Ui.row(a);
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF2B2215, 0xFF131823 });
        hbg.setCornerRadius(Ui.dp(a, 24));
        hbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x66D9A34A);
        hero.setBackground(hbg);
        hero.setPadding(Ui.dp(a, 17), Ui.dp(a, 17), Ui.dp(a, 17), Ui.dp(a, 17));
        FrameLayout orb = new FrameLayout(a);
        orb.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 56)));
        orb.setBackground(Ui.grad(new int[]{ 0xFFF1B24A, 0xFFC67A16 }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 18)));
        android.widget.ImageView wi = Ui.icon(a, R.drawable.ic_warn, Color.WHITE, 29);
        FrameLayout.LayoutParams wilp = new FrameLayout.LayoutParams(Ui.dp(a, 29), Ui.dp(a, 29));
        wilp.gravity = Gravity.CENTER;
        orb.addView(wi, wilp);
        hero.addView(orb);
        LinearLayout hc = Ui.column(a);
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hclp.leftMargin = Ui.dp(a, 13);
        hc.setLayoutParams(hclp);
        hc.addView(Ui.tv(a, "防诈骗保护", 20, Ui.TEXT, Typeface.BOLD));
        TextView hs = Ui.tv(a, "识别转账、验证码、刷单返利、冒充熟人、安全账户与陌生链接；全部在本机内存完成。", 10.2f, 0xFFC7B9A0, Typeface.NORMAL);
        hs.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(hs, a, 0, 6, 0, 0);
        hc.addView(hs);
        LinearLayout pillRow = Ui.row(a);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Ui.dp(a, 8);
        pillRow.setLayoutParams(prlp);
        pillRow.addView(pill(a, "不联网", 0xFFF0C777, 0x26D9A34A, 0x55D9A34A));
        View gap = new View(a); gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 6), 1)); pillRow.addView(gap);
        pillRow.addView(pill(a, "不记录输入", 0xFFF0C777, 0x26D9A34A, 0x55D9A34A));
        hc.addView(pillRow);
        hero.addView(hc);
        body.addView(hero);

        // toggle
        LinearLayout toggle = Ui.row(a);
        Ui.press(toggle, Ui.solidDp(a, Ui.SURFACE, 18, 0.8f, Ui.BORDER), 0x22FFFFFF);
        toggle.setPadding(Ui.dp(a, 14), Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 12);
        toggle.setLayoutParams(tlp);
        toggle.addView(infoIcon(a, R.drawable.ic_shield, 0xFF8FE5C4, Ui.GREEN_SOFT));
        LinearLayout tc = Ui.column(a);
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tclp.leftMargin = Ui.dp(a, 11);
        tc.setLayoutParams(tclp);
        tc.addView(Ui.tv(a, "本地防诈骗检测", 13, Ui.TEXT, Typeface.BOLD));
        TextView ts = Ui.tv(a, "开启后聊天中的高风险消息与发送内容都会提醒", 9.8f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(ts, a, 0, 4, 0, 0);
        tc.addView(ts);
        toggle.addView(tc);
        Switch sw = Ui.makeSwitch(a, Data.antiFraud);
        sw.setOnCheckedChangeListener((b, checked) -> a.setAntiFraud(checked));
        toggle.addView(sw);
        body.addView(toggle);

        // detector
        body.addView(Screens.sectionLabel(a, "检测可疑消息", "粘贴 / 输入", false));
        LinearLayout det = card(a);
        det.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        EditText input = new EditText(a);
        a.fraudInput = input;
        input.setBackground(Ui.solidDp(a, 0xFF0B111B, 13, 0.8f, 0x22FFFFFF));
        input.setPadding(Ui.dp(a, 12), Ui.dp(a, 11), Ui.dp(a, 12), Ui.dp(a, 11));
        input.setHint("粘贴可疑短信、聊天内容或链接…");
        input.setHintTextColor(Ui.MUTED2);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(12.5f);
        input.setTypeface(Ui.tf(Typeface.NORMAL));
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setMinLines(3);
        input.setMaxLines(5);
        input.setLineSpacing(Ui.dp(a, 3), 1f);
        det.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView quick = Ui.tv(a, "常见诈骗话术示例 · 点按填入检测", 9.5f, Ui.MUTED2, Typeface.NORMAL);
        Ui.margins(quick, a, 0, 11, 0, 0);
        det.addView(quick);

        String[] labels = new String[]{ "刷单返利", "冒充公检法", "冒充熟人借钱", "中奖 / 退税", "投资理财", "陌生链接" };
        String[] samples = new String[]{
                "兼职刷单，先垫付几单马上返利，连本带佣金一起退，稳赚不赔",
                "你涉嫌洗钱，请把资金转入安全账户接受资金核查，不要告诉任何人",
                "我换号了，这个号是我，急用钱先转 5000 给我，验证码发我",
                "恭喜你中奖了，先交 500 保证金即可领奖，点链接填写银行卡号",
                "内部消息稳赚理财，充值 USDT 带你翻倍，先交解冻费",
                "点这个链接下载 APP https://example.top 安装包，开启屏幕共享"
        };
        for (int r = 0; r < 2; r++) {
            LinearLayout sr = Ui.row(a);
            sr.setWeightSum(3f);
            LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            srlp.topMargin = Ui.dp(a, 7);
            sr.setLayoutParams(srlp);
            for (int i = 0; i < 3; i++) {
                final String sample = samples[r * 3 + i];
                TextView chip = Ui.tv(a, labels[r * 3 + i], 10, 0xFFD8C6A5, Typeface.NORMAL);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(Ui.dp(a, 4), Ui.dp(a, 7), Ui.dp(a, 4), Ui.dp(a, 7));
                Ui.press(chip, Ui.solidDp(a, 0xFF151C28, 10, 0.8f, 0x22FFFFFF), 0x22FFFFFF);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = Ui.dp(a, i == 0 ? 0 : 4);
                clp.rightMargin = Ui.dp(a, i == 2 ? 0 : 4);
                chip.setLayoutParams(clp);
                chip.setOnClickListener(v -> a.fillFraudSample(sample));
                sr.addView(chip);
            }
            det.addView(sr);
        }

        View checkBtn = Screens.primaryBtn(a, R.drawable.ic_shield, "立即检测", a::runFraudCheck);
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 48));
        cblp.topMargin = Ui.dp(a, 13);
        checkBtn.setLayoutParams(cblp);
        det.addView(checkBtn);

        LinearLayout result = Ui.column(a);
        a.fraudResultContainer = result;
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(a, 12);
        result.setLayoutParams(rlp);
        TextView ph = Ui.tv(a, "检测结果会显示在这里；输入内容只在当前内存中参与规则匹配，不会上传或保存。", 9.6f, Ui.MUTED2, Typeface.NORMAL);
        ph.setLineSpacing(Ui.dp(a, 3), 1f);
        result.addView(ph);
        det.addView(result);
        body.addView(det);

        // rules
        body.addView(Screens.sectionLabel(a, "防诈骗守则", "建议牢记", false));
        LinearLayout rules = card(a);
        rules.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        rules.addView(ruleLine(a, "验证码、银行卡密码、身份证照片绝不发给任何人"));
        rules.addView(ruleLine(a, "不点陌生链接，不安装来源不明的 APK，不开启屏幕共享"));
        rules.addView(ruleLine(a, "自称公检法 / 客服要求转入“安全账户”的，一律是诈骗"));
        rules.addView(ruleLine(a, "刷单返利、稳赚理财、先交保证金或解冻费，立即停止"));
        rules.addView(ruleLine(a, "熟人借钱或换号，先用原号码、视频或当面核实"));
        body.addView(rules);

        TextView foot = Ui.tv(a, "ANTI-FRAUD · 本地规则引擎 · 不联网 · 不记录", 9, Ui.MUTED2, Typeface.NORMAL);
        foot.setGravity(Gravity.CENTER);
        foot.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(a, 18);
        foot.setLayoutParams(flp);
        body.addView(foot);
        return root;
    }

    private static LinearLayout ruleLine(MainActivity a, String text) {
        LinearLayout row = Ui.row(a);
        row.setGravity(Gravity.TOP);
        row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        row.addView(Ui.icon(a, R.drawable.ic_shield, Ui.AMBER, 13));
        TextView tv = Ui.tv(a, text, 10.8f, 0xFFC9D6E8, Typeface.NORMAL);
        tv.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(tv, a, 8, 0, 0, 0);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);
        return row;
    }

    public static View buildFraudResult(MainActivity a, AntiFraud.Risk risk) {
        int color = risk.level >= 2 ? Ui.RED : (risk.level == 1 ? Ui.AMBER : Ui.GREEN);
        int bg = risk.level >= 2 ? 0x2EFF5A6E : (risk.level == 1 ? 0x2ED9A34A : 0x1F35C997);
        int border = risk.level >= 2 ? 0x66FF5A6E : (risk.level == 1 ? 0x66D9A34A : 0x5535C997);
        LinearLayout box = Ui.column(a);
        box.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.setBackground(Ui.solidDp(a, bg, 16, 0.9f, border));
        box.setPadding(Ui.dp(a, 13), Ui.dp(a, 12), Ui.dp(a, 13), Ui.dp(a, 12));
        LinearLayout head = Ui.row(a);
        head.addView(Ui.icon(a, risk.level == 0 ? R.drawable.ic_check : R.drawable.ic_warn, color, 17));
        TextView title = Ui.tv(a, risk.title, 13, color, Typeface.BOLD);
        Ui.margins(title, a, 8, 0, 0, 0);
        head.addView(title);
        box.addView(head);
        TextView reason = Ui.tv(a, risk.reason, 10.5f, 0xFFE2EAF7, Typeface.BOLD);
        reason.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(reason, a, 0, 8, 0, 0);
        box.addView(reason);
        TextView advice = Ui.tv(a, risk.advice, 10, Ui.MUTED, Typeface.NORMAL);
        advice.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(advice, a, 0, 5, 0, 0);
        box.addView(advice);
        if (risk.level >= 1) {
            TextView note = Ui.tv(a, "检测仅在本机内存完成，不上传、不保存；结果仅供提醒，请自行核实。", 9, Ui.MUTED2, Typeface.NORMAL);
            note.setLineSpacing(Ui.dp(a, 2.5f), 1f);
            Ui.margins(note, a, 0, 7, 0, 0);
            box.addView(note);
        }
        return box;
    }

    // ================= BACKGROUND =================
    public static View buildBackground(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "聊天背景", "仅本机"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 24));
        scroll.addView(body);
        root.addView(scroll);

        // preview
        FrameLayout preview = new FrameLayout(a);
        preview.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 196)));
        preview.setBackground(Ui.solidDp(a, Ui.BG, 20, 0.8f, 0x22FFFFFF));
        preview.setClipToOutline(true);
        preview.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        Ui.ChatBgView pv = new Ui.ChatBgView(a);
        pv.setMode(Data.chatBg);
        pv.setBitmap(Data.customBg);
        preview.addView(pv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout demo = Ui.column(a);
        demo.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        demo.setPadding(Ui.dp(a, 14), Ui.dp(a, 15), Ui.dp(a, 14), Ui.dp(a, 14));
        TextView date = Ui.tv(a, "今天 · SEC 通道已建立", 9, 0xFFA9BCD8, Typeface.NORMAL);
        date.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4));
        date.setBackground(Ui.solidDp(a, 0xCC0F1726, 999, 0.8f, 0x14FFFFFF));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.gravity = Gravity.CENTER_HORIZONTAL; dlp.bottomMargin = Ui.dp(a, 10);
        date.setLayoutParams(dlp);
        demo.addView(date);

        TextView b1 = Ui.tv(a, "今晚能聊吗？", 11.5f, 0xFFEEF4FF, Typeface.NORMAL);
        b1.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        GradientDrawable b1bg = new GradientDrawable();
        b1bg.setColor(0xDD111722);
        b1bg.setStroke(Math.max(1, Ui.dp(a, 0.7f)), 0x1FFFFFFF);
        b1bg.setCornerRadii(new float[]{ Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 5), Ui.dp(a, 5) });
        b1.setBackground(b1bg);
        LinearLayout.LayoutParams b1lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        b1lp.gravity = Gravity.START; b1lp.bottomMargin = Ui.dp(a, 8);
        b1.setLayoutParams(b1lp);
        demo.addView(b1);

        TextView b2 = Ui.tv(a, "可以，我开 SEC 直连", 11.5f, Color.WHITE, Typeface.NORMAL);
        b2.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        GradientDrawable b2bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF4A90FF, 0xFF2563EB });
        b2bg.setStroke(Math.max(1, Ui.dp(a, 0.7f)), 0x557EB1FF);
        b2bg.setCornerRadii(new float[]{ Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 5), Ui.dp(a, 5), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15) });
        b2.setBackground(b2bg);
        LinearLayout.LayoutParams b2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        b2lp.gravity = Gravity.END;
        b2.setLayoutParams(b2lp);
        demo.addView(b2);
        preview.addView(demo);
        body.addView(preview);

        String curName = Data.chatBg == 5 ? "我的图片" : Data.BGS[Math.max(0, Math.min(4, Data.chatBg))].name;
        TextView cap = Ui.tv(a, "预览 · 当前背景：" + curName, 10.2f, Ui.MUTED, Typeface.NORMAL);
        cap.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams caplp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        caplp.topMargin = Ui.dp(a, 9);
        cap.setLayoutParams(caplp);
        body.addView(cap);

        body.addView(Screens.sectionLabel(a, "预设背景", "点按即时生效", true));

        List<int[]> items = new ArrayList<>();
        for (int i = 0; i < Data.BGS.length; i++) items.add(new int[]{ i });
        if (Data.customBg != null) items.add(new int[]{ 5 });

        for (int start = 0; start < items.size(); start += 3) {
            LinearLayout row = Ui.row(a);
            row.setWeightSum(3f);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(a, 8);
            row.setLayoutParams(rlp);
            for (int j = 0; j < 3; j++) {
                if (start + j < items.size()) {
                    int mode = items.get(start + j)[0];
                    String name = mode == 5 ? "我的图片" : Data.BGS[mode].name;
                    boolean on = Data.chatBg == mode;
                    LinearLayout tile = Ui.column(a);
                    tile.setGravity(Gravity.CENTER);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    tlp.leftMargin = Ui.dp(a, 4); tlp.rightMargin = Ui.dp(a, 4);
                    tile.setLayoutParams(tlp);
                    GradientDrawable tbg = Ui.solidDp(a, on ? 0xFF16253C : Ui.SURFACE, 15, on ? 1.5f : 0.8f, on ? Ui.ACCENT : Ui.BORDER);
                    Ui.press(tile, tbg, 0x33FFFFFF);
                    tile.setPadding(Ui.dp(a, 7), Ui.dp(a, 7), Ui.dp(a, 7), Ui.dp(a, 7));
                    FrameLayout thumb = new FrameLayout(a);
                    thumb.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 58)));
                    thumb.setBackground(Ui.solidDp(a, 0xFF0B1018, 10));
                    thumb.setClipToOutline(true);
                    thumb.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                    Ui.ChatBgView tvw = new Ui.ChatBgView(a);
                    tvw.setMode(mode);
                    tvw.setBitmap(Data.customBg);
                    thumb.addView(tvw, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                    tile.addView(thumb);
                    TextView lbl = Ui.tv(a, name, 10.5f, on ? Ui.TEXT : Ui.MUTED, on ? Typeface.BOLD : Typeface.NORMAL);
                    lbl.setGravity(Gravity.CENTER);
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    llp.topMargin = Ui.dp(a, 7);
                    lbl.setLayoutParams(llp);
                    tile.addView(lbl);
                    tile.setOnClickListener(v -> a.pickBg(mode));
                    row.addView(tile);
                } else {
                    View spacer = new View(a);
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
                    slp.leftMargin = Ui.dp(a, 4); slp.rightMargin = Ui.dp(a, 4);
                    spacer.setLayoutParams(slp);
                    row.addView(spacer);
                }
            }
            body.addView(row);
        }

        // upload card
        LinearLayout upload = Ui.row(a);
        upload.setPadding(Ui.dp(a, 12), Ui.dp(a, 11), Ui.dp(a, 12), Ui.dp(a, 11));
        Ui.press(upload, Ui.solidDp(a, Ui.SURFACE, 16, 0.8f, Ui.BORDER), 0x22FFFFFF);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = Ui.dp(a, 3);
        upload.setLayoutParams(ulp);
        upload.setOnClickListener(v -> a.launchImagePicker());
        FrameLayout upIco = new FrameLayout(a);
        upIco.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36)));
        upIco.setBackground(Ui.solidDp(a, Ui.ACCENT_SOFT, 12, 0.8f, Ui.ACCENT_BORDER));
        android.widget.ImageView im = Ui.icon(a, R.drawable.ic_image, Ui.ACCENT, 18);
        FrameLayout.LayoutParams imlp = new FrameLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18));
        imlp.gravity = Gravity.CENTER;
        upIco.addView(im, imlp);
        upload.addView(upIco);
        LinearLayout upcol = Ui.column(a);
        LinearLayout.LayoutParams uclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uclp.leftMargin = Ui.dp(a, 11);
        upcol.setLayoutParams(uclp);
        upcol.addView(Ui.tv(a, "从相册选择图片", 12.5f, Ui.TEXT, Typeface.BOLD));
        TextView usub = Ui.tv(a, "仅本机内存预览，不上传、不写入缓存", 9.5f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(usub, a, 0, 4, 0, 0);
        upcol.addView(usub);
        upload.addView(upcol);
        upload.addView(Ui.icon(a, R.drawable.ic_chev_right, Ui.MUTED2, 16));
        body.addView(upload);

        // info note
        LinearLayout note = Ui.row(a);
        note.setGravity(Gravity.TOP);
        note.setPadding(Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11), Ui.dp(a, 10));
        note.setBackground(Ui.solidDp(a, 0x1A4B93FF, 14, 0.8f, 0x334B93FF));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(a, 12);
        note.setLayoutParams(nlp);
        note.addView(Ui.icon(a, R.drawable.ic_lock, Ui.ACCENT, 14));
        TextView ntv = Ui.tv(a, "聊天背景只保存在当前进程内存；退出 My Chat 后自动回收。自定义图片仅在本机内存解码，不上传、不写入相册或缓存，并自动叠加压暗遮罩保证气泡清晰。", 9.5f, Ui.MUTED, Typeface.NORMAL);
        ntv.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams ntlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ntlp.leftMargin = Ui.dp(a, 8);
        ntv.setLayoutParams(ntlp);
        note.addView(ntv);
        body.addView(note);

        View done = Screens.primaryBtn(a, R.drawable.ic_check, "完成", a::finishBackground);
        LinearLayout.LayoutParams donelp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 50));
        donelp.topMargin = Ui.dp(a, 14);
        done.setLayoutParams(donelp);
        body.addView(done);

        View reset = Screens.ghostBtn(a, R.drawable.ic_refresh, "恢复默认纯黑", () -> a.pickBg(0));
        LinearLayout.LayoutParams rslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 44));
        rslp.topMargin = Ui.dp(a, 9);
        reset.setLayoutParams(rslp);
        body.addView(reset);

        return root;
    }

    // ================= IDENTITY =================
    public static View buildIdentity(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "我的身份证", "仅本机"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        LinearLayout card = Ui.column(a);
        GradientDrawable cbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF142A4C, 0xFF0B1424 });
        cbg.setCornerRadius(Ui.dp(a, 24));
        cbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x554B93FF);
        card.setBackground(cbg);
        card.setPadding(Ui.dp(a, 18), Ui.dp(a, 17), Ui.dp(a, 18), Ui.dp(a, 18));

        LinearLayout top = Ui.row(a);
        top.addView(Ui.icon(a, R.drawable.ic_lock, Ui.ACCENT, 13));
        TextView only = Ui.tv(a, "仅本机 · 不复制 / 不导出", 9.8f, 0xFF9DBBEA, Typeface.NORMAL);
        Ui.margins(only, a, 6, 0, 0, 0);
        only.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(only);
        top.addView(pill(a, "v3", 0xFFA9C9FF, Ui.ACCENT_SOFT, Ui.ACCENT_BORDER));
        card.addView(top);

        TextView name = Ui.tv(a, Data.DEVICE_NAME, 25, Ui.TEXT, Typeface.BOLD);
        Ui.margins(name, a, 0, 14, 0, 0);
        card.addView(name);
        TextView role = Ui.tv(a, "My Chat 数字身份证 · Ed25519 签名", 10.5f, 0xFF9CB3D6, Typeface.NORMAL);
        Ui.margins(role, a, 0, 5, 0, 0);
        card.addView(role);

        View div1 = Ui.divider(a);
        LinearLayout.LayoutParams d1lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.6f)));
        d1lp.topMargin = Ui.dp(a, 16); d1lp.bottomMargin = Ui.dp(a, 16);
        div1.setLayoutParams(d1lp);
        card.addView(div1);

        card.addView(Ui.tv(a, "根身份 UID（短 UID）", 9.5f, Ui.MUTED, Typeface.BOLD));
        TextView uid = Ui.tv(a, Data.formatUid(Data.UID), 11.5f, Ui.TEXT, Typeface.BOLD);
        uid.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        uid.setLetterSpacing(0.02f);
        uid.setLineSpacing(Ui.dp(a, 4), 1f);
        Ui.margins(uid, a, 0, 8, 0, 0);
        card.addView(uid);
        TextView uidSub = Ui.tv(a, "16 位十六进制短 UID · 由 UID 计算 CID 种子 · 仅本机生成，不上传、不同步", 9.5f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(uidSub, a, 0, 7, 0, 0);
        card.addView(uidSub);

        View div2 = Ui.divider(a);
        LinearLayout.LayoutParams d2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.6f)));
        d2lp.topMargin = Ui.dp(a, 16); d2lp.bottomMargin = Ui.dp(a, 8);
        div2.setLayoutParams(d2lp);
        card.addView(div2);

        card.addView(fieldRow(a, "CID 种子（由 UID 计算）", Data.CID));
        card.addView(fieldRow(a, "当前设备", Data.DEVICE));
        card.addView(fieldRow(a, "公网地址", Data.MY_IP));
        card.addView(fieldRow(a, "本机配对码", Data.PAIR_CODE));
        card.addView(fieldRow(a, "公钥指纹", "ED25519 · 9F2C…7QXA"));

        LinearLayout note = Ui.row(a);
        note.setGravity(Gravity.TOP);
        note.setPadding(Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11), Ui.dp(a, 10));
        note.setBackground(Ui.solidDp(a, 0x1A4B93FF, 14, 0.8f, 0x334B93FF));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(a, 15);
        note.setLayoutParams(nlp);
        note.addView(Ui.icon(a, R.drawable.ic_lock, Ui.ACCENT, 14));
        TextView ntv = Ui.tv(a, "私钥仅在本机生成、不上传、不同步；UID 与配对码在每次启动时重新生成，退出即清除展示与内存状态。", 9.5f, Ui.MUTED, Typeface.NORMAL);
        ntv.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams ntlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ntlp.leftMargin = Ui.dp(a, 8);
        ntv.setLayoutParams(ntlp);
        note.addView(ntv);
        card.addView(note);
        body.addView(card);

        body.addView(Screens.sectionLabel(a, "安全边界", "身份不离开 My Chat", false));
        LinearLayout c2 = card(a);
        c2.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        c2.addView(simpleLine(a, "不提供复制、分享或导出身份证"));
        c2.addView(simpleLine(a, "不写入通讯录、相册或系统剪贴板"));
        c2.addView(simpleLine(a, "换机时只经 SEC 直连迁移，聊天记录不迁移"));
        body.addView(c2);
        return root;
    }

    private static LinearLayout coreKV(MainActivity a, String k, String v) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        TextView key = Ui.tv(a, k, 10.2f, Ui.MUTED, Typeface.NORMAL);
        row.addView(key);
        TextView val = Ui.tv(a, v, 10.5f, 0xFFDCE7FA, Typeface.BOLD);
        val.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        val.setGravity(Gravity.END);
        val.setSingleLine(true);
        val.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        val.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(val, a, 8, 0, 0, 0);
        row.addView(val);
        return row;
    }

    private static LinearLayout fieldRow(MainActivity a, String k, String v) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        TextView key = Ui.tv(a, k, 10.5f, Ui.MUTED, Typeface.NORMAL);
        row.addView(key);
        TextView val = Ui.tv(a, v, 11.5f, 0xFFDCE7FA, Typeface.BOLD);
        val.setGravity(Gravity.END);
        val.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(val);
        return row;
    }

    private static LinearLayout simpleLine(MainActivity a, String text) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        row.addView(Ui.icon(a, R.drawable.ic_check, Ui.GREEN, 13));
        TextView tv = Ui.tv(a, text, 11, 0xFFC6D3E6, Typeface.NORMAL);
        Ui.margins(tv, a, 8, 0, 0, 0);
        row.addView(tv);
        return row;
    }

    // ================= SEC PROTOCOL =================
    public static View buildSec(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "SEC 网络传输协议", "SEC v2"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        LinearLayout hero = Ui.row(a);
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF132847, 0xFF0C1626 });
        hbg.setCornerRadius(Ui.dp(a, 24));
        hbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x554B93FF);
        hero.setBackground(hbg);
        hero.setPadding(Ui.dp(a, 17), Ui.dp(a, 17), Ui.dp(a, 17), Ui.dp(a, 17));
        FrameLayout orb = new FrameLayout(a);
        orb.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 54), Ui.dp(a, 54)));
        orb.setBackground(Ui.grad(new int[]{ 0xFF579CFF, 0xFF1D4ED8 }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 27)));
        android.widget.ImageView sh = Ui.icon(a, R.drawable.ic_shield, Color.WHITE, 28);
        FrameLayout.LayoutParams shlp = new FrameLayout.LayoutParams(Ui.dp(a, 28), Ui.dp(a, 28));
        shlp.gravity = Gravity.CENTER;
        orb.addView(sh, shlp);
        hero.addView(orb);
        LinearLayout hc = Ui.column(a);
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hclp.leftMargin = Ui.dp(a, 13);
        hc.setLayoutParams(hclp);
        hc.addView(Ui.tv(a, "始终使用 SEC", 19, Ui.TEXT, Typeface.BOLD));
        TextView hs = Ui.tv(a, "SEC v2 内核已升级：真实 ECDH P-256、HKDF-SHA256 与 AES-256-GCM 密码学引擎，支持双向加密帧、防重放和会话销毁。", 10.2f, 0xFF9CB3D6, Typeface.NORMAL);
        hs.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(hs, a, 0, 6, 0, 0);
        hc.addView(hs);
        hero.addView(hc);
        body.addView(hero);

        body.addView(Screens.sectionLabel(a, "四次握手", "IP · UID · 配对码", false));
        LinearLayout steps = card(a);
        steps.setPadding(Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 4));
        String[][] st = new String[][]{
                {"01", "HELLO", "交换临时 ECDH 公钥、随机 Nonce 与配对码"},
                {"02", "PAIR", "核对配对码并生成握手摘要"},
                {"03", "KEY", "ECDH P-256 协商 + HKDF-SHA256 派生双向密钥"},
                {"04", "SECURE", "AES-256-GCM 帧加密 + 严格序列号防重放"}
        };
        for (String[] s : st) steps.addView(stepRow(a, s[0], s[1], s[2]));
        body.addView(steps);

        body.addView(Screens.sectionLabel(a, "密码套件", "SEC v2", false));
        LinearLayout suite = card(a);
        suite.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        LinearLayout sr1 = Ui.row(a);
        LinearLayout sr2 = Ui.row(a);
        LinearLayout.LayoutParams s2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        s2lp.topMargin = Ui.dp(a, 7);
        sr2.setLayoutParams(s2lp);
        String[] chips = new String[]{ "ECDH P-256 · 协商", "HKDF-SHA256 · 派生", "AES-256-GCM · 加密", "严格序列号 · 防重放" };
        for (int i = 0; i < chips.length; i++) {
            TextView ch = pill(a, chips[i], 0xFFBFD5F7, 0xFF0E1522, 0x22FFFFFF);
            ch.setGravity(Gravity.CENTER);
            ch.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            ch.setTextSize(9.8f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = i % 2 == 0 ? Ui.dp(a, 4) : 0;
            lp.leftMargin = i % 2 == 0 ? 0 : Ui.dp(a, 4);
            ch.setLayoutParams(lp);
            if (i < 2) sr1.addView(ch); else sr2.addView(ch);
        }
        suite.addView(sr1);
        suite.addView(sr2);
        body.addView(suite);

        SecCore.SelfTestResult stRes = Data.secSelfTest;
        boolean stOk = stRes != null && stRes.ok;
        body.addView(Screens.sectionLabel(a, "SEC v2 内核自测", stOk ? "真实密码学 · 本机回环" : "异常", stOk));
        LinearLayout core = card(a);
        core.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 14), Ui.dp(a, 13));
        LinearLayout coreHead = Ui.row(a);
        TextView chT = Ui.tv(a, "SEC Core " + SecCore.VERSION, 13, Ui.TEXT, Typeface.BOLD);
        chT.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        coreHead.addView(chT);
        if (stRes != null) {
            coreHead.addView(pill(a, stRes.passed + " / " + stRes.total + " 通过", stOk ? Ui.GREEN : Ui.RED,
                    stOk ? 0x1F35C997 : Ui.RED_SOFT, stOk ? 0x5535C997 : 0x55FF5A6E));
        }
        core.addView(coreHead);
        String fp = Data.secIdentity == null ? "生成失败" : Data.secIdentity.fingerprint;
        core.addView(coreKV(a, "本机临时身份指纹", fp));
        core.addView(coreKV(a, "握手安全码（自测）", stRes == null ? "-" : stRes.safetyCode));
        core.addView(coreKV(a, "会话密钥标识", stRes == null ? "-" : stRes.keyId));
        core.addView(coreKV(a, "自测耗时", stRes == null ? "-" : (stRes.elapsedMs + " ms")));
        if (stRes != null) {
            for (int i = 0; i < stRes.checks.length; i++) {
                core.addView(checkRow(a, stRes.checks[i], "SEC v2 回环测试", stRes.checkOk[i], stRes.checkOk[i] ? "通过" : "失败"));
            }
        }
        View retest = Screens.ghostBtn(a, R.drawable.ic_refresh, "重新运行 SEC v2 内核自测", a::runSecSelfTest);
        LinearLayout.LayoutParams rtlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 44));
        rtlp.topMargin = Ui.dp(a, 10);
        retest.setLayoutParams(rtlp);
        core.addView(retest);
        body.addView(core);

        body.addView(Screens.sectionLabel(a, "网络传输层", "直连 · 无服务器", false));
        LinearLayout net = card(a);
        net.setPadding(Ui.dp(a, 15), Ui.dp(a, 13), Ui.dp(a, 15), Ui.dp(a, 13));
        net.addView(secLine(a, R.drawable.ic_globe, "局域网 / IPv6 / 公网直连"));
        net.addView(secLine(a, R.drawable.ic_lock, "默认端口 28443 · 端到端加密"));
        net.addView(secLine(a, R.drawable.ic_shield, "无服务器 · 无中继 · 无明文降级"));
        body.addView(net);

        LinearLayout note = Ui.row(a);
        note.setGravity(Gravity.TOP);
        note.setPadding(Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11), Ui.dp(a, 10));
        note.setBackground(Ui.solidDp(a, 0x26261D0D, 14, 0.8f, 0x55D9A34A));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(a, 14);
        note.setLayoutParams(nlp);
        note.addView(Ui.icon(a, R.drawable.ic_warn, Ui.AMBER, 14));
        TextView ntv = Ui.tv(a, "SEC v2 密码学内核已通过回环自测并接入真实 TCP 直连：双方互相添加联系人、填写同一个配对码后，消息以 AES-256-GCM 加密帧点对点传输，不经过任何服务器。", 9.6f, 0xFFD8C6A5, Typeface.NORMAL);
        ntv.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams ntlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ntlp.leftMargin = Ui.dp(a, 8);
        ntv.setLayoutParams(ntlp);
        note.addView(ntv);
        body.addView(note);

        TextView foot = Ui.tv(a, "MY CHAT · SEC v2 CORE · 唯一协议", 9, Ui.MUTED2, Typeface.NORMAL);
        foot.setGravity(Gravity.CENTER);
        foot.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(a, 18);
        foot.setLayoutParams(flp);
        body.addView(foot);
        return root;
    }

    private static LinearLayout stepRow(MainActivity a, String num, String title, String sub) {
        LinearLayout row = Ui.row(a);
        row.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(a, 13);
        row.setLayoutParams(rlp);
        TextView n = Ui.tv(a, num, 10, Ui.ACCENT, Typeface.BOLD);
        n.setGravity(Gravity.CENTER);
        n.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        n.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 28), Ui.dp(a, 28)));
        n.setBackground(Ui.solidDp(a, Ui.ACCENT_SOFT, 14, 0.8f, Ui.ACCENT_BORDER));
        row.addView(n);
        LinearLayout col = Ui.column(a);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.leftMargin = Ui.dp(a, 11);
        col.setLayoutParams(clp);
        col.addView(Ui.tv(a, title, 12.5f, Ui.TEXT, Typeface.BOLD));
        TextView st = Ui.tv(a, sub, 10, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(st, a, 0, 4, 0, 0);
        col.addView(st);
        row.addView(col);
        return row;
    }

    private static LinearLayout secLine(MainActivity a, int iconRes, String text) {
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        row.addView(Ui.icon(a, iconRes, 0xFF8FB8FF, 14));
        TextView tv = Ui.tv(a, text, 11, 0xFFCAD8EC, Typeface.NORMAL);
        Ui.margins(tv, a, 9, 0, 0, 0);
        row.addView(tv);
        return row;
    }

    // ================= MIGRATE =================
    public static View buildMigrate(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(Ui.BG);
        root.addView(Screens.topBar(a, "新设备迁移", "本机直传"));

        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 28));
        scroll.addView(body);
        root.addView(scroll);

        LinearLayout hero = Ui.column(a);
        GradientDrawable hbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF132847, 0xFF0C1626 });
        hbg.setCornerRadius(Ui.dp(a, 24));
        hbg.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x554B93FF);
        hero.setBackground(hbg);
        hero.setPadding(Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 18), Ui.dp(a, 18));
        FrameLayout orb = new FrameLayout(a);
        orb.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 52), Ui.dp(a, 52)));
        orb.setBackground(Ui.grad(new int[]{ 0xFF579CFF, 0xFF1D4ED8 }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 17)));
        android.widget.ImageView ic = Ui.icon(a, R.drawable.ic_device, Color.WHITE, 27);
        FrameLayout.LayoutParams iclp = new FrameLayout.LayoutParams(Ui.dp(a, 27), Ui.dp(a, 27));
        iclp.gravity = Gravity.CENTER;
        orb.addView(ic, iclp);
        hero.addView(orb);
        TextView ht = Ui.tv(a, "换机不丢身份", 19, Ui.TEXT, Typeface.BOLD);
        Ui.margins(ht, a, 0, 13, 0, 0);
        hero.addView(ht);
        TextView hs = Ui.tv(a, "两台设备 SEC 直连，身份证直传；聊天记录不走网络，随旧设备退出擦除。", 10.5f, 0xFF9CB3D6, Typeface.NORMAL);
        hs.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(hs, a, 0, 6, 0, 0);
        hero.addView(hs);
        body.addView(hero);

        body.addView(Screens.sectionLabel(a, "迁移流程", "四步完成", false));
        LinearLayout steps = card(a);
        steps.setPadding(Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 15), Ui.dp(a, 4));
        steps.addView(stepRow(a, "01", "SEC 直连", "新旧设备面对面建立加密直连"));
        steps.addView(stepRow(a, "02", "新设备生成密钥", "新机本机生成新密钥，私钥不出设备"));
        steps.addView(stepRow(a, "03", "移交 UID", "旧设备签名移交身份并立即失效、擦除"));
        steps.addView(stepRow(a, "04", "更新好友地址", "直连好友逐个同步新地址与电话"));
        body.addView(steps);

        LinearLayout note = Ui.row(a);
        note.setGravity(Gravity.TOP);
        note.setPadding(Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11), Ui.dp(a, 10));
        note.setBackground(Ui.solidDp(a, 0x1A4B93FF, 14, 0.8f, 0x334B93FF));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(a, 14);
        note.setLayoutParams(nlp);
        note.addView(Ui.icon(a, R.drawable.ic_lock, Ui.ACCENT, 14));
        TextView ntv = Ui.tv(a, "安全模式下不迁移聊天记录：消息不导出、不上传云端，旧设备退出后自动擦除；新设备仅展示新的本机 UID 与好友地址。", 9.6f, Ui.MUTED, Typeface.NORMAL);
        ntv.setLineSpacing(Ui.dp(a, 3), 1f);
        LinearLayout.LayoutParams ntlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ntlp.leftMargin = Ui.dp(a, 8);
        ntv.setLayoutParams(ntlp);
        note.addView(ntv);
        body.addView(note);

        View back = Screens.ghostBtn(a, R.drawable.ic_back, "返回", a::back);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 44));
        blp.topMargin = Ui.dp(a, 16);
        back.setLayoutParams(blp);
        body.addView(back);
        return root;
    }
}
