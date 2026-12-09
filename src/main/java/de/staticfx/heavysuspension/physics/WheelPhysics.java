package de.staticfx.heavysuspension.physics;


import de.staticfx.heavysuspension.physics.data.VehicleInput;
import de.staticfx.heavysuspension.physics.data.VehicleLoadDistribution;
import de.staticfx.heavysuspension.physics.data.VehicleSolveInput;
import de.staticfx.heavysuspension.physics.data.WheelInput;
import de.staticfx.heavysuspension.physics.data.WheelTuning;

import java.util.Optional;

public interface WheelPhysics {
    Optional<WheelTuning> tuneWheel(WheelInput input);
    Optional<VehicleLoadDistribution> calculateVehicleLoadDistribution(VehicleInput input);
    Optional<double[]> solveVehicle(VehicleSolveInput input);
}