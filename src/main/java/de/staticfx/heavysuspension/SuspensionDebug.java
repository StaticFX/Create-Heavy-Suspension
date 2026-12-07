package de.staticfx.heavysuspension;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class SuspensionDebug {
    private static final Logger LOGGER = LogUtils.getLogger();

    private SuspensionDebug() {
    }

    public static void logWheel(BlockEntity wheel, double compression, double impulse, double offroadImpulse, Vec3i hitNormal, Vec3 offroadDirection, Vec3 contactVelocity, Vec3 grip, Vec3 position) {
        if (!HeavySuspensionConfig.debugLogging() || wheel.getLevel() == null) {
            return;
        }

        LOGGER.info("[HS] tick={} wheel={} compression={} impulse={} offroadImpulse={} hitNormal={} offroadForce={} contactVelocity={} grip={} position={}",
                wheel.getLevel().getGameTime(),
                wheel.getBlockPos().toShortString(),
                format(compression),
                format(impulse),
                format(offroadImpulse),
                hitNormal.toShortString(),
                vector(offroadDirection),
                vector(contactVelocity),
                vector(grip),
                vector(position));
    }

    private static String vector(Vec3 vector) {
        return String.format("%.3f, %.3f, %.3f", vector.x, vector.y, vector.z);
    }

    private static String format(double value) {
        return String.format("%.3f", value);
    }
}
