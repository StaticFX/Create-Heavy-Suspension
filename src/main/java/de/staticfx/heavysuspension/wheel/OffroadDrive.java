package de.staticfx.heavysuspension.wheel;

import net.minecraft.world.phys.Vec3;

public record OffroadDrive(
        Vec3 forward,
        double speed,
        float kineticSpeed,
        double brakeStrength,
        double brakingFriction,
        double surfaceBraking,
        double strengthMul,
        double timeStep) {
}
