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

        if (!HeavySuspensionConfig.heavyDrive()) {
            return offroadImpulse;
        }

        if (factor <= 1 && !freeRolling) {
            return Math.clamp(offroadImpulse, -traction, traction);
        }

        double offroadResistance = offroad.brakingFriction() * step;
        double brakeFactor = HeavySuspensionConfig.brakeScaling().apply(factor);
        double rollingFactor = freeRolling ? HeavySuspensionConfig.driveForceScale(factor) : factor;
        double resistance = (rollingFriction * rollingFactor + brakeFriction * brakeFactor) * step;
        double stableResistance = suspension.maxStableDamping(offroad.forward(), STABLE_SHARE);
        if (Double.isFinite(stableResistance)) {
            resistance = Math.min(resistance, Math.max(offroadResistance, stableResistance));
        }

        double motorLimit = Math.abs(push) / factor * HeavySuspensionConfig.driveForceScale(factor);
        double impulse = Math.clamp(limitMotor(push - offroad.speed() * resistance, push, motorLimit), -traction, traction);
        stress.recordEffort(delivered(impulse, push) / motorLimit);
        return impulse;
    }

    private static double limitMotor(double impulse, double push, double motorLimit) {
        if (push == 0 || Math.signum(impulse) != Math.signum(push)) {
            return impulse;
        }

        return Math.signum(impulse) * Math.min(Math.abs(impulse), motorLimit);
    }

    private static double delivered(double impulse, double push) {
        return push != 0 && Math.signum(impulse) == Math.signum(push) ? Math.abs(impulse) : 0;
    }
}
