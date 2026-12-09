package de.staticfx.heavysuspension.wheel;

import net.minecraft.util.Mth;

public final class HeldExtension {
    private double extension = Double.NaN;
    private double lastExtension = Double.NaN;

    public void hold(double next) {
        lastExtension = isHeld() ? extension : next;
        extension = next;
    }

    public boolean isHeld() {
        return !Double.isNaN(extension);
    }

    public double lerp(float partialTick) {
        return Mth.lerp(partialTick, lastExtension, extension);
    }
}
