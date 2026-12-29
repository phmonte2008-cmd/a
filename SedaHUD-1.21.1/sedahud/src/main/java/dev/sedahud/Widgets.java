package dev.sedahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public class Widgets {
    private static final Draw.Smooth[] ANIM = new Draw.Smooth[7];
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;

    static {
        for (int i = 0; i < ANIM.length; i++) ANIM[i] = new Draw.Smooth();
    }

    private static int cps(ArrayDeque<Long> q, boolean down, boolean was) {
        long now = Util.getMeasuringTimeMs();
        if (down && !was) q.add(now);
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return q.size();
    }

    private static void key(DrawContext c, int i, String label, boolean down, int x, int y, int w) {
        float t = ANIM[i].to(down ? 1 : 0, 22);
        Draw.round(c, x, y, w, 22, 6, Draw.mix(Draw.BG, 0xE0FFFFFF, t));
        var font = MinecraftClient.getInstance().textRenderer;
        c.drawText(font, label, x + (w - font.getWidth(label)) / 2, y + 7,
                Draw.mix(0xFFFFFFFF, 0xFF101018, t), false);
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = Config.INSTANCE;
        var o = mc.options;
        long window = mc.getWindow().getHandle();
        boolean active = mc.currentScreen == null;
        boolean l = active && GLFW.glfwGetMouseButton(window, 0) == GLFW.GLFW_PRESS;
        boolean r = active && GLFW.glfwGetMouseButton(window, 1) == GLFW.GLFW_PRESS;
        int cl = cps(LEFT, l, wasL), cr = cps(RIGHT, r, wasR);
        wasL = l;
        wasR = r;

        if (cfg.keys.on) {
            int x = cfg.keys.x, y = cfg.keys.y;
            key(c, 0, "W", o.forwardKey.isPressed(), x + 24, y, 22);
            key(c, 1, "A", o.leftKey.isPressed(), x, y + 24, 22);
            key(c, 2, "S", o.backKey.isPressed(), x + 24, y + 24, 22);
            key(c, 3, "D", o.rightKey.isPressed(), x + 48, y + 24, 22);
            key(c, 4, cl + " CPS", l, x, y + 48, 34);
            key(c, 5, cr + " CPS", r, x + 36, y + 48, 34);
            key(c, 6, "ESPAÇO", o.jumpKey.isPressed(), x, y + 72, 70);
        }
        if (cfg.info.on) {
            var p = mc.player;
            String a = mc.getCurrentFps() + " FPS";
            String b = String.format("%d %d %d  %s", p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                    p.getHorizontalFacing().asString());
            int w = Math.max(mc.textRenderer.getWidth(a), mc.textRenderer.getWidth(b)) + 14;
            Draw.round(c, cfg.info.x, cfg.info.y, w, 30, 7, Draw.BG);
            c.drawText(mc.textRenderer, a, cfg.info.x + 7, cfg.info.y + 5, Draw.ACCENT, false);
            c.drawText(mc.textRenderer, b, cfg.info.x + 7, cfg.info.y + 17, 0xFFFFFFFF, false);
        }
        if (cfg.armor.on) {
            int i = 0;
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack item = mc.player.getEquippedStack(s);
                int x = cfg.armor.x + i++ * 20, y = cfg.armor.y;
                Draw.round(c, x, y, 18, 18, 5, Draw.BG);
                c.drawItem(item, x + 1, y + 1);
                c.drawItemInSlot(mc.textRenderer, item, x + 1, y + 1);
            }
        }
    }
}
