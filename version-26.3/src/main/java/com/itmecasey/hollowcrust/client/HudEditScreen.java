package com.itmecasey.hollowcrust.client;

import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.hollowcrust.rules.HudLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the gauges where you want them, turn them, put them back. The window shows made-up readings while you do it. */
public final class HudEditScreen extends Screen {
    private boolean dragging;
    private int grabX;
    private int grabY;

    public HudEditScreen() {
        super(Component.translatable("gui.hollowcrust.hud"));
    }

    @Override
    protected void init() {
        int y = height - 28;
        int x = width / 2 - 20;
        addRenderableWidget(GlyphButton.plain(x, y, 12, Glyph.SYNC, () -> !HudRender.layout().vertical, this::turn,
                Component.translatable("gui.hollowcrust.hud.turn")));
        addRenderableWidget(GlyphButton.plain(x + 14, y, 12, Glyph.ACTION_RESET, () -> false, this::reset,
                Component.translatable("gui.hollowcrust.hud.reset")));
        addRenderableWidget(GlyphButton.plain(x + 28, y, 12, Glyph.CHECK, () -> false, this::onClose,
                Component.translatable("gui.hollowcrust.hud.done")));
    }

    private int[] size() {
        return HudRender.size(font, HudRender.sample(), HudRender.layout().vertical);
    }

    private void turn() {
        HudRender.layout().vertical = !HudRender.layout().vertical;
        keepOnScreen();
    }

    private void reset() {
        HudRender.layout().reset();
    }

    private void keepOnScreen() {
        int[] size = size();
        HudRender.layout().clamp(width, height, size[0], size[1]);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        keepOnScreen();
        HudLayout place = HudRender.layout();
        int[] size = size();
        com.itmecasey.barelycore.api.client.Canvas.of(g).outline(place.x - 4, place.y - 4, size[0] + 8, size[1] + 8,
                dragging ? 0xFFFFD060 : 0x80FFFFFF);
        HudRender.draw(g, font, HudRender.sample(), place.x, place.y, place.vertical);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        HudLayout place = HudRender.layout();
        int[] size = size();
        if (event.x() >= place.x - 4 && event.x() <= place.x + size[0] + 4 && event.y() >= place.y - 4
                && event.y() <= place.y + size[1] + 4) {
            dragging = true;
            grabX = (int) event.x() - place.x;
            grabY = (int) event.y() - place.y;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            HudRender.layout().x = (int) event.x() - grabX;
            HudRender.layout().y = (int) event.y() - grabY;
            keepOnScreen();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        HudRender.saveLayout();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
