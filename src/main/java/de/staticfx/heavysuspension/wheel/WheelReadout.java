package de.staticfx.heavysuspension.wheel;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.nbt.CompoundTag;

public final class WheelReadout {
    private static final int SYNC_INTERVAL = 10;
    private static final double LOAD_STEP = 0.02;
    private static final double SHARE_STEP = 0.03;
    private static final String LOAD_KEY = "HeavySuspensionLoad";
    private static final String COMPRESSION_KEY = "HeavySuspensionCompression";
    private static final String RIDE_HEIGHT_KEY = "HeavySuspensionRideHeight";

    private final KineticBlockEntity wheel;
    private final Suspension suspension;

    private double compressionSum;
    private int samples;
    private int ticks;

    private double load;
    private double compression;
    private double rideHeight = -1;

    WheelReadout(KineticBlockEntity wheel, Suspension suspension) {
        this.wheel = wheel;
        this.suspension = suspension;
    }

    void record() {
        compressionSum += Math.max(0, suspension.compression());
        samples++;
    }

    public void tick() {
        if (wheel.getLevel() == null || wheel.getLevel().isClientSide || ++ticks < SYNC_INTERVAL) {
            return;
        }
        ticks = 0;

        double nextLoad = suspension.solved() || samples > 0 ? suspension.load() : 0;
        double nextCompression = samples == 0 ? 0 : compressionSum / samples;
        compressionSum = 0;
        samples = 0;

        double nextRideHeight = RideHeight.of(wheel);
        boolean changed = Math.abs(nextLoad - load) > LOAD_STEP * Math.max(load, 1)
                || Math.abs(nextCompression - compression) > SHARE_STEP
                || nextRideHeight != rideHeight;
        if (!changed) {
            return;
        }

        load = nextLoad;
        compression = nextCompression;
        rideHeight = nextRideHeight;
        wheel.sendData();
    }

    public double load() {
        return load;
    }

    public double compressionShare() {
        return compression / Suspension.REST_LENGTH;
    }

    public double rideHeight() {
        return rideHeight;
    }

    public void write(CompoundTag tag) {
        tag.putDouble(LOAD_KEY, load);
        tag.putDouble(COMPRESSION_KEY, compression);
        tag.putDouble(RIDE_HEIGHT_KEY, rideHeight);
    }

    public void read(CompoundTag tag) {
        load = tag.getDouble(LOAD_KEY);
        compression = tag.getDouble(COMPRESSION_KEY);
        rideHeight = tag.contains(RIDE_HEIGHT_KEY) ? tag.getDouble(RIDE_HEIGHT_KEY) : -1;
    }
}
