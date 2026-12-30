package dev.kzn.sound.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import java.util.*;

public class Hud {
    public static final int[] ACCENTS = {0xff9d7bff, 0xff4de1c1, 0xffff7aa8, 0xffffc857, 0xff5ab8ff};
    public static final int[] LYRIC_COLORS = {0xffffff, 0x9be7ff, 0xffb3d9, 0xfff1a8, 0xb8ffb0, 0xc9a7ff};
    /** Área desenhada de cada elemento (x, y, largura, altura), usada pelo editor. */
    public static final int[][] BOUNDS = new int[7][4];
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static int lastLine = -2;
    private static long lineChanged;

    public static void click(int button) {
        if (button == 0) LEFT.add(System.currentTimeMillis());
        if (button == 1) RIGHT.add(System.currentTimeMillis());
    }

    private static int count(Deque<Long> q) {
        while (!q.isEmpty() && q.peek() < System.currentTimeMillis() - 1000) q.poll();
        return q.size();
    }

    static int accent() { return ACCENTS[Math.floorMod(Config.I.theme, ACCENTS.length)]; }
    static int glass() { return (Config.I.opacity * 255 / 100) << 24 | 0x12131f; }

    static void panel(DrawContext g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    /** Posiciona e escala o elemento; o chamador desenha a partir de (0,0). */
    private static void begin(DrawContext g, int id, int w, int h) {
        float[] p = Config.I.hud[id];
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        int rw = (int) (w * p[2]), rh = (int) (h * p[2]);
        // .5 = centralizado; o resto é o canto esquerdo/superior
        int x = p[0] == .5f ? (sw - rw) / 2 : (int) (p[0] * sw);
        x = Math.max(0, Math.min(sw - rw, x));
        int y = Math.max(0, Math.min(sh - rh, (int) (p[1] * sh)));
        BOUNDS[id] = new int[]{x, y, rw, rh};
        g.getMatrices().push();
        g.getMatrices().translate(x, y, 0);
        g.getMatrices().scale(p[2], p[2], 1);
    }

    private static void end(DrawContext g) { g.getMatrices().pop(); }

    private static String time(long ms) { return String.format("%d:%02d", ms / 60000, ms / 1000 % 60); }

    public static void render(DrawContext g, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.I;
        if (!c.enabled || mc.player == null) return;
        if (!editing && (mc.options.hudHidden || c.hideInF3 && mc.getDebugHud().shouldShowDebugHud())) return;
        var font = mc.textRenderer;
        String song = Music.title.isEmpty() ? "Nenhuma música" : Music.title;

        if (c.topBar) {
            String s = font.trimToWidth(Music.artist.isEmpty() ? song : song + " • " + Music.artist, 220);
            int w = font.getWidth(s) + 40;
            begin(g, 0, w, 18);
            panel(g, 0, 0, w, 18, glass());
            g.drawText(font, s, 10, 5, 0xffffffff, true);
            if (c.visualizer) bars(g, w - 24, 14, 10);
            end(g);
        }
        if (c.playerCard) {
            begin(g, 1, 150, 58);
            panel(g, 0, 0, 150, 58, glass());
            g.drawText(font, font.trimToWidth(song, 134), 8, 7, 0xffffffff, true);
            g.drawText(font, font.trimToWidth(Music.artist, 134), 8, 19, 0xffb8b8d0, false);
            g.fill(8, 34, 142, 36, 0x55ffffff);
            if (Music.duration > 0)
                g.fill(8, 34, 8 + (int) (134 * Music.position() / Music.duration), 36, accent());
            g.drawText(font, time(Music.position()) + " / " + time(Music.duration), 8, 43, 0xffffffff, false);
            g.drawText(font, Music.playing ? "▶" : "⏸", 132, 43, accent(), false);
            end(g);
        }
        if (c.lyrics) lyrics(g, editing);
        if (c.keys) {
            begin(g, 3, 62, 62);
            var o = mc.options;
            key(g, o.forwardKey, "W", 21, 0, 20);
            key(g, o.leftKey, "A", 0, 21, 20);
            key(g, o.backKey, "S", 21, 21, 20);
            key(g, o.rightKey, "D", 42, 21, 20);
            key(g, o.jumpKey, "___", 0, 42, 62);
            end(g);
        }
        if (c.cps) label(g, 4, count(LEFT) + " | " + count(RIGHT) + " CPS");
        if (c.fps) label(g, 5, mc.getCurrentFps() + " FPS");
        if (c.coords) label(g, 6, String.format("X %.0f  Y %.0f  Z %.0f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
    }

    private static void lyrics(DrawContext g, boolean editing) {
        var font = MinecraftClient.getInstance().textRenderer;
        Config c = Config.I;
        List<Music.Line> list = Music.lyrics;
        int i = Music.currentLine();
        String now = i >= 0 && i < list.size() ? list.get(i).text() : editing ? "A letra aparece aqui" : "";
        if (now.isEmpty()) return;
        if (i != lastLine) { lastLine = i; lineChanged = System.currentTimeMillis(); }
        float t = c.pop ? Math.min(1, (System.currentTimeMillis() - lineChanged) / 250f) : 1;
        begin(g, 2, 240, 44);
        if (c.floating) g.getMatrices().translate(0, Math.sin(System.currentTimeMillis() / 500.0) * 2, 0);
        if (c.neighbors && i > 0 && i <= list.size()) centered(g, list.get(i - 1).text(), 0, 0x66ffffff);
        g.getMatrices().push();
        g.getMatrices().translate(0, (1 - t) * 6, 0);
        int color = 0xff000000 | LYRIC_COLORS[Math.floorMod(c.color, LYRIC_COLORS.length)];
        centered(g, c.caps ? now.toUpperCase() : now, 16, color);
        g.getMatrices().pop();
        if (c.neighbors && i + 1 < list.size()) centered(g, list.get(i + 1).text(), 32, 0x99ffffff);
        end(g);
    }

    private static void centered(DrawContext g, String s, int y, int color) {
        var font = MinecraftClient.getInstance().textRenderer;
        float shrink = Math.min(1, 240f / Math.max(1, font.getWidth(s)));
        g.getMatrices().push();
        g.getMatrices().translate(120, y, 0);
        g.getMatrices().scale(shrink, shrink, 1);
        g.drawText(font, s, -font.getWidth(s) / 2, 0, color, Config.I.shadow);
        g.getMatrices().pop();
    }

    private static void bars(DrawContext g, int x, int bottom, int height) {
        for (int i = 0; i < 4; i++) {
            int h = Music.playing ? 2 + (int) (Math.abs(Math.sin(System.currentTimeMillis() / 180.0 + i * 1.7)) * (height - 2)) : 2;
            g.fill(x + i * 4, bottom - h, x + i * 4 + 2, bottom, accent());
        }
    }

    private static void key(DrawContext g, KeyBinding k, String s, int x, int y, int w) {
        var font = MinecraftClient.getInstance().textRenderer;
        panel(g, x, y, w, 20, k.isPressed() ? accent() : glass());
        g.drawText(font, s, x + (w - font.getWidth(s)) / 2, y + 6, 0xffffffff, false);
    }

    private static void label(DrawContext g, int id, String s) {
        var font = MinecraftClient.getInstance().textRenderer;
        int w = font.getWidth(s) + 12;
        begin(g, id, w, 16);
        panel(g, 0, 0, w, 16, glass());
        g.drawText(font, s, 6, 4, 0xffffffff, true);
        end(g);
    }
}
