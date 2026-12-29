package dev.sedahud;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public static final String[] NAMES = {"Teclas", "FPS", "Coordenadas", "Ping", "Dia", "Bioma",
            "Hora do jogo", "Hora real", "Armadura", "Itens pegos", "Item na mão"};
    public static final String[] COLOR_NAMES = {"Azul", "Rosa", "Verde", "Roxo", "Laranja", "Vermelho", "Branco"};
    static final int[] COLORS = {0xFF8AB4FF, 0xFFFF8AD0, 0xFF7CF29A, 0xFFB794FF, 0xFFFFA45C, 0xFFFF5C74, 0xFFFFFFFF};

    public static class Box {
        public int x, y;
        public boolean on = true, vertical = false, extra = true;
        public float scale = 1;
        Box(int x, int y) { this.x = x; this.y = y; }
    }

    public Box[] boxes = {new Box(8, 8), new Box(90, 8), new Box(90, 28), new Box(90, 48), new Box(90, 68),
            new Box(90, 88), new Box(90, 108), new Box(90, 128), new Box(8, 108), new Box(8, 160), new Box(200, 8)};
    public boolean hotbar = true, health = true;
    public int color = 0, style = 0, opacity = 56, outline = 1;
    public boolean glow = true;

    public static Config INSTANCE = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sedahud2.json");

    void apply() {
        Draw.ACCENT = COLORS[Math.floorMod(color, COLORS.length)];
        Draw.BG = (style == 2 ? 0 : opacity * 255 / 100) << 24 | 0x101018;
    }

    static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null && c.boxes != null) {
                    Box[] all = INSTANCE.boxes.clone();
                    System.arraycopy(c.boxes, 0, all, 0, Math.min(all.length, c.boxes.length));
                    c.boxes = all;
                    INSTANCE = c;
                }
            }
        } catch (Exception e) {
            System.err.println("[SedaHud] config: " + e);
        }
        INSTANCE.apply();
    }

    static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(INSTANCE));
        } catch (Exception e) {
            System.err.println("[SedaHud] config: " + e);
        }
    }
}
