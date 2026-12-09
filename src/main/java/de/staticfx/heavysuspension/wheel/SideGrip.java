package de.staticfx.heavysuspension.wheel;

import net.minecraft.world.phys.Vec3;

public final class SideGrip {
    private static final double OFFROAD_SIDE_GRIP = 0.6;

    private final Suspension suspension;

    SideGrip(Suspension suspension) {
        this.suspension = suspension;
    }

    public double impulse(double offroadImpulse, Vec3 side, double strengthMul, double timeStep) {
        double offroadGrip = OFFROAD_SIDE_GRIP * strengthMul * timeStep;
        if (!suspension.solved() || offroadGrip <= 0) {
            return offroadImpulse;
        }

        double stableGrip = suspension.maxStableDamping(side);
        if (!Double.isFinite(stableGrip)) {
            return offroadImpulse;
        }

        return offroadImpulse * Math.max(1, stableGrip / offroadGrip);
    }
}
