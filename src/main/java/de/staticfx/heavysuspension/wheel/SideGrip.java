package de.staticfx.heavysuspension.wheel;

import net.minecraft.world.phys.Vec3;

public final class SideGrip {
    private static final double OFFROAD_SIDE_GRIP = 0.6;
    private static final double STABLE_SHARE = 1;

    private final Suspension suspension;

    SideGrip(Suspension suspension) {
        this.suspension = suspension;
    }

    public static double offroadImpulse(double sideSpeed, double surfaceBraking, double strengthMul, double timeStep) {
        return -OFFROAD_SIDE_GRIP * sideSpeed * surfaceBraking * strengthMul * timeStep;
    }

    public double impulse(double offroadImpulse, Vec3 side, double strengthMul, double timeStep) {
        double offroadGrip = OFFROAD_SIDE_GRIP * strengthMul * timeStep;
        if (!suspension.solved() || offroadGrip <= 0) {
            return offroadImpulse;
        }

        double stableGrip = suspension.maxStableDamping(side, STABLE_SHARE);
        return Double.isFinite(stableGrip) ? offroadImpulse * Math.max(1, stableGrip / offroadGrip) : offroadImpulse;
    }
}
