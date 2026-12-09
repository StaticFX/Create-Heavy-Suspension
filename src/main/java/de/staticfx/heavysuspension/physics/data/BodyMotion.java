package de.staticfx.heavysuspension.physics.data;

import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public record BodyMotion(Vec3 linearVelocity, Vec3 angularVelocity, Vec3 gravity) {
    public static BodyMotion of(Pose3d pose, RigidBodyHandle handle, Level level) {
        Vector3d linear = pose.transformNormalInverse(handle.getLinearVelocity(new Vector3d()));
        Vector3d angular = pose.transformNormalInverse(handle.getAngularVelocity(new Vector3d()));
        Vector3d gravity = pose.transformNormalInverse(DimensionPhysicsData.getGravity(level, pose.position()));
        return new BodyMotion(vec(linear), vec(angular), vec(gravity));
    }

    public static Vec3 vec(Vector3dc vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }
}
