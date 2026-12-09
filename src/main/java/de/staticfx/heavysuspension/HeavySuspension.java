package de.staticfx.heavysuspension;

import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import de.staticfx.heavysuspension.physics.PhysicsProvider;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(HeavySuspension.MOD_ID)
public class HeavySuspension {
    public static final String MOD_ID = "cheavysuspension";
    private static final String WHEEL_MOUNT = "dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity";

    public HeavySuspension(ModContainer container) throws ClassNotFoundException {
        Class.forName(WHEEL_MOUNT, false, HeavySuspension.class.getClassLoader());
        container.registerConfig(ModConfig.Type.COMMON, HeavySuspensionConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, HeavySuspensionConfig.SERVER_SPEC);
        PhysicsProvider.loadProvider();
    }
}
