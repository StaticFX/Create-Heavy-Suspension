package de.staticfx.heavysuspension.vehicle;

import dev.ryanhcode.sable.api.physics.mass.MassData;
import de.staticfx.heavysuspension.physics.data.BodyMotion;
import de.staticfx.heavysuspension.physics.data.VelocityChange;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class BodyResponse {
    private BodyResponse() {
    }

    public static double maxStableDamping(MassData massData, Vec3 contact, Vec3 direction, int wheelCount, double share) {
        return share / wheelCount * effectiveMass(massData, contact, direction);
    }

    public static double effectiveMass(MassData massData, Vec3 contact, Vec3 direction) {
        if (massData == null || direction.lengthSqr() == 0) {
            return Double.NaN;
        }

        return 1 / (massData.getInverseMass() + turnResponse(massData, contact, direction.normalize()));
    }

    public static VelocityChange velocityChange(MassData massData, Vec3 impulse, Vec3 momentAboutOrigin) {
        if (massData == null) {
            return VelocityChange.NONE;
        }

        Vector3dc centerOfMass = massData.getCenterOfMass();
        Vec3 moment = momentAboutOrigin.subtract(new Vec3(centerOfMass.x(), centerOfMass.y(), centerOfMass.z()).cross(impulse));
        Vector3d turn = massData.getInverseInertiaTensor().transform(new Vector3d(moment.x, moment.y, moment.z), new Vector3d());
        return new VelocityChange(impulse.scale(massData.getInverseMass()), BodyMotion.vec(turn));
    }

    public static double turnResponse(MassData massData, Vec3 contact, Vec3 along) {
        Vector3dc centerOfMass = massData.getCenterOfMass();
        Vec3 lever = contact.subtract(centerOfMass.x(), centerOfMass.y(), centerOfMass.z());
        Vector3d arm = new Vector3d(lever.x, lever.y, lever.z).cross(along.x, along.y, along.z);
        Vector3d turn = massData.getInverseInertiaTensor().transform(arm, new Vector3d());
        return arm.dot(turn);
    }
}
