package de.staticfx.heavysuspension.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import de.staticfx.heavysuspension.PhysicsProvider;
import de.staticfx.heavysuspension.PonderWheel;
import de.staticfx.heavysuspension.SuspensionDebug;
import de.staticfx.heavysuspension.VehicleLoads;
import de.staticfx.heavysuspension.WheelContact;
import de.staticfx.heavysuspension.WheelPhysics;
import de.staticfx.heavysuspension.behaviors.StiffnessBehaviour;
import de.staticfx.heavysuspension.data.BodyMotion;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;


@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity", remap = false)
public abstract class WheelMountBlockEntityMixin implements WheelContact, PonderWheel {
    @Unique
    private static final double DAMPING_RATIO = 0.7;
    @Unique
    private static final double REST_LENGTH = 0.65;
    @Unique
    private static final double STANDSTILL_SPEED = 0.5;
    @Unique
    private static final double GRIP_STRENGTH = 0.5;
    @Unique
    private static final double ANCHOR_PULL = 2.0;
    @Unique
    private static final double TICKS_PER_SECOND = 20;

    @Unique
    private double heavysuspension$heldExtension = Double.NaN;
    @Unique
    private double heavysuspension$lastHeldExtension = Double.NaN;
    @Unique
    private double heavysuspension$compression = NOT_IN_RANGE;
    @Unique
    private boolean heavysuspension$solved;
    @Unique
    private double heavysuspension$impulse;
    @Unique
    private double heavysuspension$offroadImpulse;
    @Unique
    private Vec3 heavysuspension$groundUp = new Vec3(0, 1, 0);
    @Unique
    private Vec3 heavysuspension$contactVelocity = Vec3.ZERO;
    @Unique
    private Vec3 heavysuspension$lastContact;
    @Unique
    private long heavysuspension$lastContactTick;
    @Unique
    private Vec3 heavysuspension$anchor;
    @Unique
    private Vec3 heavysuspension$anchorOffset = Vec3.ZERO;
    @Unique
    private double heavysuspension$load;
    @Unique
    private Vec3 heavysuspension$position = Vec3.ZERO;

    @Inject(method = "addBehaviours", at = @At("TAIL"))
    private void heavysuspension$replaceStrengthDial(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
        for (BlockEntityBehaviour behaviour : behaviours) {
            if (behaviour.getType() == ScrollValueBehaviour.TYPE && behaviour instanceof ScrollValueBehaviour originalDial) {
                originalDial.onlyActiveWhen(() -> false);
            }
        }

        behaviours.add(new StiffnessBehaviour((SmartBlockEntity) (Object) this));
    }

    @Inject(method = "getLerpedExtension", at = @At("HEAD"), cancellable = true)
    private void heavysuspension$useHeldExtension(float partialTick, CallbackInfoReturnable<Double> cir) {
        if (!Double.isNaN(heavysuspension$heldExtension)) {
            cir.setReturnValue(Mth.lerp(partialTick, heavysuspension$lastHeldExtension, heavysuspension$heldExtension));
        }
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "springStrength")
    private double heavysuspension$stiffenSpring(double springStrength,
                                                 @Local(name = "normalMass") double normalMass,
                                                 @Local(argsOnly = true) double timeStep) {
        heavysuspension$compression = NOT_IN_RANGE;

        double stiffened = springStrength * heavysuspension$stiffnessMultiplier();
        if (!heavysuspension$isUsableMass(normalMass)) {
            return stiffened;
        }

        return Math.min(stiffened, normalMass / (timeStep * timeStep));
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At("STORE"), name = "dampingStrength")
    private double heavysuspension$applyDampingRatio(double dampingStrength, @Local(name = "springStrength") double springStrength, @Local(name = "normalMass") double normalMass) {
        if (!heavysuspension$isUsableMass(normalMass)) {
            return dampingStrength * Math.sqrt(heavysuspension$stiffnessMultiplier());
        }

        return 2 * DAMPING_RATIO * Math.sqrt(springStrength * normalMass);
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
        BlockEntity self = (BlockEntity) (Object) this;
        heavysuspension$compression = REST_LENGTH - (distance - radius);
        heavysuspension$solved = false;

        double fallback = springLength >= REST_LENGTH ? 0 : Math.max(0, springForce);
        heavysuspension$offroadImpulse = fallback;
        heavysuspension$impulse = fallback;

        WheelPhysics physics = PhysicsProvider.physics();
        if (physics == null || self.getLevel() == null) {
            return fallback;
        }

        VehicleLoads loads = VehicleLoads.of(subLevel, self, massData, timeStep, physics);
        BodyMotion motion = heavysuspension$motion(pose, handle, self);
        heavysuspension$groundUp = heavysuspension$groundUp(motion.gravity());
        heavysuspension$trackContact(pose, self);
        heavysuspension$load = massData.getMass() * loads.loadFraction(self);
        heavysuspension$position = new Vec3(pose.position().x(), pose.position().y(), pose.position().z());

        double impulse = loads.impulseFor(self, massData, motion, timeStep, physics);
        if (!Double.isFinite(impulse)) {
            return fallback;
        }

        heavysuspension$solved = true;
        heavysuspension$impulse = impulse;
        return impulse;
    }

    @ModifyVariable(method = "sable$physicsTick", at = @At(value = "STORE", ordinal = 2), name = "localForce")
    private Vec3 heavysuspension$pushAgainstGravity(Vec3 localForce, @Local(name = "rayHitNormal") Vec3i rayHitNormal) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (!heavysuspension$solved) {
            SuspensionDebug.logWheel(self, heavysuspension$compression, heavysuspension$impulse, heavysuspension$offroadImpulse, rayHitNormal, localForce, heavysuspension$contactVelocity, Vec3.ZERO, heavysuspension$position);
            return localForce;
        }

        Vec3 grip = heavysuspension$standstillGrip();
        SuspensionDebug.logWheel(self, heavysuspension$compression, heavysuspension$impulse, heavysuspension$offroadImpulse, rayHitNormal, localForce, heavysuspension$contactVelocity, grip, heavysuspension$position);
        return heavysuspension$groundUp.scale(heavysuspension$impulse).add(grip);
    }

    @Unique
    private void heavysuspension$trackContact(Pose3d pose, BlockEntity self) {
        long tick = self.getLevel().getGameTime();
        if (tick == heavysuspension$lastContactTick && heavysuspension$lastContact != null) {
            return;
        }

        Vec3 contact = pose.transformPosition(VehicleLoads.contactPoint(self));
        if (heavysuspension$lastContact != null) {
            double seconds = (tick - heavysuspension$lastContactTick) / TICKS_PER_SECOND;
            Vec3 worldVelocity = contact.subtract(heavysuspension$lastContact).scale(1 / seconds);
            heavysuspension$contactVelocity = pose.transformNormalInverse(worldVelocity);
        }

        if (heavysuspension$anchor != null) {
            heavysuspension$anchorOffset = pose.transformNormalInverse(contact.subtract(heavysuspension$anchor));
        }

        heavysuspension$lastContact = contact;
        heavysuspension$lastContactTick = tick;
    }

    @Unique
    private Vec3 heavysuspension$standstillGrip() {
        Vec3 sliding = heavysuspension$alongGround(heavysuspension$contactVelocity);
        boolean driven = ((KineticBlockEntity) (Object) this).getSpeed() != 0;
        if (heavysuspension$impulse <= 0 || driven || sliding.length() > STANDSTILL_SPEED) {
            heavysuspension$anchor = null;
            return Vec3.ZERO;
        }

        if (heavysuspension$anchor == null) {
            heavysuspension$anchor = heavysuspension$lastContact;
            heavysuspension$anchorOffset = Vec3.ZERO;
        }

        Vec3 offset = heavysuspension$alongGround(heavysuspension$anchorOffset);
        Vec3 grip = sliding.scale(GRIP_STRENGTH).add(offset.scale(ANCHOR_PULL)).scale(-heavysuspension$load);
        double limit = heavysuspension$impulse;
        if (grip.length() <= limit) {
            return grip;
        }

        heavysuspension$anchor = heavysuspension$lastContact;
        heavysuspension$anchorOffset = Vec3.ZERO;
        return grip.normalize().scale(limit);
    }

    @Unique
    private Vec3 heavysuspension$alongGround(Vec3 vector) {
        Vec3 up = heavysuspension$groundUp;
        return vector.subtract(up.scale(vector.dot(up)));
    }

    @Unique
    private static Vec3 heavysuspension$groundUp(Vec3 gravity) {
        if (gravity.lengthSqr() == 0) {
            return new Vec3(0, 1, 0);
        }

        return gravity.normalize().reverse();
    }

    @Unique
    private static BodyMotion heavysuspension$motion(Pose3d pose, RigidBodyHandle handle, BlockEntity self) {
        Vector3d linear = pose.transformNormalInverse(handle.getLinearVelocity(new Vector3d()));
        Vector3d angular = pose.transformNormalInverse(handle.getAngularVelocity(new Vector3d()));
        Vector3d gravity = pose.transformNormalInverse(DimensionPhysicsData.getGravity(self.getLevel(), pose.position()));
        return new BodyMotion(heavysuspension$vec(linear), heavysuspension$vec(angular), heavysuspension$vec(gravity));
    }

    @Unique
    private static Vec3 heavysuspension$vec(Vector3d vector) {
        return new Vec3(vector.x, vector.y, vector.z);
    }

    @Unique
    private static boolean heavysuspension$isUsableMass(double mass) {
        return Double.isFinite(mass) && mass > 0;
    }

    @Unique
    private double heavysuspension$stiffnessMultiplier() {
        StiffnessBehaviour stiffness = ((SmartBlockEntity) (Object) this).getBehaviour(StiffnessBehaviour.TYPE);
        return stiffness == null ? 1 : stiffness.multiplier();
    }

    @Override
    public void heavysuspension$holdExtension(double extension) {
        heavysuspension$lastHeldExtension = Double.isNaN(heavysuspension$heldExtension) ? extension : heavysuspension$heldExtension;
        heavysuspension$heldExtension = extension;
    }

    @Override
    public double heavysuspension$compression() {
        return heavysuspension$compression;
    }
}
