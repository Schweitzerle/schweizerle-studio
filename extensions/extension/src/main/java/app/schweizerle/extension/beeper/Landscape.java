package app.schweizerle.extension.beeper;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.SystemClock;

import java.util.Random;

/** Two original prints. Rasterize the paths once, then move the light and paper on the GPU. */
public final class Landscape {
    public static final String FJORD = "fjord";
    public static final String DUNE = "dune";
    public static final String PHOTO = "photo";
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;
    private static final BitmapShader[] PRINTS = new BitmapShader[2];
    private static BitmapShader paper;

    // Beeper supplies iResolution in chat-local pixels. The window and the chat must agree
    // on the crop, including when the keyboard changes the height of the chat.
    static final String SOURCE =
            "uniform float2 iResolution, uWindow; uniform float iTime, uClock, uGrain, uStrength, uNorth;\n"
            + "uniform float3 uBase; uniform float uDay; uniform shader uPrint, uPaper;\n"
            + "half4 main(float2 p) {\n"
            + "  p.y += uWindow.y - iResolution.y;\n"
            + "  float2 uv = p / max(uWindow, float2(1));\n"
            + "  float t = uClock + 0.0 * iTime;\n"
            + "  float2 q = (uv - 0.5) * 0.96 + 0.5;\n"
            + "  q.x += 0.018 * sin(t) * (1.0 - uv.y);\n"
            + "  float aspect = clamp(uWindow.y / max(1.0, uWindow.x), 0.5, 2.4);\n"
            + "  q.y = (q.y - 0.45) * (0.32 + aspect * 0.34) + 0.45;\n"
            + "  float3 ink = uPrint.eval(q * float2(640,1280)).rgb;\n"
            + "  float2 offset = (q - float2(0.714, 0.329)) * float2(1.0, aspect / (0.32 + aspect * 0.34));\n"
            + "  float dist = length(offset);\n"
            + "  float radius = mix(0.089, 0.048, uNorth);\n"
            + "  float3 sun = mix(float3(1,0.87,0.61),float3(0.82,1,0.96),uNorth);\n"
            + "  ink = mix(ink, sun, 1.0 - smoothstep(radius - 0.0015, radius + 0.0015, dist));\n"
            + "  ink = mix(ink, sun, 0.4 * (1.0 - smoothstep(0.0004,0.0025,abs(dist-radius-0.022))));\n"
            + "  float beam = 0.36 + 0.32 * sin(t * 2.0) - 0.28 * uv.y;\n"
            + "  ink *= 0.88 + 0.16 * smoothstep(0.0, 0.42, 0.42 - abs(uv.x - beam));\n"
            // Morning haze over the same print.
            + "  ink = mix(ink, 1.-(1.-ink)*(.34+.18*uv.y), uDay);\n"
            + "  float grain = (uPaper.eval(p * 0.75).r - 0.5) * uGrain * 0.12;\n"
            + "  return half4(mix(uBase, ink + grain, uStrength), 1);\n"
            + "}";

    private final Paint brush = new Paint();
    private final RuntimeShader shader = new RuntimeShader(SOURCE);
    private String scene;

    public static boolean isPrint(String value) {
        return FJORD.equals(value) || DUNE.equals(value);
    }

    public static boolean motion(boolean requested) {
        return requested && ValueAnimator.areAnimatorsEnabled();
    }

    static void bind(RuntimeShader target, String scene) {
        int index = FJORD.equals(scene) ? 0 : 1;
        if (PRINTS[index] == null) {
            BitmapShader print = new BitmapShader(illustrate(index == 0), CLAMP, CLAMP);
            print.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            PRINTS[index] = print;
        }
        if (paper == null) {
            Random random = new Random(85);
            int[] values = new int[128 * 128];
            for (int i = 0; i < values.length; i++) {
                int grey = random.nextInt(256);
                values[i] = Color.rgb(grey, grey, grey);
            }
            paper = new BitmapShader(Bitmap.createBitmap(values, 128, 128, Bitmap.Config.ARGB_8888),
                    Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        target.setFloatUniform("uNorth", index == 0 ? 1f : 0f);
        target.setInputShader("uPrint", PRINTS[index]);
        target.setInputShader("uPaper", paper);
    }

    static void uniforms(RuntimeShader target, float w, float h, int base, float opacity, float grain, boolean drift) {
        target.setFloatUniform("uWindow", w, h);
        target.setFloatUniform("uClock", motion(drift)
                ? (float) ((SystemClock.uptimeMillis() % 42000L) * (2 * Math.PI / 42000)) : 0f);
        target.setFloatUniform("uStrength", opacity);
        target.setFloatUniform("uGrain", grain);
        target.setFloatUniform("uDay", SchemeColors.isDark(base) ? 0f : 1f);
        target.setFloatUniform("uBase", Color.red(base) / 255f, Color.green(base) / 255f, Color.blue(base) / 255f);
    }

    public void draw(Canvas canvas, String name, float w, float h, int base, float opacity, float grain, boolean drift) {
        if (!name.equals(scene)) {
            bind(shader, name);
            scene = name;
            brush.setShader(shader);
        }
        shader.setFloatUniform("iResolution", w, h);
        shader.setFloatUniform("iTime", 0f);
        uniforms(shader, w, h, base, opacity, grain, drift);
        canvas.drawRect(0, 0, w, h, brush);
    }

    private static Bitmap illustrate(boolean north) {
        Bitmap image = Bitmap.createBitmap(640, 1280, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(image);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rand = new Random(184);
        p.setShader(new LinearGradient(0, 0, 0, 730, north
                ? new int[]{0xff09152c, 0xff144965, 0xff5ecabb}
                : new int[]{0xff28162f, 0xff93404a, 0xffffb268}, null, CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        for (int i = 0; i < 150; i++) {
            p.setColor(Color.argb(rand.nextInt(150) + 30, 246, 245, 220));
            c.drawCircle(rand.nextInt(640), rand.nextInt(520), rand.nextFloat() * 1.55f, p);
        }
        int sun = north ? 0xffd2fff5 : 0xffffde9d;
        p.setShader(new RadialGradient(457, 421, 265, RowGlass.alpha(sun, .48f), sun & 0xffffff, CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        p.setStrokeWidth(1.4f);
        if (north) {
            ridge(c, p, 0xff428698, 0,535, 95,421, 185,574, 272,500, 372,603, 566,455, 640,518);
            ridge(c, p, 0xff28617a, 0,424, 52,468, 140,389, 199,487, 251,515, 304,600, 440,676, 640,720);
            ridge(c, p, 0x8879d1c9, 58,463, 140,389, 199,487, 145,433, 152,465, 126,428, 89,455);
            ridge(c, p, 0xff183c5b, 0,645, 221,701, 392,626, 512,552, 545,557, 640,467);
            ridge(c, p, 0xff10263e, 0,503, 94,551, 167,639, 305,700, 640,704);
            p.setShader(new LinearGradient(0, 698, 0, 1140, 0xff368792, 0xff09152c, CLAMP));
            c.drawRect(0, 698, 640, 1280, p);
            p.setShader(null);
            for (int i = 0; i < 245; i++) {
                float y = rand.nextFloat();
                float x = 457 + (rand.nextFloat() - .5f) * (60 + y * 260);
                p.setColor(RowGlass.alpha(sun, (1 - y) * .55f));
                c.drawRect(x, 700 + y * 370, x + rand.nextInt(34), 701 + y * 372, p);
            }
            ridge(c, p, 0xff0a1930, 0,764, 95,801, 252,944, 419,1012, 546,891, 640,843);
            for (int i = 0; i < 90; i++) {
                float x = rand.nextFloat() * 660;
                float y = 1040 - Math.abs(358 - x) * .72f;
                float height = 24 + rand.nextFloat() * 115;
                for (int j = 0; j < 5; j++) {
                    float r = height * (.08f + .035f * j);
                    float top = y - height + j * height * .16f;
                    ridge(c, p, 0xff0a1930, x,top, x-r,top+height*.48f, x+r,top+height*.48f);
                }
            }
        } else {
            dune(c, p, 0xffbf6051, 0xff9a4046, 482, 428, 710, 501);
            dune(c, p, 0xff973949, 0xff622840, 566, 822, 372, 584);
            dune(c, p, 0xff682d48, 0xff361b36, 621, 519, 891, 768);
            dune(c, p, 0xff44203b, 0xff21172e, 918, 954, 618, 657);
            dune(c, p, 0xff251932, 0xff100f1f, 803, 664, 1114, 975);
        }
        return image;
    }

    private static void ridge(Canvas c, Paint p, int color, float... xy) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        if (xy[0] == 0 && xy[xy.length - 2] == 640) {
            path.lineTo(640, 1280);
            path.lineTo(0, 1280);
        }
        path.close();
        p.setColor(color);
        c.drawPath(path, p);
    }

    private static void dune(Canvas c, Paint p, int a, int b, int left, int first, int second, int right) {
        Path path = new Path();
        path.moveTo(0, left);
        path.cubicTo(225, first, 422, second, 640, right);
        path.lineTo(640, 1280);
        path.lineTo(0, 1280);
        path.close();
        p.setAlpha(255);
        p.setShader(new LinearGradient(0, Math.min(first, second), 0, Math.max(first, second), a, b, CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        c.save();
        for (int i = 0; i < 17; i++) {
            p.setColor(Color.argb(i == 0 ? 105 : 36 - 2 * i, 255, 188, 135));
            c.drawPath(path, p);
            c.translate(0, 4 + i);
        }
        c.restore();
        p.setStyle(Paint.Style.FILL);
    }
}
