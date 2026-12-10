package de.staticfx.heavysuspension.debug;

import com.mojang.logging.LogUtils;
import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import de.staticfx.heavysuspension.wheel.DriveStress;
import de.staticfx.heavysuspension.wheel.Suspension;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class SuspensionDebug {
    private static final Logger LOGGER = LogUtils.getLogger();

    private SuspensionDebug() {
    }

    public static void logWheel(BlockEntity wheel, Suspension suspension, DriveStress stress, Vec3 contactVelocity, Vec3i hitNormal, Vec3 offroadForce, Vec3 grip) {
        if (!HeavySuspensionConfig.debugLogging() || wheel.getLevel() == null) {
            return;
        }

        LOGGER.info("[HS] tick={} wheel={} compression={} impulse={} offroadImpulse={} hitNormal={} offroadForce={} contactVelocity={} grip={} position={} mass={} bodyVelocity={} localVelocity={} effort={} stressFactor={}",
                wheel.getLevel().getGameTime(),
                wheel.getBlockPos().toShortString(),
                format(suspension.compression()),
                format(suspension.impulse()),
                format(suspension.offroadImpulse()),
                hitNormal.toShortString(),
                vector(offroadForce),
                vector(contactVelocity),
                vector(grip),
                vector(suspension.position()),
                format(suspension.mass()),
                vector(suspension.bodyVelocity()),
                vector(suspension.localVelocity()),
                format(stress.lastEffort()),
                format(stress.stressFactor()));
    }

    private static String vector(Vec3 vector) {
        return String.format("%.3f, %.3f, %.3f", vector.x, vector.y, vector.z);
    }

    private static String format(double value) {
        return String.format("%.3f", value);
    }
}
