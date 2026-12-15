package com.itmecasey.hollowcrust.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.hollowcrust.Cage;
import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.rules.Vitals;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The screen gauges. In the Hollow Crust the left edge shows the depth scale, the layer and the height, and under them one
 * bar for each thing that is not at rest. Names and values only.
 */
public final class HudRender {
    private static final int SCALE_HEIGHT = 128;
    private static final int PANEL = 0xA0141018;
    private static final int TEXT = 0xFFE8E2D6;

    private HudRender() {
    }

    public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || game.level == null || game.gui.hud.isHidden() || player.isSpectator()) {
            return;
        }
        boolean below = game.level.dimension().equals(Cage.DIMENSION);
        boolean gauge = player.getMainHandItem().getItem() == ModContent.items().get("depth_gauge")
                || player.getOffhandItem().getItem() == ModContent.items().get("depth_gauge");
        HudPayload v = HudPayload.latest();
        boolean hurt = v.air() < 100 || v.heat() > 0 || v.pressure() > 0;
        if (!below && !gauge && !hurt) {
            return;
        }
        Font font = game.font;
        double y = player.getY();
        int left = 4;
        int top = 24;
        String layer = Depth.layer(y);

        if (below) {
            g.fill(left, top - 2, left + 22, top + SCALE_HEIGHT + 2, PANEL);
            Canvas.of(g).glyph(Glyph.named("depth"), left + 7, top - 12, TEXT);
            blit(g, "depth_scale", left + 3, top, 16, SCALE_HEIGHT);
            double down = Math.max(0, Math.min(1, (Depth.TOP - y) / (Depth.TOP - Depth.BOTTOM)));
            int at = top + (int) Math.round(down * SCALE_HEIGHT);
            g.fill(left, at - 1, left + 22, at + 1, 0xFFFFD060);
        }
        int x = below ? left + 26 : left;
        if (below) {
            blit(g, "badge_" + layer, x, top, 24, 24);
        }
        int textX = below ? x + 28 : x;
        String name = below ? Component.translatable("layer.hollowcrust." + layer).getString() : "";
        String height = "Y " + (int) Math.floor(y);
        g.fill(textX - 2, top, textX + Math.max(font.width(name), font.width(height)) + 3, top + 23, PANEL);
        g.text(font, name, textX, top + 3, TEXT, true);
        g.text(font, height, textX, top + 13, TEXT, true);

        int row = top + 30;
        if (v.air() < 100 || below && Depth.thinAir(y)) {
            row = bar(g, font, x, row, Glyph.named("air"), "Air", v.air(), v.air() < 35, 0xFF9FD8FF, "Filter", v.filter());
        }
        if (v.heat() > 0 || below && Depth.hot(y)) {
            row = bar(g, font, x, row, Glyph.named("heat"), "Heat", v.heat(), v.heat() > 80, 0xFFFF8A3C, "Coolant", v.coolant());
        }
        if (v.pressure() > 0 || below && Depth.crushing(y)) {
            bar(g, font, x, row, Glyph.named("pressure"), "Pressure", v.pressure(), v.pressure() > 80, 0xFFC08CFF, "Cell", v.cell());
        }
    }

    private static int bar(GuiGraphicsExtractor g, Font font, int x, int y, Glyph icon, String name, int value, boolean danger,
            int color, String supply, int seconds) {
        String label = name + " " + value + "%";
        String extra = seconds > 0 ? String.format("%s %d:%02d", supply, seconds / 60, seconds % 60) : "";
        int width = Math.max(90, font.width(label) + (extra.isEmpty() ? 0 : font.width(extra) + 20));
        g.fill(x, y, x + 24 + width, y + 22, PANEL);
        glyph(g, icon, x + 3, y + 3, color);
        g.text(font, label, x + 22, y + 3, danger ? 0xFFFF6A5A : TEXT, true);
        if (!extra.isEmpty()) {
            Canvas.of(g).glyph(Glyph.named("supply"), x + 22 + width - font.width(extra) - 10, y + 3, 0xFFB8B0A0);
            g.text(font, extra, x + 22 + width - font.width(extra), y + 3, 0xFFB8B0A0, true);
        }
        g.fill(x + 22, y + 14, x + 22 + width, y + 18, 0xFF2A2430);
        g.fill(x + 22, y + 14, x + 22 + (int) (width * Math.max(0, Math.min(Vitals.FULL, value)) / Vitals.FULL), y + 18,
                danger ? 0xFFE04838 : color);
        if (danger && System.currentTimeMillis() / 400 % 2 == 0) {
            glyph(g, Glyph.WARNING, x + 26 + width, y + 3, 0xFFFF6A5A);
        }
        return y + 26;
    }

    /** A Barely Core glyph drawn at twice its size, so it fills the 16 pixel icon slot. */
    private static void glyph(GuiGraphicsExtractor g, Glyph glyph, int x, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(2.0F, 2.0F);
        Canvas.of(g).glyph(glyph, 0, 0, color);
        g.pose().popMatrix();
    }

    private static void blit(GuiGraphicsExtractor g, String name, int x, int y, int width, int height) {
        Identifier texture = Identifier.fromNamespaceAndPath("hollowcrust", "textures/gui/hud/" + name + ".png");
        g.blit(texture, x, y, x + width, y + height, 0.0F, 1.0F, 0.0F, 1.0F);
    }
}
