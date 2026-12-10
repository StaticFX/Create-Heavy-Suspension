package de.staticfx.heavysuspension.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import de.staticfx.heavysuspension.content.StiffnessBehaviour;
import de.staticfx.heavysuspension.physics.data.BodyMotion;
import de.staticfx.heavysuspension.wheel.HeavyWheel;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import de.staticfx.heavysuspension.wheel.HeldExtension;
import de.staticfx.heavysuspension.wheel.OffroadDrive;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity", remap = false)
public abstract class WheelMountBlockEntityMixin implements HeavyWheelHolder {
    @Unique
    private final HeavyWheel heavysuspension$wheel = new HeavyWheel((KineticBlockEntity) (Object) this);

    @Override
    public HeavyWheel heavysuspension$wheel() {
        return heavysuspension$wheel;
    }

    @Inject(method = "addBehaviours", at = @At("TAIL"))
    private void heavysuspension$replaceStrengthDial(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
        StiffnessBehaviour.replaceOffroadDial(behaviours, (SmartBlockEntity) (Object) this);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void heavysuspension$updateDriveStress(CallbackInfo ci) {
        heavysuspension$wheel.stress().tick();
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void heavysuspension$writeDriveStress(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        heavysuspension$wheel.stress().write(tag);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void heavysuspension$readDriveStress(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        heavysuspension$wheel.stress().read(tag);
    }

    @Inject(method = "getLerpedExtension", at = @At("HEAD"), cancellable = true)
    private void heavysuspension$useHeldExtension(float partialTick, CallbackInfoReturnable<Double> cir) {
        HeldExtension held = heavysuspension$wheel.heldExtension();
        if (held.isHeld()) {
            cir.setReturnValue(held.lerp(partialTick));
        }
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "springStrength")
    private double heavysuspension$stiffenSpring(double springStrength,
                                                 @Local(name = "normalMass") double normalMass,
                                                 @Local(argsOnly = true) double timeStep) {
        return heavysuspension$wheel.suspension().stiffen(springStrength, normalMass, timeStep);
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "dampingStrength")
    private double heavysuspension$applyDampingRatio(double dampingStrength,
                                                     @Local(name = "springStrength") double springStrength,
                                                     @Local(name = "normalMass") double normalMass) {
        return heavysuspension$wheel.suspension().damping(dampingStrength, springStrength, normalMass);
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "springForce")
    private double heavysuspension$solveSuspension(double springForce,
                                                   @Local(name = "springLength") double springLength,
                                                   @Local(name = "distance") double distance,
                                                   @Local(name = "radius") float radius,
                                                   @Local(name = "massData") MassData massData,
                                                   @Local(name = "pose") Pose3d pose,
                                                   @Local(argsOnly = true) ServerSubLevel subLevel,
                                                   @Local(argsOnly = true) RigidBodyHandle handle,
                                                   @Local(argsOnly = true) double timeStep) {
        return heavysuspension$wheel.solveSuspension(springForce, springLength, distance, radius, massData, pose, subLevel, handle, timeStep);
    }

    @ModifyArg(method = "sable$physicsTick", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;fma(DLorg/joml/Vector3dc;)Lorg/joml/Vector3d;", ordinal = 0), index = 0)
    private double heavysuspension$scaleDrive(double driveImpulse,
                                              @Local(name = "localVelocity") Vector3d localVelocity,
                                              @Local(name = "normalD") Vector3dc forward,
                                              @Local(name = "sideD") Vector3dc side,
                                              @Local(name = "brakingFrictionStrength") double brakingFriction,
                                              @Local(name = "strengthMul") double strengthMul,
                                              @Local(name = "kineticSpeed") float kineticSpeed,
                                              @Local(name = "brakeStrength") double brakeStrength,
                                              @Local(name = "surfaceBraking") double surfaceBraking,
                                              @Local(argsOnly = true) double timeStep) {
        OffroadDrive offroad = new OffroadDrive(BodyMotion.vec(forward), localVelocity.dot(forward),
                BodyMotion.vec(side), localVelocity.dot(side), kineticSpeed,
                brakeStrength, brakingFriction, surfaceBraking, strengthMul, timeStep);
        return heavysuspension$wheel.driveImpulse(driveImpulse, offroad);
    }

    @ModifyArg(method = "sable$physicsTick", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;fma(DLorg/joml/Vector3dc;)Lorg/joml/Vector3d;", ordinal = 1), index = 0)
    private double heavysuspension$scaleSideGrip(double sideImpulse,
                                                 @Local(name = "strengthMul") double strengthMul,
                                                 @Local(name = "sideD") Vector3dc side,
                                                 @Local(argsOnly = true) double timeStep) {
        return heavysuspension$wheel.sideImpulse(sideImpulse, BodyMotion.vec(side), strengthMul, timeStep);
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At(value = "STORE", ordinal = 2), name = "localForce")
    private Vec3 heavysuspension$pushAgainstGravity(Vec3 localForce, @Local(name = "rayHitNormal") Vec3i rayHitNormal) {
        return heavysuspension$wheel.groundForce(localForce, rayHitNormal);
    }
}
