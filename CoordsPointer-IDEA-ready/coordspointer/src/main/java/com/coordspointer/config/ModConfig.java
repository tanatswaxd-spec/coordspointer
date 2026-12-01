package com.coordspointer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ModConfig {
    public enum Corner {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        public boolean isLeft() { return this == TOP_LEFT || this == BOTTOM_LEFT; }
        public boolean isTop() { return this == TOP_LEFT || this == TOP_RIGHT; }
    }

    public Corner corner = Corner.TOP_LEFT;
    public float scale = 1.0f;
    public boolean showDistance = true;
    public boolean hudVisible = true;
    public boolean showStats = true;

    public boolean hasTarget = false;
    public boolean targetHasY = false;
    public double targetX, targetY, targetZ;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("coordspointer.json");
    private static ModConfig instance;

    public static ModConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        ModConfig loaded = null;
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                loaded = GSON.fromJson(r, ModConfig.class);
            } catch (Exception ignored) {
            }
        }
        instance = loaded != null ? loaded : new ModConfig();
        if (instance.corner == null) instance.corner = Corner.TOP_LEFT;
        if (!Float.isFinite(instance.scale)) instance.scale = 1.0f;
        instance.scale = Math.max(0.5f, Math.min(2.5f, instance.scale));
        if (!Double.isFinite(instance.targetX)) instance.targetX = 0;
        if (!Double.isFinite(instance.targetY)) instance.targetY = 0;
        if (!Double.isFinite(instance.targetZ)) instance.targetZ = 0;
    }

    public static void save() {
        Path temp = PATH.resolveSibling(PATH.getFileName() + ".tmp");
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(temp)) {
                GSON.toJson(get(), w);
            }
            try {
                Files.move(temp, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.io.IOException unsupportedAtomicMove) {
                Files.move(temp, PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ignored) {
            try { Files.deleteIfExists(temp); } catch (java.io.IOException ignoredCleanup) { }
        }
    }
}
