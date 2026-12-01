package com.coordspointer.hud;

import com.coordspointer.config.ModConfig;
import com.coordspointer.tracking.TargetTracker;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CompassHudRenderer {
    private CompassHudRenderer() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("coordspointer", "compass"),
                CompassHudRenderer::render);
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ModConfig cfg = ModConfig.get();
        if (player == null || mc.level == null || !cfg.hudVisible || mc.options.hideGui) return;

        int sw = g.guiWidth(), sh = g.guiHeight();
        int r = Math.round(16 * cfg.scale);
        int margin = 6, textH = 12;
        int cx = cfg.corner.isLeft() ? margin + r : sw - margin - r;
        int cy = cfg.corner.isTop() ? margin + r : sh - margin - r - textH;

        // dial background
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, 0x99000000);
        }
        // ring
        int dot = Math.max(1, Math.round(cfg.scale));
        int steps = Math.max(64, r * 8);
        for (int i = 0; i < steps; i++) {
            double a = 2 * Math.PI * i / steps;
            int px = cx + (int) Math.round(r * Math.sin(a));
            int py = cy - (int) Math.round(r * Math.cos(a));
            g.fill(px, py, px + dot, py + dot, 0xFFAAAAAA);
        }
        // "ahead" tick
        g.fill(cx - 1, cy - r, cx + 1, cy - r + Math.max(3, r / 4), 0xFFFFFFFF);

        String label;
        if (cfg.hasTarget) {
            double rad = Math.toRadians(TargetTracker.relativeAngle(player));
            double sin = Math.sin(rad), cos = Math.cos(rad);
            int t = Math.max(2, Math.round(cfg.scale * 1.5f));
            int len = (int) (r * 0.85);
            int tail = (int) (r * 0.35);
            for (int i = 1; i <= tail; i++) {
                int px = cx - (int) Math.round(sin * i);
                int py = cy + (int) Math.round(cos * i);
                g.fill(px - t / 2, py - t / 2, px - t / 2 + t, py - t / 2 + t, 0xFFBBBBBB);
            }
            for (int i = 1; i <= len; i++) {
                int px = cx + (int) Math.round(sin * i);
                int py = cy - (int) Math.round(cos * i);
                g.fill(px - t / 2, py - t / 2, px - t / 2 + t, py - t / 2 + t, 0xFFFF3333);
            }
            g.fill(cx - t / 2, cy - t / 2, cx - t / 2 + t, cy - t / 2 + t, 0xFFFFFFFF);
            label = cfg.showDistance ? Math.round(TargetTracker.distance(player)) + " blocks" : null;
        } else {
            label = "No target (G)";
        }

        if (label != null) {
            int w = mc.font.width(label);
            int x = Math.max(2, Math.min(sw - 2 - w, cx - w / 2));
            g.text(mc.font, label, x, cy + r + 3, 0xFFFFFFFF);
        }

        if (cfg.showStats) renderStats(g, mc, player, cfg, cx, cy, r, sw, sh);
    }

    private static void renderStats(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player,
                                    ModConfig cfg, int cx, int cy, int r, int sw, int sh) {
        List<String> lines = new ArrayList<>();
        if (cfg.hasTarget) {
            lines.add(TargetTracker.directionPrompt(TargetTracker.relativeAngle(player)));
            String vert = TargetTracker.verticalPrompt(player);
            if (vert != null) lines.add(vert);
            lines.add("Dist: " + Math.round(TargetTracker.distance(player)) + " blocks");
        }
        lines.add(String.format(Locale.ROOT, "Speed: %.1f m/s", TargetTracker.speed()));

        int textW = 0;
        for (String s : lines) textW = Math.max(textW, mc.font.width(s));
        int pw = textW + 8;
        int ph = lines.size() * 10 + 4;

        // anchored on the inner side of the compass so it never runs off-screen
        int px = cfg.corner.isLeft() ? cx + r + 6 : cx - r - 6 - pw;
        int py = Math.max(2, Math.min(sh - ph - 2, cy - ph / 2));
        px = Math.max(2, Math.min(sw - pw - 2, px));

        g.fill(px, py, px + pw, py + ph, 0x66000000);
        for (int i = 0; i < lines.size(); i++) {
            g.text(mc.font, lines.get(i), px + 4, py + 3 + i * 10, 0xFFFFFFFF);
        }
    }
}
