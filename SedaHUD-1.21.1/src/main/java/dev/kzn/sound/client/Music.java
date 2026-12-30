package dev.kzn.sound.client;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Lê a música do Windows (Spotify / YouTube Music) e busca letra sincronizada no LRCLIB. */
public class Music {
    public record Line(long ms, String text) { }

    public static volatile String title = "", artist = "", status = "Nenhuma música";
    public static volatile long duration;
    public static volatile boolean playing;
    public static volatile List<Line> lyrics = List.of();
    private static volatile long position, stamp;
    private static Process watcher;
    private static Path script;
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)](.*)");

    public static long position() {
        long p = position + (playing ? System.currentTimeMillis() - stamp : 0);
        return duration > 0 ? Math.min(p, duration) : p;
    }

    public static synchronized void start() {
        stop();
        if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            status = "Integração de música só no Windows";
            return;
        }
        try (InputStream in = Music.class.getResourceAsStream("/kznsound-media.ps1")) {
            script = FabricLoader.getInstance().getConfigDir().resolve("kznsound-media.ps1");
            Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            Process p = run("watch");
            watcher = p;
            Thread t = new Thread(() -> read(p), "kznsound-music");
            t.setDaemon(true);
            t.start();
        } catch (IOException e) {
            status = "Falha ao iniciar o PowerShell";
        }
    }

    public static synchronized void stop() {
        if (watcher != null) watcher.destroy();
        watcher = null;
    }

    private static Process run(String action) throws IOException {
        return new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                script.toString(), action, String.valueOf(Config.I.source),
                String.valueOf(ProcessHandle.current().pid()))
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
    }

    public static void command(String action) {
        if (script == null) return;
        try { run(action); } catch (IOException ignored) { }
    }

    private static void read(Process p) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split("\t", -1);
                if (f.length < 5) { title = ""; playing = false; status = "Nenhuma música"; continue; }
                String newArtist = f[1].replace(" - Topic", "");
                boolean changed = !f[0].equals(title) || !newArtist.equals(artist);
                title = f[0];
                artist = newArtist;
                position = Long.parseLong(f[2]);
                duration = Long.parseLong(f[3]);
                playing = f[4].equals("1");
                stamp = System.currentTimeMillis();
                if (changed) {
                    lyrics = List.of();
                    if (Config.I.randomSky) Config.I.skyIndex = new Random().nextInt(SkyDraw.NAMES.length);
                    fetch(title, artist);
                }
            }
        } catch (Exception ignored) { }
    }

    private static void fetch(String t, String a) {
        status = "Buscando letra...";
        String url = "https://lrclib.net/api/search?track_name=" + URLEncoder.encode(t, StandardCharsets.UTF_8)
                + "&artist_name=" + URLEncoder.encode(a, StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "KznSound/1.0").build();
        HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept(res -> {
            if (!t.equals(title)) return;
            for (JsonElement el : JsonParser.parseString(res.body()).getAsJsonArray()) {
                JsonElement synced = el.getAsJsonObject().get("syncedLyrics");
                if (synced == null || synced.isJsonNull()) continue;
                List<Line> out = new ArrayList<>();
                for (String s : synced.getAsString().split("\n")) {
                    Matcher m = LRC.matcher(s.trim());
                    if (m.matches()) out.add(new Line(Long.parseLong(m.group(1)) * 60000
                            + (long) (Double.parseDouble(m.group(2)) * 1000), m.group(3).trim()));
                }
                lyrics = out;
                status = "Letra sincronizada";
                return;
            }
            status = "Sem letra sincronizada";
        }).exceptionally(e -> { status = "Erro ao buscar letra"; return null; });
    }

    public static int currentLine() {
        long now = position() + Config.I.offsetMs;
        int i = -1;
        for (Line l : lyrics) { if (l.ms() > now) break; i++; }
        return i;
    }
}
