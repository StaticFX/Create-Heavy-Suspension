package de.staticfx.heavysuspension.physics.data;

import java.util.List;

public record VehicleInput(MassProperties mass, List<Wheel> wheels, double timeStep) {}
