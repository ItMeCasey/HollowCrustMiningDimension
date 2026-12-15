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
        if (!below && !gauge) {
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

        int column = x;
        int meterTop = top + 30;
        if (!below) {
            return;
        }
        if (v.air() < 100 || Depth.thinAir(y)) {
            column += meter(g, font, column, meterTop, Glyph.named("air"), v.air(), v.air() < 35, 0xFF9FD8FF, v.filter());
        }
        if (v.heat() > 0 || Depth.hot(y)) {
            column += meter(g, font, column, meterTop, Glyph.named("heat"), v.heat(), v.heat() > 80, 0xFFFF8A3C, v.coolant());
        }
        if (v.pressure() > 0 || Depth.crushing(y)) {
            meter(g, font, column, meterTop, Glyph.named("pressure"), v.pressure(), v.pressure() > 80, 0xFFC08CFF, v.cell());
        }
    }

    /** One thin vertical meter: the glyph on top, the level filling from the bottom, the supply time underneath. Returns its width. */
    private static int meter(GuiGraphicsExtractor g, Font font, int x, int y, Glyph icon, int value, boolean danger, int color,
            int seconds) {
        int width = 32;
        int height = seconds > 0 ? 86 : 74;
        int track = 56;
        boolean blink = danger && System.currentTimeMillis() / 400 % 2 == 0;
        g.fill(x, y, x + width, y + height, PANEL);
        Canvas canvas = Canvas.of(g);
        canvas.glyph(icon, x + (width - Glyph.SIZE) / 2, y + 4, blink ? 0xFFFF6A5A : danger ? 0xFFE04838 : color);
        int meterLeft = x + (width - 8) / 2;
        int meterTop = y + 16;
        g.fill(meterLeft, meterTop, meterLeft + 8, meterTop + track, 0xFF2A2430);
        int filled = (int) (track * Math.max(0, Math.min(Vitals.FULL, value)) / Vitals.FULL);
        g.fill(meterLeft, meterTop + track - filled, meterLeft + 8, meterTop + track, danger ? 0xFFE04838 : color);
        if (seconds > 0) {
            String time = String.format("%d:%02d", seconds / 60, seconds % 60);
            int rowX = x + (width - (Glyph.SIZE + 2 + font.width(time))) / 2;
            canvas.glyph(Glyph.named("supply"), rowX, y + height - 12, 0xFFB8B0A0);
            g.text(font, time, rowX + Glyph.SIZE + 2, y + height - 12, 0xFFB8B0A0, true);
        }
        return width + 4;
    }

    private static void blit(GuiGraphicsExtractor g, String name, int x, int y, int width, int height) {
        Identifier texture = Identifier.fromNamespaceAndPath("hollowcrust", "textures/gui/hud/" + name + ".png");
        g.blit(texture, x, y, x + width, y + height, 0.0F, 1.0F, 0.0F, 1.0F);
    }
}
