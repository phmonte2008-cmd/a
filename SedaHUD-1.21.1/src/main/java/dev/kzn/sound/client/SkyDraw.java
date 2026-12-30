package dev.kzn.sound.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;
import java.util.Random;

public class SkyDraw {
    public static final String[] NAMES = {"Noite Estrelada", "Aurora Boreal", "Pôr do Sol", "Sakura",
            "Nebulosa Roxa", "Oceano Profundo", "Céu de Verão", "Eclipse Vermelho"};
    // zênite, horizonte, brilho
    private static final int[][] COLORS = {
            {0x050a1e, 0x1d2b5c, 0x8fa8ff}, {0x02141a, 0x0f4a46, 0x52ffb0}, {0x2b2160, 0xff8a4c, 0xffd27a},
            {0x6b5b95, 0xffc4dd, 0xffffff}, {0x12002b, 0x5a1a7a, 0xff66d8}, {0x00101f, 0x005f73, 0x66e0ff},
            {0x2f7ed8, 0xbfe4ff, 0xffffff}, {0x0a0000, 0x5c0a0a, 0xff5533}};

    private static void v(BufferBuilder b, Matrix4f m, double yaw, double pitch, float r, int argb) {
        b.vertex(m, (float) (Math.cos(pitch) * Math.cos(yaw)) * r, (float) Math.sin(pitch) * r,
                (float) (Math.cos(pitch) * Math.sin(yaw)) * r).color(argb);
    }

    private static int mix(int a, int b, double t) {
        int out = 0xff000000;
        for (int s = 0; s <= 16; s += 8)
            out |= (int) (((a >> s) & 255) * (1 - t) + ((b >> s) & 255) * t) << s;
        return out;
    }

    public static void render(Matrix4f m) {
        int[] c = COLORS[Math.floorMod(Config.I.skyIndex, COLORS.length)];
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        int seg = 32, rings = 16;
        for (int i = 0; i < rings; i++) {
            double p0 = -Math.PI / 2 + Math.PI * i / rings, p1 = p0 + Math.PI / rings;
            int c0 = mix(c[1], c[0], Math.sqrt(Math.max(0, Math.sin(p0))));
            int c1 = mix(c[1], c[0], Math.sqrt(Math.max(0, Math.sin(p1))));
            for (int j = 0; j < seg; j++) {
                double y0 = Math.PI * 2 * j / seg, y1 = y0 + Math.PI * 2 / seg;
                v(b, m, y0, p0, 100, c0); v(b, m, y1, p0, 100, c0);
                v(b, m, y1, p1, 100, c1); v(b, m, y0, p1, 100, c1);
            }
        }
        double time = System.currentTimeMillis() / 1000.0;
        if (Config.I.stars) {
            Random r = new Random(42);
            int count = new int[]{150, 500, 1200}[Math.floorMod(Config.I.quality, 3)];
            for (int i = 0; i < count; i++) {
                double yaw = r.nextDouble() * Math.PI * 2, pitch = Math.asin(r.nextDouble());
                double size = .0012 + r.nextDouble() * .0018;
                int alpha = (int) (170 + 80 * Math.sin(time * 2 + i));
                int col = (alpha << 24) | 0xffffff;
                v(b, m, yaw - size, pitch, 99, col); v(b, m, yaw, pitch - size, 99, col);
                v(b, m, yaw + size, pitch, 99, col); v(b, m, yaw, pitch + size, 99, col);
            }
        }
        if (Config.I.aurora) {
            int glow = c[2];
            for (int band = 0; band < 3; band++) {
                for (int j = 0; j < 96; j++) {
                    double y0 = Math.PI * 2 * j / 96, y1 = Math.PI * 2 * (j + 1) / 96;
                    double a = .45 + band * .22 + Math.sin(y0 * 3 + time * .4 + band * 2) * .09;
                    double d = .45 + band * .22 + Math.sin(y1 * 3 + time * .4 + band * 2) * .09;
                    int mid = 0x60000000 | glow;
                    v(b, m, y0, a - .05, 98, glow); v(b, m, y1, d - .05, 98, glow);
                    v(b, m, y1, d, 98, mid); v(b, m, y0, a, 98, mid);
                    v(b, m, y0, a, 98, mid); v(b, m, y1, d, 98, mid);
                    v(b, m, y1, d + .09, 98, glow); v(b, m, y0, a + .09, 98, glow);
                }
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }
}
