package app.schweizerle.extension.beeper;

import android.graphics.RuntimeShader;
import android.os.SystemClock;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Pigment moving behind the text. Reuses Beeper's existing shader clock without another animator. */
public final class ChatMotion {
    private static final String PASS =
            "uniform float2 uImpulse;\n"
            + "half4 main(float2 p) {\n"
            + "    half4 src = wallpaper(p);\n"
            + "    if (abs(uImpulse.x)+uImpulse.y < .001) return src;\n"
            + "    float2 uv = (p+float2(0,uWindow.y-iResolution.y))/max(uWindow,float2(1));\n"
            + "    float beam = uv.y + .26*uv.x - (.61 + .34*uImpulse.x);\n"
            + "    float shine = (1.-smoothstep(0.,.26,abs(beam)))*abs(uImpulse.x);\n"
            + "    float halo = 1.-smoothstep(0.,1.,length((uv-float2(.24,.89))*float2(1.43,4.4)));\n"
            + "    float energy = .087*shine + .18*halo*uImpulse.y;\n"
            + "    return half4(mix(src.rgb, mix(min(float3(1),src.rgb*1.35+float3(.46,.51,.56)),src.rgb*float3(.38,.58,.80),uDay),energy),1);\n"
            + "}";
    private static final Envelope light = new Envelope();
    private static volatile Field first;
    private static Field index, consumed;
    private static Method timestamp;
    private static volatile boolean unsupported;
    private static volatile boolean observing;

    private ChatMotion() {}

    static String wrap(String source) {
        return source.replace(" main(", " wallpaper(") + "\n" + PASS;
    }

    static synchronized void begin(boolean enabled) {
        observing = enabled;
        light.reset();
    }

    // Only 4.64.0, guarded by ConversationViewportFingerprint. No message bodies or keys.
    public static void sample(Object layout, Object latest) {
        if (!observing || unsupported || layout == null) return;
        try {
            if (first == null) {
                Field item = layout.getClass().getDeclaredField("a");
                index = item.getType().getDeclaredField("a");
                consumed = layout.getClass().getDeclaredField("d");
                index.setAccessible(true);
                consumed.setAccessible(true);
                item.setAccessible(true);
                timestamp = Class.forName("lx2", false, layout.getClass().getClassLoader()).getMethod("j");
                first = item;
            }
            Object visible = first.get(layout);
            if (visible == null) return;
            long time = timestamp.getDeclaringClass().isInstance(latest) ? (Long) timestamp.invoke(latest) : 0;
            synchronized (ChatMotion.class) {
                light.sample(SystemClock.uptimeMillis(), System.currentTimeMillis(), index.getInt(visible),
                        consumed.getFloat(layout), time);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unsupported = true;
        }
    }

    static synchronized void bind(RuntimeShader shader, boolean animate) {
        long now = SystemClock.uptimeMillis();
        boolean on = observing && Landscape.motion(animate);
        shader.setFloatUniform("uImpulse", on ? light.sweep(now) : 0, on ? light.arrival(now) : 0);
    }

    /** Monotonic time for animation, epoch milliseconds only for rejecting old history. */
    static final class Envelope {
        long newest, moved, received;
        float speed;

        void reset() {
            newest = moved = received = 0;
            speed = 0;
        }

        void sample(long now, long wall, int firstIndex, float scroll, long stamp) {
            if (Math.abs(scroll) > .5f) {
                speed = Math.max(-1f, Math.min(1f, .66f*sweep(now) + scroll/58f));
                moved = now;
            }
            if (stamp <= newest) return;
            if (newest != 0 && firstIndex == 0 && wall-stamp >= -2000 && wall-stamp < 10000) received = now;
            newest = stamp;
        }

        float sweep(long now) {
            float t = Math.max(0, 1f-(now-moved)/490f);
            return speed*t*t;
        }

        float arrival(long now) {
            if (received == 0) return 0;
            float t = Math.min(1, (now-received)/850f);
            return 6.75f*t*(1-t)*(1-t);
        }
    }
}
