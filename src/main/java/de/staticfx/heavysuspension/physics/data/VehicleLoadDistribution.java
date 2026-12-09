package de.staticfx.heavysuspension.physics.data;

public record VehicleLoadDistribution(
        /**
         * each of the entries show how much percentage load of the total load sits on that wheel
         */
        double[] loadFractions) {
}
