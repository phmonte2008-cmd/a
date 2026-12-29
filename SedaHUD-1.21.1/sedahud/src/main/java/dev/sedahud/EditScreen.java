package dev.sedahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

public class EditScreen extends Screen {
    private record Button(int x, int y, int w, int h, Runnable action) {}
    private final List<Button> buttons = new ArrayList<>();
    private final Draw.Smooth open = new Draw.Smooth();
    private int selected, dx, dy;
    private boolean moving;
    private Config.Box drag;

    EditScreen() { super(Text.literal("Seda HUD")); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Widgets.render(c);
        buttons.clear();
        Config cfg = Config.INSTANCE;
        if (moving) {
            for (int i = 0; i < cfg.boxes.length; i++) {
                var b = cfg.boxes[i];
                if (b.on) c.drawBorder(b.x - 1, b.y - 1, Widgets.SIZE[i][0] + 2, Widgets.SIZE[i][1] + 2, Draw.ACCENT);
            }
            button(c, mx, my, width / 2 - 45, height / 2, 90, "Voltar ao menu", false, () -> moving = false);
            return;
        }
        int x = width / 2 - 150, y = height / 2 - 116 + Math.round((1 - open.to(1, 12)) * 30);
        c.getMatrices().push();
        c.getMatrices().translate(0, 0, 400);
        Draw.round(c, x, y, 300, 232, 12, 0xF0141420);
        c.drawText(textRenderer, "Seda HUD", x + 12, y + 9, Draw.ACCENT, true);
        for (int i = 0; i < Config.NAMES.length; i++) {
            int id = i;
            String name = (cfg.boxes[i].on ? "● " : "○ ") + Config.NAMES[i];
            button(c, mx, my, x + 8, y + 24 + i * 17, 106, name, selected == i, () -> selected = id);
        }
        var b = cfg.boxes[selected];
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("Ativado: " + yes(b.on)); actions.add(() -> b.on = !b.on);
        labels.add("Tamanho: " + Math.round(b.scale * 100) + "% (clique)");
        actions.add(() -> b.scale = b.scale >= 1.75f ? 0.5f : b.scale + 0.25f);
        if (selected == 2 || selected == 8) {
            labels.add("Layout: " + (b.vertical ? "Vertical" : "Horizontal"));
            actions.add(() -> b.vertical = !b.vertical);
        }
        if (selected == 0 || selected == 8) {
            labels.add((selected == 0 ? "Mostrar CPS: " : "Durabilidade %: ") + yes(b.extra));
            actions.add(() -> b.extra = !b.extra);
        }
        labels.add("Cor: " + Config.COLOR_NAMES[cfg.color]);
        actions.add(() -> cfg.color = (cfg.color + 1) % Config.COLOR_NAMES.length);
        labels.add("Estilo: " + new String[]{"Arredondado", "Quadrado", "Sem fundo"}[cfg.style]);
        actions.add(() -> cfg.style = (cfg.style + 1) % 3);
        labels.add("Opacidade: " + cfg.opacity + "%");
        actions.add(() -> cfg.opacity = cfg.opacity >= 90 ? 20 : cfg.opacity + 12);
        labels.add("Outline: " + new String[]{"Desligado", "Cor do tema", "Arco-íris"}[cfg.outline]);
        actions.add(() -> cfg.outline = (cfg.outline + 1) % 3);
        labels.add("Brilho encantado: " + yes(cfg.glow)); actions.add(() -> cfg.glow = !cfg.glow);
        labels.add("Hotbar suave: " + yes(cfg.hotbar)); actions.add(() -> cfg.hotbar = !cfg.hotbar);
        labels.add("Vida suave: " + yes(cfg.health)); actions.add(() -> cfg.health = !cfg.health);
        labels.add("Mover os HUDs"); actions.add(() -> moving = true);
        for (int i = 0; i < labels.size(); i++)
            button(c, mx, my, x + 122, y + 24 + i * 17, 170, labels.get(i), false, actions.get(i));
        c.getMatrices().pop();
    }

    private static String yes(boolean v) { return v ? "Sim" : "Não"; }

    private void button(DrawContext c, int mx, int my, int x, int y, int w, String label, boolean active, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
        Draw.round(c, x, y, w, 16, 6, active ? (Draw.ACCENT & 0xFFFFFF | 0x80000000) : hover ? 0x50FFFFFF : 0x25FFFFFF);
        c.drawText(textRenderer, label, x + 6, y + 4, 0xFFFFFFFF, false);
        buttons.add(new Button(x, y, w, 16, action));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Button b : buttons) {
            if (x >= b.x() && x < b.x() + b.w() && y >= b.y() && y < b.y() + b.h()) {
                b.action().run();
                Config.INSTANCE.apply();
                return true;
            }
        }
        if (!moving) return false;
        Config cfg = Config.INSTANCE;
        for (int i = 0; i < cfg.boxes.length; i++) {
            var b = cfg.boxes[i];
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
