package dev.kzn.sound.client;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public class Config {
    public static Config I = load();

    public boolean enabled = true;
    // playing
    public boolean playerCard = true, topBar = true, visualizer = true;
    public int source = 0;
    // sky
    public boolean sky = true, stars = true, aurora = true, randomSky = false, snow = false;
    public int skyIndex = 0;
    // lyrics
    public boolean lyrics = true, floating = true, neighbors = true, caps = false, shadow = true, pop = true;
    public int color = 0;
    // display
    public int theme = 0, opacity = 70;
    // extras
    public boolean keys = false, cps = false, fps = false, coords = false;
    // performance
    public int quality = 2;
    public boolean hideInF3 = true;
    // advanced
    public int offsetMs = 0;
    // pets e cosméticos
    public boolean showPets = true, showCosmetics = true;
    public int pet = 0, cosmetics = 0;
    // posições do HUD (fração da tela) e escala: barra, player, letra, teclas, cps, fps, coords
    public float[][] hud = defaultHud();

    static float[][] defaultHud() {
        return new float[][]{{.5f, .01f, 1}, {.01f, .08f, 1}, {.5f, .25f, 1.4f}, {.01f, .7f, 1},
                {.5f, .82f, 1}, {.93f, .01f, 1}, {.82f, .06f, 1}};
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("kznsound.json"); }

    private static Config load() {
        try {
            Config c = new GsonBuilder().create().fromJson(Files.readString(file()), Config.class);
            if (c != null && c.hud != null && c.hud.length == 7) return c;
        } catch (Exception ignored) { }
        return new Config();
    }

    public static void save() {
        try { Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(I)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
