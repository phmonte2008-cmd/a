package dev.sedahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

public class EditScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private static final String[] TABS = {"HUD", "Combate", "Itens", "Interface"};
    private static final int[][] ITEMS = {{1, 2, 3, 4, 5, 6, 7}, {17, 0, 8, 15}, {10, 9, 11, 13}, {12, 14, 16}};
    private final List<Hit> hits = new ArrayList<>();
    private final Draw.Smooth open = new Draw.Smooth();
    private final Draw.Smooth[] knobs = new Draw.Smooth[Config.NAMES.length];
    private final Draw.Smooth mainKnob = new Draw.Smooth();
    private int tab, selected = 1, dx, dy;
    private boolean moving;
    private Config.Box drag;

    EditScreen() {
        super(Text.literal("Seda HUD"));
        for (int i = 0; i < knobs.length; i++) knobs[i] = new Draw.Smooth();
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Widgets.render(c);
        hits.clear();
        Config cfg = Config.INSTANCE;
        if (moving) {
            for (int i = 0; i < Widgets.SIZE.length; i++) {
                var b = cfg.boxes[i];
                if (b.on) c.drawBorder(b.x - 1, b.y - 1, Widgets.SIZE[i][0] + 2, Widgets.SIZE[i][1] + 2, Draw.ACCENT);
            }
            row(c, mx, my, width / 2 - 45, height / 2, 90, "Concluir", () -> moving = false);
            return;
        }
        int x = width / 2 - 190, y = height / 2 - 112 + Math.round((1 - open.to(1, 12)) * 30);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 400);
        Draw.round(c, x, y, 380, 224, 14, 0xF2121218);
        Draw.round(c, x + 6, y + 6, 76, 212, 10, 0x18FFFFFF);
        c.drawText(textRenderer, "Seda HUD", x + 14, y + 14, Draw.ACCENT, true);
        for (int i = 0; i < TABS.length; i++) {
            int id = i;
            if (tab == i) Draw.round(c, x + 10, y + 32 + i * 22, 68, 18, 8, 0x60B794FF);
            row(c, mx, my, x + 10, y + 32 + i * 22, 68, TABS[i], () -> { tab = id; selected = ITEMS[id][0]; });
        }
        c.drawText(textRenderer, TABS[tab], x + 90, y + 14, 0xFFFFFFFF, false);
        for (int i = 0; i < ITEMS[tab].length; i++) {
            int id = ITEMS[tab][i], ry = y + 28 + i * 24;
            Draw.round(c, x + 88, ry, 126, 21, 7, selected == id ? 0x50B794FF : 0x18FFFFFF);
            c.drawText(textRenderer, Config.NAMES[id], x + 95, ry + 7, 0xFFFFFFFF, false);
            hits.add(new Hit(x + 88, ry, 98, 21, () -> selected = id));
            toggle(c, x + 188, ry + 4, cfg.boxes[id].on, knobs[id], () -> cfg.boxes[id].on = !cfg.boxes[id].on);
        }
        var b = cfg.boxes[selected];
        int rx = x + 222, ry = y + 12;
        c.drawText(textRenderer, Config.NAMES[selected], rx, ry + 2, 0xFFFFFFFF, false);
        toggle(c, x + 348, ry, b.on, mainKnob, () -> b.on = !b.on);
        ry += 20;
        for (int i = 0; i < Config.COLORS.length; i++) {
            int id = i, cx = rx + i * 21;
            if (b.color == i) Draw.round(c, cx - 2, ry - 2, 18, 18, 9, 0xFFFFFFFF);
            Draw.round(c, cx, ry, 14, 14, 7, Config.COLORS[i]);
            hits.add(new Hit(cx, ry, 14, 14, () -> b.color = id));
        }
        ry += 22;
        boolean movable = selected < Widgets.SIZE.length;
        if (movable || selected == 15 || selected == 17) {
            row(c, mx, my, rx, ry, 150, (selected == 17 ? "Quantidade: " : "Tamanho: ") + Math.round(b.scale * 100) + "%",
                    () -> b.scale = b.scale >= 1.75f ? 0.5f : b.scale + 0.25f);
            ry += 21;
        }
        if (selected != 15 && selected != 16 && selected != 17) {
            row(c, mx, my, rx, ry, 150, "Opacidade: " + b.opacity + "%",
                    () -> b.opacity = b.opacity >= 90 ? 20 : b.opacity + 12);
            row(c, mx, my, rx, ry + 21, 150, "Fundo: " + new String[]{"Redondo", "Quadrado", "Nenhum"}[b.style],
                    () -> b.style = (b.style + 1) % 3);
            ry += 42;
        }
        if (selected != 14 && selected != 16 && selected != 17) {
            row(c, mx, my, rx, ry, 150, "Outline: " + new String[]{"Não", "Cor", "Arco-íris"}[b.outline],
                    () -> b.outline = (b.outline + 1) % 3);
            ry += 21;
        }
        if (selected == 17) {
            row(c, mx, my, rx, ry, 150, "Efeito: " + HitEffects.NAMES[b.effect],
                    () -> b.effect = (b.effect + 1) % HitEffects.NAMES.length);
            ry += 21;
        }
        if (selected == 2 || selected == 8) {
            row(c, mx, my, rx, ry, 150, b.vertical ? "Vertical" : "Horizontal", () -> b.vertical = !b.vertical);
            ry += 21;
        }
        if (selected == 0 || selected == 8 || selected == 13) {
            String label = selected == 0 ? "CPS" : selected == 8 ? "Durabilidade %" : "Brilho encantado";
            row(c, mx, my, rx, ry, 150, label + ": " + (b.extra ? "Sim" : "Não"), () -> b.extra = !b.extra);
            ry += 21;
        }
        if (movable) row(c, mx, my, rx, ry, 150, "Mover na tela", () -> moving = true);
        c.getMatrices().pop();
    }

    private void toggle(DrawContext c, int x, int y, boolean on, Draw.Smooth knob, Runnable action) {
        float t = knob.to(on ? 1 : 0, 16);
        Draw.round(c, x, y, 24, 13, 6, Draw.mix(0xFF45454F, 0xFF34C759, t));
        Draw.round(c, x + 2 + Math.round(11 * t), y + 2, 9, 9, 4, 0xFFFFFFFF);
        hits.add(new Hit(x, y, 24, 13, action));
    }

    private void row(DrawContext c, int mx, int my, int x, int y, int w, String label, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 18;
        Draw.round(c, x, y, w, 18, 7, hover ? 0x40FFFFFF : 0x18FFFFFF);
        c.drawText(textRenderer, label, x + 7, y + 5, 0xFFFFFFFF, false);
        hits.add(new Hit(x, y, w, 18, action));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Hit h : hits) {
            if (x >= h.x() && x < h.x() + h.w() && y >= h.y() && y < h.y() + h.h()) {
                h.action().run();
                return true;
            }
        }
        if (!moving) return false;
        for (int i = 0; i < Widgets.SIZE.length; i++) {
            var b = Config.INSTANCE.boxes[i];
            if (b.on && x >= b.x && x < b.x + Widgets.SIZE[i][0] && y >= b.y && y < b.y + Widgets.SIZE[i][1]) {
                drag = b;
                dx = (int) x - b.x;
                dy = (int) y - b.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double ox, double oy) {
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min(width - 20, (int) x - dx));
        drag.y = Math.max(0, Math.min(height - 18, (int) y - dy));
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        drag = null;
        return true;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
