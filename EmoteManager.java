package dev.blood.visual.emote;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;

import java.util.IdentityHashMap;
import java.util.Map;

/** Эмоции: ставят позу частям модели игрока (только для тебя, другие игроки их не видят). */
public final class EmoteManager {
    public static final String[] NAMES = {"Wave", "Sit", "Kneel", "Floss", "Disco", "Happy Jump", "Spin", "Clap", "T-Pose"};

    public static volatile boolean renderingLocal;
    public static float speed = 1f;

    private static int current = -1;
    private static long startNs;
    private static boolean changedPerspective;
    private static Perspective prevPerspective;
    private static final Map<Object, float[]> ORIG = new IdentityHashMap<>();

    private EmoteManager() {}

    public static boolean isActive() { return current >= 0; }
    public static int current() { return current; }

    public static void start(int index, boolean thirdPerson) {
        MinecraftClient mc = MinecraftClient.getInstance();
        current = index;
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
        current = -1;
        if (changedPerspective && prevPerspective != null) {
            MinecraftClient.getInstance().options.setPerspective(prevPerspective);
        }
        changedPerspective = false;
    }

    private static float time() { return (System.nanoTime() - startNs) / 1_000_000_000f * speed; }

    /** Вызывается из BipedEntityModelMixin после ванильной расстановки частей. */
    public static void afterSetAngles(BipedEntityModel<?> m, boolean local) {
        ModelPart root = m.getRootPart();
        float[] orig = ORIG.get(m);
        boolean active = current >= 0 && local;
        if (!active) {
            if (orig != null) { root.pivotY = orig[0]; root.yaw = orig[1]; ORIG.remove(m); }
            return;
        }
        if (orig == null) ORIG.put(m, new float[]{root.pivotY, root.yaw});
        float[] o = ORIG.get(m);
        root.pivotY = o[0];
        root.yaw = o[1];
        pose(m, root, o, time(), current);
    }

    private static void pose(BipedEntityModel<?> m, ModelPart root, float[] o, float t, int id) {
        float pi = (float) Math.PI;
        switch (id) {
            case 0 -> { // приветствие
                m.rightArm.pitch = 0f; m.rightArm.yaw = 0f;
                m.rightArm.roll = 2.45f + (float) Math.sin(t * 9f) * 0.35f;
            }
            case 1 -> { // сесть
                root.pivotY = o[0] + 11f;
                m.rightLeg.pitch = -1.5708f; m.leftLeg.pitch = -1.5708f;
                m.rightLeg.yaw = -0.18f; m.leftLeg.yaw = 0.18f;
                m.rightArm.pitch = -0.7f; m.leftArm.pitch = -0.7f;
                m.rightArm.yaw = -0.25f; m.leftArm.yaw = 0.25f;
            }
            case 2 -> { // на колени
                root.pivotY = o[0] + 6f;
                m.rightLeg.pitch = -1.45f; m.leftLeg.pitch = 0.95f;
                m.rightArm.pitch = -0.6f; m.leftArm.pitch = -0.3f;
                m.head.pitch += 0.2f;
            }
            case 3 -> { // флосс
                float s = (float) Math.sin(t * 10f);
                m.rightArm.pitch = -0.15f; m.leftArm.pitch = -0.15f;
                m.rightArm.roll = 0.12f + s * 0.95f;
                m.leftArm.roll = -0.12f + s * 0.95f;
                m.rightLeg.roll = -s * 0.14f; m.leftLeg.roll = -s * 0.14f;
                m.body.roll = -s * 0.18f;
                root.pivotY = o[0] + (float) Math.abs(Math.sin(t * 10f)) * -0.8f;
            }
            case 4 -> { // диско
                float k = 0.5f + 0.5f * (float) Math.sin(t * 6f);
                m.rightArm.roll = 0.1f + 2.8f * k;
                m.leftArm.roll = -(0.1f + 2.8f * (1f - k));
                m.body.roll = (k - 0.5f) * 0.3f;
                m.rightLeg.roll = -(k - 0.5f) * 0.25f;
                m.leftLeg.roll = -(k - 0.5f) * 0.25f;
                root.pivotY = o[0] + (float) Math.abs(Math.sin(t * 6f)) * -1.2f;
            }
            case 5 -> { // прыжки радости
                root.pivotY = o[0] - (float) Math.abs(Math.sin(t * 7f)) * 5f;
                m.rightArm.roll = 2.7f + (float) Math.sin(t * 14f) * 0.15f;
                m.leftArm.roll = -2.7f - (float) Math.sin(t * 14f) * 0.15f;
                m.rightLeg.roll = 0.18f; m.leftLeg.roll = -0.18f;
            }
            case 6 -> { // волчок
                root.yaw = o[1] + t * 9f;
                m.rightArm.roll = 1.45f; m.leftArm.roll = -1.45f;
            }
            case 7 -> { // хлопки
                float k = 0.5f + 0.5f * (float) Math.sin(t * 14f);
                m.rightArm.pitch = -1.45f; m.leftArm.pitch = -1.45f;
                m.rightArm.yaw = -0.1f - 0.45f * k;
                m.leftArm.yaw = 0.1f + 0.45f * k;
            }
            default -> { // т-поза
                m.rightArm.roll = pi / 2f; m.leftArm.roll = -pi / 2f;
            }
        }
    }
}
