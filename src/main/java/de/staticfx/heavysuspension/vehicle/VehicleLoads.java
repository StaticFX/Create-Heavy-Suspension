package de.staticfx.heavysuspension.vehicle;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.content.StiffnessBehaviour;
import de.staticfx.heavysuspension.physics.WheelPhysics;
import de.staticfx.heavysuspension.physics.data.BodyMotion;
import de.staticfx.heavysuspension.physics.data.MassProperties;
import de.staticfx.heavysuspension.physics.data.SolverWheel;
import de.staticfx.heavysuspension.physics.data.VehicleInput;
import de.staticfx.heavysuspension.physics.data.VehicleLoadDistribution;
import de.staticfx.heavysuspension.physics.data.VehicleSolveInput;
import de.staticfx.heavysuspension.physics.data.VelocityChange;
import de.staticfx.heavysuspension.physics.data.Wheel;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import de.staticfx.heavysuspension.wheel.Suspension;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3dc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class VehicleLoads {
    private static final Map<ServerSubLevel, VehicleLoads> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private final long tick;
    private final List<BlockEntity> wheels;
    private final List<Vec3> contacts;
    private final VehicleLoadDistribution distribution;

    private double[] impulses;
    private boolean[] measured;
    private MassData stepMass;
    private MassSnapshot engineMass;
    private long engineMassTick;
    private double drivePush;
    private double driveRolling;
    private double lastDrivePush;
    private double lastDriveRolling;
    private Vec3 groundPush = Vec3.ZERO;
    private Vec3 groundPushMoment = Vec3.ZERO;
    private Vec3 lastGroundPush = Vec3.ZERO;
    private Vec3 lastGroundPushMoment = Vec3.ZERO;

    private VehicleLoads(long tick, List<BlockEntity> wheels, List<Vec3> contacts, VehicleLoadDistribution distribution) {
        this.tick = tick;
        this.wheels = wheels;
        this.contacts = contacts;
        this.distribution = distribution;
    }

    public static VehicleLoads of(ServerSubLevel subLevel, BlockEntity wheel, MassData massData, double timeStep, WheelPhysics physics) {
        long tick = wheel.getLevel().getGameTime();
        VehicleLoads cached = CACHE.get(subLevel);
        if (cached != null && cached.tick == tick) {
            return cached;
        }

        VehicleLoads loads = compute(subLevel, wheel.getClass(), massData, timeStep, physics, tick);
        if (cached != null) {
            loads.engineMass = cached.engineMass;
            loads.engineMassTick = cached.engineMassTick;
            loads.lastDrivePush = cached.drivePush;
            loads.lastDriveRolling = cached.driveRolling;
            loads.lastGroundPush = cached.groundPush;
            loads.lastGroundPushMoment = cached.groundPushMoment;
        }
        CACHE.put(subLevel, loads);
        return loads;
    }

    public int wheelCount() {
        return Math.max(1, wheels.size());
    }

    public synchronized void recordDrive(double push, double rolling) {
        drivePush += Math.abs(push);
        driveRolling += rolling;
    }

    public synchronized void recordGroundPush(Vec3 contact, Vec3 impulse) {
        groundPush = groundPush.add(impulse);
        groundPushMoment = groundPushMoment.add(contact.cross(impulse));
    }

    public synchronized double cruiseSpeed() {
        return lastDriveRolling > 0 ? lastDrivePush / lastDriveRolling : Double.NaN;
    }

    public boolean anyDriven() {
        for (BlockEntity wheel : wheels) {
            if (wheel instanceof KineticBlockEntity kinetic && kinetic.getSpeed() != 0) {
                return true;
            }
        }
        return false;
    }

    public double loadFraction(BlockEntity wheel) {
        int index = wheels.indexOf(wheel);
        return index < 0 ? 1.0 / wheelCount() : distribution.loadFractions()[index];
    }

    public synchronized MassData massFor(BlockEntity wheel, MassData current) {
        int index = wheels.indexOf(wheel);
        if (index < 0) {
            return current;
        }

        if (measured == null || measured[index]) {
            startStep(current);
        }

        return stepMass;
    }

    private void startStep(MassData current) {
        if (measured != null) {
            lastGroundPush = groundPush;
            lastGroundPushMoment = groundPushMoment;
            groundPush = Vec3.ZERO;
            groundPushMoment = Vec3.ZERO;
        }
        measured = new boolean[wheels.size()];
        impulses = null;

        MassSnapshot now = MassSnapshot.of(current);
        boolean engineMassIsRecent = engineMass != null && tick - engineMassTick <= 1;
        stepMass = engineMassIsRecent ? engineMass : now;
        engineMass = now;
        engineMassTick = tick;
    }

    public synchronized double impulseFor(BlockEntity wheel, BodyMotion motion, double timeStep, WheelPhysics physics) {
        int index = wheels.indexOf(wheel);
        if (index < 0 || measured == null) {
            return Double.NaN;
        }

        measured[index] = true;
        if (impulses == null || disagreesWithSolve(index)) {
            impulses = physics.solveVehicle(solveInput(stepMass, motion, timeStep)).orElse(null);
        }

        return impulses == null ? Double.NaN : impulses[index];
    }

    private boolean disagreesWithSolve(int index) {
        boolean touching = compressionOf(wheels.get(index)) > 0;
        boolean pushing = impulses[index] > 0;
        return touching != pushing;
    }

    private VehicleSolveInput solveInput(MassData massData, BodyMotion motion, double timeStep) {
        List<SolverWheel> solverWheels = new ArrayList<>(wheels.size());
        for (int i = 0; i < wheels.size(); i++) {
            BlockEntity wheel = wheels.get(i);
            solverWheels.add(new SolverWheel(
                    contacts.get(i),
                    StiffnessBehaviour.multiplierOf(wheel),
                    StiffnessBehaviour.autoLevelOf(wheel),
                    distribution.loadFractions()[i],
                    compressionOf(wheel),
                    measured[i] ? 0 : 1));
        }

        VelocityChange otherForces = BodyResponse.velocityChange(massData, lastGroundPush, lastGroundPushMoment);
        return new VehicleSolveInput(massProperties(massData), solverWheels, motion, otherForces, timeStep);
    }

    private static double compressionOf(BlockEntity wheel) {
        return wheel instanceof HeavyWheelHolder holder ? holder.heavysuspension$wheel().suspension().compression() : Suspension.NOT_IN_RANGE;
    }

    private static VehicleLoads compute(ServerSubLevel subLevel, Class<?> wheelType, MassData massData, double timeStep, WheelPhysics physics, long tick) {
        List<BlockEntity> wheels = new ArrayList<>();

        for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
            if (actor.getClass() == wheelType) {
                wheels.add((BlockEntity) actor);
            }
        }

        List<Vec3> contacts = wheels.stream().map(VehicleLoads::contactPoint).toList();
        List<Wheel> inputs = new ArrayList<>(wheels.size());
        for (int i = 0; i < wheels.size(); i++) {
            inputs.add(new Wheel(contacts.get(i), StiffnessBehaviour.multiplierOf(wheels.get(i))));
        }

        VehicleInput input = new VehicleInput(massProperties(massData), inputs, timeStep);

        VehicleLoadDistribution distribution = physics.calculateVehicleLoadDistribution(input).orElseGet(() -> equalSplit(wheels.size()));

        return new VehicleLoads(tick, wheels, contacts, distribution);
    }

    private static MassProperties massProperties(MassData massData) {
        Vector3dc centerOfMass = massData.getCenterOfMass();

        return new MassProperties(
                massData.getMass(),
                massData.getInverseMass(),
                new Vec3(centerOfMass.x(), centerOfMass.y(), centerOfMass.z()),
                massData.getInverseInertiaTensor().get(new double[9]));
    }

    private static VehicleLoadDistribution equalSplit(int wheelCount) {
        double[] fractions = new double[wheelCount];
        Arrays.fill(fractions, 1.0 / Math.max(1, wheelCount));

        return new VehicleLoadDistribution(fractions);
    }

    public static Vec3 contactPoint(BlockEntity wheel) {
        BlockPos pos = wheel.getBlockPos();
        return wheel.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING)
                .map(facing -> pos.relative(facing).getCenter())
                .orElse(pos.getCenter());
    }
}
