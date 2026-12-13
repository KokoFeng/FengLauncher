package com.feng.launcher;

import android.graphics.*;

/** Ikon kaca buatan sendiri: satu gaya untuk semua aplikasi. */
final class IconFactory {
    // kata kunci, warna atas, warna bawah
    private static final String[][] KINDS = {
        {"dialer|telepon|phone|kontak|contact", "#9B7BFF", "#5B3FD6"},
        {"whatsapp|telegram|messag|pesan|mms|sms", "#FFB25B", "#F2702E"},
        {"camera|kamera", "#4FD1C5", "#1D7F8C"},
        {"gallery|galeri|photos|foto", "#FF8FB1", "#D6457A"},
        {"chrome|browser|firefox|opera", "#63B3FF", "#2457C5"},
        {"settings|setelan|pengaturan", "#8E9BB3", "#465066"},
        {"music|musik|spotify", "#C77DFF", "#7B2CBF"},
        {"youtube|video|tiktok|netflix", "#FF7A6B", "#B8323F"},
    };

    static Bitmap make(int s, String pkg, String label) {
        String key = (pkg + " " + label).toLowerCase();
        int kind = -1;
        for (int i = 0; i < KINDS.length && kind < 0; i++)
            for (String w : KINDS[i][0].split("\\|"))
                if (key.contains(w)) { kind = i; break; }

        int top, bottom;
        if (kind >= 0) {
            top = Color.parseColor(KINDS[kind][1]);
            bottom = Color.parseColor(KINDS[kind][2]);
        } else {
            float hue = (pkg.hashCode() & 0x7fffffff) % 360;
            top = Color.HSVToColor(new float[]{hue, .45f, .95f});
            bottom = Color.HSVToColor(new float[]{(hue + 25) % 360, .65f, .65f});
        }

        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(s / 100f, s / 100f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF tile = new RectF(1, 1, 99, 99);
        p.setShader(new LinearGradient(0, 0, 40, 100, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(tile, 26, 26, p);
        p.setShader(new LinearGradient(0, 0, 0, 55, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRoundRect(tile, 26, 26, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(0x80FFFFFF);
        c.drawRoundRect(tile, 26, 26, p);

        p.setColor(Color.WHITE);
        p.setStrokeWidth(6);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        Path g = new Path();
        switch (kind) {
            case 0: // telepon
                g.moveTo(32, 28); g.quadTo(26, 34, 32, 47); g.quadTo(42, 65, 58, 72);
                g.quadTo(68, 76, 73, 66); g.lineTo(62, 58); g.lineTo(55, 63);
                g.quadTo(43, 56, 38, 45); g.lineTo(43, 39); g.close();
                break;
            case 1: // pesan
                g.addRoundRect(new RectF(25, 30, 75, 66), 8, 8, Path.Direction.CW);
                g.moveTo(37, 66); g.lineTo(34, 76); g.lineTo(50, 66);
                g.moveTo(37, 43); g.lineTo(63, 43); g.moveTo(37, 54); g.lineTo(54, 54);
                break;
            case 2: // kamera
                g.addRoundRect(new RectF(24, 35, 76, 72), 9, 9, Path.Direction.CW);
                g.addCircle(50, 53, 11, Path.Direction.CW);
                g.moveTo(39, 35); g.lineTo(43, 28); g.lineTo(57, 28); g.lineTo(61, 35);
                break;
            case 3: // galeri
                g.addRoundRect(new RectF(25, 28, 75, 72), 9, 9, Path.Direction.CW);
                g.addCircle(62, 41, 4, Path.Direction.CW);
                g.moveTo(29, 66); g.lineTo(43, 50); g.lineTo(55, 62); g.lineTo(62, 56); g.lineTo(72, 65);
                break;
            case 4: // browser
                g.addCircle(50, 50, 26, Path.Direction.CW);
                g.addOval(new RectF(38, 24, 62, 76), Path.Direction.CW);
                g.moveTo(24, 50); g.lineTo(76, 50);
                break;
            case 5: // pengaturan: tiga slider
                for (int i = 0; i < 3; i++) {
                    float y = 32 + i * 18, x = i == 1 ? 62 : 39;
                    g.moveTo(26, y); g.lineTo(74, y);
                    g.addCircle(x, y, 5, Path.Direction.CW);
                }
                break;
            case 6: // musik: gelombang
                float[] h = {10, 22, 32, 18, 26};
                for (int i = 0; i < h.length; i++) {
                    g.moveTo(28 + i * 11, 50 - h[i] * .8f); g.lineTo(28 + i * 11, 50 + h[i] * .8f);
                }
                break;
            case 7: // video
                g.moveTo(38, 30); g.lineTo(72, 50); g.lineTo(38, 70); g.close();
                break;
            default: // huruf awal
                p.setStyle(Paint.Style.FILL);
                p.setTextSize(52);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                String first = label.isEmpty() ? "?" : label.substring(0, label.offsetByCodePoints(0, 1)).toUpperCase();
                c.drawText(first, 50, 68, p);
        }
        c.drawPath(g, p);
        return b;
    }
}
