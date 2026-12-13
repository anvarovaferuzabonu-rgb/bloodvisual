package dev.blood.visual.emote;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Эмоции: поза накладывается на части модели игрока ПОВЕРХ ванильной позы и плавно смешивается
 * (вход ~0.3 с, выход ~0.2 с). Другие игроки эмоции не видят.
 */
public final class EmoteManager {
        public static boolean renderingLocal;
    public static final String[] NAMES = {"Wave", "Sit", "Kneel", "Floss", "Disco", "Happy Jump", "Spin", "Clap", "T-Pose", "Dab", "Salute"};

    public static float speed = 1f;

    private static int current = -1;
    private static long startNs, stopNs;
    private static boolean stopping, changedPerspective;
    private static Perspective prevPerspective;
    private static final Map<Object, float[]> ORIG = new IdentityHashMap<>();
    private static final Map<Object, Long> LAST = new IdentityHashMap<>();
    private static final int N = 7; // head, body, rightArm, leftArm, rightLeg, leftLeg, root

    private EmoteManager() {}

    /** Эмоция запущена и не останавливается. */
    public static boolean isActive() { return current >= 0 && !stopping; }
    /** Эмоция ещё влияет на модель (включая плавный выход). */
    public static boolean isRunning() { return current >= 0; }
    public static int current() { return stopping ? -1 : current; }

    public static void start(int index, boolean thirdPerson) {
        MinecraftClient mc = MinecraftClient.getInstance();
        current = index;
        stopping = false;
        startNs = System.nanoTime();
        if (thirdPerson && !changedPerspective) {
            prevPerspective = mc.options.getPerspective();
            if (prevPerspective.isFirstPerson()) {
                mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                changedPerspective = true;
            }
        }
    }

    public static void stop() {
        if (current >= 0 && !stopping) { stopping = true; stopNs = System.nanoTime(); }
    }

    private static void finish() {
        current = -1;
        stopping = false;
        if (changedPerspective && prevPerspective != null) {
            MinecraftClient.getInstance().options.setPerspective(prevPerspective);
        }
        changedPerspective = false;
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    private static float time() { return (System.nanoTime() - startNs) / 1_000_000_000f * speed; }

    private static ModelPart[] parts(BipedEntityModel<?> m, ModelPart root) {
        return new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg, root};
    }

    private static float[] snap(ModelPart[] ps) {
        float[] a = new float[N * 6];
        for (int i = 0; i < N; i++) {
            ModelPart p = ps[i];
            a[i * 6] = p.pitch; a[i * 6 + 1] = p.yaw; a[i * 6 + 2] = p.roll;
            a[i * 6 + 3] = p.pivotX; a[i * 6 + 4] = p.pivotY; a[i * 6 + 5] = p.pivotZ;
        }
        return a;
    }

    private static float lerp(float a, float b, float k) { return a + (b - a) * k; }

    /** Вызывается из миксинов после ванильной расстановки частей тела. local — модель твоего игрока. */
    public static void afterSetAngles(BipedEntityModel<?> m, boolean local) {
        ModelPart root = m.getRootPart();
        float[] orig = ORIG.get(m);
        boolean active = current >= 0 && local;
        if (!active) {
            if (orig != null) { root.pivotY = orig[0]; root.yaw = orig[1]; ORIG.remove(m); }
            return;
        }
        // два хука подряд в одном кадре — накладываем позу один раз
        long now = System.nanoTime();
        Long last = LAST.get(m);
        if (last != null && now - last < 300_000L) return;
        LAST.put(m, now);

        if (orig == null) { orig = new float[]{root.pivotY, root.yaw}; ORIG.put(m, orig); }
        float kIn = ease((now - startNs) / 1_000_000_000f / 0.30f);
        float k = kIn;
        if (stopping) {
            float out = (now - stopNs) / 1_000_000_000f / 0.22f;
            k = Math.min(kIn, 1f - ease(out));
            if (out >= 1f) { // плавный выход закончен
                root.pivotY = orig[0]; root.yaw = orig[1]; ORIG.remove(m);
                finish();
                return;
            }
        }

        ModelPart[] ps = parts(m, root);
        float[] vanilla = snap(ps);
        pose(m, root, orig, time(), current);
        for (int i = 0; i < N; i++) {
            ModelPart p = ps[i];
            p.pitch = lerp(vanilla[i * 6], p.pitch, k);
            p.yaw = lerp(vanilla[i * 6 + 1], p.yaw, k);
            p.roll = lerp(vanilla[i * 6 + 2], p.roll, k);
            p.pivotX = lerp(vanilla[i * 6 + 3], p.pivotX, k);
            p.pivotY = lerp(vanilla[i * 6 + 4], p.pivotY, k);
            p.pivotZ = lerp(vanilla[i * 6 + 5], p.pivotZ, k);
        }
    }

    private static void set(ModelPart p, float pitch, float yaw, float roll) {
        p.pitch = pitch; p.yaw = yaw; p.roll = roll;
    }

    private static void pose(BipedEntityModel<?> m, ModelPart root, float[] o, float t, int id) {
        float s;
        switch (id) {
            case 0 -> { // приветствие
                set(m.rightArm, 0f, 0f, 2.5f + (float) Math.sin(t * 9f) * 0.4f);
                set(m.leftArm, 0f, 0f, -0.08f);
                set(m.head, 0.05f, (float) Math.sin(t * 2f) * 0.08f, 0f);
            }
            case 1 -> { // сесть
                root.pivotY = o[0] + 11f;
                set(m.rightLeg, -1.5708f, -0.18f, 0f);
                set(m.leftLeg, -1.5708f, 0.18f, 0f);
                set(m.rightArm, -0.6f, -0.25f, 0.2f);
                set(m.leftArm, -0.6f, 0.25f, -0.2f);
                set(m.body, 0f, 0f, 0f);
            }
            case 2 -> { // на колено
                root.pivotY = o[0] + 7f;
                set(m.rightLeg, -1.2f, -0.08f, 0f);
                set(m.leftLeg, 1.2f, 0.05f, 0f);
                set(m.rightArm, -0.9f, -0.2f, 0.1f);
                set(m.leftArm, -0.2f, 0f, -0.1f);
                set(m.body, 0.12f, 0f, 0f);
                m.head.pitch = 0.25f;
            }
            case 3 -> { // флосс
                s = (float) Math.sin(t * 10f);
                set(m.rightArm, -0.15f, 0f, 0.12f + s * 0.95f);
                set(m.leftArm, -0.15f, 0f, -0.12f + s * 0.95f);
                set(m.rightLeg, 0f, 0f, -s * 0.14f);
                set(m.leftLeg, 0f, 0f, -s * 0.14f);
                set(m.body, 0f, 0f, -s * 0.18f);
                root.pivotY = o[0] - (float) Math.abs(Math.sin(t * 10f)) * 0.8f;
            }
            case 4 -> { // диско
                float k = 0.5f + 0.5f * (float) Math.sin(t * 6f);
                set(m.rightArm, 0f, 0f, 0.1f + 2.8f * k);
                set(m.leftArm, 0f, 0f, -(0.1f + 2.8f * (1f - k)));
                set(m.body, 0f, 0f, (k - 0.5f) * 0.3f);
                set(m.rightLeg, 0f, 0f, -(k - 0.5f) * 0.25f);
                set(m.leftLeg, 0f, 0f, -(k - 0.5f) * 0.25f);
                root.pivotY = o[0] - (float) Math.abs(Math.sin(t * 6f)) * 1.2f;
            }
            case 5 -> { // прыжки радости
                root.pivotY = o[0] - (float) Math.abs(Math.sin(t * 7f)) * 5f;
                set(m.rightArm, 0f, 0f, 2.7f + (float) Math.sin(t * 14f) * 0.15f);
                set(m.leftArm, 0f, 0f, -2.7f - (float) Math.sin(t * 14f) * 0.15f);
                set(m.rightLeg, 0f, 0f, 0.18f);
                set(m.leftLeg, 0f, 0f, -0.18f);
            }
            case 6 -> { // волчок
                root.yaw = o[1] + t * 9f;
                set(m.rightArm, 0f, 0f, 1.45f);
                set(m.leftArm, 0f, 0f, -1.45f);
            }
            case 7 -> { // хлопки
                float k = 0.5f + 0.5f * (float) Math.sin(t * 14f);
                set(m.rightArm, -1.45f, -0.1f - 0.45f * k, 0f);
                set(m.leftArm, -1.45f, 0.1f + 0.45f * k, 0f);
            }
            case 8 -> { // т-поза
                set(m.rightArm, 0f, 0f, 1.5708f);
                set(m.leftArm, 0f, 0f, -1.5708f);
            }
            case 9 -> { // дэб
                set(m.head, 0.65f, 0.55f, 0f);
                set(m.leftArm, -1.45f, 0.75f, 0f);
                set(m.rightArm, 0f, 0f, 2.35f);
                set(m.body, 0f, -0.12f, 0f);
            }
            default -> { // салют
                set(m.rightArm, -2.7f, 0.3f, 0.1f);
                set(m.leftArm, 0f, 0f, -0.08f);
                set(m.head, 0f, 0f, 0f);
            }
        }
    }
}
