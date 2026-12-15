package com.itmecasey.hollowcrust.script;

import com.itmecasey.hollowcrust.OreTable;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.logging.Logger;

/**
 * Gives ModJS startup and server scripts a global HollowCrust. ModJS is optional, so everything goes through reflection:
 * ModJS offers ExtraBindings.register(BindingProvider), and the provider's install(type, cx, scope) adds globals to every
 * script scope. Without ModJS nothing is loaded and nothing fails.
 */
public final class ModJsBridge {
    // Its own logger: this runs while mods are being built, before any block may be.
    private static final Logger LOG = Logger.getLogger("hollowcrust");

    private ModJsBridge() {
    }

    public static boolean install() {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Class<?> scriptableObject = Class.forName("org.mozilla.javascript.ScriptableObject");
            Method javaToJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = scriptableObject.getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    if (!type.equalsIgnoreCase("CLIENT")) {
                        // A server reload builds a new scope: drop what the old scripts registered.
                        if (type.equalsIgnoreCase("SERVER")) {
                            ScriptEvents.clear();
                            OreTable.clearScripted();
                        }
                        put.invoke(null, args[2], "HollowCrust", javaToJs.invoke(null, Bridges.API, args[2]));
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "HollowCrust binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            Object binding = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler);
            extra.getMethod("register", provider).invoke(null, binding);
            LOG.info("ModJS scripts can use the HollowCrust global");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warning("Could not add the HollowCrust global to ModJS: " + e);
            return false;
        }
    }
}
