package com.itmecasey.hollowcrust.client;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.hollowcrust.rules.HudLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Drag the gauges where you want them, turn them, put them back. The window shows made-up readings while you do it. The
 * panel with the buttons is a Barely Core screen, so it follows the player's theme and can be moved by its title.
 */
public final class HudEditScreen extends CoreScreen {
    private boolean dragging;
    private int grabX;
    private int grabY;

    public HudEditScreen() {
        super(Component.translatable("gui.hollowcrust.hud"), 80, 40);
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 8;
        int y = panelTop() + 22;
        addRenderableWidget(GlyphButton.plain(x, y, 12, Glyph.SYNC, () -> !HudRender.layout().vertical, this::turn,
                Component.translatable("gui.hollowcrust.hud.turn")));
        addRenderableWidget(GlyphButton.plain(x + 16, y, 12, Glyph.ACTION_RESET, () -> false, this::reset,
                Component.translatable("gui.hollowcrust.hud.reset")));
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        keepOnScreen();
        HudLayout place = HudRender.layout();
        int[] size = size();
        Canvas canvas = Canvas.of(g);
        canvas.outline(place.x - 4, place.y - 4, size[0] + 8, size[1] + 8, dragging ? 0xFFFFD060 : 0x80FFFFFF);
        HudRender.draw(g, font, HudRender.sample(), place.x, place.y, place.vertical);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        HudLayout place = HudRender.layout();
        int[] size = size();
        if (mouseX >= place.x - 4 && mouseX <= place.x + size[0] + 4 && mouseY >= place.y - 4
                && mouseY <= place.y + size[1] + 4) {
            dragging = true;
            grabX = (int) mouseX - place.x;
            grabY = (int) mouseY - place.y;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            HudRender.layout().x = (int) mouseX - grabX;
            HudRender.layout().y = (int) mouseY - grabY;
            keepOnScreen();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        HudRender.saveLayout();
        super.onClose();
    }
}
