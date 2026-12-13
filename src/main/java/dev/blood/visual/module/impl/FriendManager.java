package dev.blood.visual.social;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.blood.visual.config.ConfigManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Список друзей (по нику, без учёта регистра). Хранится в config/bloodvisual/friends.json. */
public final class FriendManager {
    private static final Gson GSON = new Gson();
    private static final Set<String> FRIENDS = new LinkedHashSet<>();
    private static boolean loaded;

    private FriendManager() {}

    private static Path file() { return ConfigManager.dir().resolve("friends.json"); }

    private static void ensure() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(file())) {
                List<String> l = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), new TypeToken<List<String>>() {}.getType());
                if (l != null) for (String s : l) FRIENDS.add(s.toLowerCase(Locale.ROOT));
            }
        } catch (Exception ignored) { }
    }

    private static void save() {
        try { Files.writeString(file(), GSON.toJson(new ArrayList<>(FRIENDS)), StandardCharsets.UTF_8); } catch (IOException ignored) { }
    }

    public static boolean isFriend(String name) {
        ensure();
        return name != null && FRIENDS.contains(name.toLowerCase(Locale.ROOT));
    }

    public static boolean isFriendEntity(Entity e) {
        return e instanceof PlayerEntity p && isFriend(p.getName().getString());
    }

    public static boolean add(String name) {
        ensure();
        boolean r = FRIENDS.add(name.toLowerCase(Locale.ROOT));
        if (r) save();
        return r;
    }

    public static boolean remove(String name) {
        ensure();
        boolean r = FRIENDS.remove(name.toLowerCase(Locale.ROOT));
        if (r) save();
        return r;
    }

    public static void clear() { ensure(); FRIENDS.clear(); save(); }

    public static List<String> list() { ensure(); return new ArrayList<>(FRIENDS); }
}
