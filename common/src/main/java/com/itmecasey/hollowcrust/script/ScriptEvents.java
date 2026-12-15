package com.itmecasey.hollowcrust.script;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** The listeners scripts register. A listener that throws is logged and the game goes on. */
public final class ScriptEvents {
    /** arrive and return: the cage lands. filter, coolant, cell: gear takes one. hazard: the depths hurt a player. */
    public static final Set<String> NAMES = Set.of("arrive", "return", "filter", "coolant", "cell", "hazard");
    private static final Logger LOG = Logger.getLogger("hollowcrust");
    private static final Map<String, List<Consumer<Map<String, Object>>>> LISTENERS = new HashMap<>();

    private ScriptEvents() {
    }

    public static synchronized boolean on(String name, Consumer<Map<String, Object>> listener) {
        if (!NAMES.contains(name)) {
            LOG.warning("HollowCrust: there is no event " + name + "; the events are " + NAMES);
            return false;
        }
        LISTENERS.computeIfAbsent(name, n -> new ArrayList<>()).add(listener);
        return true;
    }

    public static synchronized void clear() {
        LISTENERS.clear();
    }

    public static void post(String name, Map<String, Object> event) {
        List<Consumer<Map<String, Object>>> listeners;
        synchronized (ScriptEvents.class) {
            listeners = List.copyOf(LISTENERS.getOrDefault(name, List.of()));
        }
        for (Consumer<Map<String, Object>> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException | LinkageError e) {
                LOG.warning("HollowCrust: a " + name + " listener failed: " + e);
            }
        }
    }
}
