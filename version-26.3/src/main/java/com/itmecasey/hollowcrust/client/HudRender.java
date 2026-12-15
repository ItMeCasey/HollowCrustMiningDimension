package com.itmecasey.hollowcrust.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.hollowcrust.Cage;
import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.rules.HudLayout;
import com.itmecasey.hollowcrust.rules.Vitals;
import java.nio.file.Path;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The screen gauges, one window with no background that the player can move and turn (see {@link HudEditScreen}). It holds
 * the layer and height, the depth scale and one meter for each thing that is not at rest. Names and values only. It shows
 * only inside the Hollow Crust; outside, a held depth gauge shows the height alone.
 */
public final class HudRender {
    private static final int SCALE = 96;
    private static final int TRACK = 6;
    private static final int HEADER = 20;
    private static final int GAP = 6;
    private static final int DANGER = 0xFFE04838;

    /** Light text and a dark track: the window sits over the world, not on a panel, so it does not take the panel theme. */
    private static final int text = 0xFFE8E2D6;
    private static final int muted = 0xFFB8B0A0;
    private static final int trackBack = 0x90141018;

    private static HudLayout layout;

    private HudRender() {
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("hollowcrust-hud.json");
    }

    public static HudLayout layout() {
        if (layout == null) {
            layout = HudLayout.load(file());
        }
        return layout;
    }

    public static void saveLayout() {
        layout().save(file());
    }

    /** What the window shows. */
    public record Data(double y, boolean layerShown, boolean air, boolean heat, boolean pressure, int airValue, int heatValue,
            int pressureValue, int filter, int coolant, int cell) {
    }

    /** Made-up readings for the layout editor, so every meter can be placed. */
    public static Data sample() {
        return new Data(100, true, true, true, true, 72, 40, 25, 294, 180, 90);
    }

    public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || game.level == null || game.gui.hud.isHidden() || player.isSpectator()
                || game.gui.screen() instanceof HudEditScreen) {
            return;
        }
        boolean below = game.level.dimension().equals(Cage.DIMENSION);
        Item gaugeItem = ModContent.items().get("depth_gauge");
        boolean gauge = player.getMainHandItem().getItem() == gaugeItem || player.getOffhandItem().getItem() == gaugeItem;
        if (!below && !gauge) {
            return;
        }
        double y = player.getY();
        HudPayload v = HudPayload.latest();
        Data data = new Data(y, below,
                below && (v.air() < 100 || Depth.thinAir(y)), below && (v.heat() > 0 || Depth.hot(y)),
                below && (v.pressure() > 0 || Depth.crushing(y)), v.air(), v.heat(), v.pressure(), v.filter(), v.coolant(), v.cell());
        HudLayout place = layout();
        int[] size = size(game.font, data, place.vertical);
        place.clamp(g.guiWidth(), g.guiHeight(), size[0], size[1]);
        draw(g, game.font, data, place.x, place.y, place.vertical);
    }

    /** The width and height the window takes. */
    public static int[] size(Font font, Data d, boolean vertical) {
        int header = HEADER + 4 + Math.max(font.width(name(d)), font.width(height(d)));
        int meters = (d.air ? 1 : 0) + (d.heat ? 1 : 0) + (d.pressure ? 1 : 0);
        if (vertical) {
            int body = d.layerShown ? TRACK + 8 + meters * 36 : 0;
            return new int[] {Math.max(header, body), HEADER + GAP + (d.layerShown ? SCALE : 0)};
        }
        int rows = meters * 12;
        int width = Math.max(header, d.layerShown ? Math.max(SCALE, 12 + 56 + 6 + 34) : 0);
        return new int[] {width, HEADER + GAP + (d.layerShown ? TRACK + 6 + rows : 0)};
    }

    private static String name(Data d) {
        return d.layerShown ? Component.translatable("layer.hollowcrust." + Depth.layer(d.y)).getString() : "";
    }

    private static String height(Data d) {
        return "Y " + (int) Math.floor(d.y);
    }

    public static void draw(GuiGraphicsExtractor g, Font font, Data d, int x, int y, boolean vertical) {
        Canvas canvas = Canvas.of(g);
        if (d.layerShown) {
            Item rock = ModContent.items().get(Depth.layer(d.y));
            if (rock != null) {
                g.fakeItem(new ItemStack(rock), x, y);
            }
        }
        int textX = d.layerShown ? x + HEADER : x;
        g.text(font, name(d), textX, y, text, true);
        g.text(font, height(d), textX, y + (d.layerShown ? 10 : 0), text, true);
        if (!d.layerShown) {
            return;
        }
        int top = y + HEADER + GAP;
        if (vertical) {
            scale(g, x, top, true, d.y);
            int column = x + TRACK + 8;
            if (d.air) {
                column += meterVertical(g, font, canvas, column, top, "air", d.airValue, d.airValue < 35, 0xFF9FD8FF, d.filter);
            }
            if (d.heat) {
                column += meterVertical(g, font, canvas, column, top, "heat", d.heatValue, d.heatValue > 80, 0xFFFF8A3C, d.coolant);
            }
            if (d.pressure) {
                meterVertical(g, font, canvas, column, top, "pressure", d.pressureValue, d.pressureValue > 80, 0xFFC08CFF, d.cell);
            }
            return;
        }
        scale(g, x, top, false, d.y);
        int row = top + TRACK + 6;
        if (d.air) {
            row += meterHorizontal(g, font, canvas, x, row, "air", d.airValue, d.airValue < 35, 0xFF9FD8FF, d.filter);
        }
        if (d.heat) {
            row += meterHorizontal(g, font, canvas, x, row, "heat", d.heatValue, d.heatValue > 80, 0xFFFF8A3C, d.coolant);
        }
        if (d.pressure) {
            meterHorizontal(g, font, canvas, x, row, "pressure", d.pressureValue, d.pressureValue > 80, 0xFFC08CFF, d.cell);
        }
    }

    private static int rockColor(String layer) {
        return switch (layer) {
            case "fractured_limestone" -> 0xFFC9BFA8;
            case "columnar_basalt" -> 0xFF55555E;
            case "thermal_gneiss" -> 0xFF9A7767;
            case "compressed_slag" -> 0xFF6E3C36;
            default -> 0xFF2D1B47;
        };
    }

    /** The depth scale: the layers as colored bands, the player's height as a gold mark. */
    private static void scale(GuiGraphicsExtractor g, int x, int y, boolean vertical, double height) {
        if (vertical) {
            g.fill(x - 1, y - 1, x + TRACK + 1, y + SCALE + 1, trackBack);
        } else {
            g.fill(x - 1, y - 1, x + SCALE + 1, y + TRACK + 1, trackBack);
        }
        for (int p = 0; p < SCALE; p++) {
            double at = Depth.TOP - (p + 0.5) / SCALE * (Depth.TOP - Depth.BOTTOM);
            int color = rockColor(Depth.layer(at));
            if (vertical) {
                g.fill(x, y + p, x + TRACK, y + p + 1, color);
            } else {
                g.fill(x + p, y, x + p + 1, y + TRACK, color);
            }
        }
        double down = Math.max(0, Math.min(1, (Depth.TOP - height) / (Depth.TOP - Depth.BOTTOM)));
        int at = (int) Math.round(down * (SCALE - 1));
        if (vertical) {
            g.fill(x - 2, y + at - 1, x + TRACK + 2, y + at + 1, 0xFFFFD060);
        } else {
            g.fill(x + at - 1, y - 2, x + at + 1, y + TRACK + 2, 0xFFFFD060);
        }
    }

    /** A column: the glyph on top, the level filling from the bottom, the supply time underneath. Returns the pitch. */
    private static int meterVertical(GuiGraphicsExtractor g, Font font, Canvas canvas, int x, int y, String glyph, int value,
            boolean danger, int color, int seconds) {
        boolean blink = danger && System.currentTimeMillis() / 400 % 2 == 0;
        int mid = x + 14;
        canvas.glyph(Glyph.named(glyph), mid - Glyph.SIZE / 2, y, blink ? 0xFFFF6A5A : danger ? DANGER : color);
        int track = SCALE - 10 - 14;
        int top = y + 11;
        g.fill(mid - 4, top - 1, mid + 4, top + track + 1, trackBack);
        int filled = (int) (track * Math.max(0, Math.min(Vitals.FULL, value)) / Vitals.FULL);
        g.fill(mid - 3, top + track - filled, mid + 3, top + track, danger ? DANGER : color);
        supply(g, font, canvas, mid, y + SCALE - 9, seconds);
        return 36;
    }

    /** A row: the glyph, the level filling from the left, the supply time after it. Returns the pitch. */
    private static int meterHorizontal(GuiGraphicsExtractor g, Font font, Canvas canvas, int x, int y, String glyph, int value,
            boolean danger, int color, int seconds) {
        boolean blink = danger && System.currentTimeMillis() / 400 % 2 == 0;
        canvas.glyph(Glyph.named(glyph), x, y, blink ? 0xFFFF6A5A : danger ? DANGER : color);
        g.fill(x + 11, y + 1, x + 11 + 58, y + 7, trackBack);
        int filled = (int) (56 * Math.max(0, Math.min(Vitals.FULL, value)) / Vitals.FULL);
        g.fill(x + 12, y + 2, x + 12 + filled, y + 6, danger ? DANGER : color);
        if (seconds > 0) {
            supply(g, font, canvas, x + 72 + 17, y, seconds);
        }
        return 12;
    }

    /** The supply glyph and the time left, centered on the given pixel. */
    private static void supply(GuiGraphicsExtractor g, Font font, Canvas canvas, int center, int y, int seconds) {
        if (seconds <= 0) {
            return;
        }
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        int left = center - (Glyph.SIZE + 2 + font.width(time)) / 2;
        canvas.glyph(Glyph.named("supply"), left, y, muted);
        g.text(font, time, left + Glyph.SIZE + 2, y, muted, true);
    }
}
