package dev.blood.visual.social;

import dev.blood.visual.config.ConfigManager;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.GpsModule;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Клиентские команды в чате с точкой: .gps, .friend, .cfg, .help. Сообщение на сервер не уходит. */
public final class ChatCommands {
    private static final String P = "§c[Blood Visual] §f";

    private ChatCommands() {}

    private static void out(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal(P + s), false);
    }

    private static void out(String ru, String en) { out(Lang.ru ? ru : en); }

    /** true — команда распознана и перехвачена (в чат сервера не отправляем). */
    public static boolean handle(String raw) {
        String msg = raw.trim();
        if (msg.length() < 2 || msg.charAt(0) != '.' || !Character.isLetter(msg.charAt(1))) return false;
        String[] t = msg.substring(1).split("\\s+");
        switch (t[0].toLowerCase(Locale.ROOT)) {
            case "gps" -> gps(t);
            case "friend", "friends", "f" -> friend(t);
            case "cfg", "config" -> cfg(t);
            case "ai", "gemini" -> ai(msg);
            case "help", "bv" -> help();
            default -> { return false; }
        }
        return true;
    }

    private static void help() {
        out("Команды:", "Commands:");
        out(".gps add [x] [y] z [имя] — метка (без цифр = твоя позиция)", ".gps add [x] [y] z [name] — waypoint (no numbers = your position)");
        out(".gps delete <имя|номер|all> | .gps list | .gps clear", ".gps delete <name|number|all> | .gps list | .gps clear");
        out(".friend add|remove|list|clear <ник>", ".friend add|remove|list|clear <name>");
        out(".ai <вопрос> — спросить Gemini (ключ: Right Shift → иконка Gemini)", ".ai <question> — ask Gemini (key: Right Shift → Gemini icon)");
        out(".cfg list | save <имя> | load <имя> | export <имя> | import [имя]", ".cfg list | save <name> | load <name> | export <name> | import [name]");
    }

    // ------------------------------------------------------------------ gemini
    private static void ai(String msg) {
        int sp = msg.indexOf(' ');
        String q = sp < 0 ? "" : msg.substring(sp + 1).trim();
        if (q.isEmpty()) { out("Напиши вопрос: .ai <вопрос>", "Write a question: .ai <question>"); return; }
        if (!dev.blood.visual.ai.GeminiClient.hasKey()) {
            out("Нет ключа Gemini. Вставь его: Right Shift → иконка Gemini (искра).", "No Gemini key. Paste it: Right Shift → Gemini (sparkle) icon.");
            return;
        }
        if (dev.blood.visual.ai.GeminiClient.busy) { out("Gemini ещё отвечает, подожди.", "Gemini is still answering, wait."); return; }
        out("Gemini думает...", "Gemini is thinking...");
        dev.blood.visual.ai.GeminiClient.ask(q, answer -> MinecraftClient.getInstance().execute(() -> {
            String rest = answer;
            while (!rest.isEmpty()) {
                int cut = Math.min(rest.length(), 200);
                if (cut < rest.length()) { int s = rest.lastIndexOf(' ', cut); if (s > 80) cut = s; }
                out("§b" + rest.substring(0, cut).trim());
                rest = rest.substring(cut).trim();
            }
        }));
    }

    // ------------------------------------------------------------------ gps
    private static void gps(String[] t) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (t.length < 2) { help(); return; }
        String sub = t[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add" -> {
                if (mc.player == null || mc.world == null) return;
                List<Integer> nums = new ArrayList<>();
                int i = 2;
                while (i < t.length && nums.size() < 3) {
                    Integer v = parseCoord(t[i], nums.size(), mc);
                    if (v == null) break;
                    nums.add(v);
                    i++;
                }
                StringBuilder nm = new StringBuilder();
                for (; i < t.length; i++) nm.append(nm.length() > 0 ? " " : "").append(t[i]);
                int x, y, z;
                if (nums.isEmpty()) { x = mc.player.getBlockX(); y = mc.player.getBlockY(); z = mc.player.getBlockZ(); }
                else if (nums.size() == 1) { out("Нужно 2 или 3 числа: x z  или  x y z", "Need 2 or 3 numbers: x z  or  x y z"); return; }
                else if (nums.size() == 2) { x = nums.get(0); z = nums.get(1); y = mc.player.getBlockY(); }
                else { x = nums.get(0); y = nums.get(1); z = nums.get(2); }
                String name = nm.length() > 0 ? nm.toString() : "GPS " + (GpsManager.allPoints().size() + 1);
                GpsManager.add(new GpsManager.Point(name, x, y, z, GpsManager.currentDim()));
                out("Метка §a" + name + "§f: " + x + " " + y + " " + z, "Waypoint §a" + name + "§f: " + x + " " + y + " " + z);
                if (!ModuleManager.INSTANCE.get(GpsModule.class).isEnabled()) {
                    out("Модуль GPS выключен — включи его в меню (Right Shift → Интерфейс).", "GPS module is off — enable it in the menu (Right Shift → HUD).");
                }
            }
            case "delete", "del", "remove", "rm" -> {
                if (t.length < 3) { out("Укажи имя или номер: .gps delete <имя|номер|all>", "Specify a name or number: .gps delete <name|number|all>"); return; }
                String arg = joinFrom(t, 2);
                if (arg.equalsIgnoreCase("all")) { GpsManager.clear(); out("Все метки удалены", "All waypoints deleted"); return; }
                GpsManager.Point p = GpsManager.remove(arg);
                if (p != null) out("Удалена метка §c" + p.name, "Deleted waypoint §c" + p.name);
                else out("Метка не найдена: " + arg, "Waypoint not found: " + arg);
            }
            case "list" -> {
                List<GpsManager.Point> l = GpsManager.allPoints();
                if (l.isEmpty()) { out("Меток нет", "No waypoints"); return; }
                for (int i = 0; i < l.size(); i++) {
                    GpsManager.Point p = l.get(i);
                    out((i + 1) + ". §a" + p.name + "§f  " + p.x + " " + p.y + " " + p.z + "  §7" + p.dim);
                }
            }
            case "clear" -> { GpsManager.clear(); out("Все метки удалены", "All waypoints deleted"); }
            default -> help();
        }
    }

    /** Число или «~» (текущая координата игрока). idx: 0=x, 1=y|z, 2=z. */
    private static Integer parseCoord(String s, int idx, MinecraftClient mc) {
        if (s.startsWith("~")) {
            int base = idx == 0 ? mc.player.getBlockX() : idx == 1 ? mc.player.getBlockY() : mc.player.getBlockZ();
            if (s.length() == 1) return base;
            try { return base + Integer.parseInt(s.substring(1)); } catch (NumberFormatException e) { return null; }
        }
        try { return (int) Math.floor(Double.parseDouble(s)); } catch (NumberFormatException e) { return null; }
    }

    private static String joinFrom(String[] t, int from) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < t.length; i++) sb.append(sb.length() > 0 ? " " : "").append(t[i]);
        return sb.toString();
    }

    // ------------------------------------------------------------------ friends
    private static void friend(String[] t) {
        if (t.length < 2) { help(); return; }
        String sub = t[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add" -> {
                if (t.length < 3) { out("Укажи ник: .friend add <ник>", "Specify a name: .friend add <name>"); return; }
                out(FriendManager.add(t[2]) ? "Друг добавлен: §a" + t[2] : "Уже в друзьях: " + t[2],
                    FriendManager.isFriend(t[2]) ? "Friend added: §a" + t[2] : "Could not add: " + t[2]);
            }
            case "remove", "del", "delete" -> {
                if (t.length < 3) { out("Укажи ник: .friend remove <ник>", "Specify a name: .friend remove <name>"); return; }
                out(FriendManager.remove(t[2]) ? "Друг удалён: §c" + t[2] : "Такого друга нет: " + t[2],
                    FriendManager.isFriend(t[2]) ? "Not removed: " + t[2] : "Friend removed: §c" + t[2]);
            }
            case "list" -> {
                List<String> l = FriendManager.list();
                out(l.isEmpty() ? "Друзей нет" : "Друзья: §a" + String.join("§f, §a", l), l.isEmpty() ? "No friends" : "Friends: §a" + String.join("§f, §a", l));
            }
            case "clear" -> { FriendManager.clear(); out("Список друзей очищен", "Friends cleared"); }
            default -> help();
        }
    }

    // ------------------------------------------------------------------ configs
    private static void cfg(String[] t) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (t.length < 2) { help(); return; }
        String sub = t[1].toLowerCase(Locale.ROOT);
        String arg = t.length > 2 ? joinFrom(t, 2) : "";
        switch (sub) {
            case "list" -> {
                List<String> l = ConfigManager.list();
                out(l.isEmpty() ? "Конфигов нет" : "Конфиги: §a" + String.join("§f, §a", l), l.isEmpty() ? "No configs" : "Configs: §a" + String.join("§f, §a", l));
            }
            case "save" -> {
                if (arg.isEmpty()) { out("Укажи имя: .cfg save <имя>", "Specify a name: .cfg save <name>"); return; }
                out(ConfigManager.save(arg) ? "Сохранено: §a" + arg : "Ошибка сохранения", ConfigManager.save(arg) ? "Saved: §a" + arg : "Save failed");
            }
            case "load" -> {
                if (arg.isEmpty()) { out("Укажи имя: .cfg load <имя>", "Specify a name: .cfg load <name>"); return; }
                boolean ok = ConfigManager.load(arg);
                out(ok ? "Загружено: §a" + arg : "Конфиг не найден: " + arg, ok ? "Loaded: §a" + arg : "Config not found: " + arg);
            }
            case "export" -> {
                if (arg.isEmpty()) { out("Укажи имя: .cfg export <имя>", "Specify a name: .cfg export <name>"); return; }
                String code = ConfigManager.exportCode(arg);
                if (code == null) { out("Конфиг не найден: " + arg, "Config not found: " + arg); return; }
                mc.keyboard.setClipboard(code);
                out("Код конфига скопирован в буфер обмена — отправь его другу.", "Config code copied to the clipboard — send it to a friend.");
            }
            case "import" -> {
                String saved = ConfigManager.importCode(mc.keyboard.getClipboard(), arg);
                out(saved != null ? "Импортировано как §a" + saved + "§f. Загрузи: .cfg load " + saved : "В буфере нет кода конфига Blood Visual.",
                    saved != null ? "Imported as §a" + saved + "§f. Load it: .cfg load " + saved : "No Blood Visual config code in the clipboard.");
            }
            default -> help();
        }
    }
}
