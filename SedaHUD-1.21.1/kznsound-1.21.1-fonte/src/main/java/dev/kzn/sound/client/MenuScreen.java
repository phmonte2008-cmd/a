package dev.kzn.sound.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.*;
import java.util.function.*;

/** Menu com barra lateral; cada linha ou cartão é um botão. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Playing", "Sky", "Lyrics", "Display", "Extras",
            "Performance", "Controls", "Advanced", "Pets", "Cosméticos"};
    private static int tab = 0;
    private int scroll, contentHeight;

    private record Item(String name, Supplier<String> value, BooleanSupplier on, Runnable action, boolean header) { }
    private record Hit(int x, int y, int w, int h, Runnable action) { }
    private final List<Hit> hits = new ArrayList<>();

    public MenuScreen() { super(Text.literal("KznSound")); }

    private static Item toggle(String n, BooleanSupplier get, Consumer<Boolean> set) {
        return new Item(n, () -> get.getAsBoolean() ? "ON" : "OFF", get, () -> set.accept(!get.getAsBoolean()), false);
    }
    private static Item button(String n, Supplier<String> v, Runnable r) { return new Item(n, v, null, r, false); }
    private static Item header(String n) { return new Item(n, null, null, null, true); }
    private static Item cycle(String n, IntSupplier get, IntConsumer set, String... options) {
        return button(n, () -> options[Math.floorMod(get.getAsInt(), options.length)],
                () -> set.accept((get.getAsInt() + 1) % options.length));
    }

    private List<Item> items() {
        Config c = Config.I;
        List<Item> l = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                l.add(header(Music.title.isEmpty() ? Music.status : Music.title + " • " + Music.artist));
                l.add(button("Música anterior", () -> "⏮", () -> Music.command("prev")));
                l.add(button("Tocar / pausar", () -> Music.playing ? "⏸" : "▶", () -> Music.command("toggle")));
                l.add(button("Próxima música", () -> "⏭", () -> Music.command("next")));
                l.add(cycle("Fonte", () -> c.source, v -> { c.source = v; Music.start(); }, "Auto", "Spotify", "YouTube Music"));
                l.add(toggle("Ativar KznSound", () -> c.enabled, v -> c.enabled = v));
                l.add(toggle("Player na tela", () -> c.playerCard, v -> c.playerCard = v));
                l.add(toggle("Barra superior", () -> c.topBar, v -> c.topBar = v));
                l.add(toggle("Visualizador animado", () -> c.visualizer, v -> c.visualizer = v));
            }
            case 1 -> {
                l.add(toggle("Céu customizado", () -> c.sky, v -> c.sky = v));
                l.add(toggle("Estrelas", () -> c.stars, v -> c.stars = v));
                l.add(toggle("Faixas de aurora", () -> c.aurora, v -> c.aurora = v));
                l.add(toggle("Céu aleatório por música", () -> c.randomSky, v -> c.randomSky = v));
                l.add(toggle("Neve", () -> c.snow, v -> c.snow = v));
                l.add(header("Escolha o céu"));
                for (int i = 0; i < SkyDraw.NAMES.length; i++) {
                    int n = i;
                    l.add(new Item(SkyDraw.NAMES[i], () -> c.skyIndex == n ? "✔" : "", () -> c.skyIndex == n,
                            () -> { c.skyIndex = n; c.sky = true; }, false));
                }
            }
            case 2 -> {
                l.add(toggle("Letras", () -> c.lyrics, v -> c.lyrics = v));
                l.add(toggle("Flutuando", () -> c.floating, v -> c.floating = v));
                l.add(toggle("Linha anterior e próxima", () -> c.neighbors, v -> c.neighbors = v));
                l.add(toggle("Animação de entrada", () -> c.pop, v -> c.pop = v));
                l.add(toggle("Tudo em maiúsculas", () -> c.caps, v -> c.caps = v));
                l.add(toggle("Sombra", () -> c.shadow, v -> c.shadow = v));
                l.add(cycle("Cor", () -> c.color, v -> c.color = v, "Branco", "Azul", "Rosa", "Amarelo", "Verde", "Lilás"));
            }
            case 3 -> {
                l.add(button("Editar posições e tamanhos", () -> "Abrir", () -> client.setScreen(new HudEditor())));
                l.add(cycle("Cor de destaque", () -> c.theme, v -> c.theme = v, "Roxo", "Menta", "Rosa", "Dourado", "Azul"));
                l.add(cycle("Opacidade dos painéis", () -> c.opacity / 10 - 2, v -> c.opacity = (v + 2) * 10,
                        "20%", "30%", "40%", "50%", "60%", "70%", "80%", "90%"));
            }
            case 4 -> {
                l.add(toggle("Teclas (WASD)", () -> c.keys, v -> c.keys = v));
                l.add(toggle("Cliques por segundo", () -> c.cps, v -> c.cps = v));
                l.add(toggle("FPS", () -> c.fps, v -> c.fps = v));
                l.add(toggle("Coordenadas", () -> c.coords, v -> c.coords = v));
            }
            case 5 -> {
                l.add(header("FPS atual: " + client.getCurrentFps()));
                l.add(cycle("Qualidade (céu, neve, distância)", () -> c.quality, v -> c.quality = v, "Baixa", "Média", "Alta"));
                l.add(toggle("Esconder HUD no F3", () -> c.hideInF3, v -> c.hideInF3 = v));
            }
            case 6 -> {
                for (var k : client.options.allKeys)
                    if (k.getCategory().equals("category.kznsound"))
                        l.add(button(Text.translatable(k.getTranslationKey()).getString(),
                                () -> k.getBoundKeyLocalizedText().getString(), () -> { }));
                l.add(header("Altere em Opções > Controles > Atalhos"));
            }
            case 7 -> {
                l.add(header(Music.status));
                l.add(cycle("Atraso da letra", () -> c.offsetMs / 250 + 8, v -> c.offsetMs = (v - 8) * 250,
                        java.util.stream.IntStream.range(-8, 9).mapToObj(i -> i * 250 + " ms").toArray(String[]::new)));
                l.add(button("Reconectar música", () -> "↻", Music::start));
                l.add(button("Restaurar posições do HUD", () -> "↻", () -> c.hud = Config.defaultHud()));
                l.add(button("Restaurar tudo", () -> "↻", () -> { Config.I = new Config(); KznClient.sync(); }));
            }
            case 8 -> {
                l.add(toggle("Mostrar pets", () -> c.showPets, v -> c.showPets = v));
                l.add(header("Seu pet"));
                for (int i = 0; i < Wearables.PETS.length; i++) {
                    int n = i;
                    l.add(new Item(Wearables.PETS[i], () -> c.pet == n ? "✔" : "", () -> c.pet == n,
                            () -> { c.pet = n; KznClient.sync(); }, false));
                }
            }
            default -> {
                l.add(toggle("Mostrar cosméticos", () -> c.showCosmetics, v -> c.showCosmetics = v));
                for (int i = 0; i < Wearables.COSMETICS.length; i++) {
                    if (i % 3 == 0) l.add(header(Wearables.CATEGORIES[i / 3]));
                    int bit = 1 << i;
                    l.add(toggle(Wearables.COSMETICS[i], () -> (c.cosmetics & bit) != 0,
                            v -> { c.cosmetics ^= bit; KznClient.sync(); }));
                }
            }
        }
        return l;
    }

    @Override
    public void renderBackground(DrawContext g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x88080812);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        hits.clear();
        int w = Math.min(400, width - 16), h = Math.min(240, height - 16);
        int x = (width - w) / 2, y = (height - h) / 2;
        Hud.panel(g, x, y, w, h, 0xee12131f);
        g.drawText(textRenderer, "KznSound", x + 12, y + 9, Hud.accent(), true);
        int tabH = (h - 28) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 24 + i * tabH, n = i;
            if (i == tab) Hud.panel(g, x + 6, ty, 82, tabH - 1, 0x55ffffff & Hud.accent());
            g.drawText(textRenderer, TABS[i], x + 12, ty + (tabH - 9) / 2, i == tab ? 0xffffffff : 0xffa0a0b8, false);
            hits.add(new Hit(x + 6, ty, 82, tabH, () -> { tab = n; scroll = 0; }));
        }
        int left = x + 96, right = x + w - 8, top = y + 8, bottom = y + h - 8;
        g.enableScissor(left, top, right, bottom);
        int cy = top - scroll;
        for (Item it : items()) {
            int rh = it.header() ? 16 : 22;
            if (it.header()) {
                g.drawText(textRenderer, textRenderer.trimToWidth(it.name(), right - left - 8), left + 4, cy + 5, Hud.accent(), false);
            } else {
                boolean hover = mx >= left && mx < right && my >= Math.max(cy, top) && my < Math.min(cy + 20, bottom);
                Hud.panel(g, left, cy, right - left, 20, hover ? 0x44ffffff : 0x22ffffff);
                g.drawText(textRenderer, it.name(), left + 8, cy + 6, 0xffffffff, false);
                String v = it.value().get();
                int vw = textRenderer.getWidth(v);
                if (it.on() != null) Hud.panel(g, right - vw - 18, cy + 3, vw + 12, 14,
                        it.on().getAsBoolean() ? Hud.accent() : 0x55000000);
                g.drawText(textRenderer, v, right - vw - 12, cy + 6, 0xffffffff, true);
                int hy = Math.max(cy, top), hh = Math.min(cy + 20, bottom) - hy;
                if (hh > 0) hits.add(new Hit(left, hy, right - left, hh, it.action()));
            }
            cy += rh;
        }
        g.disableScissor();
        contentHeight = cy + scroll - top;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Hit hit : hits)
            if (mx >= hit.x() && mx < hit.x() + hit.w() && my >= hit.y() && my < hit.y() + hit.h()) {
                hit.action().run();
                Config.save();
                return true;
            }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hz, double v) {
        int visible = Math.min(240, height - 16) - 16;
        scroll = Math.max(0, Math.min(Math.max(0, contentHeight - visible), scroll - (int) (v * 20)));
        return true;
    }

    @Override
    public boolean shouldPause() { return false; }
}
