package com.itmecasey.hollowcrust.rules;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Where the screen gauges sit and which way they run. Saved by the player; a missing or damaged file means the defaults. */
public final class HudLayout {
    public static final int DEFAULT_X = 6;
    public static final int DEFAULT_Y = 24;

    public int x = DEFAULT_X;
    public int y = DEFAULT_Y;
    public boolean vertical = true;

    public void reset() {
        x = DEFAULT_X;
        y = DEFAULT_Y;
        vertical = true;
    }

    /** Keeps a window of this size fully on a screen of this size. */
    public void clamp(int screenWidth, int screenHeight, int width, int height) {
        x = Math.max(0, Math.min(x, Math.max(0, screenWidth - width)));
        y = Math.max(0, Math.min(y, Math.max(0, screenHeight - height)));
    }

    public static HudLayout load(Path file) {
        HudLayout layout = new HudLayout();
        try {
            if (Files.isRegularFile(file)) {
                JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                layout.x = json.get("x").getAsInt();
                layout.y = json.get("y").getAsInt();
                layout.vertical = json.get("vertical").getAsBoolean();
            }
        } catch (IOException | RuntimeException e) {
            layout.reset();
        }
        return layout;
    }

    public void save(Path file) {
        JsonObject json = new JsonObject();
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("vertical", vertical);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, json + "\n", StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The layout is a convenience; losing it never matters more than the game running.
        }
    }
}
