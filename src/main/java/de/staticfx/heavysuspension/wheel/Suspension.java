package de.staticfx.heavysuspension.wheel;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import de.staticfx.heavysuspension.content.StiffnessBehaviour;
import de.staticfx.heavysuspension.physics.WheelPhysics;
import de.staticfx.heavysuspension.physics.data.BodyMotion;
import de.staticfx.heavysuspension.vehicle.BodyResponse;
import de.staticfx.heavysuspension.vehicle.VehicleLoads;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public final class Suspension {
    public static final double NOT_IN_RANGE = -1;
    private static final double DAMPING_RATIO = 0.7;
    static final double REST_LENGTH = 0.65;
    private static final double TIRE_FRICTION = 0.8;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final SmartBlockEntity wheel;
    private final Tires tires;

    private double compression = NOT_IN_RANGE;
    private boolean solved;
    private double impulse;
    private double offroadImpulse;
    private Vec3 groundUp = UP;
    private double load;
    private MassData stepMass;
    private VehicleLoads loads;
    private int wheelCount = 1;
    private boolean vehicleDriven;
    private double mass;
    private Vec3 bodyVelocity = Vec3.ZERO;
    private Vec3 localVelocity = Vec3.ZERO;
    private Vec3 position = Vec3.ZERO;

    Suspension(SmartBlockEntity wheel, Tires tires) {
        this.wheel = wheel;
        this.tires = tires;
    }

    public double stiffen(double springStrength, double normalMass, double timeStep) {
        compression = NOT_IN_RANGE;

        double stiffened = springStrength * stiffnessMultiplier();
        if (!isUsableMass(normalMass)) {
            return stiffened;
        }

        return Math.min(stiffened, normalMass / (timeStep * timeStep));
    }

    public double damping(double dampingStrength, double springStrength, double normalMass) {
        if (!isUsableMass(normalMass)) {
            return dampingStrength * Math.sqrt(stiffnessMultiplier());
        }

        return 2 * DAMPING_RATIO * Math.sqrt(springStrength * normalMass);
    }

    double begin(double springForce, double springLength, double distance, float radius, MassData massData, RigidBodyHandle handle) {
        compression = REST_LENGTH - (distance - radius);
        solved = false;
        mass = massData.getMass();
        bodyVelocity = BodyMotion.vec(handle.getLinearVelocity(new Vector3d()));

        double fallback = springLength >= REST_LENGTH ? 0 : Math.max(0, springForce);
        offroadImpulse = fallback;
        impulse = fallback;
        return fallback;
    }

    double solve(ServerSubLevel subLevel, MassData massData, Pose3d pose, RigidBodyHandle handle, double timeStep, WheelPhysics physics) {
        VehicleLoads vehicle = VehicleLoads.of(subLevel, wheel, massData, timeStep, physics);
        BodyMotion motion = BodyMotion.of(pose, handle, wheel.getLevel());
        localVelocity = motion.linearVelocity();
        groundUp = motion.gravity().lengthSqr() == 0 ? UP : motion.gravity().normalize().reverse();
        stepMass = vehicle.massFor(wheel, massData);
        load = stepMass.getMass() * vehicle.loadFraction(wheel);
        wheelCount = vehicle.wheelCount();
        vehicleDriven = vehicle.anyDriven();
        loads = vehicle;
        position = new Vec3(pose.position().x(), pose.position().y(), pose.position().z());

        double solvedImpulse = vehicle.impulseFor(wheel, motion, timeStep, physics);
        if (!Double.isFinite(solvedImpulse)) {
            return impulse;
        }

        solved = true;
        impulse = solvedImpulse;
        return solvedImpulse;
    }

    void recordGroundPush(Vec3 impulse) {
        if (solved && loads != null) {
            loads.recordGroundPush(contact(), impulse);
        }
    }

    public double tireGrip(double surfaceBraking) {
        return Math.max(0, TIRE_FRICTION * tires.gripMultiplier() * surfaceBraking * impulse);
    }

    public Vec3 alongGround(Vec3 vector) {
        return vector.subtract(groundUp.scale(vector.dot(groundUp)));
    }

    public double maxStableDamping(Vec3 direction, double share) {
        return BodyResponse.maxStableDamping(stepMass, contact(), direction, wheelCount, share);
    }

    public Vec3 contact() {
        return VehicleLoads.contactPoint(wheel);
    }

    public double compression() {
        return compression;
    }

    public boolean solved() {
        return solved;
    }

    public double impulse() {
        return impulse;
    }

    public double offroadImpulse() {
        return offroadImpulse;
    }

    public Vec3 groundUp() {
        return groundUp;
    }

    public double load() {
        return load;
    }

    public MassData stepMass() {
        return stepMass;
    }

    public VehicleLoads loads() {
        return loads;
    }

    public boolean vehicleDriven() {
        return vehicleDriven;
    }

    public double mass() {
        return mass;
    }

    public Vec3 bodyVelocity() {
        return bodyVelocity;
    }

    public Vec3 localVelocity() {
        return localVelocity;
    }

    public Vec3 position() {
        return position;
    }

    private double stiffnessMultiplier() {
        return StiffnessBehaviour.multiplierOf(wheel);
    }

    private static boolean isUsableMass(double mass) {
        return Double.isFinite(mass) && mass > 0;
    }
}
