package de.staticfx.heavysuspension.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.ParrotPose;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WheelMountScenes {
    private static final double TIRE_DROP = 1.5 - 31 / 32.0;
    private static final double AXLE_DISTANCE = 3;
    private static final Vec3 BODY_CENTER = new Vec3(22, 2.5, 4.5);
    private static final int ROAD_LENGTH = 48;
    private static final int ROAD_CYCLE = 400;
    private static final float WHEEL_RPM = 23.7f;

    public static void auto(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wheel_mount_auto", "Automatic Suspension of Wheel Mounts");
        Ride ride = Ride.setUp(scene, util, 0.45);

        scene.overlay().showFilterSlotInput(ride.dial(), Direction.UP, 100);
        scene.overlay().showText(100)
                .text("Using the value panel, the Stiffness of the Suspension can be configured")
                .attachKeyFrame()
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(120);

        ride.clickDial();
        scene.overlay().showText(60)
                .text("Auto 1×")
                .colored(PonderPalette.INPUT)
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(70);
        scene.overlay().showText(90)
                .text("By default, Wheel Mounts are set to Auto")
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(110);

        ride.startDriving();
        ride.idle(40);

        ride.load();
        ride.idle(10);
        ride.moveTo(0.28, 0.42, 8);
        ride.idle(8);
        scene.overlay().showText(80)
                .text("In Auto mode, each Spring adapts to the weight it carries...")
                .attachKeyFrame()
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        ride.moveTo(0.45, 0.45, 40);
        ride.idle(90);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, ride, ride.frontWheels(), 100);
        scene.overlay().showText(100)
                .text("...so the Springs under the extra weight become stiffer than the rest")
                .colored(PonderPalette.GREEN)
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(120);

        scene.overlay().showText(90)
                .text("This keeps the vehicle level and at the same ride height")
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        ride.idle(110);

        ride.clickDial();
        scene.overlay().showText(60)
                .text("Auto 2×")
                .colored(PonderPalette.INPUT)
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(20);
        ride.moveTo(0.55, 0.55, 30);
        ride.idle(60);
        scene.overlay().showText(100)
                .text("A higher value makes all Springs stiffer, raising the vehicle")
                .attachKeyFrame()
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        scene.markAsFinished();
        ride.idle(120);
    }

    public static void fixed(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wheel_mount_fixed", "Fixed Suspension of Wheel Mounts");
        Ride ride = Ride.setUp(scene, util, 0.5);

        scene.overlay().showFilterSlotInput(ride.dial(), Direction.UP, 80);
        ride.clickDial();
        scene.overlay().showText(60)
                .text("1×")
                .colored(PonderPalette.INPUT)
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(70);
        scene.overlay().showText(100)
                .text("Outside of Auto mode, the Springs have a fixed Stiffness")
                .attachKeyFrame()
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(120);

        ride.startDriving();
        ride.idle(40);

        ride.load();
        ride.idle(10);
        ride.moveTo(0.1, 0.4, 50);
        ride.idle(60);
        scene.overlay().showText(90)
                .text("Each Spring carries its own share of the weight...")
                .attachKeyFrame()
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        ride.idle(110);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, ride, ride.frontWheels(), 100);
        scene.overlay().showText(100)
                .text("...so the side with more weight sinks lower")
                .colored(PonderPalette.RED)
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(120);

        ride.clickDial();
        scene.overlay().showText(60)
                .text("10×")
                .colored(PonderPalette.INPUT)
                .pointAt(ride.dial())
                .placeNearTarget();
        ride.idle(20);
        ride.moveTo(0.6, 0.63, 40);
        ride.idle(60);
        scene.overlay().showText(100)
                .text("Heavier vehicles will need a higher Stiffness value")
                .attachKeyFrame()
                .colored(PonderPalette.BLUE)
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        scene.markAsFinished();
        ride.idle(120);
    }

    private static class Ride {
        private final CreateSceneBuilder scene;
        private final SceneBuildingUtil util;
        private final ElementLink<WorldSectionElement> car;
        private final ElementLink<ParrotElement> parrot;
        private final ElementLink<WorldSectionElement> ground;
        private final Selection road;
        private final Selection plate;
        private final List<BlockPos> front = List.of(new BlockPos(20, 2, 2), new BlockPos(20, 2, 6));
        private final List<BlockPos> rear = List.of(new BlockPos(23, 2, 2), new BlockPos(23, 2, 6));
        private final Vec3 dialPoint;
        private final Vec3 loadPoint;
        private final Vec3 frontWheel;
        private ElementLink<WorldSectionElement> weights;
        private ElementLink<WorldSectionElement> leadingGround;
        private ElementLink<WorldSectionElement> trailingGround;
        private int ticksIntoCycle;
        private double frontHeight;
        private double rearHeight;
        private double fromFront;
        private double fromRear;
        private double toFront;
        private double toRear;
        private int moveTicks;
        private int moveDuration;

        private Ride(CreateSceneBuilder scene, SceneBuildingUtil util, ElementLink<WorldSectionElement> ground, Selection road, Selection plate) {
            this.scene = scene;
            this.util = util;
            this.ground = ground;
            this.road = road;
            this.plate = plate;
            Selection body = util.select().fromTo(20, 2, 2, 23, 2, 6).add(util.select().position(21, 3, 4));
            car = scene.world().showIndependentSection(body, Direction.DOWN);
            scene.world().configureCenterOfRotation(car, BODY_CENTER);
            parrot = scene.special().createBirb(util.vector().of(21.5, 3.5, 4.5), ParrotPose.FaceCursorPose::new);
            dialPoint = util.vector().of(20.5, 2 + 15.5 / 16, 6 + 5 / 16.0);
            loadPoint = util.vector().topOf(20, 3, 4);
            frontWheel = util.vector().centerOf(20, 2, 1);
        }

        static Ride setUp(CreateSceneBuilder scene, SceneBuildingUtil util, double height) {
            scene.configureBasePlate(18, 0, 9);
            scene.scaleSceneView(0.75f);
            scene.removeShadow();

            Selection road = util.select().fromTo(0, 0, 0, ROAD_LENGTH - 1, 0, 8);
            Selection plate = util.select().fromTo(18, 0, 0, 26, 0, 8);
            ElementLink<WorldSectionElement> ground = scene.world().showIndependentSection(plate, Direction.UP);
            scene.idle(10);

            Ride ride = new Ride(scene, util, ground, road, plate);
            ride.settle(height);
            ride.idle(25);
            return ride;
        }

        Vec3 dial() {
            return onBody(dialPoint);
        }

        Vec3 onBody(Vec3 point) {
            return point.add(0, heightAt(point.x, toFront, toRear), 0);
        }

        AABB frontWheels() {
            return new AABB(20, 1, 0.5, 21, 3, 7.5).move(0, heightAt(20.5, toFront, toRear), 0);
        }

        void clickDial() {
            scene.overlay().showControls(dial(), Pointing.DOWN, 40).rightClick();
            idle(10);
        }

        void startDriving() {
            scene.world().showSectionAndMerge(road.substract(plate), Direction.UP, ground);
            idle(20);
            trailingGround = scene.world().showIndependentSectionImmediately(road);
            scene.world().moveSection(trailingGround, new Vec3(-ROAD_LENGTH, 0, 0), 0);
            leadingGround = ground;
            ticksIntoCycle = 0;
            Selection wheels = util.select().position(front.get(0)).add(util.select().position(front.get(1)))
                    .add(util.select().position(rear.get(0))).add(util.select().position(rear.get(1)));
            scene.world().setKineticSpeed(wheels, WHEEL_RPM);
            scrollGround();
        }

        void load() {
            weights = scene.world().showIndependentSection(util.select().fromTo(20, 3, 3, 20, 3, 5), Direction.DOWN);
            scene.world().configureCenterOfRotation(weights, BODY_CENTER);
            scene.world().moveSection(weights, new Vec3(0, average(toFront, toRear), 0), 0);
            scene.world().rotateSection(weights, 0, 0, pitch(toFront, toRear), 0);
        }

        void moveTo(double frontExtension, double rearExtension, int duration) {
            Vec3 lift = new Vec3(0, average(frontExtension, rearExtension) - average(toFront, toRear), 0);
            double tilt = pitch(frontExtension, rearExtension) - pitch(toFront, toRear);
            Vec3 parrotShift = new Vec3(0, heightAt(21.5, frontExtension, rearExtension) - heightAt(21.5, toFront, toRear), 0);
            scene.world().moveSection(car, lift, duration);
            scene.world().rotateSection(car, 0, 0, tilt, duration);
            scene.special().moveParrot(parrot, parrotShift, duration);
            if (weights != null) {
                scene.world().moveSection(weights, lift, duration);
                scene.world().rotateSection(weights, 0, 0, tilt, duration);
            }

            fromFront = toFront;
            fromRear = toRear;
            toFront = frontExtension;
            toRear = rearExtension;
            moveTicks = 0;
            moveDuration = duration;
        }

        void idle(int ticks) {
            for (int i = 0; i < ticks; i++) {
                if (leadingGround != null && ++ticksIntoCycle >= ROAD_CYCLE) {
                    ticksIntoCycle = 0;
                    scene.world().moveSection(leadingGround, new Vec3(-2 * ROAD_LENGTH, 0, 0), 0);
                    ElementLink<WorldSectionElement> passed = leadingGround;
                    leadingGround = trailingGround;
                    trailingGround = passed;
                    scrollGround();
                }

                if (moveTicks < moveDuration) {
                    moveTicks++;
                    double progress = moveTicks / (double) moveDuration;
                    frontHeight = fromFront + (toFront - fromFront) * progress;
                    rearHeight = fromRear + (toRear - fromRear) * progress;
                }

                holdWheels(front, frontHeight);
                holdWheels(rear, rearHeight);
                scene.idle(1);
            }
        }

        private void settle(double extension) {
            frontHeight = rearHeight = toFront = toRear = extension;
            moveDuration = 0;
            Vec3 lift = new Vec3(0, offset(extension), 0);
            scene.world().moveSection(car, lift, 0);
            scene.special().moveParrot(parrot, lift, 0);
        }

        private void scrollGround() {
            Vec3 scroll = new Vec3(ROAD_LENGTH, 0, 0);
            scene.world().moveSection(leadingGround, scroll, ROAD_CYCLE);
            scene.world().moveSection(trailingGround, scroll, ROAD_CYCLE);
        }

        private void holdWheels(List<BlockPos> wheels, double extension) {
            scene.addInstruction(ponder -> {
                for (BlockPos pos : wheels) {
                    if (ponder.getWorld().getBlockEntity(pos) instanceof HeavyWheelHolder wheel) {
                        wheel.heavysuspension$wheel().heldExtension().hold(extension);
                    }
                }
            });
        }

        private static double heightAt(double x, double frontExtension, double rearExtension) {
            double slope = (offset(rearExtension) - offset(frontExtension)) / AXLE_DISTANCE;
            return average(frontExtension, rearExtension) + (x - BODY_CENTER.x) * slope;
        }

        private static double average(double frontExtension, double rearExtension) {
            return (offset(frontExtension) + offset(rearExtension)) / 2;
        }

        private static double pitch(double frontExtension, double rearExtension) {
            return Math.toDegrees(Math.asin((offset(rearExtension) - offset(frontExtension)) / AXLE_DISTANCE));
        }

        private static double offset(double extension) {
            return extension - TIRE_DROP;
        }
    }
}
