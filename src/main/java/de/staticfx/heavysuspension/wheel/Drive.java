package de.staticfx.heavysuspension.wheel;

import de.staticfx.heavysuspension.config.HeavySuspensionConfig;

public final class Drive {
    private static final double OFFROAD_DRIVE = 1.75;
    private static final double OFFROAD_BRAKE = 0.3;
    private static final double FREE_ROLLING = 0.2;
    private static final double STABLE_SHARE = 0.5;

    private final Suspension suspension;
    private final DriveStress stress;

    Drive(Suspension suspension, DriveStress stress) {
        this.suspension = suspension;
        this.stress = stress;
    }

    public double impulse(double offroadImpulse, OffroadDrive offroad, double traction) {
        if (!suspension.solved()) {
            return offroadImpulse;
        }

        double factor = Math.max(1, stress.driveFactor());
        double step = offroad.strengthMul() * offroad.timeStep();
        double push = offroad.kineticSpeed() * (1 - offroad.brakeStrength()) * offroad.surfaceBraking() * OFFROAD_DRIVE * offroad.timeStep() * factor;
        double brakeFriction = offroad.brakeStrength() * OFFROAD_BRAKE * offroad.surfaceBraking();
        double rollingFriction = offroad.brakingFriction() - brakeFriction;
        boolean freeRolling = offroad.kineticSpeed() == 0 && HeavySuspensionConfig.heavyDrive();
        if (freeRolling) {
            rollingFriction *= FREE_ROLLING;
        }

        stress.recordEffort(suspension.loads(), push, offroad.speed(), rollingFriction * factor * step);
        if (!HeavySuspensionConfig.heavyDrive()) {
            return offroadImpulse;
        }

        if (factor <= 1 && !freeRolling) {
            return Math.clamp(offroadImpulse, -traction, traction);
        }

        double offroadResistance = offroad.brakingFriction() * step;
        double brakeFactor = HeavySuspensionConfig.brakeScaling().apply(factor);
        double resistance = (rollingFriction * factor + brakeFriction * brakeFactor) * step;
        double stableResistance = suspension.maxStableDamping(offroad.forward(), STABLE_SHARE);
        if (Double.isFinite(stableResistance)) {
            resistance = Math.min(resistance, Math.max(offroadResistance, stableResistance));
        }

        return Math.clamp(push - offroad.speed() * resistance, -traction, traction);
    }
}
