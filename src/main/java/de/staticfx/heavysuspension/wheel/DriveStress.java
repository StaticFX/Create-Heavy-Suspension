package de.staticfx.heavysuspension.wheel;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.staticfx.heavysuspension.config.HeavySuspensionConfig;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;

public final class DriveStress {
    private static final double FACTOR_STEP = 0.05;
    private static final double DRIVE_FACTOR_STEP = 0.01;
    private static final double EFFORT_RISE_SPEEDUP = 4;
    private static final double EFFORT_FLOOR = 0.01;
    private static final String DRIVE_FACTOR_KEY = "HeavySuspensionDriveFactor";
    private static final String STRESS_FACTOR_KEY = "HeavySuspensionStressFactor";

    private final KineticBlockEntity wheel;

    private double targetDriveFactor = 1;
    private double driveFactor = 1;
    private float stressFactor = 1;
    private double effortSum;
    private int effortSamples;
    private double effort;
    private double lastEffort;

    DriveStress(KineticBlockEntity wheel) {
        this.wheel = wheel;
    }

    void updateTarget(double load) {
        targetDriveFactor = HeavySuspensionConfig.heavyDrive() ? Math.max(1, load / HeavySuspensionConfig.driveReferenceLoad()) : 1;
    }

    double driveFactor() {
        return driveFactor;
    }

    void recordEffort(double effort) {
        lastEffort = Double.isFinite(effort) ? Math.clamp(effort, 0, 1) : 0;
        effortSum += lastEffort;
        effortSamples++;
    }

    public void tick() {
        if (wheel.getLevel() == null || wheel.getLevel().isClientSide) {
            return;
        }

        boolean driveChanged = Math.abs(targetDriveFactor / driveFactor - 1) > DRIVE_FACTOR_STEP;
        if (driveChanged) {
            driveFactor = targetDriveFactor;
        }

        float next = nextStressFactor();
        boolean reset = next == 1 && stressFactor != 1;
        boolean stressChanged = reset || Math.abs(next / stressFactor - 1) > FACTOR_STEP;
        if (!driveChanged && !stressChanged) {
            return;
        }

        if (stressChanged) {
            stressFactor = next;
            if (wheel.hasNetwork()) {
                wheel.getOrCreateNetwork().updateStressFor(wheel, wheel.calculateStressApplied());
            }
        }
        wheel.setChanged();
        wheel.sendData();
    }

    public double lastEffort() {
        return lastEffort;
    }

    public float stressFactor() {
        return stressFactor;
    }

    public float fullStressFactor() {
        return HeavySuspensionConfig.driveStressScaling().apply(driveFactor);
    }

    public void write(CompoundTag tag) {
        tag.putDouble(DRIVE_FACTOR_KEY, driveFactor);
        tag.putFloat(STRESS_FACTOR_KEY, stressFactor);
    }

    public void read(CompoundTag tag) {
        if (tag.contains(DRIVE_FACTOR_KEY)) {
            driveFactor = Math.max(1, tag.getDouble(DRIVE_FACTOR_KEY));
            targetDriveFactor = driveFactor;
        }
        if (tag.contains(STRESS_FACTOR_KEY)) {
            stressFactor = Math.max(1, tag.getFloat(STRESS_FACTOR_KEY));
        }
    }

    private float nextStressFactor() {
        double measured = effortSamples == 0 ? 0 : effortSum / effortSamples;
        effortSum = 0;
        effortSamples = 0;

        if (!wheel.isOverStressed()) {
            double seconds = HeavySuspensionConfig.adaptiveStressResponse();
            if (measured > effort) {
                seconds /= EFFORT_RISE_SPEEDUP;
            }
            double rate = 1 - Math.exp(-1 / (seconds * SharedConstants.TICKS_PER_SECOND));
            effort += (measured - effort) * rate;
            if (effort < EFFORT_FLOOR) {
                effort = 0;
            }
        }

        float fullFactor = HeavySuspensionConfig.driveStressScaling().apply(driveFactor);
        if (!HeavySuspensionConfig.adaptiveStress()) {
            return fullFactor;
        }
        return (float) (1 + (fullFactor - 1) * effort);
    }
}
