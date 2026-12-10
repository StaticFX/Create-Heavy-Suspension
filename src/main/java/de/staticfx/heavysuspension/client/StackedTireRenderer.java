package de.staticfx.heavysuspension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntConsumer;

public final class StackedTireRenderer {
    private static final float FALLBACK_WIDTH = 0.875F;
    private static final float GAP = -0.125F;
    private static final float MIN_WIDTH = 0.1F;
    private static final Map<BakedModel, Float> WIDTHS = new WeakHashMap<>();

    private StackedTireRenderer() {
    }

    public static void render(PoseStack ms, int count, BakedModel model, Vec3 rotation, IntConsumer drawTire) {
        Vector3f axle = axle(rotation);
        float spacing = (model == null ? FALLBACK_WIDTH : WIDTHS.computeIfAbsent(model, m -> width(m, axle))) + GAP;
        for (int tire = 0; tire < count; tire++) {
            ms.pushPose();
            ms.translate(-axle.x * spacing * tire, -axle.y * spacing * tire, -axle.z * spacing * tire);
            drawTire.accept(tire);
            ms.popPose();
        }
    }

    private static Vector3f axle(Vec3 rotation) {
        Quaternionf tireRotation = new Quaternionf()
                .rotateX((float) Math.toRadians(rotation.x))
                .rotateY((float) Math.toRadians(rotation.y))
                .rotateZ((float) Math.toRadians(rotation.z));
        return tireRotation.conjugate().transform(new Vector3f(0, 0, 1));
    }

    private static float width(BakedModel model, Vector3f axle) {
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;
        RandomSource random = RandomSource.create(42);
        for (Direction side : sidesAndNone()) {
            for (BakedQuad quad : model.getQuads(null, side, random, ModelData.EMPTY, null)) {
                int[] vertices = quad.getVertices();
                int stride = vertices.length / 4;
                for (int vertex = 0; vertex < 4; vertex++) {
                    int offset = vertex * stride;
                    float along = Float.intBitsToFloat(vertices[offset]) * axle.x
                            + Float.intBitsToFloat(vertices[offset + 1]) * axle.y
                            + Float.intBitsToFloat(vertices[offset + 2]) * axle.z;
                    min = Math.min(min, along);
                    max = Math.max(max, along);
                }
            }
        }

        float width = max - min;
        return Float.isFinite(width) && width > MIN_WIDTH ? width : FALLBACK_WIDTH;
    }

    private static Direction[] sidesAndNone() {
        Direction[] sides = new Direction[Direction.values().length + 1];
        System.arraycopy(Direction.values(), 0, sides, 0, Direction.values().length);
        return sides;
    }
}
