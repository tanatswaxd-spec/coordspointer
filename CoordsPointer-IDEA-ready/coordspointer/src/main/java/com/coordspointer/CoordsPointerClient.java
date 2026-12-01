package com.coordspointer;

import com.coordspointer.config.ModConfig;
import com.coordspointer.gui.CoordsScreen;
import com.coordspointer.hud.CompassHudRenderer;
import com.coordspointer.tracking.ChatCoordParser;
import com.coordspointer.tracking.TargetTracker;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class CoordsPointerClient implements ClientModInitializer {
    private static KeyMapping quickInput, toggleHud, openSettings;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("coordspointer", "main"));
        quickInput = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.coordspointer.input", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));
        toggleHud = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.coordspointer.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        openSettings = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.coordspointer.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));

        CompassHudRenderer.register();
        ClientTickEvents.END_CLIENT_TICK.register(CoordsPointerClient::onTick);
        ClientReceiveMessageEvents.MODIFY_GAME.register(
                (message, overlay) -> overlay ? message : ChatCoordParser.process(message));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> registerCommand(dispatcher));
    }

    private static void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            TargetTracker.resetSpeed();
            return;
        }
        TargetTracker.tick(mc);
        if (mc.gui.screen() != null) return;

        while (toggleHud.consumeClick()) {
            ModConfig cfg = ModConfig.get();
            cfg.hudVisible = !cfg.hudVisible;
            ModConfig.save();
        }
        while (quickInput.consumeClick()) mc.gui.setScreen(new CoordsScreen(CoordsScreen.Mode.INPUT));
        while (openSettings.consumeClick()) mc.gui.setScreen(new CoordsScreen(CoordsScreen.Mode.SETTINGS));
    }

    private static void registerCommand(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(LiteralArgumentBuilder.<FabricClientCommandSource>literal("coordspointer")
                .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("set")
                        .then(RequiredArgumentBuilder.<FabricClientCommandSource, Double>argument("x", DoubleArgumentType.doubleArg())
                                .then(RequiredArgumentBuilder.<FabricClientCommandSource, Double>argument("y", DoubleArgumentType.doubleArg())
                                        .then(RequiredArgumentBuilder.<FabricClientCommandSource, Double>argument("z", DoubleArgumentType.doubleArg())
                                                .executes(ctx -> {
                                                    double x = DoubleArgumentType.getDouble(ctx, "x");
                                                    double y = DoubleArgumentType.getDouble(ctx, "y");
                                                    double z = DoubleArgumentType.getDouble(ctx, "z");
                                                    TargetTracker.setTarget(x, y, z);
                                                    Minecraft.getInstance().gui.setOverlayMessage(
                                                            Component.literal("Compass locked to " + TargetTracker.describe()), false);
                                                    return 1;
                                                })))))
                .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("clear")
                        .executes(ctx -> {
                            TargetTracker.clear();
                            return 1;
                        })));
    }
}
