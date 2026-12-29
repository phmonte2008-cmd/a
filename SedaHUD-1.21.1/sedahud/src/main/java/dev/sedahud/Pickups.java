package dev.sedahud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import java.util.*;

/** Detecta itens novos comparando o inventario (ignora mudancas com tela aberta). */
public class Pickups {
    public static class Entry {
        public ItemStack stack;
        public int count;
        public long time;
    }

    public static final LinkedHashMap<Item, Entry> LIST = new LinkedHashMap<>();
    private static Map<Item, Integer> before;
    private static Object owner;

    static void tick(MinecraftClient mc) {
        long now = Util.getMeasuringTimeMs();
        LIST.values().removeIf(e -> now - e.time > 4000);
        if (mc.player == null) {
            before = null;
            LIST.clear();
            return;
        }
        var inv = mc.player.getInventory();
        Map<Item, Integer> current = new HashMap<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty()) current.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        if (before != null && owner == mc.player && mc.currentScreen == null) {
            current.forEach((item, n) -> {
                int gained = n - before.getOrDefault(item, 0);
                if (gained <= 0) return;
                Entry e = LIST.computeIfAbsent(item, k -> new Entry());
                e.stack = new ItemStack(item);
                e.count += gained;
                e.time = now;
            });
        }
        before = current;
        owner = mc.player;
    }
}
