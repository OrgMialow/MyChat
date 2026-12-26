package org.natity.mychat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 原生二维码生成：把 FID 好友码 / UID 纯信息串编码为标准黑白二维码，离线可用。 */
public final class Qr {
    private Qr() {}

    /** 离线扫描解码：从相机 NV21 预览帧的 Y 平面直接识别二维码，识别不了返回 null。 */
    public static String decode(byte[] yuv, int width, int height) {
        if (yuv == null || width <= 0 || height <= 0) return null;
        try {
            int need = width * height;
            if (yuv.length < need) return null;
            PlanarYUVLuminanceSource src = new PlanarYUVLuminanceSource(yuv, width, height, 0, 0, width, height, false);
            BinaryBitmap bmp = new BinaryBitmap(new HybridBinarizer(src));
            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
            hints.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
            hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
            Result r = new MultiFormatReader().decode(bmp, hints);
            return r == null ? null : r.getText();
        } catch (Throwable t) {
            return null;
        }
    }

    public static Bitmap encode(Context c, String text, int sizeDp) {
        try {
            int px = Math.max(96, Ui.dp(c, sizeDp));
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix m = new QRCodeWriter().encode(text == null ? "" : text, BarcodeFormat.QR_CODE, px, px, hints);
            int w = m.getWidth(), h = m.getHeight();
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                int off = y * w;
                for (int x = 0; x < w; x++) pixels[off + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
            }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            bmp.setPixels(pixels, 0, w, 0, 0, w, h);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }
}
