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
import de.staticfx.heavysuspension.wheel.Tires;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity", remap = false)
public abstract class WheelMountBlockEntityMixin implements HeavyWheelHolder {
    @Unique
    private static final double RAY_LENGTH = 5.0;

    @Unique
    private final HeavyWheel heavysuspension$wheel = new HeavyWheel((KineticBlockEntity) (Object) this);

    @Shadow
    public abstract ItemStack getHeldItem();

    @Shadow
    protected abstract double getChasingYaw();

    @Override
    public HeavyWheel heavysuspension$wheel() {
        return heavysuspension$wheel;
    }

    @Override
    public ItemStack heavysuspension$mountedTire() {
        return getHeldItem();
    }

    @Inject(method = "addBehaviours", at = @At("TAIL"))
    private void heavysuspension$replaceStrengthDial(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
        StiffnessBehaviour.replaceOffroadDial(behaviours, (SmartBlockEntity) (Object) this);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void heavysuspension$updateDriveStress(CallbackInfo ci) {
        heavysuspension$wheel.stress().tick();
        heavysuspension$wheel.tires().tick(getHeldItem());
        heavysuspension$wheel.readout().tick();
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void heavysuspension$writeDriveStress(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        heavysuspension$wheel.stress().write(tag);
        heavysuspension$wheel.tires().write(tag);
        heavysuspension$wheel.readout().write(tag);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void heavysuspension$readDriveStress(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        heavysuspension$wheel.stress().read(tag);
        heavysuspension$wheel.tires().read(tag);
        heavysuspension$wheel.readout().read(tag);
    }

    @Inject(method = "clearContent", at = @At("HEAD"))
    private void heavysuspension$clearTires(CallbackInfo ci) {
        heavysuspension$wheel.tires().clear();
    }

    @Inject(method = "createRenderBoundingBox", at = @At("RETURN"), cancellable = true)
    private void heavysuspension$fitStackedTires(CallbackInfoReturnable<AABB> cir) {
        int extra = heavysuspension$wheel.tires().extra();
        if (extra > 0) {
            cir.setReturnValue(cir.getReturnValue().inflate(extra * Tires.SPACING));
        }
    }

    @ModifyConstant(method = "computeMaxExtensionToTerrain", constant = @Constant(intValue = 1))
    private int heavysuspension$castUnderEveryTire(int lastRay) {
        return heavysuspension$wheel.tires().lastRay(lastRay);
    }

    @ModifyVariable(method = "computeMaxExtensionToTerrain", at = @At("STORE"), name = "localPosO")
    private Vec3 heavysuspension$moveRayUnderTire(Vec3 rayStart,
                                                  @Local(name = "i") int ray,
                                                  @Local(name = "wheelPosCenter") Vec3 center,
                                                  @Local(name = "facing") Direction facing,
                                                  @Local(argsOnly = true) Vector3dc forward) {
        return heavysuspension$wheel.tires().rayStart(ray, center, facing, forward, getChasingYaw());
    }

    @ModifyVariable(method = "computeMaxExtensionToTerrain", at = @At("STORE"), name = "wheelPosCenter")
    private Vec3 heavysuspension$beginRayDebug(Vec3 wheelCenter, @Local(argsOnly = true) Vector3dc forward) {
        if (heavysuspension$isClient()) {
            heavysuspension$wheel.rays().begin(wheelCenter, BodyMotion.vec(forward));
        }
        return wheelCenter;
    }

    @Inject(method = "computeMaxExtensionToTerrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private void heavysuspension$recordRay(Vector3dc forward, Pose3dc pose, CallbackInfoReturnable<?> cir, @Local(name = "localPosO") Vec3 rayStart) {
        if (heavysuspension$isClient()) {
            heavysuspension$wheel.rays().cast(rayStart, rayStart.subtract(0, RAY_LENGTH, 0));
        }
    }

    @ModifyVariable(method = "computeMaxExtensionToTerrain", at = @At("STORE"), name = "localHitPos")
    private Vec3 heavysuspension$recordRayHit(Vec3 hit) {
        if (heavysuspension$isClient()) {
            heavysuspension$wheel.rays().hit(hit);
        }
        return hit;
    }

    @Inject(method = "computeMaxExtension", at = @At("RETURN"))
    private void heavysuspension$finishRayDebug(float radius, CallbackInfoReturnable<Double> cir) {
        if (heavysuspension$isClient()) {
            heavysuspension$wheel.rays().finish(radius);
        }
    }

    @Unique
    private boolean heavysuspension$isClient() {
        return ((KineticBlockEntity) (Object) this).getLevel() != null && ((KineticBlockEntity) (Object) this).getLevel().isClientSide;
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
