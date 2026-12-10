package de.staticfx.heavysuspension.physics.data;

import net.minecraft.world.phys.Vec3;

public record VelocityChange(Vec3 linear, Vec3 angular) {
    public static final VelocityChange NONE = new VelocityChange(Vec3.ZERO, Vec3.ZERO);
}
