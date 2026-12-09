package de.staticfx.heavysuspension.wheel;

import de.staticfx.heavysuspension.vehicle.BodyResponse;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.companion.math.Pose3d;
import net.minecraft.SharedConstants;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class ParkingGrip {
    private static final double STANDSTILL_SPEED = 0.5;
    private static final double GRIP_STRENGTH = 0.5;
    private static final double ANCHOR_PULL = 2.0;

    private final BlockEntity wheel;
    private final Suspension suspension;

    private Vec3 contactVelocity = Vec3.ZERO;
    private Vec3 lastContact;
    private long lastContactTick;
    private Vec3 anchor;
    private Vec3 anchorOffset = Vec3.ZERO;

    ParkingGrip(BlockEntity wheel, Suspension suspension) {
        this.wheel = wheel;
        this.suspension = suspension;
    }

    void track(Pose3d pose) {
        long tick = wheel.getLevel().getGameTime();
        if (tick == lastContactTick && lastContact != null) {
            return;
        }

        Vec3 contact = pose.transformPosition(suspension.contact());
        if (lastContact != null) {
            double seconds = (tick - lastContactTick) / (double) SharedConstants.TICKS_PER_SECOND;
            Vec3 worldVelocity = contact.subtract(lastContact).scale(1 / seconds);
            contactVelocity = pose.transformNormalInverse(worldVelocity);
        }

        if (anchor != null) {
            anchorOffset = pose.transformNormalInverse(contact.subtract(anchor));
        }

        lastContact = contact;
        lastContactTick = tick;
    }

    Vec3 force() {
        Vec3 sliding = suspension.alongGround(contactVelocity);
        if (suspension.impulse() <= 0 || suspension.vehicleDriven() || sliding.length() > STANDSTILL_SPEED) {
            anchor = null;
            return Vec3.ZERO;
        }

        if (anchor == null) {
            anchor = lastContact;
            anchorOffset = Vec3.ZERO;
        }

        Vec3 offset = suspension.alongGround(anchorOffset);
        Vec3 pull = sliding.scale(GRIP_STRENGTH).add(offset.scale(ANCHOR_PULL)).reverse();
        Vec3 grip = pull.scale(gripMass(pull));
        double limit = suspension.impulse();
        if (grip.length() <= limit) {
            return grip;
        }

        anchor = lastContact;
        anchorOffset = Vec3.ZERO;
        return grip.normalize().scale(limit);
    }

    public Vec3 contactVelocity() {
        return contactVelocity;
    }

    private double gripMass(Vec3 direction) {
        MassData massData = suspension.stepMass();
        double load = suspension.load();
        if (massData == null || direction.lengthSqr() == 0) {
            return load;
        }

        double turning = massData.getMass() * BodyResponse.turnResponse(massData, suspension.contact(), direction.normalize());
        if (!Double.isFinite(turning)) {
            return load;
        }

        return load / Math.max(1, turning);
    }
}
