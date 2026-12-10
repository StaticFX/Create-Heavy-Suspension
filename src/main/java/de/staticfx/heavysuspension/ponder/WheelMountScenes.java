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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class WheelMountScenes {
    private static final double TIRE_DROP = 1.5 - 31 / 32.0;
    private static final double AXLE_DISTANCE = 3;
    private static final Vec3 BODY_CENTER = new Vec3(22, 2.5, 4.5);
    private static final int ROAD_LENGTH = 48;
    private static final int ROAD_CYCLE = 400;
    private static final float WHEEL_RPM = 23.7f;
    private static final ResourceLocation TIRE = ResourceLocation.fromNamespaceAndPath("offroad", "tire");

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

    public static void stacking(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wheel_mount_stacking", "Stacking Tires on Wheel Mounts");
        Ride ride = Ride.setUp(scene, util, 0.45);
        ItemStack tire = BuiltInRegistries.ITEM.get(TIRE).getDefaultInstance();

        scene.overlay().showText(90)
                .text("Wheel Mounts can hold more than one Tire")
                .attachKeyFrame()
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(110);

        scene.overlay().showControls(ride.onBody(ride.frontWheel), Pointing.DOWN, 40).rightClick().withItem(tire);
        ride.idle(10);
        ride.setTires(ride.frontLeft, 2);
        scene.overlay().showText(90)
                .text("Right-click with the same Tire to stack another one")
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(110);

        scene.overlay().showControls(ride.onBody(ride.frontWheel), Pointing.DOWN, 40).rightClick().withItem(tire);
        ride.idle(10);
        ride.setTires(ride.frontLeft, 3);
        scene.overlay().showText(90)
                .text("By default, up to 3 Tires fit on one Wheel Mount")
                .colored(PonderPalette.INPUT)
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(110);

        ride.setTires(ride.allWheels(), 3);
        ride.startDriving();
        ride.idle(30);
        ride.load();
        ride.idle(10);
        ride.moveTo(0.4, 0.42, 20);
        ride.idle(30);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, ride, ride.frontWheels(), 110);
        scene.overlay().showText(110)
                .text("Each extra Tire spreads the weight over more rubber, giving the wheel more Grip")
                .attachKeyFrame()
                .colored(PonderPalette.GREEN)
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        ride.idle(130);

        scene.overlay().showText(110)
                .text("Two Tires grip about 15%% better, three about 25%%, so heavy vehicles slide less")
                .pointAt(ride.onBody(ride.loadPoint))
                .placeNearTarget();
        ride.idle(130);

        scene.overlay().showControls(ride.onBody(ride.frontWheel), Pointing.DOWN, 40).rightClick().whileSneaking();
        ride.idle(10);
        ride.setTires(ride.frontLeft, 2);
        scene.overlay().showText(100)
                .text("Sneak and right-click with an empty hand to take a Tire off")
                .attachKeyFrame()
                .pointAt(ride.onBody(ride.frontWheel))
                .placeNearTarget();
        scene.markAsFinished();
        ride.idle(120);
    }

    public static void rideHeight(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wheel_mount_ride_height", "Air Suspension on Wheel Mounts");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);

        SingleMount mount = new SingleMount(scene, util, 0.45);
        scene.rotateCameraY(-40);
        mount.idle(30);

        scene.overlay().showText(90)
                .text("Wheel Mounts in Auto mode can work as an Air Suspension")
                .attachKeyFrame()
                .pointAt(mount.on(mount.wheel))
                .placeNearTarget();
        mount.idle(110);

        mount.attachLink();
        mount.idle(15);
        scene.overlay().showText(100)
                .text("Place a Redstone source like a Redstone Link below the Wheel Mount")
                .attachKeyFrame()
                .pointAt(mount.on(mount.link))
                .placeNearTarget();
        mount.idle(120);

        mount.moveTo(0.05, 30);
        mount.idle(40);
        scene.overlay().showText(70)
                .text("Signal 0")
                .colored(PonderPalette.INPUT)
                .pointAt(mount.on(mount.link))
                .placeNearTarget();
        mount.idle(15);
        scene.overlay().showText(90)
                .text("Without a signal, the vehicle sits at its lowest height")
                .pointAt(mount.on(mount.top))
                .placeNearTarget();
        mount.idle(110);

        mount.moveTo(0.6, 40);
        mount.idle(50);
        scene.overlay().showText(70)
                .text("Signal 15")
                .colored(PonderPalette.INPUT)
                .pointAt(mount.on(mount.link))
                .placeNearTarget();
        mount.idle(15);
        scene.overlay().showText(90)
                .text("A stronger signal raises it, up to its highest height at 15")
                .pointAt(mount.on(mount.top))
                .placeNearTarget();
        mount.idle(110);

        mount.moveTo(0.35, 30);
        mount.idle(40);
        scene.overlay().showText(100)
                .text("The height stays the same no matter how much weight is loaded")
                .attachKeyFrame()
                .colored(PonderPalette.GREEN)
                .pointAt(mount.on(mount.top))
                .placeNearTarget();
        mount.idle(120);

        scene.overlay().showText(100)
                .text("Without a Redstone source below, the Wheel Mount rides at its normal height")
                .pointAt(mount.on(mount.wheel))
                .placeNearTarget();
        scene.markAsFinished();
        mount.idle(120);
    }

    private static class SingleMount {
        private static final BlockPos MOUNT = new BlockPos(2, 2, 1);
        private static final BlockPos LINK = new BlockPos(2, 1, 1);

        private final CreateSceneBuilder scene;
        private final SceneBuildingUtil util;
        private final ElementLink<WorldSectionElement> body;
        private final Vec3 wheel;
        private final Vec3 link;
        private final Vec3 top;
        private ElementLink<WorldSectionElement> linkSection;
        private double extension;
        private double from;
        private double to;
        private int moveTicks;
        private int moveDuration;

        SingleMount(CreateSceneBuilder scene, SceneBuildingUtil util, double extension) {
            this.scene = scene;
            this.util = util;
            this.extension = from = to = extension;
            body = scene.world().showIndependentSection(util.select().position(MOUNT), Direction.DOWN);
            scene.world().moveSection(body, new Vec3(0, Ride.offset(extension), 0), 0);
            wheel = util.vector().centerOf(2, 2, 2);
            link = util.vector().centerOf(LINK);
            top = util.vector().topOf(MOUNT);
        }

        Vec3 on(Vec3 point) {
            return point.add(0, Ride.offset(to), 0);
        }

        void attachLink() {
            linkSection = scene.world().showIndependentSection(util.select().position(LINK), Direction.DOWN);
            scene.world().moveSection(linkSection, new Vec3(0, Ride.offset(to), 0), 0);
        }

        void moveTo(double target, int duration) {
            Vec3 lift = new Vec3(0, Ride.offset(target) - Ride.offset(to), 0);
            scene.world().moveSection(body, lift, duration);
            if (linkSection != null) {
                scene.world().moveSection(linkSection, lift, duration);
            }
            from = to;
            to = target;
            moveTicks = 0;
            moveDuration = duration;
        }

        void idle(int ticks) {
            for (int i = 0; i < ticks; i++) {
                if (moveTicks < moveDuration) {
                    moveTicks++;
                    extension = from + (to - from) * moveTicks / (double) moveDuration;
                }
                double held = extension;
                scene.addInstruction(ponder -> {
                    if (ponder.getWorld().getBlockEntity(MOUNT) instanceof HeavyWheelHolder holder) {
                        holder.heavysuspension$wheel().heldExtension().hold(held);
                    }
                });
                scene.idle(1);
            }
        }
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
        private final List<BlockPos> frontLeft = List.of(new BlockPos(20, 2, 2));
        private final Vec3 dialPoint;
        private final Vec3 loadPoint;
        private final Vec3 frontWheel;
        private final List<ElementLink<WorldSectionElement>> attached = new ArrayList<>();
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

        List<BlockPos> allWheels() {
            return List.of(front.get(0), front.get(1), rear.get(0), rear.get(1));
        }

        void setTires(List<BlockPos> wheels, int count) {
            scene.addInstruction(ponder -> {
                for (BlockPos pos : wheels) {
                    if (ponder.getWorld().getBlockEntity(pos) instanceof HeavyWheelHolder wheel) {
                        wheel.heavysuspension$wheel().tires().preview(count);
                    }
                }
            });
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
            attach(util.select().fromTo(20, 3, 3, 20, 3, 5));
        }

        void attach(Selection blocks) {
            ElementLink<WorldSectionElement> section = scene.world().showIndependentSection(blocks, Direction.DOWN);
            scene.world().configureCenterOfRotation(section, BODY_CENTER);
            scene.world().moveSection(section, new Vec3(0, average(toFront, toRear), 0), 0);
            scene.world().rotateSection(section, 0, 0, pitch(toFront, toRear), 0);
            attached.add(section);
        }

        void moveTo(double frontExtension, double rearExtension, int duration) {
            Vec3 lift = new Vec3(0, average(frontExtension, rearExtension) - average(toFront, toRear), 0);
            double tilt = pitch(frontExtension, rearExtension) - pitch(toFront, toRear);
            Vec3 parrotShift = new Vec3(0, heightAt(21.5, frontExtension, rearExtension) - heightAt(21.5, toFront, toRear), 0);
            scene.world().moveSection(car, lift, duration);
            scene.world().rotateSection(car, 0, 0, tilt, duration);
            scene.special().moveParrot(parrot, parrotShift, duration);
            for (ElementLink<WorldSectionElement> section : attached) {
                scene.world().moveSection(section, lift, duration);
                scene.world().rotateSection(section, 0, 0, tilt, duration);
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

        static double offset(double extension) {
            return extension - TIRE_DROP;
        }
    }
}
