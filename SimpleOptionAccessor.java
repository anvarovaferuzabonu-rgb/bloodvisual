package dev.blood.visual.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Даёт записать значение опции в обход проверки диапазона (нужно для Full Bright: gamma > 1). */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor<T> {
    @Accessor("value")
    void bloodvisual$setRawValue(T value);
}
