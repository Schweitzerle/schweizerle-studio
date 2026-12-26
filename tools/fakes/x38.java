/** Stand-in for Modifier.background. */
public final class x38 {
    public static long color;
    public static Object c(long argb, Object shape, Object modifier) {
        color = argb;
        return modifier + " background " + shape;
    }
}
