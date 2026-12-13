package dev.blood.visual.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface MinecraftClientAccessor {
    @Accessor("itemUseCooldown")
    void bloodvisual$setItemUseCooldown(int value);

    /** Подмена сессии (ник) для Alt Manager. */
    @Mutable
    @Accessor("session")
    void bloodvisual$setSession(Session session);
}
