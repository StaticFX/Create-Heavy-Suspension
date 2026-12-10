package de.staticfx.heavysuspension.physics.data;

import net.minecraft.world.phys.Vec3;

public record SolverWheel(Vec3 contact, double stiffnessMultiplier, boolean autoLevel, double loadFraction, double compression, double ageInSteps, double rideHeight) {}
