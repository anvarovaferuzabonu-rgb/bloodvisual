package dev.blood.visual.mixin;

import dev.blood.visual.emote.EmoteManager;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin {

    /** Запасной хук для эмоций + копирование позы на слой одежды (рукава, штаны, куртка, шляпа). */
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"), require = 0)
    private void bloodvisual$emotePlayer(PlayerEntityRenderState state, CallbackInfo ci) {
        HookStatus.emotePlayer = true;
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean local = mc.player != null && state.id == mc.player.getId();
        PlayerEntityModel m = (PlayerEntityModel) (Object) this;
        EmoteManager.afterSetAngles(m, local);
        if (local && EmoteManager.isRunning()) {
            m.leftSleeve.copyTransform(m.leftArm);
            m.rightSleeve.copyTransform(m.rightArm);
            m.leftPants.copyTransform(m.leftLeg);
            m.rightPants.copyTransform(m.rightLeg);
            m.jacket.copyTransform(m.body);
            m.hat.copyTransform(m.head);
        }
    }
}
