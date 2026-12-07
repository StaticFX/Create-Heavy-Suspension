package de.staticfx.heavysuspension;

import de.staticfx.heavysuspension.ponder.HeavySuspensionPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = HeavySuspension.MOD_ID, value = Dist.CLIENT)
public class HeavySuspensionClient {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new HeavySuspensionPonderPlugin());
    }
}
