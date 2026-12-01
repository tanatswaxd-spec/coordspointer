package com.coordspointer.gui;

import com.coordspointer.config.ModConfig;
import com.coordspointer.tracking.ChatCoordParser;
import com.coordspointer.tracking.TargetTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** One screen, two modes: quick coordinate entry and the settings page. */
public class CoordsScreen extends Screen {
    public enum Mode { INPUT, SETTINGS }

    private final Mode mode;
    private EditBox box;
    private Component status = Component.empty();

    public CoordsScreen(Mode mode) {
        super(Component.literal(mode == Mode.INPUT ? "Set Compass Target" : "CoordsPointer Settings"));
        this.mode = mode;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        ModConfig cfg = ModConfig.get();

        if (mode == Mode.INPUT) {
            box = new EditBox(this.font, cx - 100, this.height / 2 - 24, 200, 20, Component.literal("Coordinates"));
            box.setMaxLength(64);
            box.setHint(Component.literal("X Y Z   or   X, Z"));
            addRenderableWidget(box);
            setInitialFocus(box);
            addRenderableWidget(Button.builder(Component.literal("Set Target"), b -> submit())
                    .bounds(cx - 100, this.height / 2 + 4, 98, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Clear"), b -> {
                TargetTracker.clear();
                onClose();
            }).bounds(cx + 2, this.height / 2 + 4, 98, 20).build());
        } else {
            int y = this.height / 2 - 62;
            addRenderableWidget(CycleButton.builder(
                            (ModConfig.Corner c) -> Component.literal(c.name().replace('_', ' ')), cfg.corner)
                    .withValues(ModConfig.Corner.values())
                    .create(cx - 100, y, 200, 20, Component.literal("Corner"), (b, v) -> cfg.corner = v));
            addRenderableWidget(new ScaleSlider(cx - 100, y + 24, 200, 20));
            addRenderableWidget(CycleButton.onOffBuilder(cfg.showDistance)
                    .create(cx - 100, y + 48, 200, 20, Component.literal("Show distance"), (b, v) -> cfg.showDistance = v));
            addRenderableWidget(CycleButton.onOffBuilder(cfg.showStats)
                    .create(cx - 100, y + 72, 200, 20, Component.literal("Side stats"), (b, v) -> cfg.showStats = v));
            addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                    .bounds(cx - 100, y + 100, 200, 20).build());
        }
    }

    private void submit() {
        double[] v = ChatCoordParser.parseInput(box.getValue());
        if (v == null) {
            status = Component.literal("Couldn't read that. Try: 120 64 -450");
            return;
        }
        TargetTracker.setTarget(v[0], v[1], v[2]);
        this.minecraft.gui.setOverlayMessage(Component.literal("Compass locked to " + TargetTracker.describe()), false);
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (mode == Mode.INPUT && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            submit();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (mode == Mode.SETTINGS) ModConfig.save();
        this.minecraft.gui.setScreen(null);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int titleY = mode == Mode.INPUT ? this.height / 2 - 44 : this.height / 2 - 80;
        g.centeredText(this.font, this.title, this.width / 2, titleY, 0xFFFFFFFF);
        if (mode == Mode.INPUT && status.getString().length() > 0) {
            g.centeredText(this.font, status, this.width / 2, this.height / 2 + 30, 0xFFFF5555);
        }
    }

    private static class ScaleSlider extends AbstractSliderButton {
        ScaleSlider(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty(), (ModConfig.get().scale - 0.5) / 2.0);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            float s = Math.round((0.5 + this.value * 2.0) * 10) / 10f;
            setMessage(Component.literal(String.format(Locale.ROOT, "Scale: %.1fx", s)));
        }

        @Override
        protected void applyValue() {
            ModConfig.get().scale = Math.round((0.5 + this.value * 2.0) * 10) / 10f;
        }
    }
}
