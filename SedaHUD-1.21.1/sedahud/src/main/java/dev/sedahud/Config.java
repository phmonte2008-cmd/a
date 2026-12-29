package dev.sedahud;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public static class Box {
        public int x, y;
        public boolean on = true;
        Box(int x, int y) { this.x = x; this.y = y; }
    }

    public Box keys = new Box(8, 8);
    public Box info = new Box(8, 100);
    public Box armor = new Box(8, 150);
    public boolean hotbar = true;
    public boolean health = true;

    public static Config INSTANCE = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sedahud.json");

    static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) INSTANCE = c;
            }
        } catch (Exception e) {
            System.err.println("[SedaHud] config: " + e);
        }
    }

    static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[SedaHud] config: " + e);
        }
    }
}
