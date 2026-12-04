package dev.cosmo.visuals.hud;

import dev.cosmo.visuals.Config;
import dev.cosmo.visuals.CosmoVisualsClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * HUD: animated crosshair, hit marker, watermark, FPS and coordinates.
 * Only fill() and text() calls, so it is practically free for the GPU.
 */
public final class CosmoHud {
    public static final String[] CROSSHAIR_NAMES = {"Classic", "Dot", "Gap", "Cosmo"};

    private static long lastHitMs = -10_000;
    private static boolean lastWasKill;

    // own FPS counter (no dependency on internal Minecraft fields)
    private static int frames;
    private static int fps;
    private static long fpsWindowStart = System.currentTimeMillis();

    private CosmoHud() {}

    public static void register() {
        // Replace the vanilla crosshair with ours (the original is ignored on purpose)
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> CosmoHud::crosshair);
        // Overlay (watermark / FPS / coords) right before the chat layer
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                CosmoVisualsClient.id("overlay"), CosmoHud::overlay);
    }

    public static void onHit(boolean kill) {
        lastHitMs = System.currentTimeMillis();
        lastWasKill = kill;
    }

    // ------------------------------------------------------------ crosshair

    private static void crosshair(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;

        Config c = Config.get();
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        long now = System.currentTimeMillis();

        int style = Math.floorMod(c.crosshair, CROSSHAIR_NAMES.length);
        switch (style) {
            case 0 -> plus(g, cx, cy, 0, 5, 0xFFFFFFFF);
            case 1 -> g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
            case 2 -> plus(g, cx, cy, 3, 4, 0xFFFFFFFF);
            default -> cosmoCrosshair(g, mc.player, cx, cy, now);
        }

        if (c.hitMarker) hitMarker(g, cx, cy, now);
    }

    private static void plus(GuiGraphicsExtractor g, int cx, int cy, int gap, int len, int color) {
        g.fill(cx - gap - len, cy, cx - gap, cy + 1, color);         // left
        g.fill(cx + 1 + gap, cy, cx + 1 + gap + len, cy + 1, color); // right
        g.fill(cx, cy - gap - len, cx + 1, cy - gap, color);         // top
        g.fill(cx, cy + 1 + gap, cx + 1, cy + 1 + gap + len, color); // bottom
    }

    private static void cosmoCrosshair(GuiGraphicsExtractor g, LocalPlayer p, int cx, int cy, long now) {
        // colour slowly drifts through the spectrum
        float hue = (now % 5000L) / 5000f;
        int color = 0xFF000000 | Mth.hsvToRgb(hue, 0.55f, 1.0f);
        int shadow = 0x88000000;

        // gap "breathes" a little after a hit
        long since = now - lastHitMs;
        int pulse = since >= 0 && since < 150 ? (int) ((150 - since) / 50) : 0;
        int gap = 3 + pulse;

        // soft shadow (1px offset) then colour
        plus(g, cx + 1, cy + 1, gap, 4, shadow);
        plus(g, cx, cy, gap, 4, color);
        g.fill(cx, cy, cx + 1, cy + 1, color);

        // attack cooldown bar under the crosshair
        float charge = p.getAttackStrengthScale(0.0f);
        if (charge < 1.0f) {
            int w = 16;
            int x0 = cx - w / 2;
            int y0 = cy + 12;
            g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + 3, 0x88000000);
            g.fill(x0, y0, x0 + (int) (w * charge), y0 + 2, color);
        }
    }

    private static void hitMarker(GuiGraphicsExtractor g, int cx, int cy, long now) {
        long since = now - lastHitMs;
        if (since < 0 || since > 280) return;
        int alpha = (int) (255 * (1.0 - since / 280.0));
        int rgb = lastWasKill ? 0xFFC832 : 0xFF4545;
        int color = (alpha << 24) | rgb;
        int spread = lastWasKill ? 5 : 4;
        int len = lastWasKill ? 5 : 3;
        // four diagonal ticks drawn with 1px squares
        for (int i = 0; i < len; i++) {
            int d = spread + i;
            g.fill(cx - d, cy - d, cx - d + 1, cy - d + 1, color);
            g.fill(cx + d, cy - d, cx + d + 1, cy - d + 1, color);
            g.fill(cx - d, cy + d, cx - d + 1, cy + d + 1, color);
            g.fill(cx + d, cy + d, cx + d + 1, cy + d + 1, color);
        }
    }

    // ------------------------------------------------------------ overlay

    private static void overlay(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.get();

        long now = System.currentTimeMillis();
        frames++;
        if (now - fpsWindowStart >= 1000) {
            fps = frames;
            frames = 0;
            fpsWindowStart = now;
        }

        int x = 4;
        int y = 4;
        int lineH = mc.font.lineHeight + 2;

        if (c.watermark) {
            String title = "Cosmo Visuals";
            int w = mc.font.width(title);
            g.fill(x - 2, y - 2, x + w + 3, y + mc.font.lineHeight + 1, 0x70000000);
            int px = x;
            for (int i = 0; i < title.length(); i++) {
                String ch = String.valueOf(title.charAt(i));
                float hue = (((now / 12L) + i * 18L) % 360L) / 360f;
                int color = 0xFF000000 | Mth.hsvToRgb(hue, 0.6f, 1.0f);
                g.text(mc.font, ch, px, y, color, true);
                px += mc.font.width(ch);
            }
            y += lineH + 2;
        }

        if (c.fpsCounter) {
            String s = "FPS " + fps;
            int color = fps >= 60 ? 0xFF7CFFB0 : (fps >= 30 ? 0xFFFFD866 : 0xFFFF6B6B);
            g.fill(x - 2, y - 2, x + mc.font.width(s) + 3, y + mc.font.lineHeight + 1, 0x70000000);
            g.text(mc.font, s, x, y, color, true);
            y += lineH;
        }

        if (c.coords && mc.player != null) {
            String s = String.format("XYZ %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            g.fill(x - 2, y - 2, x + mc.font.width(s) + 3, y + mc.font.lineHeight + 1, 0x70000000);
            g.text(mc.font, s, x, y, 0xFFE6E6FF, true);
        }
    }
}
