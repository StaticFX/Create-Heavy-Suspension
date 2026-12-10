package de.staticfx.heavysuspension.ponder;

import de.staticfx.heavysuspension.HeavySuspension;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class HeavySuspensionPonderPlugin implements PonderPlugin {
    private static final ResourceLocation WHEEL_MOUNT = ResourceLocation.fromNamespaceAndPath("offroad", "wheel_mount");

    @Override
    public String getModId() {
        return HeavySuspension.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(WHEEL_MOUNT)
                .addStoryBoard("wheel_mount/auto", WheelMountScenes::stacking)
                .addStoryBoard("wheel_mount/ride_height", WheelMountScenes::rideHeight)
                .addStoryBoard("wheel_mount/auto", WheelMountScenes::auto)
                .addStoryBoard("wheel_mount/auto", WheelMountScenes::fixed);
    }
}
