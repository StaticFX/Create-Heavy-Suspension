package de.staticfx.heavysuspension.wheel;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class Tires {
    public static final double SPACING = 0.9375;
    private static final int RAYS_PER_TIRE = 3;
    private static final double LOAD_SENSITIVITY = 0.2;
    private static final String COUNT_KEY = "HeavySuspensionTires";
    private static final ResourceLocation TIRE_COMPONENT = ResourceLocation.fromNamespaceAndPath("offroad", "tire");

    private final KineticBlockEntity wheel;
    private int count = 1;
    private ItemStack kind = ItemStack.EMPTY;

    Tires(KineticBlockEntity wheel) {
        this.wheel = wheel;
    }

    public int count() {
        return count;
    }

    public int extra() {
        return count - 1;
    }

    double gripMultiplier() {
        return Math.pow(count, LOAD_SENSITIVITY);
    }

    public boolean use(ItemStack held, ItemStack mounted, Player player) {
        if (mounted.isEmpty()) {
            return false;
        }

        if (held.isEmpty() && player.isShiftKeyDown()) {
            if (count <= 1) {
                return false;
            }
            setCount(count - 1);
            player.getInventory().placeItemBackInInventory(mounted.copyWithCount(1));
            playSound(SoundEvents.ITEM_PICKUP);
            return true;
        }

        if (ItemStack.isSameItemSameComponents(held, mounted)) {
            if (count < HeavySuspensionConfig.maxTires()) {
                setCount(count + 1);
                if (!player.hasInfiniteMaterials()) {
                    held.shrink(1);
                }
                playSound(SoundEvents.ITEM_FRAME_ADD_ITEM);
            }
            return true;
        }

        if (count > 1 && (held.isEmpty() || isTire(held))) {
            player.getInventory().placeItemBackInInventory(mounted.copyWithCount(count - 1));
            setCount(1);
        }
        return false;
    }

    public void tick(ItemStack mounted) {
        Level level = wheel.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }

        if (count > 1 && !kind.isEmpty() && !ItemStack.isSameItemSameComponents(kind, mounted)) {
            drop(level, wheel.getBlockPos(), wheel.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING), kind);
        }
        if (!mounted.isEmpty() && !ItemStack.isSameItemSameComponents(kind, mounted)) {
            kind = mounted.copyWithCount(1);
        }
    }

    public void drop(Level level, BlockPos pos, Direction facing, ItemStack tire) {
        if (count <= 1 || tire.isEmpty()) {
            return;
        }

        BlockPos dropPos = pos.relative(facing);
        Containers.dropItemStack(level, dropPos.getX(), dropPos.getY(), dropPos.getZ(), tire.copyWithCount(count - 1));
        setCount(1);
    }

    public void preview(int count) {
        this.count = Math.max(1, count);
    }

    public void clear() {
        count = 1;
    }

    public Vec3 rayStart(int ray, Vec3 center, Direction facing, Vector3dc forward, double yaw) {
        int tire = (ray + 1) / RAYS_PER_TIRE;
        int along = along(ray);
        Vector3d outward = new Vector3d(facing.getStepX(), 0, facing.getStepZ()).rotateY(yaw).mul(tire * SPACING);
        return center.add(forward.x() * along + outward.x, forward.y() * along, forward.z() * along + outward.z);
    }

    public static int along(int ray) {
        return (ray + 1) % RAYS_PER_TIRE - 1;
    }

    public int lastRay(int offroadLastRay) {
        return offroadLastRay + RAYS_PER_TIRE * extra();
    }

    public void write(CompoundTag tag) {
        if (count > 1) {
            tag.putInt(COUNT_KEY, count);
        }
    }

    public void read(CompoundTag tag) {
        count = tag.contains(COUNT_KEY) ? Math.max(1, tag.getInt(COUNT_KEY)) : 1;
    }

    private static boolean isTire(ItemStack stack) {
        DataComponentType<?> tire = BuiltInRegistries.DATA_COMPONENT_TYPE.get(TIRE_COMPONENT);
        return tire != null && stack.has(tire);
    }

    private void setCount(int count) {
        this.count = count;
        wheel.setChanged();
        wheel.sendData();
    }

    private void playSound(SoundEvent sound) {
        Level level = wheel.getLevel();
        if (level != null) {
            level.playSound(null, wheel.getBlockPos(), sound, SoundSource.PLAYERS, 0.75F, 0.8F + level.random.nextFloat() * 0.4F);
        }
    }
}
