package org.natity.mychat;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class Ui {
    public static final int BG = 0xFF111111;
    public static final int BG2 = 0xFF111111;
    public static final int TEXT = 0xFFF2F2F2;
    public static final int MUTED = 0xFF9B9B9B;
    public static final int MUTED2 = 0xFF707070;
    public static final int SURFACE = 0xFF161616;
    public static final int SURFACE2 = 0xFF1B1B1B;
    public static final int BORDER = 0x14FFFFFF;
    public static final int DIVIDER = 0x10FFFFFF;
    public static final int ACCENT = 0xFF2F80ED;
    public static final int ACCENT_SOFT = 0x262F80ED;
    public static final int ACCENT_BORDER = 0x732F80ED;
    public static final int GREEN = 0xFF4AA3FF;
    public static final int GREEN_SOFT = 0x1F4AA3FF;
    public static final int AMBER = 0xFFD9BE8C;
    public static final int AMBER_SOFT = 0x26C7AB76;
    public static final int RED = 0xFFFF5A6E;
    public static final int RED_SOFT = 0x26FF5A6E;
    public static final int BLUE_DARK = 0xFF1F5FBF;

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    public static int sp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().scaledDensity); }

    public static Typeface tf(int style) {
        if (style == Typeface.BOLD) return Typeface.create("sans-serif-medium", Typeface.BOLD);
        if (style == Typeface.ITALIC) return Typeface.create("sans-serif", Typeface.ITALIC);
        return Typeface.create("sans-serif", style);
    }

    public static TextView tv(Context c, CharSequence s, float size, int color, int style) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(tf(style));
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(c, 2), 1f);
        return v;
    }

    public static ImageView icon(Context c, int res, int color, float sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp));
        v.setLayoutParams(lp);
        return v;
    }

    public static GradientDrawable grad(int[] colors, GradientDrawable.Orientation o, float radiusDp) {
        GradientDrawable g = new GradientDrawable(o, colors);
        if (radiusDp > 0) g.setCornerRadius(radiusDp);
        return g;
    }
    public static GradientDrawable gradPx(int[] colors, GradientDrawable.Orientation o, float radiusPx) {
        GradientDrawable g = new GradientDrawable(o, colors);
        if (radiusPx > 0) g.setCornerRadius(radiusPx);
        return g;
    }

    public static GradientDrawable solid(int color, float radiusPx, float strokePx, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        if (radiusPx > 0) g.setCornerRadius(radiusPx);
        if (strokePx > 0) g.setStroke(Math.max(1, Math.round(strokePx)), strokeColor);
        return g;
    }

    public static GradientDrawable solidDp(Context c, int color, float radiusDp) {
        return solid(color, dp(c, radiusDp), 0, 0);
    }
    public static GradientDrawable solidDp(Context c, int color, float radiusDp, float strokeDp, int strokeColor) {
        return solid(color, dp(c, radiusDp), dp(c, strokeDp), strokeColor);
    }

    public static Drawable ripple(Drawable content, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    public static void press(View v, Drawable bg, int rippleColor) {
        v.setBackground(ripple(bg, rippleColor));
        v.setClickable(true);
    }

    public static View space(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
        return v;
    }

    public static View vline(Context c, int wDp, int hPx) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), hPx));
        return v;
    }
    public static View vlineFull(Context c, int wDp, int hPx) {
        View v = new View(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, wDp), hPx);
        lp.weight = 1f;
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout.LayoutParams ll(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    public static LinearLayout.LayoutParams llW(int h) { return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h); }
    public static LinearLayout.LayoutParams llWrap() { return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT); }
    public static LinearLayout.LayoutParams llWeight(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.weight = weight;
        return lp;
    }
    public static void margins(View v, Context c, float l, float t, float r, float b) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        LinearLayout.LayoutParams lp;
        if (raw instanceof LinearLayout.LayoutParams) lp = (LinearLayout.LayoutParams) raw;
        else lp = new LinearLayout.LayoutParams(raw != null ? raw.width : ViewGroup.LayoutParams.WRAP_CONTENT, raw != null ? raw.height : ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        v.setLayoutParams(lp);
    }
    public static void marginsPx(View v, int l, int t, int r, int b) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        LinearLayout.LayoutParams lp;
        if (raw instanceof LinearLayout.LayoutParams) lp = (LinearLayout.LayoutParams) raw;
        else lp = new LinearLayout.LayoutParams(raw != null ? raw.width : ViewGroup.LayoutParams.MATCH_PARENT, raw != null ? raw.height : ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        v.setLayoutParams(lp);
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static Switch makeSwitch(Context c, boolean checked) {
        Switch s = new Switch(c);
        s.setChecked(checked);
        s.setShowText(false);
        s.setButtonTintList(ColorStateList.valueOf(Color.WHITE));
        int[][] states = new int[][]{ new int[]{ android.R.attr.state_checked }, new int[]{} };
        s.setThumbTintList(new ColorStateList(states, new int[]{ Color.WHITE, 0xFFC4CEDD }));
        s.setTrackTintList(new ColorStateList(states, new int[]{ ACCENT, 0xFF2A3445 }));
        s.setPadding(dp(c, 4), 0, dp(c, 4), 0);
        return s;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(DIVIDER);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.6f))));
        return v;
    }

    public static View topGradient(Context c) {
        GradientView g = new GradientView(c);
        g.colors = new int[]{ 0x99070A0F, 0x33070A0F, 0x00070A0F };
        g.positions = new float[]{ 0f, 0.62f, 1f };
        return g;
    }
    public static View bottomGradient(Context c) {
        GradientView g = new GradientView(c);
        g.colors = new int[]{ 0x00070A0F, 0x55070A0F, 0xCC070A0F };
        g.positions = new float[]{ 0f, 0.38f, 1f };
        return g;
    }

    public static class GradientView extends View {
        int[] colors;
        float[] positions;
        public GradientView(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            Paint p = new Paint();
            p.setShader(new LinearGradient(0, 0, 0, getHeight(), colors, positions, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), p);
        }
    }

    public static class ChatBgView extends View {
        public int mode = 0;
        public Bitmap bitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Context ctxC;
        public ChatBgView(Context c) { super(c); ctxC = c; }
        public void setMode(int m) { mode = m; invalidate(); }
        public void setBitmap(Bitmap b) { bitmap = b; invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (mode == 1) {
                getPaint().setShader(new LinearGradient(0, 0, w * 0.8f, h, new int[]{ 0xFF081326, 0xFF0E2A55, 0xFF07101F }, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, getPaint());
                getPaint().setShader(null);
                return;
            }
            if (mode == 2) {
                canvas.drawColor(0xFF070D18);
                Paint p = getPaint();
                p.setShader(new RadialGradient(w * 0.18f, h * 0.12f, Math.max(w, h) * 0.62f, new int[]{ 0x573380FF, 0x00000000 }, null, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, p);
                p.setShader(new RadialGradient(w * 0.88f, h * 0.82f, Math.max(w, h) * 0.58f, new int[]{ 0x3D22B79C, 0x00000000 }, null, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, p);
                p.setShader(null);
                return;
            }
            if (mode == 3) {
                canvas.drawColor(BG);
                Paint p = getPaint();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1, dp(ctxC, 0.7f)));
                p.setColor(0x16709AEB);
                int step = dp(ctxC, 24);
                for (int x = 0; x < w + step; x += step) canvas.drawLine(x, 0, x, h, p);
                for (int y = 0; y < h + step; y += step) canvas.drawLine(0, y, w, y, p);
                p.setStyle(Paint.Style.FILL);
                return;
            }
            if (mode == 4) {
                canvas.drawColor(BG);
                Paint p = getPaint();
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x3D78A0FF);
                int step = dp(ctxC, 18);
                float r = dp(ctxC, 1.05f);
                for (int x = step / 2; x < w + step; x += step)
                    for (int y = step / 2; y < h + step; y += step)
                        canvas.drawCircle(x, y, r, p);
                return;
            }
            if (mode == 5 && bitmap != null) {
                float bw = bitmap.getWidth(), bh = bitmap.getHeight();
                float scale = Math.max(w / bw, h / bh);
                float dw = bw * scale, dh = bh * scale;
                float left = (w - dw) / 2f, top = (h - dh) / 2f;
                Rect src = new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight());
                RectF dst = new RectF(left, top, left + dw, top + dh);
                canvas.drawBitmap(bitmap, src, dst, paint);
                Paint p = getPaint();
                p.setShader(new LinearGradient(0, 0, 0, h, new int[]{ 0x7A070A0F, 0xAD070A0F }, null, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, p);
                p.setShader(null);
                return;
            }
            canvas.drawColor(BG);
        }
        private Paint getPaint() {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            return paint;
        }
    }
}
