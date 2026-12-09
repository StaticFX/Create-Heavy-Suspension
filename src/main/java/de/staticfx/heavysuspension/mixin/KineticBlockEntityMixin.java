package de.staticfx.heavysuspension.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticBlockEntityMixin {
    @ModifyVariable(method = "calculateStressApplied", at = @At("STORE"))
    private float heavysuspension$scaleDriveStress(float impact) {
        return (Object) this instanceof HeavyWheelHolder holder ? impact * holder.heavysuspension$wheel().stress().stressFactor() : impact;
    }
}
