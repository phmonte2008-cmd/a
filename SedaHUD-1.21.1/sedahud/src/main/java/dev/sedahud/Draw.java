package dev.sedahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

public class Draw {
    public static final int BG = 0x90101018;
    public static final int ACCENT = 0xFF8AB4FF;

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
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
