package de.staticfx.heavysuspension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.staticfx.heavysuspension.debug.TerrainRays;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class TerrainRayRenderer {
    private static final int HIT = 0xFF55FF55;
    private static final int MISS = 0xFFFF5555;
    private static final int MARK = 0xFFFFFF55;
    private static final int TIRE = 0xFF55FFFF;
    private static final double MARK_SIZE = 0.08;
    private static final int TIRE_SEGMENTS = 32;
    private static final double MAX_REACH = 0.65 + 0.25;

    private TerrainRayRenderer() {
    }

    public static void render(TerrainRays rays, BlockPos origin, PoseStack ms, MultiBufferSource buffer) {
        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        PoseStack.Pose pose = ms.last();
        Vec3 offset = Vec3.atLowerCornerOf(origin);

        for (TerrainRays.Ray ray : rays.rays()) {
            Vec3 start = ray.start().subtract(offset);
            if (ray.hit() == null) {
                line(lines, pose, start, ray.end().subtract(offset), MISS);
                continue;
            }

            Vec3 hit = ray.hit().subtract(offset);
            line(lines, pose, start, hit, HIT);
            line(lines, pose, hit.add(-MARK_SIZE, 0, 0), hit.add(MARK_SIZE, 0, 0), MARK);
            line(lines, pose, hit.add(0, 0, -MARK_SIZE), hit.add(0, 0, MARK_SIZE), MARK);
        }

        double ground = rays.groundBelowCenter();
        boolean touching = rays.wheelCenter().y - ground <= rays.radius() + MAX_REACH;
        if (Double.isFinite(ground) && rays.radius() > 0 && touching) {
            Vec3 center = new Vec3(rays.wheelCenter().x, ground + rays.radius(), rays.wheelCenter().z).subtract(offset);
            tire(lines, pose, center, rays.forward(), rays.radius());
        }
    }

    private static void tire(VertexConsumer lines, PoseStack.Pose pose, Vec3 center, Vec3 forward, double radius) {
        Vec3 along = new Vec3(forward.x, 0, forward.z).normalize();
        Vec3 previous = null;
        for (int i = 0; i <= TIRE_SEGMENTS; i++) {
            double angle = Math.PI * 2 * i / TIRE_SEGMENTS;
            Vec3 point = center.add(along.scale(Math.cos(angle) * radius)).add(0, Math.sin(angle) * radius, 0);
            if (previous != null) {
                line(lines, pose, previous, point, TIRE);
            }
            previous = point;
        }
    }

    private static void line(VertexConsumer lines, PoseStack.Pose pose, Vec3 from, Vec3 to, int color) {
        Vec3 normal = to.subtract(from).normalize();
        lines.addVertex(pose, (float) from.x, (float) from.y, (float) from.z).setColor(color).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        lines.addVertex(pose, (float) to.x, (float) to.y, (float) to.z).setColor(color).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
