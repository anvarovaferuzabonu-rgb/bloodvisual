package dev.blood.visual.mixin;

import dev.blood.visual.emote.EmoteManager;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {

    /** После ванильной расстановки частей тела накладываем позу эмоции — только на твоего игрока. */
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"), require = 0)
    private void bloodvisual$emote(BipedEntityRenderState state, CallbackInfo ci) {
        HookStatus.emoteBiped = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean local = mc.player != null && state instanceof PlayerEntityRenderState p && p.id == mc.player.getId();
        EmoteManager.afterSetAngles((BipedEntityModel<?>) (Object) this, local);
    }
}
