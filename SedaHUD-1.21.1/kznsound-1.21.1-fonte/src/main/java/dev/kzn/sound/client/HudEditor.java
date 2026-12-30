package dev.kzn.sound.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class HudEditor extends Screen {
    private int drag = -1;
    private double dx, dy;

    public HudEditor() { super(Text.literal("Editor de HUD")); }

    @Override
    public void renderBackground(DrawContext g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        Hud.render(g, true);
        for (int[] b : Hud.BOUNDS) if (b[2] > 0) g.drawBorder(b[0], b[1], b[2], b[3], Hud.accent());
        g.drawCenteredTextWithShadow(textRenderer, "Arraste para mover • Scroll para redimensionar • ESC salva",
                width / 2, height - 50, 0xffffffff);
    }

    private int at(double x, double y) {
        for (int i = 0; i < Hud.BOUNDS.length; i++) {
            int[] b = Hud.BOUNDS[i];
            if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        drag = at(x, y);
        if (drag >= 0) { dx = x - Hud.BOUNDS[drag][0]; dy = y - Hud.BOUNDS[drag][1]; }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double ox, double oy) {
        if (drag >= 0) {
            float px = (float) ((x - dx) / width);
            // gruda no centro
            if (Math.abs(x - dx + Hud.BOUNDS[drag][2] / 2.0 - width / 2.0) < 6) px = .5f;
            Config.I.hud[drag][0] = Math.max(0, px);
            Config.I.hud[drag][1] = (float) Math.max(0, (y - dy) / height);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) { drag = -1; return true; }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        int i = at(x, y);
        if (i >= 0) Config.I.hud[i][2] = (float) Math.max(.5, Math.min(3, Config.I.hud[i][2] + v * .1));
        return true;
    }

    @Override
    public void close() { Config.save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
