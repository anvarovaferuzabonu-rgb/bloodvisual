package dev.blood.visual.alt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blood.visual.config.ConfigManager;
import dev.blood.visual.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.util.Uuids;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Alt Manager: список офлайн-ников и быстрая смена ника в меню.
 * Это ОФЛАЙН-ники: они работают на серверах в offline-режиме (и в одиночной игре/по локальной сети).
 * Серверы с лицензионной проверкой такой ник не примут — там нужен твой настоящий аккаунт (кнопка «Оригинал»).
 */
public final class AltManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<String> ALTS = new ArrayList<>();
    private static boolean loaded;
    private static Session original;
    public static String last = "";
    public static boolean autoApply;

    private static final String[] A = {"Dark", "Blood", "Swift", "Night", "Red", "Ghost", "Iron", "Wild", "Silent", "Crimson"};
    private static final String[] N = {"Wolf", "Fox", "Raven", "Blade", "Hunter", "Shade", "Storm", "Viper", "Knight", "Drake"};

    private AltManager() {}

    private static Path file() { return ConfigManager.dir().resolve("alts.json"); }

    public static synchronized void ensure() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(file())) {
                JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("alts")) o.getAsJsonArray("alts").forEach(e -> ALTS.add(e.getAsString()));
                if (o.has("last")) last = o.get("last").getAsString();
                if (o.has("auto")) autoApply = o.get("auto").getAsBoolean();
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            JsonArray arr = new JsonArray();
            ALTS.forEach(arr::add);
            o.add("alts", arr);
            o.addProperty("last", last);
            o.addProperty("auto", autoApply);
            Files.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception ignored) { }
    }

    public static List<String> list() { ensure(); return new ArrayList<>(ALTS); }

    public static boolean valid(String name) { return name != null && name.matches("[A-Za-z0-9_]{3,16}"); }

    public static boolean add(String name) {
        ensure();
        if (!valid(name) || ALTS.stream().anyMatch(n -> n.equalsIgnoreCase(name))) return false;
        ALTS.add(name);
        save();
        return true;
    }

    public static void remove(String name) { ensure(); ALTS.remove(name); save(); }

    public static String random() {
        Random r = new Random();
        String base = A[r.nextInt(A.length)] + N[r.nextInt(N.length)] + r.nextInt(100);
        return base.length() > 16 ? base.substring(0, 16) : base;
    }

    public static String current() { return MinecraftClient.getInstance().getSession().getUsername(); }

    /** Применяет офлайн-ник (с офлайн-UUID, как у сервера в offline-режиме). */
    public static boolean apply(String name) {
        if (!valid(name)) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (original == null) original = mc.getSession();
        Session s = new Session(name, Uuids.getOfflinePlayerUuid(name), "0", Optional.empty(), Optional.empty(), Session.AccountType.byName("legacy"));
        ((MinecraftClientAccessor) mc).bloodvisual$setSession(s);
        last = name;
        ensure();
        save();
        return true;
    }

    /** Возвращает исходный аккаунт, с которым запущена игра. */
    public static boolean restoreOriginal() {
        if (original == null) return false;
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).bloodvisual$setSession(original);
        last = "";
        save();
        return true;
    }

    public static boolean hasOriginal() { return original != null; }
}
