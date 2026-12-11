package dev.blood.visual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.Setting;
import dev.blood.visual.module.setting.TextSetting;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Lang;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Конфиги: .minecraft/config/bloodvisual/<имя>.json (модули, настройки, тема, язык). */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    public static Path dir() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("bloodvisual");
        try { Files.createDirectories(p); } catch (IOException ignored) { }
        return p;
    }

    public static String sanitize(String name) {
        return name == null ? "" : name.replaceAll("[^a-zA-Z0-9_\\-а-яА-ЯёЁ ]", "").trim();
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir())) {
            s.filter(f -> f.getFileName().toString().endsWith(".json"))
             .forEach(f -> {
                 String n = f.getFileName().toString();
                 out.add(n.substring(0, n.length() - 5));
             });
        } catch (IOException ignored) { }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static boolean exists(String name) {
        return Files.exists(dir().resolve(sanitize(name) + ".json"));
    }

    public static boolean save(String name) {
        name = sanitize(name);
        if (name.isEmpty()) return false;
        JsonObject root = new JsonObject();
        root.addProperty("lang", Lang.ru ? "ru" : "en");
        JsonObject theme = new JsonObject();
        theme.addProperty("hue", Theme.hue);
        theme.addProperty("sat", Theme.sat);
        theme.addProperty("bri", Theme.bri);
        theme.addProperty("shift", Theme.shift);
        root.add("theme", theme);

        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.INSTANCE.modules) {
            JsonObject mo = new JsonObject();
            mo.addProperty("enabled", m.isEnabled());
            JsonObject so = new JsonObject();
            for (Setting<?> s : m.settings) {
                if (s instanceof BoolSetting b) so.addProperty(s.name, b.get());
                else if (s instanceof NumberSetting n) so.addProperty(s.name, n.get());
                else if (s instanceof ModeSetting ms) so.addProperty(s.name, ms.index());
                else if (s instanceof TextSetting t) so.addProperty(s.name, t.get());
            }
            mo.add("settings", so);
            mods.add(m.name, mo);
        }
        root.add("modules", mods);
        try {
            Files.writeString(dir().resolve(name + ".json"), GSON.toJson(root), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean load(String name) {
        name = sanitize(name);
        Path f = dir().resolve(name + ".json");
        if (name.isEmpty() || !Files.exists(f)) return false;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("lang")) Lang.ru = "ru".equals(root.get("lang").getAsString());
            if (root.has("theme")) {
                JsonObject t = root.getAsJsonObject("theme");
                if (t.has("hue")) Theme.hue = t.get("hue").getAsFloat();
                if (t.has("sat")) Theme.sat = t.get("sat").getAsFloat();
                if (t.has("bri")) Theme.bri = t.get("bri").getAsFloat();
                if (t.has("shift")) Theme.shift = t.get("shift").getAsFloat();
            }
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : ModuleManager.INSTANCE.modules) {
                if (!mods.has(m.name)) continue;
                JsonObject mo = mods.getAsJsonObject(m.name);
                if (mo.has("settings")) {
                    JsonObject so = mo.getAsJsonObject("settings");
                    for (Setting<?> s : m.settings) {
                        if (!so.has(s.name)) continue;
                        JsonElement e = so.get(s.name);
                        try {
                            if (s instanceof BoolSetting b) { if (b.get() != e.getAsBoolean()) b.toggle(); }
                            else if (s instanceof NumberSetting n) n.set(Math.max(n.min, Math.min(n.max, e.getAsDouble())));
                            else if (s instanceof ModeSetting ms) { int i = e.getAsInt(); if (i >= 0 && i < ms.modes.length) ms.set(i); }
                            else if (s instanceof TextSetting t) t.set(e.getAsString());
                        } catch (RuntimeException ignored) { }
                    }
                }
                if (mo.has("enabled")) m.setEnabled(mo.get("enabled").getAsBoolean());
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean delete(String name) {
        try {
            return Files.deleteIfExists(dir().resolve(sanitize(name) + ".json"));
        } catch (IOException e) {
            return false;
        }
    }
}
