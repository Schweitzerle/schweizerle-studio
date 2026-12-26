package app.schweizerle.extension.beeper;

import android.util.Log;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * The three Compose modifiers the patches add to Beeper's own elements, under their names in
 * 4.64.0. If one is missing, the element keeps the modifier it came with.
 */
final class ComposeBridge {
    private static Method background, padding, corner;
    private static boolean unavailable;

    private ComposeBridge() {
    }

    /** Modifier.background(color, RoundedCornerShape(radius)). */
    static Object background(Object modifier, int argb, float radiusDp) {
        if (!ready(modifier)) return modifier;
        try {
            return background.invoke(null, SchemeColors.fromArgb(argb), corner.invoke(null, radiusDp), modifier);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return unavailable(modifier, e);
        }
    }

    /** Modifier.padding(horizontal, vertical). */
    static Object padding(Object modifier, float horizontalDp, float verticalDp) {
        if (!ready(modifier)) return modifier;
        try {
            return padding.invoke(null, modifier, horizontalDp, verticalDp);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return unavailable(modifier, e);
        }
    }

    private static boolean ready(Object modifier) {
        if (unavailable || modifier == null) return false;
        if (background != null) return true;
        try {
            ClassLoader loader = ComposeBridge.class.getClassLoader();
            corner = find(loader, "ykb", "b", float.class);
            padding = find(loader, "zjh", "h", null, float.class, float.class);
            background = find(loader, "x38", "c", long.class, null, null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            unavailable(modifier, e);
            return false;
        }
    }

    private static Object unavailable(Object modifier, Exception e) {
        unavailable = true;
        Log.w("SchweizerlePatches", "Compose bridge unavailable", e);
        return modifier;
    }

    /** Null in the parameter list stands for any reference type. */
    private static Method find(ClassLoader loader, String owner, String name, Class<?>... parameters)
            throws ReflectiveOperationException {
        for (Method method : Class.forName(owner, false, loader).getDeclaredMethods()) {
            Class<?>[] types = method.getParameterTypes();
            if (!method.getName().equals(name) || !Modifier.isStatic(method.getModifiers())
                    || types.length != parameters.length) continue;
            boolean matches = true;
            for (int i = 0; i < types.length; i++) {
                matches &= parameters[i] == null ? !types[i].isPrimitive() : types[i] == parameters[i];
            }
            if (matches) {
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException(owner + "." + name);
    }
}
