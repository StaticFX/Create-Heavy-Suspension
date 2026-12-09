package de.staticfx.heavysuspension.vehicle;

import dev.ryanhcode.sable.api.physics.mass.MassData;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public record MassSnapshot(double mass, double inverseMass, Matrix3dc inertiaTensor, Matrix3dc inverseInertiaTensor, Vector3dc centerOfMass) implements MassData {
    public static MassSnapshot of(MassData massData) {
        return new MassSnapshot(
                massData.getMass(),
                massData.getInverseMass(),
                new Matrix3d(massData.getInertiaTensor()),
                new Matrix3d(massData.getInverseInertiaTensor()),
                new Vector3d(massData.getCenterOfMass()));
    }

    @Override
    public double getMass() {
        return mass;
    }

    @Override
    public double getInverseMass() {
        return inverseMass;
    }

    @Override
    public Matrix3dc getInertiaTensor() {
        return inertiaTensor;
    }

    @Override
    public Matrix3dc getInverseInertiaTensor() {
        return inverseInertiaTensor;
    }

    @Override
    public Vector3dc getCenterOfMass() {
        return centerOfMass;
    }
}
