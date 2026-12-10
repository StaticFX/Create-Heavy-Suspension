package de.staticfx.heavysuspension.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.client.StackedTireRenderer;
import de.staticfx.heavysuspension.client.TerrainRayRenderer;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountRenderer", remap = false)
public abstract class WheelMountRendererMixin {
    @Unique
    private int heavysuspension$tires = 1;

    @Unique
    private BlockEntity heavysuspension$mount;

    @Inject(method = "renderSafe(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"))
    private void heavysuspension$countTires(BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                                            int light, int overlay, CallbackInfo ci) {
        heavysuspension$tires = be instanceof HeavyWheelHolder holder ? holder.heavysuspension$wheel().tires().count() : 1;
        heavysuspension$mount = be;
    }

    @Inject(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("TAIL"))
    private void heavysuspension$renderRays(CallbackInfo ci, @Local(argsOnly = true) PoseStack ms, @Local(argsOnly = true) MultiBufferSource buffer) {
        if (heavysuspension$mount instanceof HeavyWheelHolder holder && Minecraft.getInstance().getEntityRenderDispatcher().shouldRenderHitBoxes()) {
            TerrainRayRenderer.render(holder.heavysuspension$wheel().rays(), heavysuspension$mount.getBlockPos(), ms, buffer);
        }
    }

    @Inject(method = "renderSafe(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"))
    private void heavysuspension$countKineticTires(KineticBlockEntity be, float partialTicks,
                                                   PoseStack ms, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        heavysuspension$countTires(be, partialTicks, ms, buffer, light, overlay, ci);
    }

    @WrapOperation(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/render/SuperByteBuffer;renderInto(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V", ordinal = 3))
    private void heavysuspension$renderModelTires(SuperByteBuffer wheel, PoseStack ms, VertexConsumer consumer, Operation<Void> original,
                                                  @Local(name = "rotation") Vec3 rotation,
                                                  @Local(name = "model") ResourceLocation model,
                                                  @Local(ordinal = 0, argsOnly = true) int light) {
        StackedTireRenderer.render(ms, heavysuspension$tires,
                Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(model)), rotation, tire -> {
                    if (tire > 0) {
                        wheel.light(light).translate(-0.5F, 0.0F, -0.5F);
                    }
                    original.call(wheel, ms, consumer);
                });
    }

    @WrapOperation(method = "renderSafe(Ldev/ryanhcode/offroad/content/blocks/wheel_mount/WheelMountBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private void heavysuspension$renderItemTires(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int light, int overlay,
                                                 PoseStack ms, MultiBufferSource buffer, Level level, int seed, Operation<Void> original,
                                                 @Local(name = "rotation") Vec3 rotation) {
        StackedTireRenderer.render(ms, heavysuspension$tires, renderer.getModel(stack, level, null, seed), rotation,
                tire -> original.call(renderer, stack, context, light, overlay, ms, buffer, level, seed));
    }
}
