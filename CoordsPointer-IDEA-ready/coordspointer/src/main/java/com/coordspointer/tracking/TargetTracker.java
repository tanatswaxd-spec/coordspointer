package com.coordspointer.tracking;

import com.coordspointer.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Locale;

public final class TargetTracker {
    public static final double ARRIVAL_RADIUS = 5.0;
    private static final int SPEED_WINDOW = 5;

    private static final double[] samples = new double[SPEED_WINDOW];
    private static int sampleIdx, sampleCount;
    private static double lastX, lastZ;
    private static boolean hasLast;
    private static String lastDimension;
    private static double speed; // blocks per second

    private TargetTracker() {}

    public static void setTarget(double x, double y, double z) {
        ModConfig cfg = ModConfig.get();
        cfg.hasTarget = true;
        cfg.targetHasY = !Double.isNaN(y);
        cfg.targetX = x;
        cfg.targetY = cfg.targetHasY ? y : 0;
        cfg.targetZ = z;
        ModConfig.save();
    }

    public static void clear() {
        ModConfig.get().hasTarget = false;
        ModConfig.save();
    }

    public static String describe() {
        ModConfig c = ModConfig.get();
        return c.targetHasY
                ? String.format(Locale.ROOT, "%.0f, %.0f, %.0f", c.targetX, c.targetY, c.targetZ)
                : String.format(Locale.ROOT, "%.0f, %.0f", c.targetX, c.targetZ);
    }

    public static double distance(LocalPlayer p) {
        ModConfig cfg = ModConfig.get();
        double dx = cfg.targetX - p.getX();
        double dz = cfg.targetZ - p.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Degrees the target is clockwise of where the player is facing, wrapped to -180..180. */
    public static float relativeAngle(LocalPlayer p) {
        ModConfig cfg = ModConfig.get();
        double dx = cfg.targetX - p.getX();
        double dz = cfg.targetZ - p.getZ();
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        return (float) Mth.wrapDegrees(targetYaw - p.getYRot());
    }

    public static String directionPrompt(float delta) {
        float a = Math.abs(delta);
        if (a <= 12) return "Straight Ahead";
        if (a > 135) return "Turn Around";
        boolean right = delta > 0;
        if (a <= 65) return right ? "Bear Right" : "Bear Left";
        return right ? "Turn Right" : "Turn Left";
    }

    /** Null when no target Y was given. */
    public static String verticalPrompt(LocalPlayer p) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.targetHasY) return null;
        double dy = cfg.targetY - p.getY();
        if (dy > 4) return "Go Up (+" + Math.round(dy) + ")";
        if (dy < -4) return "Go Down (" + Math.round(dy) + ")";
        return "Level";
    }

    /** Horizontal speed in blocks/second, smoothed over the last 5 ticks. */
    public static double speed() {
        return speed;
    }

    public static void resetSpeed() {
        hasLast = false;
        lastDimension = null;
        sampleCount = 0;
        sampleIdx = 0;
        speed = 0;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            resetSpeed();
            return;
        }

        String dimension = mc.level.dimension().toString();
        if (lastDimension != null && !lastDimension.equals(dimension)) resetSpeed();
        lastDimension = dimension;

        double x = p.getX(), z = p.getZ();
        if (hasLast) {
            double d = Math.sqrt((x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ));
            if (d > 20) { // Teleports should not leave stale speed samples behind.
                sampleCount = 0;
                sampleIdx = 0;
                speed = 0;
            } else {
                samples[sampleIdx] = d;
                sampleIdx = (sampleIdx + 1) % SPEED_WINDOW;
                sampleCount = Math.min(sampleCount + 1, SPEED_WINDOW);
            }
        }
        lastX = x;
        lastZ = z;
        hasLast = true;

        double sum = 0;
        for (int i = 0; i < sampleCount; i++) sum += samples[i];
        speed = sampleCount == 0 ? 0 : (sum / sampleCount) * 20.0;

        if (ModConfig.get().hasTarget && distance(p) <= ARRIVAL_RADIUS) {
            mc.gui.setOverlayMessage(Component.literal("Arrived!"), false);
            clear();
        }
    }
}
