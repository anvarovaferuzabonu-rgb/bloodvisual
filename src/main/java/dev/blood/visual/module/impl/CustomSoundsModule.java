package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Звуки при ударе и при крите (ванильные звуки игры: колокольчик, бульк, звон и т.д.). */
public final class CustomSoundsModule extends Module {
    private static final String[] HIT_IDS = {
        null, "block.bell.use", "block.bubble_column.bubble_pop", "block.note_block.chime", "block.note_block.pling",
        "entity.experience_orb.pickup", "block.glass.break"
    };
    private static final String[] CRIT_IDS = {
        "entity.player.attack.crit", "entity.player.levelup", "block.anvil.land", "item.trident.hit",
        "block.beacon.activate", "entity.lightning_bolt.impact"
    };

    public final ModeSetting hit = add(new ModeSetting("Hit sound", "Off", "Bell", "Bubble", "Chime", "Pling", "XP Orb", "Glass"));
    public final ModeSetting crit = add(new ModeSetting("Crit sound", "Vanilla Crit", "Level Up", "Anvil", "Trident", "Beacon", "Thunder"));
    public final NumberSetting volume = add(new NumberSetting("Volume", 1.0, 0.1, 2.0, 0.1));
    public final NumberSetting pitch = add(new NumberSetting("Pitch", 1.0, 0.5, 2.0, 0.05));

    private final Random rnd = new Random();

    public CustomSoundsModule() {
        super("Custom Sounds", "Bell, bubble and other sounds on hit and crit.", Category.UTILITIES, false);
    }

    private void play(String id, float pitchMul) {
        SoundEvent ev = SoundEvent.of(Identifier.ofVanilla(id));
        float p = pitch.f() * pitchMul * (0.92f + rnd.nextFloat() * 0.16f);
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(ev, p, volume.f()));
    }

    @Override
    public void onAttack(Entity target) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || !(target instanceof LivingEntity)) return;
        boolean isCrit = p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater()
            && !p.hasStatusEffect(StatusEffects.BLINDNESS) && !p.hasVehicle();
        if (hit.index() != 0) play(HIT_IDS[hit.index()], 1f);
        if (isCrit) play(CRIT_IDS[crit.index()], 1.1f);
    }
}
