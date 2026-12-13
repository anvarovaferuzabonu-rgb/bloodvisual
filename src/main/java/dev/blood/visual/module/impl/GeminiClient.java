package dev.blood.visual.ai;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blood.visual.config.ConfigManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Чат с Gemini прямо из игры. Нужен твой бесплатный API-ключ (Google AI Studio).
 * Ключ хранится только локально в config/bloodvisual/gemini.json и НЕ попадает в общие конфиги.
 */
public final class GeminiClient {
    public record Msg(boolean user, String text, boolean error) {}

    public static final List<Msg> chat = Collections.synchronizedList(new ArrayList<>());
    public static volatile boolean busy;
    public static volatile String key = "";
    public static volatile String model = "gemini-3.5-flash";

    private static final String[] FALLBACK = {"gemini-3.5-flash", "gemini-3-flash-preview", "gemini-2.5-flash"};
    private static final String SYSTEM = "Ты помощник внутри Minecraft-клиента Blood Visual. Отвечай коротко (до 600 символов), "
        + "дружелюбно и на языке вопроса, без markdown-разметки и без списков со звёздочками.";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final Gson GSON = new Gson();
    private static boolean loaded;

    private GeminiClient() {}

    private static Path file() { return ConfigManager.dir().resolve("gemini.json"); }

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(file())) {
                JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("key")) key = o.get("key").getAsString();
                if (o.has("model") && !o.get("model").getAsString().isBlank()) model = o.get("model").getAsString();
            }
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("key", key);
            o.addProperty("model", model);
            Files.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception ignored) { }
    }

    public static boolean hasKey() { ensureLoaded(); return !key.isBlank(); }

    public static void clearChat() { chat.clear(); }

    /** Задаёт вопрос асинхронно. Ответ добавляется в chat; done вызывается из фонового потока. */
    public static void ask(String prompt, Consumer<String> done) {
        ensureLoaded();
        if (key.isBlank() || busy) return;
        chat.add(new Msg(true, prompt, false));
        busy = true;
        JsonObject body = buildBody();
        CompletableFuture.runAsync(() -> {
            String answer;
            boolean error = false;
            try {
                answer = request(body);
            } catch (Exception e) {
                answer = "Ошибка сети: " + e.getMessage();
                error = true;
            }
            if (answer.startsWith("\u26A0")) error = true;
            answer = clean(answer);
            chat.add(new Msg(false, answer, error));
            busy = false;
            if (done != null) done.accept(answer);
        });
    }

    private static JsonObject buildBody() {
        JsonObject root = new JsonObject();
        JsonArray contents = new JsonArray();
        List<Msg> copy;
        synchronized (chat) { copy = new ArrayList<>(chat); }
        int from = Math.max(0, copy.size() - 12);
        for (int i = from; i < copy.size(); i++) {
            Msg m = copy.get(i);
            if (m.error()) continue;
            JsonObject c = new JsonObject();
            c.addProperty("role", m.user() ? "user" : "model");
            JsonArray parts = new JsonArray();
            JsonObject p = new JsonObject();
            p.addProperty("text", m.text());
            parts.add(p);
            c.add("parts", parts);
            contents.add(c);
        }
        root.add("contents", contents);
        JsonObject sys = new JsonObject();
        JsonArray sp = new JsonArray();
        JsonObject st = new JsonObject();
        st.addProperty("text", SYSTEM);
        sp.add(st);
        sys.add("parts", sp);
        root.add("systemInstruction", sys);
        JsonObject gen = new JsonObject();
        gen.addProperty("maxOutputTokens", 800);
        gen.addProperty("temperature", 0.7);
        root.add("generationConfig", gen);
        return root;
    }

    private static String request(JsonObject body) throws Exception {
        Set<String> models = new LinkedHashSet<>();
        models.add(model);
        for (String f : FALLBACK) models.add(f);
        String lastError = "\u26A0 Неизвестная ошибка";
        for (String mdl : models) {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + mdl + ":generateContent"))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", key)
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body), StandardCharsets.UTF_8))
                .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String text = resp.body();
            if (resp.statusCode() == 200) {
                if (!mdl.equals(model)) { model = mdl; save(); }
                return extract(text);
            }
            String msg = errorMessage(text);
            if (resp.statusCode() == 404 || (resp.statusCode() == 400 && msg.toLowerCase().contains("model"))) {
                lastError = "\u26A0 Модель " + mdl + " недоступна";
                continue; // пробуем следующую модель
            }
            if (resp.statusCode() == 400 && msg.toLowerCase().contains("api key")) return "\u26A0 Неверный API-ключ. Проверь ключ на странице Gemini.";
            if (resp.statusCode() == 401 || resp.statusCode() == 403) return "\u26A0 Ключ не подходит или доступ запрещён (" + resp.statusCode() + "). " + msg;
            if (resp.statusCode() == 429) return "\u26A0 Лимит запросов исчерпан, подожди немного (429).";
            return "\u26A0 Ошибка Gemini (" + resp.statusCode() + "): " + msg;
        }
        return lastError;
    }

    private static String errorMessage(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            if (o.has("error")) return o.getAsJsonObject("error").get("message").getAsString();
        } catch (Exception ignored) { }
        return body.length() > 160 ? body.substring(0, 160) : body;
    }

    private static String extract(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            if (!o.has("candidates") || o.getAsJsonArray("candidates").isEmpty()) return "\u26A0 Gemini не дал ответ (возможно, запрос заблокирован фильтром).";
            JsonObject cand = o.getAsJsonArray("candidates").get(0).getAsJsonObject();
            StringBuilder sb = new StringBuilder();
            if (cand.has("content")) {
                for (JsonElement p : cand.getAsJsonObject("content").getAsJsonArray("parts")) {
                    JsonObject po = p.getAsJsonObject();
                    if (po.has("text")) sb.append(po.get("text").getAsString());
                }
            }
            return sb.length() == 0 ? "\u26A0 Пустой ответ." : sb.toString();
        } catch (Exception e) {
            return "\u26A0 Не удалось разобрать ответ Gemini.";
        }
    }

    /** Убирает markdown, который шрифт Minecraft показывает некрасиво. */
    private static String clean(String s) {
        return s.replace("**", "").replace("__", "").replace("`", "")
            .replaceAll("(?m)^#+\\s*", "").replaceAll("(?m)^\\s*[*-]\\s+", "\u2022 ").trim();
    }
}
