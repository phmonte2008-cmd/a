package dev.sedahud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class EditScreen extends Screen {
    private Config.Box drag;
    private int dx, dy;

    EditScreen() { super(Text.literal("Seda HUD")); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        Widgets.render(c);
        Config cfg = Config.INSTANCE;
        outline(c, cfg.keys, 70, 94);
        outline(c, cfg.info, 110, 30);
        outline(c, cfg.armor, 78, 18);
        String[] help = {"Arraste para mover | Botão direito: liga/desliga",
                "H: hotbar suave " + state(cfg.hotbar) + " | V: vida suave " + state(cfg.health)};
        for (int i = 0; i < help.length; i++)
            c.drawCenteredTextWithShadow(textRenderer, help[i], width / 2, height / 2 + i * 12, 0xFFFFFFFF);
    }

    private static String state(boolean b) { return b ? "[ON]" : "[OFF]"; }

    private void outline(DrawContext c, Config.Box b, int w, int h) {
        c.drawBorder(b.x - 2, b.y - 2, w + 4, h + 4, b.on ? Draw.ACCENT : 0xFFFF6060);
    }

    private static boolean in(Config.Box b, double x, double y, int w, int h) {
        return x >= b.x && x < b.x + w && y >= b.y && y < b.y + h;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        Config cfg = Config.INSTANCE;
        Config.Box hit = in(cfg.keys, x, y, 70, 94) ? cfg.keys
                : in(cfg.info, x, y, 110, 30) ? cfg.info
                : in(cfg.armor, x, y, 78, 18) ? cfg.armor : null;
        if (hit == null) return false;
        if (button == 1) hit.on = !hit.on;
        else {
            drag = hit;
            dx = (int) x - hit.x;
            dy = (int) y - hit.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double ox, double oy) {
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min(width - 20, (int) x - dx));
        drag.y = Math.max(0, Math.min(height - 20, (int) y - dy));
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        drag = null;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 'H') Config.INSTANCE.hotbar = !Config.INSTANCE.hotbar;
        else if (key == 'V') Config.INSTANCE.health = !Config.INSTANCE.health;
        else return super.keyPressed(key, scan, mods);
        return true;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
