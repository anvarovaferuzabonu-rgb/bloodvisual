package dev.blood.visual.social;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.blood.visual.config.ConfigManager;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** GPS-метки. Хранятся отдельно для каждого сервера (и для одиночной игры) в config/bloodvisual/gps.json. */
public final class GpsManager {
    public static final class Point {
        public String name;
        public int x, y, z;
        public String dim;

        public Point() {}
        public Point(String name, int x, int y, int z, String dim) {
            this.name = name; this.x = x; this.y = y; this.z = z; this.dim = dim;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, List<Point>> data = new HashMap<>();
    private static boolean loaded;

    private GpsManager() {}

    private static Path file() { return ConfigManager.dir().resolve("gps.json"); }

    private static void ensure() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(file())) {
                Map<String, List<Point>> m = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8),
                    new TypeToken<Map<String, List<Point>>>() {}.getType());
                if (m != null) data = m;
            }
        } catch (Exception ignored) { }
    }

    private static void save() {
        try { Files.writeString(file(), GSON.toJson(data), StandardCharsets.UTF_8); } catch (IOException ignored) { }
    }

    private static String serverKey() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "singleplayer";
    }

    public static String currentDim() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world == null ? "" : mc.world.getRegistryKey().getValue().toString();
    }

    private static List<Point> all() {
        ensure();
        return data.computeIfAbsent(serverKey(), k -> new ArrayList<>());
    }

    /** Все метки этого сервера (любое измерение). */
    public static List<Point> allPoints() { return new ArrayList<>(all()); }

    /** Метки текущего измерения. */
    public static List<Point> here() {
        String dim = currentDim();
        List<Point> out = new ArrayList<>();
        for (Point p : all()) if (dim.equals(p.dim)) out.add(p);
        return out;
    }

    /** Добавляет метку; метка с таким же именем заменяется. */
    public static void add(Point p) {
        List<Point> l = all();
        l.removeIf(o -> o.name.equalsIgnoreCase(p.name));
        l.add(p);
        save();
    }

    /** Удаляет по имени или по номеру (с 1) в списке allPoints(). */
    public static Point remove(String nameOrIndex) {
        List<Point> l = all();
        Point target = null;
        try {
            int i = Integer.parseInt(nameOrIndex) - 1;
            if (i >= 0 && i < l.size()) target = l.get(i);
        } catch (NumberFormatException ignored) { }
        if (target == null) for (Point p : l) if (p.name.equalsIgnoreCase(nameOrIndex)) { target = p; break; }
        if (target != null) { l.remove(target); save(); }
        return target;
    }

    public static void remove(Point p) { all().remove(p); save(); }

    public static void clear() { all().clear(); save(); }
}
