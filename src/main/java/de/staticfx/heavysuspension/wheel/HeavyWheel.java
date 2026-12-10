package de.staticfx.heavysuspension.wheel;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import de.staticfx.heavysuspension.debug.SuspensionDebug;
import de.staticfx.heavysuspension.debug.TerrainRays;
import de.staticfx.heavysuspension.physics.PhysicsProvider;
import de.staticfx.heavysuspension.physics.WheelPhysics;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;

public final class HeavyWheel {
    private final KineticBlockEntity wheel;
    private final Tires tires;
    private final Suspension suspension;
    private final ParkingGrip parkingGrip;
    private final DriveStress stress;
    private final Drive drive;
    private final SideGrip sideGrip;
    private final HeldExtension heldExtension = new HeldExtension();
    private final WheelReadout readout;
    private final TerrainRays rays = new TerrainRays();
    private double driveImpulse;
    private double surfaceBraking;

    public HeavyWheel(KineticBlockEntity wheel) {
        this.wheel = wheel;
        this.tires = new Tires(wheel);
        this.suspension = new Suspension(wheel, tires);
        this.parkingGrip = new ParkingGrip(wheel, suspension);
        this.stress = new DriveStress(wheel);
        this.drive = new Drive(suspension, stress);
        this.sideGrip = new SideGrip(suspension);
        this.readout = new WheelReadout(wheel, suspension);
    }

    public double solveSuspension(double springForce, double springLength, double distance, float radius,
                                  MassData massData, Pose3d pose, ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        double fallback = suspension.begin(springForce, springLength, distance, radius, massData, handle);
        WheelPhysics physics = PhysicsProvider.physics();
        if (physics == null || wheel.getLevel() == null) {
            return fallback;
        }

        parkingGrip.track(pose);
        double impulse = suspension.solve(subLevel, massData, pose, handle, timeStep, physics);
        stress.updateTarget(suspension.load());
        return impulse;
    }

    public Vec3 groundForce(Vec3 offroadForce, Vec3i hitNormal) {
        if (!suspension.solved()) {
            SuspensionDebug.logWheel(wheel, suspension, stress, parkingGrip.contactVelocity(), hitNormal, offroadForce, Vec3.ZERO);
            return offroadForce;
        }

        Vec3 grip = parkingGrip.force();
        SuspensionDebug.logWheel(wheel, suspension, stress, parkingGrip.contactVelocity(), hitNormal, offroadForce, grip);
        return suspension.groundUp().scale(suspension.impulse()).add(grip);
    }

    public double driveImpulse(double offroadImpulse, OffroadDrive offroad) {
        surfaceBraking = offroad.surfaceBraking();
        double sideDemand = sideGrip.impulse(
                SideGrip.offroadImpulse(offroad.sideSpeed(), surfaceBraking, offroad.strengthMul(), offroad.timeStep()),
                offroad.side(), offroad.strengthMul(), offroad.timeStep());
        driveImpulse = drive.impulse(offroadImpulse, offroad, remainingGrip(sideDemand));
        suspension.recordGroundPush(offroad.forward().scale(driveImpulse));
        return driveImpulse;
    }

    public double sideImpulse(double offroadImpulse, Vec3 side, double strengthMul, double timeStep) {
        double grip = sideGrip.impulse(offroadImpulse, side, strengthMul, timeStep);
        double impulse = HeavySuspensionConfig.heavyDrive() && suspension.solved() ? clamp(grip, remainingGrip(driveImpulse)) : grip;
        suspension.recordGroundPush(side.scale(impulse));
        readout.record();
        return impulse;
    }

    private double remainingGrip(double used) {
        double tireGrip = suspension.tireGrip(surfaceBraking);
        return Math.sqrt(Math.max(0, tireGrip * tireGrip - used * used));
    }

    private static double clamp(double impulse, double limit) {
        return Math.clamp(impulse, -limit, limit);
    }

    public Suspension suspension() {
        return suspension;
    }

    public Tires tires() {
        return tires;
    }

    public DriveStress stress() {
        return stress;
    }

    public TerrainRays rays() {
        return rays;
    }

    public WheelReadout readout() {
        return readout;
    }

    public HeldExtension heldExtension() {
        return heldExtension;
    }
}
