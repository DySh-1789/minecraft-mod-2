package com.winterheart.client.atmosphere;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Renders subtle frost edge vignette when chilled and a tiny warm/frost badge when active.
 */
public final class ThermalHudOverlay {
    private ThermalHudOverlay() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.level.dimension().equals(Level.OVERWORLD)) return;
        if (mc.options.hideGui || mc.player.isSpectator()) return;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        float chill = ClientWinterState.getChill();
        float cozy = ClientWinterState.getCozy();

        // Subtle pale ice edge bars when chill >= 45
        if (chill >= 45.0f && cozy < 40.0f) {
            float alphaFactor = Math.min(1.0f, (chill - 45.0f) / 55.0f);
            int alpha = (int) (alphaFactor * 52.0f);
            int frostColor = (alpha << 24) | 0xB8E4FF;
            int border = 6;
            graphics.fill(0, 0, w, border, frostColor);
            graphics.fill(0, h - border, w, h, frostColor);
            graphics.fill(0, border, border, h - border, frostColor);
            graphics.fill(w - border, border, w, h - border, frostColor);
        }

        // Minimal non-intrusive status pill at top-left so it never overlaps offhand or chat
        if (cozy >= 40.0f) {
            int pct = Math.round(cozy);
            Component text = Component.translatable("hud.winterheart.cozy", pct);
            graphics.drawString(mc.font, text, 10, 10, 0xFFBC5E, true);
        } else if (chill >= 30.0f) {
            int pct = Math.round(chill);
            Component text = Component.translatable("hud.winterheart.chilled", pct);
            graphics.drawString(mc.font, text, 10, 10, 0x9AD8FF, true);
        }
    }
}
