package de.staticfx.heavysuspension.debug;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class TerrainRays {
    public record Ray(Vec3 start, Vec3 end, Vec3 hit) {
    }

    private final List<Ray> rays = new ArrayList<>();
    private List<Ray> finished = List.of();
    private Vec3 wheelCenter = Vec3.ZERO;
    private Vec3 forward = new Vec3(0, 0, 1);
    private float radius;

    public void begin(Vec3 wheelCenter, Vec3 forward) {
        rays.clear();
        this.wheelCenter = wheelCenter;
        this.forward = forward;
    }

    public void cast(Vec3 start, Vec3 end) {
        rays.add(new Ray(start, end, null));
    }

    public void hit(Vec3 hit) {
        if (!rays.isEmpty()) {
            Ray last = rays.removeLast();
            rays.add(new Ray(last.start(), last.end(), hit));
        }
    }

    public void finish(float radius) {
        this.radius = radius;
        finished = List.copyOf(rays);
    }

    public List<Ray> rays() {
        return finished;
    }

    public Vec3 wheelCenter() {
        return wheelCenter;
    }

    public Vec3 forward() {
        return forward;
    }

    public float radius() {
        return radius;
    }

    public double groundBelowCenter() {
        double highest = Double.NEGATIVE_INFINITY;
        for (Ray ray : finished) {
            if (ray.hit() != null && ray.hit().y <= wheelCenter.y) {
                highest = Math.max(highest, ray.hit().y);
            }
        }
        return highest;
    }
}
