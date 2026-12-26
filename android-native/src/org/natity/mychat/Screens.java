package org.natity.mychat;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.DigitsKeyListener;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class Screens {
    public static View build(MainActivity a) {
        switch (a.screen) {
            case "splash": return buildSplash(a);
            case "login": return buildLogin(a);
            case "settings": return buildSettings(a);
            case "search": return buildSearch(a);
            case "directsend": return buildDirectSend(a);
            case "addfriend": return buildAddFriend(a);
            case "scanqr": return buildScanQr(a);
            case "group": return buildGroup(a);
            case "chat": return buildChat(a);
            case "security": return SecurityScreens.buildSecurity(a);
            case "antifraud": return SecurityScreens.buildAntiFraud(a);
            case "background": return SecurityScreens.buildBackground(a);
            case "identity": return SecurityScreens.buildIdentity(a);
            case "sec": return SecurityScreens.buildSec(a);
            case "migrate": return SecurityScreens.buildMigrate(a);
            case "chatmode": return SecurityScreens.buildChatMode(a);
            default: return buildHome(a);
        }
    }

    public static FrameLayout iconButton(Context c, int res, int color, int sizeDp, int iconDp, int rippleColor) {
        FrameLayout f = new FrameLayout(c);
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, sizeDp), Ui.dp(c, sizeDp)));
        f.setBackground(Ui.ripple(Ui.solid(0, Ui.dp(c, sizeDp) / 2f, 0, 0), rippleColor));
        ImageView iv = Ui.icon(c, res, color, iconDp);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(c, iconDp), Ui.dp(c, iconDp));
        lp.gravity = Gravity.CENTER;
        f.addView(iv, lp);
        f.setClickable(true);
        return f;
    }

    public static LinearLayout topBar(MainActivity a, String title, String rightText) {
        LinearLayout bar = Ui.row(a);
        bar.setBackgroundColor(Ui.BG);
        bar.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 56)));
        bar.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 18), 0);
        FrameLayout back = iconButton(a, R.drawable.ic_back, Ui.TEXT, 40, 21, 0x22FFFFFF);
        back.setOnClickListener(v -> a.back());
        bar.addView(back);
        TextView t = Ui.tv(a, title, 18, Ui.TEXT, Typeface.BOLD);
        Ui.margins(t, a, 4, 0, 0, 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(t);
        if (rightText != null) bar.addView(Ui.tv(a, rightText, 10.5f, Ui.MUTED, Typeface.NORMAL));
        return bar;
    }

    public static View primaryBtn(Context c, int iconRes, String label, Runnable onClick) {
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 48)));
        Ui.press(row, Ui.grad(new int[]{ 0xFF4A9BFF, 0xFF2F80ED }, GradientDrawable.Orientation.LEFT_RIGHT, Ui.dp(c, 14)), 0x40FFFFFF);
        row.addView(Ui.icon(c, iconRes, Color.WHITE, 17));
        TextView tv = Ui.tv(c, label, 14, Color.WHITE, Typeface.BOLD);
        Ui.margins(tv, c, 7, 0, 0, 0);
        row.addView(tv);
        row.setOnClickListener(v -> onClick.run());
        return row;
    }

    public static View ghostBtn(Context c, int iconRes, String label, Runnable onClick) {
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 44)));
        Ui.press(row, Ui.solidDp(c, Ui.SURFACE, 14, 0.8f, Ui.BORDER), 0x22FFFFFF);
        row.addView(Ui.icon(c, iconRes, Ui.MUTED, 15));
        TextView tv = Ui.tv(c, label, 12, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(tv, c, 7, 0, 0, 0);
        row.addView(tv);
        row.setOnClickListener(v -> onClick.run());
        return row;
    }

    public static LinearLayout sectionLabel(Context c, String title, String right, boolean greenDot) {
        LinearLayout row = Ui.row(c);
        row.setPadding(0, Ui.dp(c, 15), 0, Ui.dp(c, 8));
        TextView t = Ui.tv(c, title, 11, Ui.MUTED, Typeface.BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        if (right != null) {
            LinearLayout r = Ui.row(c);
            if (greenDot) {
                View dot = new View(c);
                dot.setBackground(Ui.solidDp(c, Ui.ACCENT, 3));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(c, 5), Ui.dp(c, 5));
                dlp.rightMargin = Ui.dp(c, 5);
                dot.setLayoutParams(dlp);
                r.addView(dot);
            }
            r.addView(Ui.tv(c, right, 9.5f, greenDot ? 0xFF7DB8FF : Ui.MUTED2, Typeface.NORMAL));
            row.addView(r);
        }
        return row;
    }

    // ================= SPLASH =================
    public static View buildSplash(MainActivity a) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF000000);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout center = Ui.column(a);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView art = new ImageView(a);
        art.setImageResource(R.drawable.splash_calligraphy);
        art.setAdjustViewBounds(true);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = Ui.dp(a, 26); alp.rightMargin = Ui.dp(a, 26);
        center.addView(art, alp);
        TextView sign = Ui.tv(a, "——Mialow", 15, 0xFFC7AB76, Typeface.NORMAL);
        sign.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        sign.setGravity(Gravity.END);
        sign.setLetterSpacing(0.04f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(a, 26); slp.rightMargin = Ui.dp(a, 26); slp.topMargin = Ui.dp(a, 8);
        center.addView(sign, slp);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER;
        root.addView(center, clp);

        LinearLayout bottom = Ui.column(a);
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView boot = Ui.tv(a, a.splashStatus == null || a.splashStatus.isEmpty() ? "正在建立 SEC 通信…" : a.splashStatus, 11.5f, 0xFFE8E8E8, Typeface.NORMAL);
        boot.setGravity(Gravity.CENTER);
        boot.setLetterSpacing(0.06f);
        bottom.addView(boot);
        a.splashStatusView = boot;
        FrameLayout track = new FrameLayout(a);
        track.setBackground(Ui.solidDp(a, 0x26FFFFFF, 2));
        View fill = new View(a);
        fill.setBackground(Ui.grad(new int[]{ 0xFF777777, 0xFFFFFFFF }, GradientDrawable.Orientation.LEFT_RIGHT, Ui.dp(a, 2)));
        int pct = Math.max(6, Math.min(100, Math.round((a.splashProgress <= 0f ? 0.12f : a.splashProgress) * 100)));
        LinearLayout.LayoutParams fillLp = new LinearLayout.LayoutParams(Ui.dp(a, Math.round(160 * pct / 100f)), Ui.dp(a, 2));
        track.addView(fill, fillLp);
        a.splashProgressFill = fill;
        FrameLayout.LayoutParams trackLp = new FrameLayout.LayoutParams(Ui.dp(a, 160), Ui.dp(a, 2));
        trackLp.topMargin = Ui.dp(a, 14);
        bottom.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bottom.addView(track, trackLp);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        blp.bottomMargin = Ui.dp(a, 42);
        root.addView(bottom, blp);
        return root;
    }

    // ================= LOGIN =================
    private static LinearLayout loginLabel(MainActivity a, String label, boolean required, boolean reqNote, String pill, boolean amber) {
        LinearLayout row = Ui.row(a);
        row.setPadding(Ui.dp(a, 2), 0, Ui.dp(a, 2), 0);
        if (required) {
            TextView star = Ui.tv(a, "*", 12, 0xFFFF7B8A, Typeface.BOLD);
            row.addView(star);
        }
        TextView lab = Ui.tv(a, label, 12, 0xFFB9C8E0, Typeface.BOLD);
        lab.setLetterSpacing(0.02f);
        if (required) Ui.margins(lab, a, 3, 0, 0, 0);
        row.addView(lab);
        if (reqNote) {
            TextView rn = Ui.tv(a, "必填", 9, 0xFFFF9CA8, Typeface.BOLD);
            rn.setBackground(Ui.solidDp(a, 0x14FF7B8A, 5, 0.8f, 0x52FF7B8A));
            rn.setPadding(Ui.dp(a, 5), Ui.dp(a, 1), Ui.dp(a, 5), Ui.dp(a, 1));
            Ui.margins(rn, a, 5, 0, 0, 0);
            row.addView(rn);
        }
        View spacer = new View(a);
        row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        if (pill != null) {
            int fg = amber ? 0xFFF5CA7D : 0xFF8CC4FF;
            int bg = amber ? 0x1AF1B24A : 0x1F2F80ED;
            int bd = amber ? 0x38F1B24A : 0x382F80ED;
            TextView p = Ui.tv(a, pill, 9, fg, Typeface.BOLD);
            p.setBackground(Ui.solidDp(a, bg, 999, 0.8f, bd));
            p.setPadding(Ui.dp(a, 8), Ui.dp(a, 3), Ui.dp(a, 8), Ui.dp(a, 3));
            row.addView(p);
        }
        return row;
    }

    private static LinearLayout loginFieldWrap(MainActivity a, String label, boolean required, boolean reqNote,
                                               String pill, boolean amber, int iconRes, String value, String hint,
                                               String digits, int maxLen, boolean clear,
                                               java.util.function.Consumer<String> onChange, Runnable after) {
        LinearLayout group = Ui.column(a);
        group.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout labelRow = loginLabel(a, label, required, reqNote, pill, amber);
        labelRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        group.addView(labelRow);

        LinearLayout field = Ui.row(a);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 52)));
        field.setBackground(Ui.solidDp(a, 0xFF1C1C1C, 16, 1, 0x17FFFFFF));
        field.setPadding(Ui.dp(a, 13), 0, Ui.dp(a, 9), 0);
        field.addView(Ui.icon(a, iconRes, 0xFF9B9B9B, 18));

        EditText et = new EditText(a);
        et.setText(value == null ? "" : value);
        et.setHint(hint);
        et.setTextColor(0xFFF2F4F8);
        et.setHintTextColor(0xFF70747B);
        et.setTextSize(14);
        et.setTypeface(Typeface.MONOSPACE);
        et.setBackground(null);
        et.setPadding(0, 0, 0, 0);
        et.setSingleLine(true);
        et.setGravity(Gravity.CENTER_VERTICAL);
        et.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        if (digits != null) {
            et.setKeyListener(DigitsKeyListener.getInstance(digits));
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT);
        }
        if (maxLen > 0) et.setFilters(new InputFilter[]{ new InputFilter.LengthFilter(maxLen) });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        elp.leftMargin = Ui.dp(a, 9);
        field.addView(et, elp);

        TextView clearBtn = Ui.tv(a, "×", 17, 0xFF9B9B9B, Typeface.NORMAL);
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setBackground(Ui.solidDp(a, 0x14FFFFFF, 13));
        clearBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26)));
        clearBtn.setVisibility(clear && !TextUtils.isEmpty(value) ? View.VISIBLE : View.GONE);
        if (clear) field.addView(clearBtn);

        final boolean[] ready = { false };
        Runnable sync = () -> {
            String t = et.getText() == null ? "" : et.getText().toString();
            if (onChange != null) onChange.accept(t);
            if (clear) clearBtn.setVisibility(t.isEmpty() ? View.GONE : View.VISIBLE);
            if (ready[0] && after != null) after.run();
        };
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after2) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { sync.run(); }
        });
        clearBtn.setOnClickListener(v -> et.setText(""));
        ready[0] = true;

        group.addView(field);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.bottomMargin = Ui.dp(a, 11);
        group.setLayoutParams(glp);
        return group;
    }

    private static View loginHint(MainActivity a, String text) {
        TextView t = Ui.tv(a, text, 10, 0xFF70747B, Typeface.NORMAL);
        t.setLineSpacing(Ui.dp(a, 1.5f), 1f);
        Ui.margins(t, a, 14, 5, 2, 0);
        return t;
    }

    public static View buildLogin(MainActivity a) {
        FrameLayout root = new FrameLayout(a);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        GradientDrawable pageBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ 0xFF151515, 0xFF101010, 0xFF0A0A0A });
        root.setBackground(pageBg);

        View glow = new View(a);
        GradientDrawable glowBg = new GradientDrawable();
        glowBg.setShape(GradientDrawable.OVAL);
        glowBg.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glowBg.setColors(new int[]{ 0x662F80ED, 0x222F80ED, 0x002F80ED });
        glowBg.setGradientRadius(Ui.dp(a, 130));
        glow.setBackground(glowBg);
        FrameLayout.LayoutParams glowLp = new FrameLayout.LayoutParams(Ui.dp(a, 260), Ui.dp(a, 260));
        glowLp.gravity = Gravity.TOP | Gravity.END;
        glowLp.topMargin = -Ui.dp(a, 110);
        glowLp.rightMargin = -Ui.dp(a, 100);
        root.addView(glow, glowLp);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = Ui.column(a);
        col.setPadding(0, 0, 0, Ui.dp(a, 26));
        scroll.addView(col, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // header
        LinearLayout head = Ui.row(a);
        head.setGravity(Gravity.TOP);
        head.setPadding(Ui.dp(a, 20), Ui.dp(a, 32), Ui.dp(a, 14), 0);
        LinearLayout titles = Ui.column(a);
        TextView eyebrow = Ui.tv(a, "SECURE MESSENGER · 登录", 10, 0xFF8FB8FF, Typeface.BOLD);
        eyebrow.setLetterSpacing(0.14f);
        titles.addView(eyebrow);
        TextView h1 = Ui.tv(a, "My Chat", 34, 0xFFF5F7FA, Typeface.BOLD);
        h1.setLetterSpacing(-0.02f);
        Ui.margins(h1, a, 0, 6, 0, 0);
        titles.addView(h1);
        TextView sub = Ui.tv(a, "用你的公网地址进入，SEC 直连 · 无服务器", 12, 0xFF9B9B9B, Typeface.NORMAL);
        Ui.margins(sub, a, 0, 8, 0, 0);
        titles.addView(sub);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        head.addView(titles, tlp);
        FrameLayout more = iconButton(a, R.drawable.ic_more, 0xFFF2F4F8, 40, 20, 0x22FFFFFF);
        more.setOnClickListener(v -> a.showLoginMenu(more));
        head.addView(more);
        col.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // body
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 20), Ui.dp(a, 12), Ui.dp(a, 20), 0);
        col.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Runnable after = a::refreshLoginButton;

        LinearLayout gIp = loginFieldWrap(a, "公网 IP", true, true, "已自动获取", false,
                R.drawable.ic_globe, a.loginIp, "例如 203.0.113.5", null, 0, true,
                v -> { a.loginIp = v; a.loginIpEdited = true; }, after);
        boolean hasPublicIp = Data.PUBLIC_IP != null && !Data.PUBLIC_IP.isEmpty();
        gIp.addView(loginHint(a, hasPublicIp
                ? "启动时已填入当前公网 IP，可手动修改或点击 × 清空"
                : "正在获取公网 IP；当前先填入局域网地址，可手动修改或点击 × 清空"));
        body.addView(gIp);

        LinearLayout gPort = loginFieldWrap(a, "接口", true, true, "已自动默认", true,
                R.drawable.ic_lock, a.loginPort, "默认接口", "0123456789", 5, false,
                v -> a.loginPort = v, after);
        body.addView(gPort);

        LinearLayout gPhone = loginFieldWrap(a, "手机号", false, false, null, false,
                R.drawable.ic_user, a.loginPhone, "选填，输入手机号", "0123456789", 11, false,
                v -> { a.loginPhone = v; Data.PHONE = v == null ? "" : v.trim(); }, after);
        body.addView(gPhone);

        // UID group
        LinearLayout uidGroup = Ui.column(a);
        LinearLayout uidLabel = loginLabel(a, "UID", false, false, "自动生成 · 纯信息", false);
        uidLabel.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        uidGroup.addView(uidLabel);

        LinearLayout uidField = Ui.row(a);
        uidField.setGravity(Gravity.TOP);
        uidField.setMinimumHeight(Ui.dp(a, 62));
        GradientDrawable ubg = new GradientDrawable();
        ubg.setColor(0xFF1C1C1C);
        ubg.setCornerRadius(Ui.dp(a, 16));
        ubg.setStroke(Math.max(1, Ui.dp(a, 0.8f)), 0x17FFFFFF);
        uidField.setBackground(ubg);
        uidField.setPadding(Ui.dp(a, 13), Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11));
        ImageView ulock = Ui.icon(a, R.drawable.ic_lock, 0xFF2F80ED, 17);
        LinearLayout.LayoutParams ullp = new LinearLayout.LayoutParams(Ui.dp(a, 17), Ui.dp(a, 17));
        ullp.topMargin = Ui.dp(a, 2);
        ullp.rightMargin = Ui.dp(a, 9);
        uidField.addView(ulock, ullp);

        TextView uidTv = Ui.tv(a, a.loginUidString(), 10, 0xFFCFE0FF, Typeface.NORMAL);
        uidTv.setTypeface(Typeface.MONOSPACE);
        uidTv.setLineSpacing(Ui.dp(a, 2), 1f);
        uidTv.setMaxLines(6);
        uidTv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams utlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        utlp.rightMargin = Ui.dp(a, 7);
        uidField.addView(uidTv, utlp);
        a.loginUidView = uidTv;

        TextView uidTag = Ui.tv(a, "本机", 8.5f, 0xFF8CC4FF, Typeface.BOLD);
        uidTag.setBackground(Ui.solidDp(a, 0x1A2F80ED, 7, 0.8f, 0x422F80ED));
        uidTag.setPadding(Ui.dp(a, 6), Ui.dp(a, 3), Ui.dp(a, 6), Ui.dp(a, 3));
        LinearLayout.LayoutParams taglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        taglp.rightMargin = Ui.dp(a, 6);
        uidField.addView(uidTag, taglp);

        LinearLayout copy = Ui.row(a);
        copy.setPadding(Ui.dp(a, 9), Ui.dp(a, 6), Ui.dp(a, 9), Ui.dp(a, 6));
        Ui.press(copy, Ui.solidDp(a, 0x292F80ED, 9, 0.8f, 0x5C2F80ED), 0x40FFFFFF);
        copy.addView(Ui.icon(a, R.drawable.ic_copy, 0xFFB6D6FF, 12));
        TextView ct = Ui.tv(a, "复制", 10, 0xFFB6D6FF, Typeface.BOLD);
        Ui.margins(ct, a, 4, 0, 0, 0);
        copy.addView(ct);
        copy.setOnClickListener(v -> a.copyLoginUid());
        uidField.addView(copy);
        uidGroup.addView(uidField);
        uidGroup.addView(loginHint(a, "UID 为 256 位（64 位十六进制），CID 由 SHA-256(UID) 计算得到；可复制纯信息串，粘贴到「添加联系人」自动识别 UID 与配对码。"));
        uidGroup.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams ugLp = (LinearLayout.LayoutParams) uidGroup.getLayoutParams();
        ugLp.bottomMargin = Ui.dp(a, 11);
        body.addView(uidGroup, ugLp);

        // agreement
        LinearLayout agreeRow = Ui.row(a);
        agreeRow.setGravity(Gravity.TOP);
        agreeRow.setPadding(Ui.dp(a, 2), 0, Ui.dp(a, 2), 0);
        FrameLayout check = new FrameLayout(a);
        check.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18)));
        if (a.loginAgree) {
            check.setBackground(Ui.grad(new int[]{ 0xFF4AA3FF, 0xFF2F80ED }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 6)));
            ImageView tick = Ui.icon(a, R.drawable.ic_check, Color.WHITE, 12);
            FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12));
            kp.gravity = Gravity.CENTER;
            check.addView(tick, kp);
        } else {
            check.setBackground(Ui.solidDp(a, 0x0DFFFFFF, 6, 1.5f, 0x47FFFFFF));
        }
        check.setForegroundGravity(Gravity.CENTER);
        Ui.margins(check, a, 0, 0, 0, 0);
        check.setOnClickListener(v -> { a.loginAgree = !a.loginAgree; a.rebuild(); });
        agreeRow.addView(check);

        String agreeText = "我已阅读并同意 《用户协议》 和 《隐私政策》，遵守相关约定后进入。";
        SpannableString ss = new SpannableString(agreeText);
        int i1 = agreeText.indexOf("《用户协议》");
        int i2 = agreeText.indexOf("《隐私政策》");
        for (int idx : new int[]{ i1, i2 }) {
            ss.setSpan(new ClickableSpan() {
                @Override public void onClick(View widget) { a.showAgreementDialog(); }
                @Override public void updateDrawState(TextPaint ds) {
                    ds.setColor(0xFF8FC0FF);
                    ds.setUnderlineText(true);
                }
            }, idx, idx + 6, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView agreeTv = Ui.tv(a, ss, 11, 0xFF9B9B9B, Typeface.NORMAL);
        agreeTv.setLineSpacing(Ui.dp(a, 3), 1f);
        agreeTv.setMovementMethod(LinkMovementMethod.getInstance());
        agreeTv.setHighlightColor(Color.TRANSPARENT);
        LinearLayout.LayoutParams atlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        atlp.leftMargin = Ui.dp(a, 8);
        agreeRow.addView(agreeTv, atlp);
        LinearLayout.LayoutParams arlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        arlp.topMargin = Ui.dp(a, 4);
        body.addView(agreeRow, arlp);

        // enter button
        LinearLayout submit = Ui.row(a);
        submit.setGravity(Gravity.CENTER);
        GradientDrawable sbg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ 0xFF4AA3FF, 0xFF2F80ED, 0xFF1F5FBF });
        sbg.setCornerRadius(Ui.dp(a, 17));
        Ui.press(submit, sbg, 0x40FFFFFF);
        TextView st = Ui.tv(a, "进入", 15, Color.WHITE, Typeface.BOLD);
        submit.addView(st);
        ImageView arrow = Ui.icon(a, R.drawable.ic_chev_right, Color.WHITE, 17);
        Ui.margins(arrow, a, 7, 0, 0, 0);
        submit.addView(arrow);
        submit.setOnClickListener(v -> a.doLogin());
        a.loginSubmitBtn = submit;
        submit.setAlpha(a.loginCanEnter() ? 1f : 0.38f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 52));
        slp.topMargin = Ui.dp(a, 18);
        body.addView(submit, slp);

        // sec link
        LinearLayout secLink = Ui.row(a);
        secLink.setGravity(Gravity.CENTER);
        secLink.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        Ui.press(secLink, Ui.solidDp(a, 0, 10), 0x18FFFFFF);
        secLink.addView(Ui.icon(a, R.drawable.ic_shield, 0xFF9B9B9B, 14));
        TextView slt = Ui.tv(a, "登录后可在「设置」查看内核算法 →", 11, 0xFF9B9B9B, Typeface.NORMAL);
        Ui.margins(slt, a, 6, 0, 0, 0);
        secLink.addView(slt);
        secLink.setOnClickListener(v -> a.toast("登录后可在安全模式与 SEC 网络传输协议中查看内核算法"));
        LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sllp.gravity = Gravity.CENTER_HORIZONTAL;
        sllp.topMargin = Ui.dp(a, 4);
        body.addView(secLink, sllp);

        // foot
        LinearLayout foot = Ui.column(a);
        foot.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams ftlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ftlp.topMargin = Ui.dp(a, 14);
        foot.setLayoutParams(ftlp);
        TextView f1 = Ui.tv(a, "端到端加密 · 无服务器直连", 9.5f, 0xFF70747B, Typeface.NORMAL);
        f1.setLetterSpacing(0.04f);
        foot.addView(f1);
        TextView f2 = Ui.tv(a, "消息仅保存在当前设备内存", 9.5f, 0xFF86BCFF, Typeface.BOLD);
        f2.setLetterSpacing(0.04f);
        Ui.margins(f2, a, 0, 4, 0, 0);
        foot.addView(f2);
        body.addView(foot);
        return root;
    }

    // ================= SUBPAGES (与 HTML 蓝图一致) =================
    private static LinearLayout subpageRoot(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(0xFF111315);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }

    public static LinearLayout subpageHead(MainActivity a, String title, String sub) {
        LinearLayout head = Ui.row(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 10), Ui.dp(a, 16), Ui.dp(a, 10));
        FrameLayout back = iconButton(a, R.drawable.ic_back, Ui.TEXT, 38, 20, 0x22FFFFFF);
        back.setBackground(Ui.ripple(Ui.solidDp(a, 0x12FFFFFF, 19, 0.8f, 0x17FFFFFF), 0x22FFFFFF));
        back.setOnClickListener(v -> a.back());
        head.addView(back);
        LinearLayout titles = Ui.column(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(a, 11);
        titles.setLayoutParams(tlp);
        TextView h2 = Ui.tv(a, title, 21, Ui.TEXT, Typeface.BOLD);
        h2.setLetterSpacing(-0.01f);
        titles.addView(h2);
        TextView p = Ui.tv(a, sub, 10.5f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(p, a, 0, 4, 0, 0);
        titles.addView(p);
        head.addView(titles);
        return head;
    }

    private static LinearLayout sheetCard(MainActivity a) {
        LinearLayout card = Ui.column(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xC70D1625);
        bg.setCornerRadius(Ui.dp(a, 16));
        bg.setStroke(Math.max(1, Ui.dp(a, 0.7f)), 0x14FFFFFF);
        card.setBackground(bg);
        card.setClipToOutline(false);
        return card;
    }

    private static View sheetIconBox(Context c, int iconRes, int color, int bgColor) {
        FrameLayout box = new FrameLayout(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        box.setBackground(Ui.solidDp(c, bgColor, 12));
        ImageView iv = Ui.icon(c, iconRes, color, 17);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(c, 17), Ui.dp(c, 17));
        lp.gravity = Gravity.CENTER;
        box.addView(iv, lp);
        return box;
    }

    private static View sheetRowFull(MainActivity a, int iconRes, int iconColor, int iconBg,
                                     String title, String sub, View trailing, Runnable onClick) {
        LinearLayout row = Ui.row(a);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        if (onClick != null) Ui.press(row, Ui.solidDp(a, 0, 0), 0x12FFFFFF);
        row.addView(sheetIconBox(a, iconRes, iconColor, iconBg));
        LinearLayout texts = Ui.column(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(a, 11);
        texts.setLayoutParams(tlp);
        texts.addView(Ui.tv(a, title, 13, Ui.TEXT, Typeface.BOLD));
        TextView st = Ui.tv(a, sub, 10.5f, Ui.MUTED, Typeface.NORMAL);
        st.setLineSpacing(Ui.dp(a, 2), 1f);
        Ui.margins(st, a, 0, 3, 0, 0);
        texts.addView(st);
        row.addView(texts);
        if (trailing != null) {
            row.addView(trailing);
        } else if (onClick != null) {
            row.addView(Ui.icon(a, R.drawable.ic_chev_right, Ui.MUTED2, 15));
        }
        if (onClick != null) row.setOnClickListener(v -> onClick.run());
        return row;
    }

    private static void cardDivider(MainActivity a, LinearLayout card) {
        View d = new View(a);
        d.setBackgroundColor(0x10FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.6f)));
        lp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
        card.addView(d, lp);
    }

    private static TextView subLabel(MainActivity a, String text) {
        TextView t = Ui.tv(a, text, 10, Ui.MUTED2, Typeface.BOLD);
        t.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 9));
        t.setLayoutParams(lp);
        return t;
    }

    private static LinearLayout sheetButton(MainActivity a, int iconRes, String label, Runnable onClick) {
        LinearLayout btn = Ui.row(a);
        btn.setGravity(Gravity.CENTER);
        btn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 48)));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ 0xFF4AA3FF, 0xFF2F80ED });
        bg.setCornerRadius(Ui.dp(a, 15));
        Ui.press(btn, bg, 0x40FFFFFF);
        if (iconRes != 0) {
            ImageView iv = Ui.icon(a, iconRes, Color.WHITE, 16);
            btn.addView(iv);
            Ui.margins(iv, a, 0, 0, 7, 0);
        }
        btn.addView(Ui.tv(a, label, 13.5f, Color.WHITE, Typeface.BOLD));
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    // ================= SEARCH =================
    public static View buildSearch(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "搜索", "搜索联系人或聊天内容"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout searchBox = Ui.row(a);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setBackground(Ui.solidDp(a, 0xFF1C1C1C, 14, 0.8f, 0x4D2F80ED));
        searchBox.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 10), 0);
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 44));
        sblp.setMargins(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 12));
        searchBox.setLayoutParams(sblp);
        searchBox.addView(Ui.icon(a, R.drawable.ic_search, Ui.MUTED, 16));

        EditText input = new EditText(a);
        input.setBackground(null);
        input.setHint("搜索联系人或消息…");
        input.setHintTextColor(0xFF70747B);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(12.5f);
        input.setSingleLine(true);
        input.setPadding(Ui.dp(a, 8), 0, 0, 0);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        input.setLayoutParams(ilp);
        input.setText(a.query);
        if (!a.query.isEmpty()) input.setSelection(input.getText().length());
        searchBox.addView(input);

        TextView clear = Ui.tv(a, "×", 16, Ui.MUTED, Typeface.NORMAL);
        clear.setGravity(Gravity.CENTER);
        clear.setBackground(Ui.solidDp(a, 0x14FFFFFF, 13));
        clear.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26)));
        clear.setVisibility(a.query.isEmpty() ? View.GONE : View.VISIBLE);
        searchBox.addView(clear);
        root.addView(searchBox);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout results = Ui.column(a);
        results.setClipChildren(false);
        results.setClipToPadding(false);
        results.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 22));
        scroll.addView(results);
        root.addView(scroll);

        Runnable refresh = () -> fillSearchResults(a, results, input.getText() == null ? "" : input.getText().toString());
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String q = s == null ? "" : s.toString();
                a.query = q;
                clear.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                refresh.run();
            }
        });
        clear.setOnClickListener(v -> input.setText(""));
        refresh.run();
        return root;
    }

    private static void fillSearchResults(MainActivity a, LinearLayout results, String query) {
        results.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase();
        int shown = 0;
        for (Contact c : Data.contacts) {
            if (!q.isEmpty()) {
                boolean hit = c.name.toLowerCase().contains(q) || c.lastPreview().toLowerCase().contains(q);
                if (!hit && !c.isPrivacy()) hit = c.latestText().toLowerCase().contains(q);
                if (!hit) continue;
            }
            if (shown > 0) {
                View sep = new View(a);
                sep.setBackgroundColor(0x11FFFFFF);
                LinearLayout.LayoutParams selp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.5f)));
                selp.setMargins(Ui.dp(a, 76), 0, Ui.dp(a, 16), 0);
                results.addView(sep, selp);
            }
            results.addView(conversationRow(a, c));
            shown++;
        }
        if (shown == 0) {
            TextView empty = Ui.tv(a, "没有找到相关会话\n换个关键词或清除筛选条件试试", 12, Ui.MUTED2, Typeface.NORMAL);
            empty.setGravity(Gravity.CENTER);
            empty.setLineSpacing(Ui.dp(a, 5), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 52);
            results.addView(empty, lp);
        }
    }

    // ================= DIRECT SEND =================
    public static View buildDirectSend(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "发送消息", "不经过好友列表，直接向指定 IP:接口 发送加密消息"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), Ui.dp(a, 2), Ui.dp(a, 18), Ui.dp(a, 30));
        scroll.addView(body);
        root.addView(scroll);

        body.addView(loginFieldWrap(a, "目标公网 IP", true, true, null, false,
                R.drawable.ic_globe, a.directIp, "例如 203.0.113.5", null, 0, true,
                v -> a.directIp = v, null));
        body.addView(loginFieldWrap(a, "接口", true, true, null, false,
                R.drawable.ic_lock, a.directPort, "默认接口 28443", "0123456789", 5, false,
                v -> a.directPort = v, null));

        LinearLayout gMsg = Ui.column(a);
        LinearLayout label = loginLabel(a, "消息内容", false, false, null, false);
        label.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        gMsg.addView(label);
        LinearLayout field = Ui.row(a);
        field.setGravity(Gravity.TOP);
        field.setBackground(Ui.solidDp(a, 0xFF1C1C1C, 16, 0.8f, 0x17FFFFFF));
        field.setPadding(Ui.dp(a, 13), Ui.dp(a, 11), Ui.dp(a, 13), Ui.dp(a, 11));
        ImageView mi = Ui.icon(a, R.drawable.ic_message, 0xFF9B9B9B, 18);
        LinearLayout.LayoutParams milp = new LinearLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18));
        milp.topMargin = Ui.dp(a, 3);
        milp.rightMargin = Ui.dp(a, 9);
        field.addView(mi, milp);
        EditText msg = new EditText(a);
        msg.setBackground(null);
        msg.setHint("输入要直接发送给该 IP 的消息…");
        msg.setHintTextColor(0xFF70747B);
        msg.setTextColor(0xFFF2F4F8);
        msg.setTextSize(13.5f);
        msg.setSingleLine(false);
        msg.setGravity(Gravity.TOP | Gravity.START);
        msg.setLineSpacing(Ui.dp(a, 4), 1f);
        msg.setPadding(0, 0, 0, 0);
        msg.setMinHeight(Ui.dp(a, 104));
        msg.setText(a.directMsg);
        msg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        msg.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { a.directMsg = s == null ? "" : s.toString(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        field.addView(msg);
        gMsg.addView(field);
        LinearLayout.LayoutParams gmlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gmlp.bottomMargin = Ui.dp(a, 13);
        body.addView(gMsg, gmlp);

        LinearLayout actions = Ui.column(a);
        actions.setPadding(Ui.dp(a, 2), Ui.dp(a, 1), Ui.dp(a, 2), 0);
        actions.addView(sheetButton(a, R.drawable.ic_chev_right, "直接发送", a::directSend));
        body.addView(actions);

        TextView note = Ui.tv(a, "直接连接目标 IP:接口 并通过 SEC 发送，不保存为好友；若该 IP 已有直连会话则复用。端到端加密 · 无服务器中转。", 10.5f, Ui.MUTED, Typeface.NORMAL);
        note.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(note, a, 2, 14, 2, 0);
        body.addView(note);
        return root;
    }

    // ================= ADD FRIEND =================
    public static View buildAddFriend(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "加好友", "用 UID 添加好友：出示二维码，或粘贴对方 UID 发起 SEC v2 握手"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), Ui.dp(a, 2), Ui.dp(a, 18), Ui.dp(a, 30));
        scroll.addView(body);
        root.addView(scroll);

        body.addView(subLabel(a, "我的 UID · 可作接收方 / 发送方"));
        LinearLayout uidCard = sheetCard(a);
        uidCard.setPadding(Ui.dp(a, 14), Ui.dp(a, 13), Ui.dp(a, 14), Ui.dp(a, 13));
        LinearLayout uhead = Ui.row(a);
        uhead.addView(sheetIconBox(a, R.drawable.ic_user, 0xFF68DFBC, 0x1F2F80ED));
        LinearLayout uht = Ui.column(a);
        LinearLayout.LayoutParams uhtlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uhtlp.leftMargin = Ui.dp(a, 11);
        uht.setLayoutParams(uhtlp);
        uht.addView(Ui.tv(a, "我的 UID 二维码", 13, Ui.TEXT, Typeface.BOLD));
        TextView uhs = Ui.tv(a, "对方扫码或复制 UID 纯信息串即可加你；UID 已封装 CID 种子、配对码、公网 IP 与接口", 10, Ui.MUTED, Typeface.NORMAL);
        uhs.setLineSpacing(Ui.dp(a, 2), 1f);
        Ui.margins(uhs, a, 0, 3, 0, 0);
        uht.addView(uhs);
        uhead.addView(uht);
        uidCard.addView(uhead);

        String myUidStr = Data.uidString();
        android.graphics.Bitmap qrBmp = Qr.encode(a, myUidStr, 168);
        FrameLayout qrWrap = new FrameLayout(a);
        qrWrap.setBackground(Ui.solidDp(a, Color.WHITE, 14));
        qrWrap.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
        if (qrBmp != null) {
            ImageView qiv = new ImageView(a);
            qiv.setImageBitmap(qrBmp);
            qiv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            qrWrap.addView(qiv, new FrameLayout.LayoutParams(Ui.dp(a, 168), Ui.dp(a, 168)));
        } else {
            TextView qf = Ui.tv(a, "二维码生成失败，请复制 UID 使用", 10, 0xFF555555, Typeface.NORMAL);
            qf.setGravity(Gravity.CENTER);
            qrWrap.addView(qf, new FrameLayout.LayoutParams(Ui.dp(a, 168), Ui.dp(a, 168)));
        }
        LinearLayout.LayoutParams qrlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qrlp.gravity = Gravity.CENTER_HORIZONTAL;
        qrlp.topMargin = Ui.dp(a, 13);
        uidCard.addView(qrWrap, qrlp);
        TextView qrHint = Ui.tv(a, "扫一扫加我好友 · 本机 UID 好友码", 9.5f, Ui.MUTED, Typeface.NORMAL);
        qrHint.setGravity(Gravity.CENTER);
        Ui.margins(qrHint, a, 0, 8, 0, 0);
        uidCard.addView(qrHint);

        TextView uidTv = Ui.tv(a, myUidStr, 9.5f, 0xFFCFE0FF, Typeface.NORMAL);
        uidTv.setTypeface(Typeface.MONOSPACE);
        uidTv.setLineSpacing(Ui.dp(a, 3), 1f);
        uidTv.setBackground(Ui.solidDp(a, 0xFF0C1421, 10, 0.7f, 0x14FFFFFF));
        uidTv.setPadding(Ui.dp(a, 10), Ui.dp(a, 9), Ui.dp(a, 10), Ui.dp(a, 9));
        LinearLayout.LayoutParams utlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        utlp.topMargin = Ui.dp(a, 10);
        uidCard.addView(uidTv, utlp);

        LinearLayout copy = Ui.row(a);
        copy.setGravity(Gravity.CENTER);
        copy.setBackground(Ui.solidDp(a, 0x292F80ED, 11, 0.8f, 0x5C2F80ED));
        copy.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        copy.setClickable(true);
        Ui.press(copy, Ui.solidDp(a, 0x292F80ED, 11, 0.8f, 0x5C2F80ED), 0x40FFFFFF);
        copy.addView(Ui.icon(a, R.drawable.ic_copy, 0xFFB6D6FF, 13));
        TextView ctv = Ui.tv(a, "复制我的 UID", 11.5f, 0xFFB6D6FF, Typeface.BOLD);
        Ui.margins(ctv, a, 5, 0, 0, 0);
        copy.addView(ctv);
        copy.setOnClickListener(v -> a.copyMyUidString());
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp2.topMargin = Ui.dp(a, 10);
        uidCard.addView(copy, clp2);
        body.addView(uidCard);

        body.addView(subLabel(a, "加好友 · 粘贴对方 UID"));
        LinearLayout field = Ui.row(a);
        field.setBackground(Ui.solidDp(a, 0xFF1C1C1C, 16, 0.8f, 0x17FFFFFF));
        field.setPadding(Ui.dp(a, 13), 0, Ui.dp(a, 13), 0);
        field.addView(Ui.icon(a, R.drawable.ic_globe, 0xFF9B9B9B, 18));
        EditText et = new EditText(a);
        et.setBackground(null);
        et.setHint("粘贴对方 UID 纯信息串，或输入 UID / IP:接口");
        et.setHintTextColor(0xFF70747B);
        et.setTextColor(0xFFF2F4F8);
        et.setTextSize(12.5f);
        et.setSingleLine(true);
        et.setTypeface(Typeface.MONOSPACE);
        et.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        elp.leftMargin = Ui.dp(a, 9);
        et.setLayoutParams(elp);
        et.setText(a.addFriendInput);
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { a.addFriendInput = s == null ? "" : s.toString(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        field.addView(et);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        flp.bottomMargin = Ui.dp(a, 10);
        body.addView(field, flp);

        TextView note = Ui.tv(a, "握手前会核对配对码与安全码；UID 纯信息串只包含 UID、CID 种子、配对码、公网 IP、接口与手机号，不再使用 FID。", 10.5f, Ui.MUTED, Typeface.NORMAL);
        note.setLineSpacing(Ui.dp(a, 3), 1f);
        body.addView(note);

        LinearLayout actions = Ui.column(a);
        actions.setPadding(Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2), 0);
        actions.addView(sheetButton(a, R.drawable.ic_camera, "扫描对方二维码", a::openQrScanner));
        Ui.margins(actions.getChildAt(actions.getChildCount() - 1), a, 0, 0, 0, 10);
        actions.addView(sheetButton(a, R.drawable.ic_shield, "发起 SEC 握手", a::startAddFriendFromPage));
        body.addView(actions);

        LinearLayout card = sheetCard(a);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(a, 18);
        card.addView(sheetRowFull(a, R.drawable.ic_shield, 0xFF68DFBC, 0x1F2F80ED, "SEC v2 加密握手", "端到端加密握手；完成握手后自动生成好友条目并写入 UID 纯信息串。", null, null));
        cardDivider(a, card);
        card.addView(sheetRowFull(a, R.drawable.ic_lock, 0xFF93C5FF, 0x1F2F80ED, "无服务器直连", "需公网 IP 与接口可达；配对码由双方设备本地核对。", null, null));
        body.addView(card, clp);
        return root;
    }

    /** 扫描对方 UID 二维码：原生相机预览 + ZXing 离线识别，不依赖任何扫码 App。 */
    public static View buildScanQr(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "扫描二维码", "对准对方的 UID 二维码 · 自动识别并填入加好友"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout wrap = new FrameLayout(a);
        wrap.setBackgroundColor(Color.BLACK);
        SurfaceView sv = new SurfaceView(a);
        sv.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wrap.addView(sv);
        // 扫描取景框
        View frame = new View(a);
        GradientDrawable fb = new GradientDrawable();
        fb.setColor(0x00000000);
        fb.setStroke(Ui.dp(a, 2), 0xFF68DFBC);
        fb.setCornerRadius(Ui.dp(a, 18));
        frame.setBackground(fb);
        int side = Math.min(a.getResources().getDisplayMetrics().widthPixels - Ui.dp(a, 72), Ui.dp(a, 300));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(side, side);
        flp.gravity = Gravity.CENTER;
        wrap.addView(frame, flp);
        TextView tip = Ui.tv(a, "将二维码放入框内，识别后自动弹出加好友确认", 11.5f, 0xFFEDF4FF, Typeface.NORMAL);
        tip.setGravity(Gravity.CENTER);
        tip.setBackground(Ui.solidDp(a, 0x99000000, 12));
        tip.setPadding(Ui.dp(a, 14), Ui.dp(a, 9), Ui.dp(a, 14), Ui.dp(a, 9));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        tlp.bottomMargin = Ui.dp(a, 32);
        wrap.addView(tip, tlp);
        root.addView(wrap, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        a.attachQrPreview(sv);
        return root;
    }

    // ================= GROUP =================
    public static View buildGroup(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "创建群聊", "填写群名并选择联系人，创建加密群组"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 18), Ui.dp(a, 2), Ui.dp(a, 18), Ui.dp(a, 30));
        scroll.addView(body);
        root.addView(scroll);

        body.addView(loginFieldWrap(a, "群聊名称", false, false, "可留空", false,
                R.drawable.ic_group, a.groupName, "默认：SEC 群聊", null, 20, false,
                v -> a.groupName = v, null));

        java.util.List<Contact> members = new java.util.ArrayList<>();
        for (Contact c : Data.contacts) if (!c.isSelf()) members.add(c);
        TextView selectLabel = Ui.tv(a, "选择联系人 · 已选 " + a.groupPicks.size() + " 人", 10, Ui.MUTED2, Typeface.BOLD);
        selectLabel.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sllp.setMargins(Ui.dp(a, 2), Ui.dp(a, 6), Ui.dp(a, 2), Ui.dp(a, 9));
        body.addView(selectLabel, sllp);

        LinearLayout card = sheetCard(a);
        if (members.isEmpty()) {
            TextView none = Ui.tv(a, "还没有其他联系人\n先通过「添加对话」添加后即可选择", 11, Ui.MUTED, Typeface.NORMAL);
            none.setGravity(Gravity.CENTER);
            none.setLineSpacing(Ui.dp(a, 4), 1f);
            none.setPadding(0, Ui.dp(a, 24), 0, Ui.dp(a, 24));
            card.addView(none, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            for (int i = 0; i < members.size(); i++) {
                Contact c = members.get(i);
                boolean on = a.groupPicks.contains(c.id);
                LinearLayout row = Ui.row(a);
                row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
                Ui.press(row, Ui.solidDp(a, 0, 0), 0x12FFFFFF);
                FrameLayout av = new FrameLayout(a);
                av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 36), Ui.dp(a, 36)));
                av.setBackground(Ui.grad(c.avatarColors, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 12)));
                TextView ini = Ui.tv(a, c.initial, 13, Color.WHITE, Typeface.BOLD);
                ini.setGravity(Gravity.CENTER);
                av.addView(ini, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                row.addView(av);
                LinearLayout main = Ui.column(a);
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mlp.leftMargin = Ui.dp(a, 11);
                main.setLayoutParams(mlp);
                main.addView(Ui.tv(a, c.name, 13, Ui.TEXT, Typeface.BOLD));
                TextView st = Ui.tv(a, ("direct".equals(c.status) ? "在线" : ("wait".equals(c.status) ? "等待连接" : "离线")) + " · " + c.modeText(), 10.5f, Ui.MUTED, Typeface.NORMAL);
                Ui.margins(st, a, 0, 3, 0, 0);
                main.addView(st);
                row.addView(main);
                FrameLayout check = new FrameLayout(a);
                check.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
                if (on) {
                    check.setBackground(Ui.grad(new int[]{ 0xFF4AA3FF, 0xFF2F80ED }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 11)));
                    ImageView tick = Ui.icon(a, R.drawable.ic_check, Color.WHITE, 12);
                    FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(Ui.dp(a, 12), Ui.dp(a, 12));
                    tlp.gravity = Gravity.CENTER;
                    check.addView(tick, tlp);
                } else {
                    check.setBackground(Ui.solidDp(a, 0, 11, 1.2f, 0x38FFFFFF));
                }
                row.addView(check);
                row.setOnClickListener(v -> {
                    if (a.groupPicks.contains(c.id)) a.groupPicks.remove(c.id);
                    else a.groupPicks.add(c.id);
                    a.rebuild();
                });
                card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                if (i < members.size() - 1) cardDivider(a, card);
            }
        }
        body.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        StringBuilder pickedNames = new StringBuilder();
        for (Contact c : members) if (a.groupPicks.contains(c.id)) {
            if (pickedNames.length() > 0) pickedNames.append("、");
            pickedNames.append(c.name);
        }
        TextView pickedLine = Ui.tv(a, pickedNames.length() > 0 ? ("已选：" + pickedNames) : "还未选择成员", 10.5f, Ui.MUTED, Typeface.NORMAL);
        Ui.margins(pickedLine, a, 2, 10, 2, 0);
        body.addView(pickedLine);

        String gLabel = "创建群聊" + (a.groupPicks.isEmpty() ? "" : "（" + (a.groupPicks.size() + 1) + " 人）");
        LinearLayout gbtn = sheetButton(a, R.drawable.ic_group, gLabel, () -> { if (a.groupPicks.isEmpty()) a.toast("请先选择联系人"); else a.showGroupChatHint(); });
        gbtn.setAlpha(a.groupPicks.isEmpty() ? 0.38f : 1f);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 48));
        glp.topMargin = Ui.dp(a, 14);
        LinearLayout actions = Ui.column(a);
        actions.setPadding(Ui.dp(a, 2), 0, Ui.dp(a, 2), 0);
        actions.addView(gbtn, glp);
        body.addView(actions);

        TextView note = Ui.tv(a, "群聊会生成独立群组密钥；创建后直接进入群聊，并出现在首页会话列表。", 10.5f, Ui.MUTED, Typeface.NORMAL);
        note.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(note, a, 2, 14, 2, 0);
        body.addView(note);
        return root;
    }

    // ================= SETTINGS =================
    public static View buildSettings(MainActivity a) {
        LinearLayout root = subpageRoot(a);
        root.addView(subpageHead(a, "设置", "安全模式与内核状态"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView scroll = new ScrollView(a);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 30));
        scroll.addView(body);
        root.addView(scroll);

        LinearLayout c1 = sheetCard(a);
        c1.addView(sheetRowFull(a, R.drawable.ic_shield, 0xFF68DFBC, 0x1F2F80ED, "安全模式",
                "隐私聊天防截屏 · 防诈骗 · 退出擦除", null, () -> a.navigate("security")));
        cardDivider(a, c1);
        c1.addView(sheetRowFull(a, R.drawable.ic_lock, 0xFF93C5FF, 0x1F2F80ED, "内核算法",
                "受保护信息 · 点击后确认显现，可复制", null, () -> a.navigate("sec")));
        cardDivider(a, c1);
        c1.addView(sheetRowFull(a, R.drawable.ic_image, 0xFFF1C477, 0x1FF1B24A, "聊天背景",
                "纯黑 / 深蓝 / 极光 / 网格 / 点阵 / 自定义", null, () -> a.navigate("background")));
        body.addView(c1);

        LinearLayout c2 = sheetCard(a);
        android.widget.Switch shotSw = Ui.makeSwitch(a, true);
        shotSw.setClickable(true);
        shotSw.setOnClickListener(v -> { shotSw.setChecked(true); a.toast("隐私聊天强制防截屏，始终开启"); });
        c2.addView(sheetRowFull(a, R.drawable.ic_eye_off, 0xFFFF8D9C, 0x1FFF6478, "防截屏模式",
                "隐私聊天强制启用；正常聊天允许截屏", shotSw, null));
        cardDivider(a, c2);
        android.widget.Switch wipeSw = Ui.makeSwitch(a, Data.wipeOnExit);
        wipeSw.setOnCheckedChangeListener((b, checked) -> a.setWipeOnExit(checked));
        c2.addView(sheetRowFull(a, R.drawable.ic_trash, 0xFFFF8D9C, 0x1FFF6478, "退出自动擦除",
                "退出后清除消息与自定义背景", wipeSw, null));
        cardDivider(a, c2);
        c2.addView(sheetRowFull(a, R.drawable.ic_info, 0xFF93C5FF, 0x1F2F80ED, "关于 My Chat",
                "v" + Data.VERSION + " · 无服务器 SEC 直连", null, a::showLoginAbout));
        LinearLayout.LayoutParams c2lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        c2lp.topMargin = Ui.dp(a, 12);
        body.addView(c2, c2lp);

        TextView note = Ui.tv(a, "设置改动仅作用于当前会话；消息、闪照与自定义背景只保存在当前设备内存。", 10.5f, Ui.MUTED, Typeface.NORMAL);
        note.setLineSpacing(Ui.dp(a, 3), 1f);
        Ui.margins(note, a, 4, 12, 4, 0);
        body.addView(note);
        return root;
    }

    // ================= HOME =================
    public static View buildHome(MainActivity a) {
        LinearLayout root = Ui.column(a);
        root.setBackgroundColor(0xFF111315);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout head = new FrameLayout(a);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        head.setLayoutParams(hlp);
        TextView title = Ui.tv(a, "My Chat", 18, Ui.TEXT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        head.addView(title, tlp);
        LinearLayout actions = Ui.row(a);
        actions.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        alp.gravity = Gravity.END;
        alp.rightMargin = Ui.dp(a, 6);
        actions.setLayoutParams(alp);
        FrameLayout searchBtn = iconButton(a, R.drawable.ic_search, Ui.TEXT, 40, 22, 0x22FFFFFF);
        searchBtn.setOnClickListener(v -> { a.query = ""; a.navigate("search"); });
        actions.addView(searchBtn);
        FrameLayout more = iconButton(a, R.drawable.ic_plus, Ui.TEXT, 40, 22, 0x22FFFFFF);
        more.setOnClickListener(v -> a.showHomeMenu(v));
        actions.addView(more);
        head.addView(actions);
        root.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout list = Ui.column(a);
        list.setClipChildren(false);
        list.setClipToPadding(false);
        list.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 8));
        a.listContainer = list;
        scroll.addView(list);
        root.addView(scroll);
        fillConversationList(a, list);

        TextView foot = Ui.tv(a, "●  SEC v2 已连接 · " + (a.query.trim().isEmpty() ? Data.contacts.size() : visibleCount(a)) + " 个会话 · 绿点在线 / 灰点离线 · 仅本机内存", 9.5f, Ui.MUTED2, Typeface.NORMAL);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 10));
        root.addView(foot);
        return root;
    }

    private static int visibleCount(MainActivity a) {
        int n = 0;
        String q = a.query.trim().toLowerCase();
        for (Contact c : Data.contacts) {
            boolean hit = q.isEmpty() || c.name.toLowerCase().contains(q);
            if (!hit && !c.isPrivacy()) hit = c.lastPreview().toLowerCase().contains(q);
            if (hit) n++;
        }
        return n;
    }

    public static void fillConversationList(MainActivity a, LinearLayout list) {
        list.removeAllViews();
        if (Data.contacts.isEmpty() && a.query.trim().isEmpty()) {
            LinearLayout empty = Ui.column(a);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(a, 28), Ui.dp(a, 72), Ui.dp(a, 28), Ui.dp(a, 24));
            FrameLayout iconWrap = new FrameLayout(a);
            iconWrap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 74), Ui.dp(a, 74)));
            GradientDrawable ib = new GradientDrawable();
            ib.setShape(GradientDrawable.OVAL);
            ib.setColor(0xFF141C2B);
            ib.setStroke(Math.max(1, Ui.dp(a, 0.9f)), 0x332F80ED);
            iconWrap.setBackground(ib);
            ImageView ic = Ui.icon(a, R.drawable.ic_message, 0xFF7FB4FF, 30);
            FrameLayout.LayoutParams iclp = new FrameLayout.LayoutParams(Ui.dp(a, 30), Ui.dp(a, 30));
            iclp.gravity = Gravity.CENTER;
            iconWrap.addView(ic, iclp);
            empty.addView(iconWrap);
            TextView et = Ui.tv(a, "还没有联系人", 17, Ui.TEXT, Typeface.BOLD);
            et.setGravity(Gravity.CENTER);
            Ui.margins(et, a, 0, 18, 0, 0);
            empty.addView(et);
            TextView es = Ui.tv(a, "点击右上角 + 添加联系人，填写对方 IP、UID 与配对码\n即可开始 SEC 加密通讯", 11.5f, Ui.MUTED, Typeface.NORMAL);
            es.setGravity(Gravity.CENTER);
            es.setLineSpacing(Ui.dp(a, 4), 1f);
            Ui.margins(es, a, 0, 8, 0, 0);
            empty.addView(es);
            LinearLayout btn = Ui.row(a);
            btn.setGravity(Gravity.CENTER);
            btn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 168), Ui.dp(a, 44)));
            Ui.press(btn, Ui.grad(new int[]{ 0xFF4A9BFF, 0xFF2F80ED }, GradientDrawable.Orientation.LEFT_RIGHT, Ui.dp(a, 22)), 0x40FFFFFF);
            btn.addView(Ui.icon(a, R.drawable.ic_plus, Color.WHITE, 16));
            TextView bt = Ui.tv(a, "添加联系人", 13, Color.WHITE, Typeface.BOLD);
            Ui.margins(bt, a, 6, 0, 0, 0);
            btn.addView(bt);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(a, 168), Ui.dp(a, 44));
            blp.topMargin = Ui.dp(a, 20);
            btn.setLayoutParams(blp);
            btn.setOnClickListener(v -> a.showAddContactDialog());
            empty.addView(btn);
            list.addView(empty);
            return;
        }
        String q = a.query.trim().toLowerCase();
        int shown = 0;
        for (Contact c : Data.contacts) {
            if (!q.isEmpty()) {
                // 隐私聊天内容不进首页搜索索引，只能进入聊天后查看
                boolean hit = c.name.toLowerCase().contains(q) || (!c.isPrivacy() && (c.lastPreview().toLowerCase().contains(q) || c.latestText().toLowerCase().contains(q)));
                if (!hit) continue;
            }
            if ("direct".equals(a.filter) && !"direct".equals(c.status)) continue;
            if ("wait".equals(a.filter) && !"wait".equals(c.status)) continue;
            if ("off".equals(a.filter) && !"off".equals(c.status)) continue;
            if ("unread".equals(a.filter) && !c.unread) continue;
            if (shown > 0) {
                View sep = new View(a);
                sep.setBackgroundColor(0x11FFFFFF);
                LinearLayout.LayoutParams selp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.5f)));
                selp.setMargins(Ui.dp(a, 76), 0, Ui.dp(a, 16), 0);
                sep.setLayoutParams(selp);
                list.addView(sep);
            }
            list.addView(conversationRow(a, c));
            shown++;
        }
        if (shown == 0) {
            TextView empty = Ui.tv(a, "没有找到相关会话\n换个关键词试试", 12, Ui.MUTED, Typeface.NORMAL);
            empty.setGravity(Gravity.CENTER);
            empty.setLineSpacing(Ui.dp(a, 5), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 60);
            empty.setLayoutParams(lp);
            list.addView(empty);
        }
    }

    private static View conversationRow(MainActivity a, Contact c) {
        LinearLayout row = Ui.row(a);
        row.setBackgroundColor(0xFF111315);
        Ui.press(row, Ui.solid(0, 0, 0, 0), 0x0CFFFFFF);
        row.setPadding(Ui.dp(a, 16), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 12));
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setBaselineAligned(false);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOnClickListener(v -> a.openChat(c.id));

        FrameLayout avatar = new FrameLayout(a);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48)));
        avatar.setBackground(Ui.grad(c.avatarColors, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 10)));
        avatar.setClipChildren(false);
        avatar.setClipToPadding(false);
        TextView ini = Ui.tv(a, c.initial, 19, Color.WHITE, Typeface.BOLD);
        ini.setGravity(Gravity.CENTER);
        avatar.addView(ini, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (c.unread) {
            TextView badge = Ui.tv(a, "1", 9.5f, Color.WHITE, Typeface.BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.solidDp(a, 0xFFFA5151, 10, 1.4f, 0xFF111315));
            badge.setIncludeFontPadding(false);
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(a, 20), Ui.dp(a, 20));
            blp.gravity = Gravity.TOP | Gravity.END;
            blp.topMargin = Ui.dp(a, -7); blp.rightMargin = Ui.dp(a, -8);
            avatar.addView(badge, blp);
        }
        row.addView(avatar);

        LinearLayout main = Ui.column(a);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.leftMargin = Ui.dp(a, 12);
        main.setLayoutParams(mlp);

        // 第一行：名字 + 在线小圆点 + 隐私/正常标签 …… 时间
        LinearLayout top = Ui.row(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout nameLine = Ui.row(a);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);
        nameLine.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView name = Ui.tv(a, c.name, 16, Ui.TEXT, Typeface.NORMAL);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        nameLine.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View onlineDot = new View(a);
        GradientDrawable od = new GradientDrawable();
        od.setShape(GradientDrawable.OVAL);
        od.setColor("direct".equals(c.status) ? 0xFF3C9CFF : 0xFF5A5F67);
        onlineDot.setBackground(od);
        LinearLayout.LayoutParams odlp = new LinearLayout.LayoutParams(Ui.dp(a, 7), Ui.dp(a, 7));
        odlp.leftMargin = Ui.dp(a, 5);
        nameLine.addView(onlineDot, odlp);

        TextView chip = Ui.tv(a, c.isPrivacy() ? "隐私" : "正常", 9, c.isPrivacy() ? 0xFF93C5FF : 0xFFB8C3D6, Typeface.BOLD);
        chip.setSingleLine(true);
        chip.setIncludeFontPadding(false);
        chip.setPadding(Ui.dp(a, 5), Ui.dp(a, 2), Ui.dp(a, 5), Ui.dp(a, 2));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setCornerRadius(Ui.dp(a, 4));
        chipBg.setColor(c.isPrivacy() ? 0x212F80ED : 0x0FFFFFFF);
        chipBg.setStroke(Math.max(1, Ui.dp(a, 0.6f)), c.isPrivacy() ? 0x4D2F80ED : 0x1AFFFFFF);
        chip.setBackground(chipBg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(a, 6);
        nameLine.addView(chip, clp);
        top.addView(nameLine);

        TextView time = Ui.tv(a, c.lastTime(), 11, 0xFF70747B, Typeface.NORMAL);
        time.setSingleLine(true);
        time.setEllipsize(null);
        time.setGravity(Gravity.END);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(a, 8);
        top.addView(time, tlp);
        main.addView(top);

        // 第二行：消息预览 …… 在线状态
        LinearLayout bottom = Ui.row(a);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(a, 5);
        bottom.setLayoutParams(blp);
        String previewText = c.isSelf() ? "本机设备 · 仅保存在此设备内存" : (c.isPrivacy() ? "发来一条新消息 · 点击进入隐私聊天查看" : (c.lastPreview().isEmpty() ? "点击开始加密对话" : c.lastPreview()));
        TextView prev = Ui.tv(a, previewText, 12.5f, 0xFF888D96, Typeface.NORMAL);
        prev.setSingleLine(true);
        prev.setEllipsize(TextUtils.TruncateAt.END);
        prev.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bottom.addView(prev);
        String status = "direct".equals(c.status) ? "在线" : ("wait".equals(c.status) ? "等待连接" : "离线");
        TextView st = Ui.tv(a, status, 10, "direct".equals(c.status) ? 0xFF3C9CFF : ("wait".equals(c.status) ? 0xFFD6A54C : 0xFF70747B), Typeface.NORMAL);
        st.setSingleLine(true);
        st.setGravity(Gravity.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(a, 8);
        bottom.addView(st, slp);
        main.addView(bottom);
        row.addView(main);
        return row;
    }

    private static GradientDrawable bubbleDrawable(Context c, boolean me, boolean queued) {
        GradientDrawable g = new GradientDrawable();
        if (queued) {
            g.setColor(0xE61B1B1B);
            g.setStroke(Math.max(1, Ui.dp(c, 0.8f)), 0x66C7AB76);
        } else if (me) {
            g.setColor(0xFF363940);
        } else {
            g.setColor(0xFF2A2C31);
        }
        g.setCornerRadius(Ui.dp(c, 10));
        return g;
    }

    private static FrameLayout avatarCircle(MainActivity a, Contact c, boolean me) {
        FrameLayout av = new FrameLayout(a);
        av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 42), Ui.dp(a, 42)));
        if (me) av.setBackground(Ui.grad(new int[]{ 0xFF5AB0FF, 0xFF2F80ED }, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 21)));
        else av.setBackground(Ui.grad(c.avatarColors, GradientDrawable.Orientation.TL_BR, Ui.dp(a, 21)));
        TextView t = Ui.tv(a, me ? "我" : c.initial, 16, Color.WHITE, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        av.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return av;
    }

    public static View buildChat(MainActivity a) {
        Contact c = a.contact();
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF111111);
        root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Ui.ChatBgView bg = new Ui.ChatBgView(a);
        bg.setMode(Data.chatBg);
        bg.setBitmap(Data.customBg);
        root.addView(bg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = Ui.column(a);
        col.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 紧凑顶部：返回 + 名字/状态 + 更多
        LinearLayout bar = Ui.row(a);
        bar.setBackgroundColor(0xFF111111);
        bar.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54)));
        bar.setPadding(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
        FrameLayout back = iconButton(a, R.drawable.ic_back, Ui.TEXT, 40, 21, 0x22FFFFFF);
        back.setOnClickListener(v -> a.back());
        bar.addView(back);

        LinearLayout who = Ui.column(a);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wlp.leftMargin = Ui.dp(a, 2);
        who.setLayoutParams(wlp);
        LinearLayout nameLine = Ui.row(a);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);
        nameLine.addView(Ui.tv(a, c.name, 17, Ui.TEXT, Typeface.BOLD));
        View liveDot = new View(a);
        boolean online = "direct".equals(c.status);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(online ? 0xFF2F80ED : 0xFF4D596C);
        liveDot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(Ui.dp(a, 7), Ui.dp(a, 7));
        dotLp.leftMargin = Ui.dp(a, 7);
        nameLine.addView(liveDot, dotLp);
        who.addView(nameLine);
        TextView sub = Ui.tv(a, c.isSelf() ? "本机设备 · 仅保存在此设备内存" : (online ? "在线" : ("wait".equals(c.status) ? "等待连接" : "离线")) + " · " + c.modeText(), 10.5f, Ui.MUTED, Typeface.NORMAL);
        sub.setSingleLine(true);
        Ui.margins(sub, a, 0, 4, 0, 0);
        who.addView(sub);
        bar.addView(who);

        FrameLayout more = iconButton(a, R.drawable.ic_more, Ui.TEXT, 40, 21, 0x22FFFFFF);
        more.setOnClickListener(v -> a.showChatMenu(v));
        bar.addView(more);
        col.addView(bar);

        View headDivider = new View(a);
        headDivider.setBackgroundColor(0x14FFFFFF);
        col.addView(headDivider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(a, 0.6f))));


        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        LinearLayout body = Ui.column(a);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 8));
        a.chatScroll = scroll;

        TextView date = Ui.tv(a, c.isSelf() ? "今天 · 本机设备 · 仅保存在内存" : (c.connected ? "今天 · SEC 通道已建立" : "今天 · 等待 SEC 握手"), 10.5f, 0xFF8C8C8C, Typeface.NORMAL);
        date.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(a, 8); dlp.bottomMargin = Ui.dp(a, 14);
        date.setLayoutParams(dlp);
        body.addView(date);

        if (c.messages.isEmpty()) {
            TextView empty = Ui.tv(a, c.isSelf() ? "还没有消息\n输入内容即可保存在本机内存，退出自动擦除" : (c.connected ? "还没有消息\n消息通过 SEC v2 端到端加密直连传输" : "还没有消息\n发送第一条消息后将自动与对方建立 SEC 直连"), 11.5f, Ui.MUTED, Typeface.NORMAL);
            empty.setGravity(Gravity.CENTER);
            empty.setLineSpacing(Ui.dp(a, 4), 1f);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Ui.dp(a, 46);
            empty.setLayoutParams(elp);
            body.addView(empty);
        } else {
            for (int i = 0; i < c.messages.size(); i++) addMessageRow(a, body, c, i, c.messages.get(i));
        }

        scroll.addView(body);
        col.addView(scroll);

        final boolean flashOn = Data.flashSeconds > 0;
        if (flashOn) {
            LinearLayout fb = Ui.row(a);
            fb.setBackground(Ui.solidDp(a, 0xFF211B10, 14, 0.7f, 0x55C7AB76));
            fb.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
            LinearLayout.LayoutParams fblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            fblp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 7));
            fb.setLayoutParams(fblp);
            fb.addView(Ui.icon(a, R.drawable.ic_eye_off, 0xFFD9BE8C, 14));
            TextView ft = Ui.tv(a, "闪消息已开启 · 发送后隐藏内容，点击查看才开始 " + a.formatFlashTime(Data.flashSeconds) + " 倒计时", 10.5f, 0xFFE3CC9F, Typeface.NORMAL);
            ft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Ui.margins(ft, a, 7, 0, 0, 0);
            fb.addView(ft);
            TextView off = Ui.tv(a, "关闭", 10, 0xFFD9BE8C, Typeface.BOLD);
            off.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
            off.setOnClickListener(v -> a.setFlashSeconds(0));
            fb.addView(off);
            col.addView(fb);
        }

        // ===== 大圆角输入容器：默认单行，随内容自动增高，超出后像终端一样向上滚动；支持展开/收起 =====
        LinearLayout composerWrap = Ui.column(a);
        composerWrap.setBackgroundColor(0xFF161616);
        composerWrap.setPadding(Ui.dp(a, 9), Ui.dp(a, 8), Ui.dp(a, 9), Ui.dp(a, 10));
        LinearLayout box = Ui.column(a);
        box.setBackground(Ui.solidDp(a, 0xFF1D1E21, 22, 0.8f, 0x10FFFFFF));
        box.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 8));

        LinearLayout inputRow = Ui.row(a);
        inputRow.setGravity(Gravity.TOP);
        inputRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        EditText input = new EditText(a);
        a.msgInput = input;
        input.setBackground(null);
        input.setHint(flashOn ? ("闪消息 · 查看后 " + a.formatFlashTime(Data.flashSeconds) + " 消除") : "输入消息…");
        input.setHintTextColor(0xFF70727A);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(15);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setSingleLine(false);
        input.setMaxLines(Integer.MAX_VALUE);
        input.setEllipsize(null);
        input.setHorizontallyScrolling(false);
        input.setMinHeight(0);
        input.setMaxHeight(Integer.MAX_VALUE);
        input.setVerticalScrollBarEnabled(false);
        input.setPadding(Ui.dp(a, 2), Ui.dp(a, 4), Ui.dp(a, 2), Ui.dp(a, 4));
        input.setLineSpacing(Ui.dp(a, 1), 1f);
        input.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(a, 30), 1f));
        input.setText(a.draft);
        if (!a.draft.isEmpty()) input.setSelection(input.getText().length());

        FrameLayout expandBtn = iconButton(a, a.composerExpanded ? R.drawable.ic_collapse : R.drawable.ic_expand, 0xFF9AA0A6, 28, 16, 0x22FFFFFF);
        expandBtn.setContentDescription(a.composerExpanded ? "收起输入框" : "展开输入框");
        LinearLayout.LayoutParams exlp = new LinearLayout.LayoutParams(Ui.dp(a, 28), Ui.dp(a, 28));
        exlp.leftMargin = Ui.dp(a, 4);
        exlp.topMargin = Ui.dp(a, 1);
        expandBtn.setLayoutParams(exlp);
        expandBtn.setOnClickListener(v -> a.toggleComposerExpanded(input.getText().toString()));
        inputRow.addView(input);
        inputRow.addView(expandBtn);

        final FrameLayout[] sendRef = new FrameLayout[1];
        final Runnable fitInput = new Runnable() {
            @Override public void run() {
                if (input.getLayout() == null) { input.post(this); return; }
                int lineH = Math.max(1, input.getLineHeight());
                int vPad = Ui.dp(a, 9);
                int lines = Math.max(1, input.getLineCount());
                int maxLines = a.composerExpanded ? 9 : 4;
                int oneLine = lineH + vPad;
                int maxPx = lineH * maxLines + vPad;
                int want = Math.min(maxPx, Math.max(oneLine, lines * lineH + vPad));
                ViewGroup.LayoutParams raw = input.getLayoutParams();
                if (raw != null && raw.height != want) {
                    raw.height = want;
                    input.setLayoutParams(raw);
                    input.post(this);
                    return;
                }
                if (lines > maxLines) {
                    // 像终端一样：保留最新几行，较早内容向上滚出可视区
                    int bottom = input.getLayout().getLineBottom(lines - 1) + input.getPaddingBottom();
                    int scroll = Math.max(0, bottom - input.getHeight());
                    input.scrollTo(0, scroll);
                } else {
                    input.scrollTo(0, 0);
                }
            }
        };
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { a.draft = s == null ? "" : s.toString(); }
            @Override public void afterTextChanged(Editable s) {
                input.post(fitInput);
                if (sendRef[0] != null) sendRef[0].setAlpha((s == null || s.toString().trim().isEmpty()) ? 0.38f : 1f);
            }
        });
        input.setOnEditorActionListener((v, actionId, event) -> { a.sendMessage(); return true; });
        input.post(fitInput);
        box.addView(inputRow);

        if (a.voiceMode) {
            inputRow.setVisibility(View.GONE);
            LinearLayout voicePanel = Ui.column(a);
            voicePanel.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout hold = Ui.row(a);
            hold.setGravity(Gravity.CENTER);
            hold.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 44)));
            hold.setBackground(Ui.ripple(Ui.solidDp(a, 0x14FFFFFF, 14, 0.9f, 0x26FFFFFF), 0x33FFFFFF));
            hold.setClickable(true);
            hold.setLongClickable(true);
            hold.addView(Ui.icon(a, R.drawable.ic_mic, 0xFFD4D5D9, 18));
            TextView htv = Ui.tv(a, "按住 说话", 14, 0xFFF2F4F8, Typeface.BOLD);
            Ui.margins(htv, a, 8, 0, 0, 0);
            hold.addView(htv);
            final float[] downY = new float[1];
            hold.setOnTouchListener((v, e) -> {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.setPressed(true);
                        downY[0] = e.getRawY();
                        a.beginHoldRecord(e.getRawY());
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        a.updateHoldRecord(e.getRawY() - downY[0]);
                        return true;
                    case MotionEvent.ACTION_UP:
                        v.setPressed(false);
                        a.endHoldRecord(false);
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        v.setPressed(false);
                        a.endHoldRecord(true);
                        return true;
                }
                return false;
            });
            voicePanel.addView(hold);
            TextView vhint = Ui.tv(a, "松开发送 · 上滑取消 · 仅按住期间启用麦克风", 9.5f, Ui.MUTED, Typeface.NORMAL);
            vhint.setGravity(Gravity.CENTER);
            Ui.margins(vhint, a, 0, 6, 0, 0);
            voicePanel.addView(vhint);
            box.addView(voicePanel);
        }

        LinearLayout tools = Ui.row(a);
        tools.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout leftTools = Ui.row(a);
        FrameLayout flashBtn = iconButton(a, R.drawable.ic_bolt, flashOn ? 0xFFE3C48F : 0xFFD4D5D9, 36, 20, 0x33FFFFFF);
        flashBtn.setBackground(Ui.ripple(Ui.solidDp(a, flashOn ? 0x22F1B24A : 0x0EFFFFFF, 18, 0.9f, flashOn ? 0x66F1B24A : 0), 0x33FFFFFF));
        flashBtn.setContentDescription("闪消息");
        flashBtn.setOnClickListener(v -> a.showFlashSheet());
        leftTools.addView(flashBtn);
        tools.addView(leftTools, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout rightTools = Ui.row(a);
        rightTools.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        FrameLayout micBtn = iconButton(a, a.voiceMode ? R.drawable.ic_message : R.drawable.ic_mic,
                a.voiceMode ? 0xFF93C5FF : 0xFFD4D5D9, 36, 20, 0x33FFFFFF);
        micBtn.setBackground(Ui.ripple(Ui.solidDp(a, a.voiceMode ? 0x222F80ED : 0x0EFFFFFF, 18, 0.9f, a.voiceMode ? 0x552F80ED : 0), 0x33FFFFFF));
        micBtn.setContentDescription(a.voiceMode ? "切换到键盘输入" : "语音输入");
        micBtn.setOnClickListener(v -> {
            if (a.voiceMode) a.exitVoiceMode();
            else a.enterVoiceMode();
        });
        rightTools.addView(micBtn);
        FrameLayout plusBtn = iconButton(a, R.drawable.ic_plus, 0xFFD4D5D9, 36, 20, 0x33FFFFFF);
        plusBtn.setBackground(Ui.ripple(Ui.solidDp(a, 0x0EFFFFFF, 18), 0x33FFFFFF));
        plusBtn.setContentDescription("更多");
        plusBtn.setOnClickListener(v -> a.showComposerMenu(v));
        rightTools.addView(plusBtn);
        FrameLayout send = new FrameLayout(a);
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(Ui.dp(a, 38), Ui.dp(a, 38));
        sendLp.leftMargin = Ui.dp(a, 8);
        send.setLayoutParams(sendLp);
        send.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44FFFFFF), Ui.solidDp(a, 0xFF2F80ED, 19), null));
        send.setClickable(true);
        ImageView sendIc = Ui.icon(a, R.drawable.ic_send, Color.WHITE, 18);
        FrameLayout.LayoutParams silp = new FrameLayout.LayoutParams(Ui.dp(a, 18), Ui.dp(a, 18));
        silp.gravity = Gravity.CENTER;
        send.addView(sendIc, silp);
        send.setOnClickListener(v -> a.sendMessage());
        sendRef[0] = send;
        send.setAlpha(a.draft.trim().isEmpty() ? 0.38f : 1f);
        if (a.voiceMode) send.setVisibility(View.GONE);
        rightTools.addView(send);
        tools.addView(rightTools);
        Ui.margins(tools, a, 0, 2, 0, 0);
        box.addView(tools);
        composerWrap.addView(box);
        col.addView(composerWrap);

        root.addView(col);
        return root;
    }

    private static void addMessageRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        if (m.expired) {
            TextView pill = Ui.tv(a, "一条闪消息已消除 · 内容已擦除", 11, 0xFF8C8C8C, Typeface.NORMAL);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 12));
            body.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        if (m.recalled) {
            TextView pill = Ui.tv(a, "你撤回了一条消息 · 双撤回", 11, 0xFF8C8C8C, Typeface.NORMAL);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 12));
            body.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        boolean me = "me".equals(m.from);
        if (m.photoFlash) {
            addPhotoFlashRow(a, body, c, index, m);
            return;
        }
        if (m.photo != null && !m.photoFlash) {
            addNormalPhotoRow(a, body, c, index, m);
            return;
        }
        if (m.voice != null || m.voiceDestroyed) {
            addVoiceRow(a, body, c, index, m);
            return;
        }
        if (m.fileName != null || m.fileDestroyed) {
            addFileRow(a, body, c, index, m);
            return;
        }
        if (m.flashSeconds > 0 && !m.flashRevealed) {
            addFlashLockedRow(a, body, c, index, m);
            return;
        }
        boolean queued = m.note != null;

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setGravity(Gravity.TOP | (me ? Gravity.END : Gravity.START));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(a, 13);
        row.setLayoutParams(rlp);

        if (!me) {
            row.addView(avatarCircle(a, c, false));
            View gap = new View(a);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(a, 9), 1);
            gap.setLayoutParams(glp);
            row.addView(gap);
        }

        LinearLayout stack = Ui.column(a);
        stack.setGravity(me ? Gravity.END : Gravity.START);
        LinearLayout.LayoutParams stackLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stack.setLayoutParams(stackLp);
        int maxW = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.74f);
        TextView bubble = Ui.tv(a, m.text == null ? "" : m.text, 14.5f, queued ? 0xFFE9D4AC : 0xFFF2F2F2, Typeface.NORMAL);
        bubble.setLineSpacing(Ui.dp(a, 3), 1f);
        bubble.setSingleLine(false);
        bubble.setMaxLines(Integer.MAX_VALUE);
        bubble.setEllipsize(null);
        bubble.setHorizontallyScrolling(false);
        bubble.setMaxWidth(maxW);
        bubble.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bubble.setPadding(Ui.dp(a, 12), Ui.dp(a, 9), Ui.dp(a, 12), Ui.dp(a, 9));
        bubble.setBackground(bubbleDrawable(a, me, queued));
        if (me) bubble.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bubble.setLongClickable(true);
        bubble.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });
        bubble.setOnClickListener(v -> {
            if (me) a.toast("长按这条消息可撤回（双方同步删除）");
            else a.toast("对方发送的消息不可撤回");
        });
        stack.addView(bubble);

        LinearLayout meta = Ui.row(a);
        meta.setGravity(me ? Gravity.END : Gravity.START);
        if (m.note != null) {
            meta.addView(Ui.tv(a, m.note, 10, 0xFFC7AB76, Typeface.NORMAL));
        } else if (m.flashSeconds > 0 && m.expiresAt > 0) {
            meta.addView(Ui.icon(a, R.drawable.ic_eye_off, 0xFFC7AB76, 10));
            long left = Math.max(1, (m.expiresAt - System.currentTimeMillis() + 999) / 1000);
            TextView ftv = Ui.tv(a, "闪消息 · 剩余 " + left + " 秒", 10, 0xFFC7AB76, Typeface.NORMAL);
            Ui.margins(ftv, a, 4, 0, 0, 0);
            meta.addView(ftv);
            a.flashCountdownViews.add(ftv);
            a.flashCountdownMsgs.add(m);
        } else {
            String stamp = (m.time == null ? "" : m.time) + " · " + (18 + Math.abs(((m.time == null ? "" : m.time) + (m.text == null ? "" : m.text)).hashCode()) % 24) + "ms";
            meta.addView(Ui.tv(a, stamp, 9.5f, 0xFF7B7B7B, Typeface.NORMAL));
            addReadLabel(a, meta, c, me, m);
        }
        Ui.margins(meta, a, 2, 5, 2, 0);
        stack.addView(meta);
        row.addView(stack);

        if (me) {
            View gap = new View(a);
            gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 9), 1));
            row.addView(gap);
            row.addView(avatarCircle(a, c, true));
        }
        body.addView(row);
    }

    private static void addReadLabel(MainActivity a, LinearLayout meta, Contact c, boolean me, Msg m) {
        if (!me || c.isSelf()) return;
        TextView rd = Ui.tv(a, m.read ? " · 已读" : " · 未读", 9.5f, m.read ? 0xFF7ADCA4 : 0xFFA58A66, Typeface.BOLD);
        meta.addView(rd);
    }

    private static String sizeText(long b) {
        if (b <= 0) return "未知大小";
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(java.util.Locale.US, "%.1f KB", b / 1024.0);
        return String.format(java.util.Locale.US, "%.2f MB", b / (1024.0 * 1024.0));
    }

    private static LinearLayout messageOuter(MainActivity a, Contact c, boolean me) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setGravity(Gravity.TOP | (me ? Gravity.END : Gravity.START));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(a, 13);
        row.setLayoutParams(rlp);
        if (!me) {
            row.addView(avatarCircle(a, c, false));
            View gap = new View(a);
            gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 9), 1));
            row.addView(gap);
        }
        return row;
    }

    private static void appendRightAvatar(MainActivity a, LinearLayout row, Contact c) {
        View gap = new View(a);
        gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 9), 1));
        row.addView(gap);
        row.addView(avatarCircle(a, c, true));
    }

    private static LinearLayout msgMeta(MainActivity a, Contact c, boolean me, Msg m) {
        LinearLayout meta = Ui.row(a);
        meta.setGravity(me ? Gravity.END : Gravity.START);
        String stamp = m.time == null ? "" : m.time;
        meta.addView(Ui.tv(a, stamp, 9.5f, 0xFF7B7B7B, Typeface.NORMAL));
        addReadLabel(a, meta, c, me, m);
        Ui.margins(meta, a, 2, 5, 2, 0);
        return meta;
    }

    private static void addFlashLockedRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        boolean me = "me".equals(m.from);
        LinearLayout row = messageOuter(a, c, me);
        LinearLayout stack = Ui.column(a);
        stack.setGravity(me ? Gravity.END : Gravity.START);
        stack.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout card = Ui.row(a);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(a, 13), Ui.dp(a, 11), Ui.dp(a, 13), Ui.dp(a, 11));
        card.setBackground(Ui.solidDp(a, 0xFF211B10, 12, 0.9f, 0x55C7AB76));
        card.addView(Ui.icon(a, R.drawable.ic_bolt, 0xFFE3C48F, 17));
        LinearLayout texts = Ui.column(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(a, 9);
        texts.setLayoutParams(tlp);
        texts.addView(Ui.tv(a, "闪消息", 13.5f, 0xFFF5D6A1, Typeface.BOLD));
        TextView sub = Ui.tv(a, "点击查看 · 查看后 " + a.formatFlashTime(m.flashSeconds) + " 自动消除", 10.5f, 0xFFD8CCB5, Typeface.NORMAL);
        Ui.margins(sub, a, 0, 3, 0, 0);
        texts.addView(sub);
        card.addView(texts);
        card.setOnClickListener(v -> {
            if (me) a.openFlashMessage(index);
            else a.openFlashMessage(index);
        });
        card.setLongClickable(true);
        card.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });
        stack.addView(card);
        stack.addView(msgMeta(a, c, me, m));
        row.addView(stack);
        if (me) appendRightAvatar(a, row, c);
        body.addView(row);
    }

    private static void addFileRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        boolean me = "me".equals(m.from);
        if (m.fileDestroyed) {
            TextView pill = Ui.tv(a, "一条闪文件已消除 · 文件已擦除", 11, 0xFF8C8C8C, Typeface.NORMAL);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 12));
            body.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        boolean locked = m.fileFlash && !m.flashRevealed;
        LinearLayout row = messageOuter(a, c, me);
        LinearLayout stack = Ui.column(a);
        stack.setGravity(me ? Gravity.END : Gravity.START);
        stack.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout card = Ui.row(a);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        card.setBackground(Ui.solidDp(a, locked ? 0xFF211B10 : 0xFF1D1E21, 12, 0.9f, locked ? 0x55C7AB76 : 0x18FFFFFF));
        card.addView(Ui.icon(a, R.drawable.ic_card, locked ? 0xFFE3C48F : 0xFF93C5FF, 20));
        LinearLayout texts = Ui.column(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(a, 10);
        texts.setLayoutParams(tlp);
        if (locked) {
            texts.addView(Ui.tv(a, m.fileName == null ? "闪文件" : m.fileName, 12.5f, 0xFFF5D6A1, Typeface.BOLD));
            TextView sub = Ui.tv(a, "闪文件 · 点击查看 · 查看后 " + a.formatFlashTime(m.flashSeconds) + " 自动消除", 10, 0xFFD8CCB5, Typeface.NORMAL);
            Ui.margins(sub, a, 0, 3, 0, 0);
            texts.addView(sub);
        } else {
            texts.addView(Ui.tv(a, m.fileName == null ? "文件" : m.fileName, 12.5f, 0xFFF2F4F8, Typeface.BOLD));
            TextView sub = Ui.tv(a, sizeText(m.fileSize) + (m.fileFlash ? " · 闪文件" : " · 文件"), 10, Ui.MUTED, Typeface.NORMAL);
            Ui.margins(sub, a, 0, 3, 0, 0);
            texts.addView(sub);
        }
        card.addView(texts);
        if (locked) card.setOnClickListener(v -> a.openFlashMessage(index));
        card.setLongClickable(true);
        card.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });
        stack.addView(card);
        stack.addView(msgMeta(a, c, me, m));
        row.addView(stack);
        if (me) appendRightAvatar(a, row, c);
        body.addView(row);
    }

    private static void addNormalPhotoRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        boolean me = "me".equals(m.from);
        LinearLayout row = messageOuter(a, c, me);
        LinearLayout stack = Ui.column(a);
        stack.setGravity(me ? Gravity.END : Gravity.START);
        stack.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int wPx = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.52f);
        int hPx = (int) (wPx * 0.75f);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageBitmap(m.photo);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1D1E21);
        bg.setCornerRadius(Ui.dp(a, 12));
        iv.setBackground(bg);
        iv.setClipToOutline(true);
        iv.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        iv.setLayoutParams(new LinearLayout.LayoutParams(wPx, hPx));
        iv.setOnClickListener(v -> a.viewNormalPhoto(index));
        iv.setLongClickable(true);
        iv.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });
        stack.addView(iv);
        stack.addView(msgMeta(a, c, me, m));
        row.addView(stack);
        if (me) appendRightAvatar(a, row, c);
        body.addView(row);
    }

    private static void addVoiceRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        boolean me = "me".equals(m.from);
        if (m.voiceDestroyed || (m.voice == null && m.voiceFlash)) {
            TextView pill = Ui.tv(a, "一条闪语音已消除 · 音频已擦除", 11, 0xFF8C8C8C, Typeface.NORMAL);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 12));
            body.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return;
        }
        boolean locked = m.voiceFlash && !m.flashRevealed;
        LinearLayout row = messageOuter(a, c, me);
        LinearLayout stack = Ui.column(a);
        stack.setGravity(me ? Gravity.END : Gravity.START);
        stack.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout bubble = Ui.row(a);
        bubble.setGravity(Gravity.CENTER_VERTICAL);
        bubble.setPadding(Ui.dp(a, 12), Ui.dp(a, 9), Ui.dp(a, 12), Ui.dp(a, 9));
        bubble.setBackground(bubbleDrawable(a, me, locked));
        bubble.addView(Ui.icon(a, R.drawable.ic_mic, me ? 0xFFF2F2F2 : 0xFFE8E8E8, 15));
        LinearLayout wave = Ui.row(a);
        wave.setGravity(Gravity.CENTER_VERTICAL);
        int[] heights = new int[]{ 8, 15, 10, 18, 12, 16, 9, 14, 7 };
        for (int h : heights) {
            View bar = new View(a);
            GradientDrawable bd = new GradientDrawable();
            bd.setColor(me ? 0xCCF2F2F2 : 0xCCE8E8E8);
            bd.setCornerRadius(Ui.dp(a, 2));
            bar.setBackground(bd);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(a, 2.5f), Ui.dp(a, h));
            blp.leftMargin = Ui.dp(a, 2);
            wave.addView(bar, blp);
        }
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.leftMargin = Ui.dp(a, 8);
        bubble.addView(wave, wlp);
        TextView dur = Ui.tv(a, locked ? "点击收听 · 听完删除" : (m.voiceSeconds + "s"), 10.5f, me ? 0xFFF2F2F2 : 0xFFE8E8E8, Typeface.BOLD);
        Ui.margins(dur, a, 8, 0, 0, 0);
        bubble.addView(dur);
        if (m.voiceFlash) {
            TextView tag = Ui.tv(a, "闪语音", 8.5f, 0xFFF2C77E, Typeface.BOLD);
            tag.setPadding(Ui.dp(a, 5), Ui.dp(a, 2), Ui.dp(a, 5), Ui.dp(a, 2));
            tag.setBackground(Ui.solidDp(a, 0x2EF1B24A, 5, 0.8f, 0x66F1B24A));
            Ui.margins(tag, a, 6, 0, 0, 0);
            bubble.addView(tag);
        }
        bubble.setOnClickListener(v -> {
            if (locked) a.openFlashMessage(index);
            a.playVoice(index);
        });
        bubble.setLongClickable(true);
        bubble.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });
        stack.addView(bubble);
        stack.addView(msgMeta(a, c, me, m));
        row.addView(stack);
        if (me) appendRightAvatar(a, row, c);
        body.addView(row);
    }

    private static void addPhotoFlashRow(MainActivity a, LinearLayout body, Contact c, int index, Msg m) {
        boolean me = "me".equals(m.from);
        boolean gone = m.photoDestroyed;
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP | (me ? Gravity.END : Gravity.START));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(a, 13);
        row.setLayoutParams(rlp);
        if (!me) {
            row.addView(avatarCircle(a, c, false));
            View gap = new View(a);
            gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 9), 1));
            row.addView(gap);
        }

        LinearLayout card = Ui.column(a);
        card.setPadding(Ui.dp(a, 13), Ui.dp(a, 11), Ui.dp(a, 13), Ui.dp(a, 10));
        card.setBackground(Ui.solidDp(a, gone ? 0xFF1B1B1B : 0xFF1D1E21, 12, 0.9f, gone ? 0x14FFFFFF : 0x55C7AB76));
        card.setLongClickable(true);
        card.setOnClickListener(v -> {
            if (gone) a.toast("闪照已销毁，不可再次查看");
            else a.viewFlashPhoto(index);
        });
        card.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (me) a.showRecallSheet(index);
            else a.toast("只能撤回自己发送的消息");
            return true;
        });

        LinearLayout head = Ui.row(a);
        head.addView(Ui.icon(a, R.drawable.ic_eye_off, gone ? Ui.MUTED2 : 0xFFC7AB76, 17));
        TextView title = Ui.tv(a, "闪照", 14, gone ? Ui.MUTED : 0xFFE3CC9F, Typeface.BOLD);
        Ui.margins(title, a, 7, 0, 0, 0);
        head.addView(title);
        TextView tag = Ui.tv(a, gone ? "已销毁" : "仅看一次", 9.5f, gone ? Ui.MUTED2 : 0xFFD9BE8C, Typeface.BOLD);
        Ui.margins(tag, a, 8, 0, 0, 0);
        head.addView(tag);
        card.addView(head);

        int sec = m.flashSeconds > 0 ? m.flashSeconds : 5;
        TextView sub = Ui.tv(a, gone ? "已查看并销毁 · 不可再次查看" : ("点击查看 · " + a.formatFlashTime(sec) + "后自动销毁"), 11.5f, gone ? Ui.MUTED : 0xFFD8CCB5, Typeface.NORMAL);
        Ui.margins(sub, a, 0, 8, 0, 0);
        card.addView(sub);
        TextView hint = Ui.tv(a, gone ? "图片已从本机内存擦除" : "QQ 风格阅后即焚 · 关闭即销毁", 9.5f, Ui.MUTED2, Typeface.NORMAL);
        Ui.margins(hint, a, 0, 5, 0, 0);
        card.addView(hint);
        row.addView(card);

        if (me) {
            View gap = new View(a);
            gap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 9), 1));
            row.addView(gap);
            row.addView(avatarCircle(a, c, true));
        }
        body.addView(row);
    }
}
