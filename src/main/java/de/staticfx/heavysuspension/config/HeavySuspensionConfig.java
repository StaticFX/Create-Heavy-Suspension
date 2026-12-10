package de.staticfx.heavysuspension.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HeavySuspensionConfig {
    private static final double DEFAULT_DRIVE_REFERENCE_LOAD = 50;
    private static final WeightScaling DEFAULT_DRIVE_STRESS_SCALING = WeightScaling.SQUARE_ROOT;
    private static final WeightScaling DEFAULT_BRAKE_SCALING = WeightScaling.LINEAR;
    private static final double DEFAULT_DRIVE_FORCE_EXPONENT = 0.75;
    private static final double DEFAULT_ADAPTIVE_STRESS_RESPONSE = 0.5;
    private static final int DEFAULT_MAX_TIRES = 3;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DEBUG_LOGGING = BUILDER
            .comment("Logs the suspension values of every wheel each physics step")
            .define("debugLogging", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private static final ModConfigSpec.Builder SERVER_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue HEAVY_DRIVE = SERVER_BUILDER
            .comment("Lets wheels carrying more weight push and brake harder at a higher stress cost",
                    "When off, wheels drive like plain Offroad.")
            .define("heavyDrive", true);

    public static final ModConfigSpec.DoubleValue DRIVE_REFERENCE_LOAD = SERVER_BUILDER
            .comment("Weight a single Wheel Mount can drive at its normal stress cost")
            .defineInRange("driveReferenceLoad", DEFAULT_DRIVE_REFERENCE_LOAD, 1, 1_000_000);

    public static final ModConfigSpec.EnumValue<WeightScaling> DRIVE_STRESS_SCALING = SERVER_BUILDER
            .comment("How the stress cost grows with the extra weight")
            .defineEnum("driveStressScaling", DEFAULT_DRIVE_STRESS_SCALING);

    public static final ModConfigSpec.DoubleValue DRIVE_FORCE_EXPONENT = SERVER_BUILDER
            .comment("How fast the pushing force of a wheel grows with the extra weight",
                    "1 lets every vehicle accelerate equally fast, 0.5 grows like the stress cost, 0 never grows.",
                    "Lower values make heavy vehicles accelerate slower. The top speed stays the same.")
            .defineInRange("driveForceExponent", DEFAULT_DRIVE_FORCE_EXPONENT, 0, 1);

    public static final ModConfigSpec.BooleanValue ADAPTIVE_STRESS = SERVER_BUILDER
            .comment("Wheels only cost the extra stress when they need it, such as when accelerating or climbing")
            .define("adaptiveStress", true);

    public static final ModConfigSpec.DoubleValue ADAPTIVE_STRESS_RESPONSE = SERVER_BUILDER
            .comment("Seconds the stress takes to settle after a change")
            .defineInRange("adaptiveStressResponse", DEFAULT_ADAPTIVE_STRESS_RESPONSE, 0.05, 10);

    public static final ModConfigSpec.EnumValue<WeightScaling> BRAKE_SCALING = SERVER_BUILDER
            .comment("How the brake strength grows with the extra weight")
            .defineEnum("brakeScaling", DEFAULT_BRAKE_SCALING);

    public static final ModConfigSpec.IntValue MAX_TIRES = SERVER_BUILDER
            .comment("How many tires can be stacked side by side on one Wheel Mount")
            .defineInRange("maxTiresPerMount", DEFAULT_MAX_TIRES, 1, 8);

    public static final ModConfigSpec SERVER_SPEC = SERVER_BUILDER.build();

    private HeavySuspensionConfig() {
    }

    public static boolean debugLogging() {
        return SPEC.isLoaded() && DEBUG_LOGGING.get();
    }

    public static double driveReferenceLoad() {
        return SERVER_SPEC.isLoaded() ? DRIVE_REFERENCE_LOAD.get() : DEFAULT_DRIVE_REFERENCE_LOAD;
    }

    public static WeightScaling driveStressScaling() {
        return SERVER_SPEC.isLoaded() ? DRIVE_STRESS_SCALING.get() : DEFAULT_DRIVE_STRESS_SCALING;
    }

    public static boolean heavyDrive() {
        return !SERVER_SPEC.isLoaded() || HEAVY_DRIVE.get();
    }

    public static double driveForceScale(double factor) {
        double exponent = SERVER_SPEC.isLoaded() ? DRIVE_FORCE_EXPONENT.get() : DEFAULT_DRIVE_FORCE_EXPONENT;
        return Math.pow(factor, exponent);
    }

    public static double adaptiveStressResponse() {
        return SERVER_SPEC.isLoaded() ? ADAPTIVE_STRESS_RESPONSE.get() : DEFAULT_ADAPTIVE_STRESS_RESPONSE;
    }

    public static boolean adaptiveStress() {
        return !SERVER_SPEC.isLoaded() || ADAPTIVE_STRESS.get();
    }

    public static WeightScaling brakeScaling() {
        return SERVER_SPEC.isLoaded() ? BRAKE_SCALING.get() : DEFAULT_BRAKE_SCALING;
    }

    public static int maxTires() {
        return SERVER_SPEC.isLoaded() ? MAX_TIRES.get() : DEFAULT_MAX_TIRES;
    }

    public enum WeightScaling {
        NONE(0),
        SQUARE_ROOT(0.5),
        LINEAR(1);

        private final double exponent;

        WeightScaling(double exponent) {
            this.exponent = exponent;
        }

        public float apply(double factor) {
            return (float) Math.pow(factor, exponent);
        }
    }
}
