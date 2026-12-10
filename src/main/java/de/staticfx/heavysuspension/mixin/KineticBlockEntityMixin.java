package de.staticfx.heavysuspension.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;
import de.staticfx.heavysuspension.HeavySuspension;
import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import de.staticfx.heavysuspension.content.SuspensionGoggles;
import de.staticfx.heavysuspension.wheel.DriveStress;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticBlockEntityMixin {
    @ModifyVariable(method = "calculateStressApplied", at = @At("STORE"))
    private float heavysuspension$scaleDriveStress(float impact) {
        return (Object) this instanceof HeavyWheelHolder holder ? impact * holder.heavysuspension$wheel().stress().stressFactor() : impact;
    }

    @Inject(method = "addToGoggleTooltip", at = @At("RETURN"), cancellable = true)
    private void heavysuspension$showSuspension(List<Component> tooltip, boolean isPlayerSneaking, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof HeavyWheelHolder holder) {
            SuspensionGoggles.add(tooltip, holder.heavysuspension$wheel(), (KineticBlockEntity) (Object) this);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "addStressImpactStats", at = @At("TAIL"))
    private void heavysuspension$showStressRange(List<Component> tooltip, float stressAtBase, CallbackInfo ci) {
        if (!((Object) this instanceof HeavyWheelHolder holder)) {
            return;
        }

        DriveStress stress = holder.heavysuspension$wheel().stress();
        float speed = Math.abs(((KineticBlockEntity) (Object) this).getTheoreticalSpeed());
        float current = stressAtBase * speed;
        float lowest = HeavySuspensionConfig.adaptiveStress() ? current / stress.stressFactor() : current;
        float highest = HeavySuspensionConfig.adaptiveStress() ? lowest * stress.fullStressFactor() : current;
        heavysuspension$stressLine(tooltip, "goggles.min_stress", lowest);
        heavysuspension$stressLine(tooltip, "goggles.max_stress", highest);
    }

    @Unique
    private static void heavysuspension$stressLine(List<Component> tooltip, String key, float stress) {
        new LangBuilder(HeavySuspension.MOD_ID)
                .translate(key)
                .style(ChatFormatting.GRAY)
                .space()
                .add(CreateLang.number(stress).translate("generic.unit.stress").style(ChatFormatting.AQUA))
                .forGoggles(tooltip, 1);
    }
}
