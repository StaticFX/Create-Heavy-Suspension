package de.staticfx.heavysuspension.content;

import de.staticfx.heavysuspension.HeavySuspension;
import de.staticfx.heavysuspension.wheel.HeavyWheel;
import de.staticfx.heavysuspension.wheel.RideHeight;
import de.staticfx.heavysuspension.wheel.WheelReadout;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.text.DecimalFormat;
import java.util.List;

public final class SuspensionGoggles {
    private static final DecimalFormat MASS = new DecimalFormat("#,##0");

    private SuspensionGoggles() {
    }

    public static void add(List<Component> tooltip, HeavyWheel wheel, BlockEntity mount) {
        WheelReadout readout = wheel.readout();
        lang().translate("goggles.suspension").forGoggles(tooltip);
        line(tooltip, "goggles.load", lang().translate("goggles.mass", MASS.format(readout.load())).component());
        line(tooltip, "goggles.compression", percent(readout.compressionShare()));
        if (RideHeight.controlled(readout.rideHeight()) && StiffnessBehaviour.autoLevelOf(mount)) {
            line(tooltip, "goggles.ride_height", percent(RideHeight.share(readout.rideHeight())));
        }
    }

    private static Component percent(double share) {
        return Component.literal(Math.round(share * 100) + "%");
    }

    private static void line(List<Component> tooltip, String key, Component value) {
        lang().translate(key)
                .style(ChatFormatting.GRAY)
                .space()
                .add(value.copy().withStyle(ChatFormatting.AQUA))
                .forGoggles(tooltip, 1);
    }

    private static LangBuilder lang() {
        return new LangBuilder(HeavySuspension.MOD_ID);
    }
}
