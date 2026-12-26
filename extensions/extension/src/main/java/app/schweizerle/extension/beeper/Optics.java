package app.schweizerle.extension.beeper;

import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.util.Log;

/** Glass over Beeper's own bubble geometry. Never read or copy the content of a message. */
public final class Optics {
    public static final String CLEAR = "clear", SATIN = "satin", PRISM = "prism";
    private static String finish;
    private static float depth;
    private static final int[] colors = new int[16];
    private static int count, logged;
    private static final RectF bounds = new RectF();
    private static final Path outline = new Path();
    private static Lens lens;
    private static boolean unavailable;

    private Optics() {}

    static void resetSettings() {
        count = logged = 0;
        finish = null;
    }

    /** A new theme registers its own bubble colours while it is composed. */
    static void themeChanged() {
        count = 0;
    }

    static boolean enabled() {
        if (Build.VERSION.SDK_INT < 33 || unavailable) return false;
        if (finish == null) {
            SharedPreferences p = PatchSettings.preferences();
            if (p == null) return false;
            finish = p.getString(PatchSettings.KEY_FINISH, PRISM);
            depth = p.getFloat(PatchSettings.KEY_DEPTH, PatchSettings.DEFAULT_DEPTH);
        }
        return !CLEAR.equals(finish) && depth > 0;
    }

    // Distinguish a default bubble from other surfaces sharing its theme role. The tag is
    // an ordinary drawable sRGB color, with at most three steps of difference per channel.
    static int register(int color, boolean own) {
        if (!enabled() || (color >>> 24) == 0) {
            Surfaces.rememberGlassColor(color);
            return color;
        }
        int tag = (color & 0xfffcfcfc) | (own ? 0x020103 : 0x010302);
        if (tag == color) tag ^= 0x000200;
        for (int i = 0; i < count; i++) if (colors[i] == tag) return tag;
        if (count == colors.length) return color;
        if (count == 0) Log.i("SchweizerlePatches", "Glass pass palette ready");
        colors[count++] = tag;
        return tag;
    }

    static boolean draw(Canvas c, Path shape, float l, float t, float r, float b, float radius, Paint paint) {
        if (count == 0) return false;
        int color = paint.getColor();
        int i = 0;
        while (i < count && colors[i] != color) i++;
        if (i == count || paint.getShader() != null || paint.getStyle() != Paint.Style.FILL
                || paint.getColorFilter() != null) return false;
        float dp = Resources.getSystem().getDisplayMetrics().density;
        int kind = shape != null ? 1 : radius > 0 ? 2 : 4;
        if (shape != null) {
            shape.computeBounds(bounds, true);
            radius = 16f * dp * Corners.factor();
        } else {
            bounds.set(l,t,r,b);
            outline.rewind();
            outline.addRoundRect(bounds, radius, radius, Path.Direction.CW);
            shape = outline;
        }
        if (bounds.height() < 18 * dp || bounds.width() < 20 * dp) return false;
        boolean own = (color & 1) != 0;
        c.drawPath(shape, paint);
        illuminate(c, shape, bounds, radius, dp, own ? color : SchemeColors.primaryColor(),
                own ? Bubbles.usesLightInk(color) : SchemeColors.isDark(), finish, depth);
        int flag = own ? kind << 3 : kind;
        if ((logged & flag) == 0) {
            logged |= flag;
            Log.i("SchweizerlePatches", "Glass pass " + (own ? "out " : "in ") + kind);
        }
        return true;
    }

    private static String sampleFinish;
    private static float sampleDepth;

    /** The studio draws with the values of its draft. Null returns to the active settings. */
    public static void sample(String finish, float depth) {
        sampleFinish = finish;
        sampleDepth = depth;
    }

    /** The user's own glass finish on a shape the patches draw themselves. */
    static void illuminate(Canvas c, Path shape, RectF box, float radius, float dp, int tint, boolean lightInk) {
        if (sampleFinish != null) {
            illuminate(c, shape, box, radius, dp, tint, lightInk, sampleFinish, sampleDepth);
            return;
        }
        boolean on = enabled();
        illuminate(c, shape, box, radius, dp, tint, lightInk, on ? finish : CLEAR, on ? depth : 0);
    }

    public static void illuminate(Canvas c, Path shape, RectF box, float radius, float dp,
                                  int tint, boolean lightInk, String finish, float depth) {
        if (Build.VERSION.SDK_INT < 33 || unavailable || depth <= 0 || CLEAR.equals(finish)) {
            Surfaces.drawShine(c, shape, box, dp);
            return;
        }
        try {
            if (lens == null) lens = new Lens();
            lens.draw(c, shape, box, radius, dp, tint, lightInk, PRISM.equals(finish), Math.min(1, depth));
        } catch (RuntimeException e) {
            unavailable = true;
            Log.w("SchweizerlePatches", "Lens unavailable", e);
            Surfaces.drawShine(c, shape, box, dp);
        }
    }

    // Refract a virtual softbox through a convex bevel (air / glass IOR). The actual path,
    // including the small corners of grouped messages, clips the lens and guides its rim.
    private static final class Lens {
        final RuntimeShader shader = new RuntimeShader(
            "uniform float4 box;\n"
            + "uniform float3 lens;\n"
            + "uniform float3 tint;\n"
            + "uniform float prism, lightInk;\n"
            + "half4 main(float2 p) {\n"
            + "    float2 size = box.zw;\n"
            + "    float2 uv = (p - box.xy) / size;\n"
            + "    float2 a = (uv - .5) * size;\n"
            + "    float r = min(lens.y, min(size.x,size.y)*.5);\n"
            + "    float2 q = abs(a) - size*.5 + r;\n"
            + "    float2 corner = max(q,0.);\n"
            + "    float d = max(0.,r - length(corner) - min(max(q.x,q.y),0.)) / lens.x;\n"
            + "    float2 gradient = q.x > q.y ? float2(1,0) : float2(0,1);\n"
            + "    float2 outward = sign(a) * (corner + .001 * gradient) / (length(corner) + .001);\n"
            + "    float bevel = 1. - smoothstep(0.,3. + 4.*prism,d);\n"
            + "    float3 normal = normalize(float3(outward * bevel * (.45 + prism),1.));\n"
            + "    float3 ray = refract(float3(0,0,-1),normal,.68);\n"
            + "    float2 v = uv + ray.xy * (9. + 17.*prism) * lens.x / size;\n"
            + "    float beam = v.x + .26 * v.y - .30;\n"
            + "    float reflection = 1. - smoothstep(.01,.32,abs(beam));\n"
            + "    float glint = 1. - smoothstep(.005,.095,abs(beam-.04));\n"
            + "    float face = .04 + .14 * (1.-smoothstep(0.,.66,v.y)) + .07 * reflection;\n"
            + "    float top = clamp(dot(normal.xy,float2(-.52,-.85)),0.,1.);\n"
            + "    float bottom = clamp(dot(normal.xy,float2(.67,.74)),0.,1.);\n"
            + "    float focus = 1. - smoothstep(0.,1.85,abs(d-2.2));\n"
            + "    float light = face + (.28*top + .18*bottom*focus + .28*glint*bevel)*prism;\n"
            + "    float shadow = .12*smoothstep(.35,1.,v.y) + .1*bevel + .29*lightInk*(1.-bevel);\n"
            + "    float3 ice = mix(tint,float3(.68,.91,1.),.55);\n"
            + "    float3 pearl = mix(ice,float3(1.,.79,.65),smoothstep(.38,.82,v.x));\n"
            + "    float3 spec = mix(mix(tint,float3(1.),.62),pearl,prism*bevel);\n"
            + "    float3 shade = mix(float3(.025,.035,.075),tint,.16);\n"
            + "    float frost = (fract(52.982 * fract(dot(p, float2(.06711,.00584))))-.5)*.045*(1.-prism);\n"
            + "    float opacity = (light + shadow) * lens.z;\n"
            + "    float3 rgb = mix(shade,spec,light/(light+shadow)) + frost;\n"
            + "    return half4(clamp(rgb,0.,1.) * opacity,opacity);\n"
            + "}\n");
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        final LinearGradient edge = new LinearGradient(0,0,1,1,
                new int[]{0xcaffffff,0x68e4faff,0x18b6d5f2,0x14e3e3ff,0x85ffead8},
                new float[]{0,.25f,.51f,.7f,1}, Shader.TileMode.CLAMP);
        final android.graphics.Matrix matrix = new android.graphics.Matrix();

        void draw(Canvas c, Path shape, RectF box, float radius, float dp, int color, boolean lightInk, boolean prism, float depth) {
            shader.setFloatUniform("box",box.left,box.top,box.width(),box.height());
            shader.setFloatUniform("lens",dp,radius,depth);
            shader.setFloatUniform("tint",Color.red(color)/255f,Color.green(color)/255f,Color.blue(color)/255f);
            shader.setFloatUniform("lightInk",lightInk ? 1f : 0f);
            shader.setFloatUniform("prism",prism ? 1f : 0f);
            fill.setShader(shader);
            c.drawPath(shape,fill);
            matrix.setScale(box.width(),box.height());
            matrix.postTranslate(box.left,box.top);
            edge.setLocalMatrix(matrix);
            rim.setShader(edge);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(dp * (prism ? .96f : .65f));
            if (!SchemeColors.isDark()) {
                // White light alone disappears on a light wallpaper. A thin shade keeps the outline.
                rim.setShader(null);
                rim.setColor(0xff1b2940);
                rim.setAlpha(Math.round(44*depth));
                c.drawPath(shape,rim);
                rim.setShader(edge);
                rim.setStrokeWidth(dp*.5f);
            }
            rim.setAlpha(Math.round(255*depth*(prism ? 1f : .64f)));
            c.drawPath(shape,rim);
        }
    }
}
