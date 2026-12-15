package com.itmecasey.hollowcrust.script;

import java.nio.file.Path;

/** The scripting entry points: the one API object both ModJS and KubeJS scripts use, and the installers for each. */
public final class Bridges {
    public static final HollowCrustApi API = new HollowCrustApi();

    private Bridges() {
    }

    /** Called once from each loader's mod constructor. */
    public static void install(Path gameDir) {
        ModJsBridge.install();
        KubeJsBridge.install(gameDir);
    }
}
