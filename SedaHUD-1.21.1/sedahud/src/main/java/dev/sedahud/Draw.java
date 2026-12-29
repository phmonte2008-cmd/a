package dev.sedahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

public class Draw {
    public static int BG = 0x90101018;
    public static int ACCENT = 0xFF8AB4FF;
    public static int STYLE = 0;

    /** Aplica as cores de um item; null = visual do menu. */
    public static void use(Config.Box b) {
        ACCENT = b == null ? 0xFFB794FF : Config.COLORS[Math.floorMod(b.color, Config.COLORS.length)];
        STYLE = b == null ? 0 : b.style;
        BG = b == null ? 0x90101018 : (b.style == 2 ? 0 : b.opacity * 255 / 100) << 24 | 0x101018;
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = STYLE == 1 ? 0 : Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void ring(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = STYLE == 1 ? 0 : r;
        c.fill(x + r, y, x + w - r, y + 1, color);
        c.fill(x + r, y + h - 1, x + w - r, y + h, color);
        c.fill(x, y + r, x + 1, y + h - r, color);
        c.fill(x + w - 1, y + r, x + w, y + h - r, color);
        for (int i = 0; i <= 8 && r > 0; i++) {
            double a = i * Math.PI / 16;
            int ox = (int) Math.round(r - r * Math.cos(a)), oy = (int) Math.round(r - r * Math.sin(a));
            ox = Math.min(ox, r - 1);
            oy = Math.min(oy, r - 1);
            for (int px : new int[]{x + ox, x + w - 1 - ox})
                for (int py : new int[]{y + oy, y + h - 1 - oy})
                    c.fill(px, py, px + 1, py + 1, color);
        }
    }

    public static int rainbow(int offset) {
        float hue = ((Util.getMeasuringTimeMs() + offset) % 3000) / 3000f;
        return 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(hue, 0.55f, 1f);
    }

    /** Animacao independente de FPS. */
    public static class Smooth {
        public float value;
        private long last;

        public float to(float target, float speed) {
            long now = Util.getMeasuringTimeMs();
            float dt = Math.min((now - last) / 1000f, 0.1f);
            last = now;
            value += (target - value) * (1 - (float) Math.exp(-speed * dt));
            return value;
        }
    }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int ca = a >>> s & 255, cb = b >>> s & 255;
            out |= (int) (ca + (cb - ca) * t) << s;
        }
        return out;
    }
}
