package dev.sedahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.text.Text;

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

    public static final int[][] SIZE = new int[13][2];

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = Config.INSTANCE;
        for (int i = 0; i < SIZE.length; i++) {
            Config.Box b = cfg.boxes[i];
            if (!b.on) continue;
            if (b.x < 0) b.x = c.getScaledWindowWidth() / 2 - 55;
            Draw.use(b);
            var m = c.getMatrices();
            m.push();
            m.translate(b.x, b.y, 0);
            m.scale(b.scale, b.scale, 1);
            int[] size = draw(c, mc, i, b);
            if (b.outline > 0 && size[0] > 0)
                Draw.ring(c, -1, -1, size[0] + 2, size[1] + 2, 7, b.outline == 2 ? Draw.rainbow(i * 150) : Draw.ACCENT);
            m.pop();
            SIZE[i][0] = (int) (size[0] * b.scale);
            SIZE[i][1] = (int) (size[1] * b.scale);
        }
        Draw.use(null);
    }

    private static final Draw.Smooth ISLAND = new Draw.Smooth();

    private static int[] island(DrawContext c, MinecraftClient mc) {
        var list = new ArrayList<>(Pickups.LIST.values());
        var e = list.isEmpty() ? null : list.get(list.size() - 1);
        String s = e == null ? LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                : "+" + e.count + " " + e.stack.getName().getString();
        int w = Math.round(ISLAND.to(Math.max(110, mc.textRenderer.getWidth(s) + 50), 12));
        int x = (110 - w) / 2;
        Draw.round(c, x, 0, w, 20, 10, Draw.BG);
        if (e != null) c.drawItem(e.stack, x + 5, 2);
        c.drawCenteredTextWithShadow(mc.textRenderer, s, 55, 6, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            int h = 3 + (int) (4 + 4 * Math.sin(Util.getMeasuringTimeMs() / 180.0 + i));
            c.fill(x + w - 20 + i * 3, 10 - h / 2, x + w - 18 + i * 3, 10 + (h + 1) / 2, Draw.ACCENT);
        }
        return new int[]{110, 20};
    }

    private static int[] inventory(DrawContext c, MinecraftClient mc) {
        Draw.round(c, 0, 0, 166, 58, 8, Draw.BG);
        for (int i = 0; i < 27; i++) {
            ItemStack s = mc.player.getInventory().getStack(i + 9);
            int x = 3 + i % 9 * 18, y = 3 + i / 9 * 18;
            Draw.round(c, x, y, 16, 16, 4, 0x20FFFFFF);
            c.drawItem(s, x, y);
            c.drawItemInSlot(mc.textRenderer, s, x, y);
        }
        return new int[]{166, 58};
    }

    private static int[] text(DrawContext c, MinecraftClient mc, String... lines) {
        int w = 0;
        for (String s : lines) w = Math.max(w, mc.textRenderer.getWidth(s));
        int h = lines.length * 11 + 5;
        Draw.round(c, 0, 0, w + 12, h, 6, Draw.BG);
        for (int i = 0; i < lines.length; i++)
            c.drawText(mc.textRenderer, lines[i], 6, 4 + i * 11, Draw.ACCENT, true);
        return new int[]{w + 12, h};
    }

    private static int[] draw(DrawContext c, MinecraftClient mc, int id, Config.Box b) {
        var p = mc.player;
        var world = mc.world;
        switch (id) {
            case 0: return keys(c, mc, b);
            case 1: return text(c, mc, mc.getCurrentFps() + " FPS");
            case 2: {
                String x = "X " + p.getBlockX(), y = "Y " + p.getBlockY(), z = "Z " + p.getBlockZ();
                return b.vertical ? text(c, mc, x, y, z) : text(c, mc, x + "  " + y + "  " + z);
            }
            case 3: {
                var net = mc.getNetworkHandler();
                var entry = net == null ? null : net.getPlayerListEntry(p.getUuid());
                return text(c, mc, "Ping " + (entry == null ? 0 : entry.getLatency()) + " ms");
            }
            case 4: return text(c, mc, "Dia " + (world.getTimeOfDay() / 24000 + 1));
            case 5: {
                String name = world.getBiome(p.getBlockPos()).getKey()
                        .map(k -> Text.translatable(k.getValue().toTranslationKey("biome")).getString())
                        .orElse("?");
                return text(c, mc, name);
            }
            case 6: {
                long t = (world.getTimeOfDay() + 6000) % 24000;
                return text(c, mc, String.format("Jogo %02d:%02d", t / 1000, t % 1000 * 60 / 1000));
            }
            case 7: return text(c, mc, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
            case 8: return armor(c, mc, b);
            case 9: return pickups(c, mc);
            case 10: return held(c, mc);
            case 11: return inventory(c, mc);
            default: return island(c, mc);
        }
    }

    private static int[] keys(DrawContext c, MinecraftClient mc, Config.Box b) {
        var o = mc.options;
        long window = mc.getWindow().getHandle();
        boolean active = mc.currentScreen == null;
        boolean l = active && GLFW.glfwGetMouseButton(window, 0) == GLFW.GLFW_PRESS;
        boolean r = active && GLFW.glfwGetMouseButton(window, 1) == GLFW.GLFW_PRESS;
        int cl = cps(LEFT, l, wasL), cr = cps(RIGHT, r, wasR);
        wasL = l;
        wasR = r;
        key(c, 0, "W", o.forwardKey.isPressed(), 24, 0, 22);
        key(c, 1, "A", o.leftKey.isPressed(), 0, 24, 22);
        key(c, 2, "S", o.backKey.isPressed(), 24, 24, 22);
        key(c, 3, "D", o.rightKey.isPressed(), 48, 24, 22);
        if (b.extra) {
            key(c, 4, cl + " CPS", l, 0, 48, 34);
            key(c, 5, cr + " CPS", r, 36, 48, 34);
        }
        int y = b.extra ? 72 : 48;
        key(c, 6, "ESPAÇO", o.jumpKey.isPressed(), 0, y, 70);
        return new int[]{70, y + 22};
    }

    private static int[] armor(DrawContext c, MinecraftClient mc, Config.Box b) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int cw = b.vertical ? (b.extra ? 54 : 18) : (b.extra ? 30 : 18);
        int ch = !b.vertical && b.extra ? 29 : 18;
        for (int i = 0; i < 4; i++) {
            ItemStack item = mc.player.getEquippedStack(slots[i]);
            int x = b.vertical ? 0 : i * (cw + 2), y = b.vertical ? i * 20 : 0;
            Draw.round(c, x, y, cw, ch, 5, Draw.BG);
            int ix = b.vertical ? x + 1 : x + (cw - 16) / 2;
            c.drawItem(item, ix, y + 1);
            c.drawItemInSlot(mc.textRenderer, item, ix, y + 1);
            if (b.extra && item.isDamageable()) {
                int pct = 100 * (item.getMaxDamage() - item.getDamage()) / item.getMaxDamage();
                int color = pct > 50 ? 0xFF7CF29A : pct > 20 ? 0xFFFFD27A : 0xFFFF5C74;
                String s = pct + "%";
                int tx = b.vertical ? 22 : x + (cw - mc.textRenderer.getWidth(s)) / 2;
                c.drawText(mc.textRenderer, s, tx, b.vertical ? y + 5 : 19, color, true);
            }
        }
        return b.vertical ? new int[]{cw, 78} : new int[]{4 * cw + 6, ch};
    }

    private static int[] held(DrawContext c, MinecraftClient mc) {
        ItemStack item = mc.player.getMainHandStack();
        if (item.isEmpty())
            return mc.currentScreen instanceof EditScreen ? text(c, mc, "Item na mão") : new int[]{0, 0};
        List<String> lines = new ArrayList<>();
        lines.add(item.getName().getString());
        for (var e : item.getEnchantments().getEnchantmentEntries())
            lines.add(net.minecraft.enchantment.Enchantment.getName(e.getKey(), e.getIntValue()).getString());
        int w = 0;
        for (String s : lines) w = Math.max(w, mc.textRenderer.getWidth(s));
        w += 14;
        int h = lines.size() * 11 + 7;
        Draw.round(c, 0, 0, w, h, 7, Draw.BG);
        int[] colors = {0xFF7CF29A, 0xFFFFD27A, 0xFFFF7A7A, 0xFF8AD8FF, 0xFFD7A0FF};
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            int color = i == 0 ? 0xFFFFFFFF : colors[(i - 1) % colors.length];
            c.drawText(mc.textRenderer, s, (w - mc.textRenderer.getWidth(s)) / 2, 5 + i * 11, color, true);
        }
        return new int[]{w, h};
    }

    private static int[] pickups(DrawContext c, MinecraftClient mc) {
        var list = new ArrayList<>(Pickups.LIST.values());
        if (list.isEmpty() && mc.currentScreen instanceof EditScreen)
            return text(c, mc, "Itens pegos");
        int y = 0;
        for (var e : list.subList(Math.max(0, list.size() - 5), list.size())) {
            String s = "+" + e.count + " " + e.stack.getName().getString();
            Draw.round(c, 0, y, mc.textRenderer.getWidth(s) + 28, 18, 6, Draw.BG);
            c.drawItem(e.stack, 3, y + 1);
            c.drawText(mc.textRenderer, s, 23, y + 5, 0xFFFFFFFF, true);
            y += 20;
        }
        return new int[]{100, Math.max(18, y)};
    }
}
