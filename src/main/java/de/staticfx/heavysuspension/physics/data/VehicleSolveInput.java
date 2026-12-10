package de.staticfx.heavysuspension.physics.data;

import java.util.List;

public record VehicleSolveInput(MassProperties mass, List<SolverWheel> wheels, BodyMotion motion, VelocityChange otherForces, double timeStep) {}
