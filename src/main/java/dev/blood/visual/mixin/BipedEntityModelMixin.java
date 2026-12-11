package dev.blood.visual.mixin;

import dev.blood.visual.emote.EmoteManager;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {

    /** После ванильной расстановки частей тела накладываем позу эмоции (только для тебя). */
    @Inject(method = "setAngles", at = @At("TAIL"), require = 0)
    private void bloodvisual$emote(CallbackInfo ci) {
        EmoteManager.afterSetAngles((BipedEntityModel<?>) (Object) this);
    }
}
