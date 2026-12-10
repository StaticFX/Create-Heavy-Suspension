package de.staticfx.heavysuspension.wheel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RideHeight {
    private static final double LOWEST = 0.6;
    private static final double HIGHEST = 0.05;
    private static final double NOT_CONTROLLED = -1;
    private static final double MAX_SIGNAL = 15;

    private RideHeight() {
    }

    public static boolean controlled(double rideHeight) {
        return rideHeight >= 0;
    }

    public static double share(double rideHeight) {
        return (LOWEST - rideHeight) / (LOWEST - HIGHEST);
    }

    public static double of(BlockEntity wheel) {
        Level level = wheel.getLevel();
        BlockPos below = wheel.getBlockPos().below();
        if (level == null || !level.getBlockState(below).isSignalSource()) {
            return NOT_CONTROLLED;
        }

        double signal = level.getSignal(below, Direction.DOWN);
        return LOWEST + (HIGHEST - LOWEST) * signal / MAX_SIGNAL;
    }
}
