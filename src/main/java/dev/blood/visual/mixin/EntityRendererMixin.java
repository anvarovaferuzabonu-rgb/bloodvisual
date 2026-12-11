package dev.blood.visual.mixin;

import dev.blood.visual.emote.EmoteManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    /** Запоминаем, для кого сейчас обновляется состояние рендера: для тебя или для других. */
    @Inject(method = "getAndUpdateRenderState", at = @At("HEAD"), require = 0)
    private void bloodvisual$flag(Entity entity, float tickDelta, CallbackInfoReturnable<Object> cir) {
        EmoteManager.renderingLocal = entity == MinecraftClient.getInstance().player;
    }
}
