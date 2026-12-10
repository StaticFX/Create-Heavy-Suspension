package de.staticfx.heavysuspension.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import de.staticfx.heavysuspension.wheel.HeavyWheelHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlock", remap = false)
public abstract class WheelMountBlockMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void heavysuspension$stackTires(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
                                            InteractionHand hand, BlockHitResult hit,
                                            CallbackInfoReturnable<ItemInteractionResult> cir) {
        Direction face = hit.getDirection();
        if (level.isClientSide || face != state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING) && face != Direction.DOWN) {
            return;
        }

        if (level.getBlockEntity(pos) instanceof HeavyWheelHolder holder
                && holder.heavysuspension$wheel().tires().use(held, holder.heavysuspension$mountedTire(), player)) {
            cir.setReturnValue(ItemInteractionResult.CONSUME);
        }
    }

    @Inject(method = "onRemove", at = @At("HEAD"))
    private void heavysuspension$dropStackedTires(BlockState state, Level level, BlockPos pos, BlockState newState,
                                                  boolean isMoving, CallbackInfo ci) {
        if (state.getBlock() != newState.getBlock() && level.getBlockEntity(pos) instanceof HeavyWheelHolder holder) {
            holder.heavysuspension$wheel().tires().drop(level, pos,
                    state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING), holder.heavysuspension$mountedTire());
        }
    }

    @ModifyArg(method = "getRequiredItems", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/schematics/requirement/ItemRequirement$StrictNbtStackRequirement;<init>(Lnet/minecraft/world/item/ItemStack;Lcom/simibubi/create/content/schematics/requirement/ItemRequirement$ItemUseType;)V"),
            index = 0)
    private ItemStack heavysuspension$requireStackedTires(ItemStack tire, @Local(argsOnly = true) BlockEntity blockEntity) {
        return blockEntity instanceof HeavyWheelHolder holder ? tire.copyWithCount(holder.heavysuspension$wheel().tires().count()) : tire;
    }
}
