package de.staticfx.heavysuspension.physics.data;

public record WheelInput(
        double totalMass,
        double normalMass,
        double loadFraction,
        double stiffnessMultiplier,
        int wheelCount,
        int touchingCount,
        double timeStep) {}
