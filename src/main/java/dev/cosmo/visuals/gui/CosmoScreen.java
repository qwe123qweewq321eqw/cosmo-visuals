package dev.cosmo.visuals.gui;

import dev.cosmo.visuals.Config;
import dev.cosmo.visuals.fx.Effects;
import dev.cosmo.visuals.hud.CosmoHud;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Settings menu (default key: Right Shift). Changes apply instantly and are saved on close. */
public class CosmoScreen extends Screen {
    private static final String[] QUALITY = {"Low", "Medium", "High"};
    private final Screen parent;

    public CosmoScreen(Screen parent) {
        super(Component.literal("Cosmo Visuals"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int colW = 150;
        int gap = 8;
        int left = this.width / 2 - colW - gap / 2;
        int right = this.width / 2 + gap / 2;
        int y = 44;
        int step = 24;

        // left column: effects
        toggle(left, y, colW, "Hit effect", () -> c.hitFx, v -> c.hitFx = v);
        toggle(left, y + step, colW, "Kill effect", () -> c.killFx, v -> c.killFx = v);
        toggle(left, y + step * 2, colW, "Trail", () -> c.trail, v -> c.trail = v);
        toggle(left, y + step * 3, colW, "Aura (3rd person)", () -> c.aura, v -> c.aura = v);
        cycle(left, y + step * 4, colW, "Particles", Effects.STYLE_NAMES, () -> c.particleStyle, v -> c.particleStyle = v);
        cycle(left, y + step * 5, colW, "Quality", QUALITY, () -> c.quality, v -> c.quality = v);

        // right column: HUD
        toggle(right, y, colW, "Watermark", () -> c.watermark, v -> c.watermark = v);
        toggle(right, y + step, colW, "FPS counter", () -> c.fpsCounter, v -> c.fpsCounter = v);
        toggle(right, y + step * 2, colW, "Coordinates", () -> c.coords, v -> c.coords = v);
        toggle(right, y + step * 3, colW, "Hit marker", () -> c.hitMarker, v -> c.hitMarker = v);
        cycle(right, y + step * 4, colW, "Crosshair", CosmoHud.CROSSHAIR_NAMES, () -> c.crosshair, v -> c.crosshair = v);

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(this.width / 2 - 75, y + step * 7, 150, 20).build());
    }

    private void toggle(int x, int y, int w, String name, BooleanSupplier get, Consumer<Boolean> set) {
        Button button = Button.builder(toggleLabel(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(toggleLabel(name, get.getAsBoolean()));
        }).bounds(x, y, w, 20).build();
        this.addRenderableWidget(button);
    }

    private void cycle(int x, int y, int w, String name, String[] values, IntSupplier get, IntConsumer set) {
        Button button = Button.builder(cycleLabel(name, values[Math.floorMod(get.getAsInt(), values.length)]), b -> {
            set.accept(Math.floorMod(get.getAsInt() + 1, values.length));
            b.setMessage(cycleLabel(name, values[Math.floorMod(get.getAsInt(), values.length)]));
        }).bounds(x, y, w, 20).build();
        this.addRenderableWidget(button);
    }

    private static Component toggleLabel(String name, boolean on) {
        return Component.literal(name + ": ")
                .append(Component.literal(on ? "ON" : "OFF").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static Component cycleLabel(String name, String value) {
        return Component.literal(name + ": ")
                .append(Component.literal(value).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        String title = "Cosmo Visuals";
        graphics.text(this.font, title, this.width / 2 - this.font.width(title) / 2, 20, 0xFFB9A6FF, true);
    }

    @Override
    public void onClose() {
        Config.save();
        this.minecraft.gui.setScreen(this.parent);
    }
}
