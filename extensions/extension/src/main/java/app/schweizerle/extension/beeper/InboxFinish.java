package app.schweizerle.extension.beeper;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static app.schweizerle.extension.beeper.RowGlass.alpha;

/**
 * The decor of a row or of the header. It lies behind Beeper's own content. Light and materials
 * come from {@link DecorShaders}, cherry petals from the same pictures that float in the air.
 */
public final class InboxFinish {
    public static final String NONE = "none", PAPER = "paper", FELT = "felt", NEON = "neon", ASTRAL = "astral",
            SAKURA = "sakura", REEF = "reef", FIREFLY = "firefly", EMBER = "ember", SNOW = "snow";
    private static final int TILE = 192, FIBRES = 7000;
    private static final float TILE_SCALE = .5f;

    /** Compiled once. Drawing takes a copy of the uniforms, so all rows can share one. */
    private static final Map<String, RuntimeShader> SHADERS = new HashMap<>();
    private static final Paint LIGHT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private static final Paint PICTURE = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint SHADOW = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Rect CELL = new Rect();
    private static final RectF UNIT = new RectF(-.5f, -.5f, .5f, .5f);

    private final String kind;
    private final float width, height, dp, amount, seed;
    private final int base;
    private final boolean dark, unread;
    private int tone, echo;

    static {
        SHADOW.setColorFilter(new PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN));
    }

    InboxFinish(String kind, float amount, float width, float height, float dp, int base, int tone, int echo, boolean unread) {
        this.kind = kind;
        this.dp = dp;
        this.width = width / dp;
        this.height = height / dp;
        this.base = base;
        this.unread = unread;
        // Paper and felt are things, not light. They only get thin at the very end of the scale.
        this.amount = isSheet() ? Math.min(1, amount * 2.2f) : amount;
        dark = SchemeColors.isDark(base);
        seed = new Random(tone ^ echo * 31L).nextFloat();
        colors(tone, echo);
    }

    /** Whether something of this decor also floats in the air. */
    public static boolean animated(String kind) {
        return ASTRAL.equals(kind) || SAKURA.equals(kind) || REEF.equals(kind)
                || FIREFLY.equals(kind) || EMBER.equals(kind) || SNOW.equals(kind);
    }

    void colors(int tone, int echo) {
        this.tone = tone;
        this.echo = echo;
    }

    /** Covers the whole row, including the style below it. */
    boolean isSheet() {
        return PAPER.equals(kind) || FELT.equals(kind);
    }

    /** Lies on the lower edge of the row, where other styles draw a line. */
    boolean isGround() {
        return SNOW.equals(kind) || EMBER.equals(kind) || FIREFLY.equals(kind);
    }

    /** A row whose profile picture has its centre at x, in pixels. */
    void draw(Canvas c, float x, float pictureRadius) {
        if (amount <= 0 || height < 42) return;
        c.save();
        c.scale(dp, dp);
        float centre = x / dp, middle = height / 2, radius = Math.min(pictureRadius / dp, middle - 5);
        if (SAKURA.equals(kind)) petals(c, centre, middle, radius);
        else shade(c, centre, middle, radius);
        c.restore();
    }

    void header(Canvas c, float inset) {
        if (amount <= 0) return;
        c.save();
        c.scale(dp, dp);
        if (SAKURA.equals(kind)) blossoms(c, inset / dp);
        else shade(c, 0, 0, 0);
        c.restore();
    }

    private void shade(Canvas c, float x, float y, float radius) {
        if (Build.VERSION.SDK_INT < 33 || !c.isHardwareAccelerated()) return;
        RuntimeShader shader = SHADERS.computeIfAbsent(kind, InboxFinish::compile);
        if (shader == null) return;
        shader.setFloatUniform("uBox", width, height, radius, 0);
        shader.setFloatUniform("uEye", x, y);
        shader.setFloatUniform("uMode", amount, seed, dark ? 0 : 1, unread ? 1 : 0);
        rgb(shader, "uTone", tone);
        rgb(shader, "uEcho", echo);
        rgb(shader, "uBase", base);
        LIGHT.setShader(shader);
        c.drawRect(0, 0, width, height, LIGHT);
    }

    private static void rgb(RuntimeShader shader, String name, int color) {
        shader.setFloatUniform(name, Color.red(color) / 255f, Color.green(color) / 255f, Color.blue(color) / 255f);
    }

    private static RuntimeShader compile(String kind) {
        switch (kind) {
            case NEON:
                return new RuntimeShader(DecorShaders.NEON);
            case ASTRAL:
                return new RuntimeShader(DecorShaders.ASTRAL);
            case REEF:
                return new RuntimeShader(DecorShaders.REEF);
            case SNOW:
                return new RuntimeShader(DecorShaders.SNOW);
            case EMBER:
                return new RuntimeShader(DecorShaders.EMBER);
            case FIREFLY:
                return new RuntimeShader(DecorShaders.MEADOW);
            case PAPER:
                return relief(DecorShaders.PAPER, 3);
            case FELT:
                return relief(DecorShaders.FELT, 8);
            default:
                return null;
        }
    }

    private static RuntimeShader relief(String source, float fibre) {
        RuntimeShader shader = new RuntimeShader(source);
        BitmapShader tile = new BitmapShader(fibres(fibre), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        tile.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
        Matrix scale = new Matrix();
        scale.setScale(TILE_SCALE, TILE_SCALE);
        tile.setLocalMatrix(scale);
        shader.setInputShader("uTile", tile);
        return shader;
    }

    /** A height map of tangled fibres that repeats without a visible seam. */
    private static Bitmap fibres(float longest) {
        Bitmap tile = Bitmap.createBitmap(TILE, TILE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tile);
        c.drawColor(0xff808080);
        Random random = new Random(912);
        Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < FIBRES; i++) {
            float x = random.nextFloat() * TILE, y = random.nextFloat() * TILE, length = 1 + random.nextFloat() * longest;
            double turn = random.nextFloat() * Math.PI * 2;
            float dx = (float) Math.cos(turn) * length, dy = (float) Math.sin(turn) * length;
            brush.setColor(alpha(random.nextBoolean() ? 0xffffff : 0, random.nextFloat() * .27f));
            brush.setStrokeWidth(.5f + random.nextFloat());
            float acrossX = x + dx < 0 ? TILE : x + dx > TILE ? -TILE : 0, acrossY = y + dy < 0 ? TILE : y + dy > TILE ? -TILE : 0;
            c.drawLine(x, y, x + dx, y + dy, brush);
            if (acrossX != 0 || acrossY != 0) c.drawLine(x + acrossX, y + acrossY, x + dx + acrossX, y + dy + acrossY, brush);
        }
        return tile;
    }

    // region Cherry blossom

    private void petals(Canvas c, float x, float y, float radius) {
        glow(c, x - 6, y + 10, 84, .20f);
        Random r = new Random(Math.round(seed * 1e6f));
        // Some have come to rest around the picture, one lies at the far end.
        for (int i = 0; i < 4; i++) {
            double at = Math.toRadians(i == 0 ? 28 + 34 * r.nextFloat() : 96 + 44 * i + 26 * r.nextFloat());
            float far = radius + 2 + 6 * r.nextFloat(), size = 10 + 6 * r.nextFloat();
            petal(c, x + far * (float) Math.cos(at), y + far * (float) Math.sin(at) * .94f, size, 360 * r.nextFloat(), i, 1);
        }
        petal(c, width - 26 - 34 * r.nextFloat(), height - 9, 11 + 3 * r.nextFloat(), 360 * r.nextFloat(), 1, .8f);
    }

    private void blossoms(Canvas c, float inset) {
        float y = inset + (height - inset) * .5f;
        glow(c, width * .74f, y, 150, .24f);
        blur(c, width * .93f, y + 16, 62, 20, 2, .55f);
        blur(c, width * .47f, y + 24, 40, 130, 1, .38f);
        flower(c, width * .665f, y - 2, 19, 12, 1);
        flower(c, width * .775f, y + 13, 13.5f, 50, .92f);
        petal(c, width * .56f, y + 15, 12, 70, 0, .95f);
        petal(c, width * .86f, y - 15, 10, 200, 3, .85f);
        petal(c, width * .50f, y - 13, 9, 310, 2, .7f);
    }

    private void glow(Canvas c, float x, float y, float radius, float level) {
        int pink = dark ? 0xffff9dbd : 0xffe4749d;
        RadialGradient light = new RadialGradient(0, 0, radius, new int[]{alpha(pink, level * amount), alpha(pink, level * amount * .4f), alpha(pink, 0)},
                new float[]{0, .45f, 1}, Shader.TileMode.CLAMP);
        // Flattened, so that it has faded away before the row or the header ends.
        Matrix flat = new Matrix();
        flat.setScale(1, Math.min(1, Math.max(y, height - y) / radius));
        flat.postTranslate(x, y);
        light.setLocalMatrix(flat);
        LIGHT.setShader(light);
        c.drawRect(Math.max(0, x - radius), 0, Math.min(width, x + radius), height, LIGHT);
    }

    /** Five petals around golden stamens. */
    private void flower(Canvas c, float x, float y, float size, float turn, float level) {
        c.save();
        c.translate(x, y);
        c.rotate(turn);
        for (int i = 0; i < 5; i++) {
            c.save();
            c.rotate(72 * i);
            c.translate(0, -size * .43f);
            sprite(c, 0, size * .06f, size * 1.42f, size, 0, i % 4, false, SHADOW, .22f * level);
            sprite(c, 0, 0, size * 1.42f, size, 0, i % 4, false, PICTURE, level);
            c.restore();
        }
        Paint gold = LIGHT;
        gold.setShader(null);
        for (int i = 0; i < 9; i++) {
            float far = size * (i % 2 == 0 ? .27f : .19f);
            c.save();
            c.rotate(40 * i);
            gold.setColor(alpha(dark ? 0xffd77a9a : 0xffb04a72, .7f * level * amount));
            c.drawRect(-.22f, -far, .22f, 0, gold);
            gold.setColor(alpha(0xffffd479, level * amount));
            c.drawCircle(0, -far, size * .035f, gold);
            c.restore();
        }
        gold.setColor(Color.BLACK);
        c.restore();
    }

    private void petal(Canvas c, float x, float y, float size, float turn, int variant, float level) {
        sprite(c, x + .5f, y + 1.7f, size, size, turn, variant, true, SHADOW, .42f * level);
        sprite(c, x, y, size, size, turn, variant, false, PICTURE, level);
    }

    private void blur(Canvas c, float x, float y, float size, float turn, int variant, float level) {
        sprite(c, x, y, size, size, turn, variant, true, PICTURE, level);
    }

    private void sprite(Canvas c, float x, float y, float w, float h, float turn, int variant, boolean soft, Paint paint, float level) {
        int left = variant * Sprites.CELL, top = soft ? Sprites.CELL : 0;
        if (soft) {
            w *= Sprites.ROOM;
            h *= Sprites.ROOM;
        }
        CELL.set(left, top, left + Sprites.CELL, top + Sprites.CELL);
        paint.setAlpha(Math.round(255 * Math.min(1, level * amount * 1.25f)));
        c.save();
        c.translate(x, y);
        c.rotate(turn);
        c.scale(w, h);
        c.drawBitmap(Sprites.sheet(kind, !dark), CELL, UNIT, paint);
        c.restore();
    }

    // endregion
}
