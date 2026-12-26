package app.schweizerle.extension.beeper;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;

/**
 * A dark aurora behind the chat list and the other screens: three soft lights derived from the
 * theme's accent, so glass surfaces have something to sit on. Drawn into the window background.
 */
public final class Aurora {

    public static final String AURORA = "aurora";
    public static final String SOLID = "solid";

    /** Position (fraction of width, height), radius (fraction of width) and strength of each light. */
    private static final float[][] LIGHTS = {
            {0f, 0f, 1.15f, 0.17f},
            {1f, 0.35f, 0.9f, 0.11f},
            {0.5f, 1.08f, 1.1f, 0.08f},
    };
    /** The second light leans this far around the color wheel, toward violet for a pink accent. */
    private static final float SECOND_HUE_SHIFT = -60f;

    private static final Paint[] PAINTS = {new Paint(), new Paint(), new Paint()};
    private static Boolean on;
    private static int paintedWidth;
    private static int paintedHeight;
    private static int paintedAccent;

    static void resetSettings() {
        on = null;
    }

    private Aurora() {
    }

    static boolean isOn() {
        if (on == null) {
            SharedPreferences preferences = PatchSettings.preferences();
            if (preferences == null) {
                return false;
            }
            on = AURORA.equals(preferences.getString(PatchSettings.KEY_LIST_BACKGROUND,
                    PatchSettings.DEFAULT_LIST_BACKGROUND));
        }
        return on;
    }

    /** Paints the lights over the background color. */
    static void draw(Canvas canvas, Rect bounds) {
        int accent = SchemeColors.primaryColor();
        if (accent == 0 || bounds.width() <= 0 || bounds.height() <= 0) {
            return;
        }
        if (bounds.width() != paintedWidth || bounds.height() != paintedHeight || accent != paintedAccent) {
            build(accent, bounds.width(), bounds.height());
        }
        for (Paint paint : PAINTS) {
            canvas.drawRect(bounds, paint);
        }
    }

    /** Paints the lights for the settings preview, with fresh paints so the window's stay cached. */
    public static void drawPreview(Canvas canvas, Rect bounds, int accent) {
        Paint[] paints = {new Paint(), new Paint(), new Paint()};
        shade(paints, accent, bounds.width(), bounds.height());
        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        for (Paint paint : paints) {
            canvas.drawRect(0f, 0f, bounds.width(), bounds.height(), paint);
        }
        canvas.restore();
    }

    private static void build(int accent, int width, int height) {
        shade(PAINTS, accent, width, height);
        paintedWidth = width;
        paintedHeight = height;
        paintedAccent = accent;
    }

    private static void shade(Paint[] paints, int accent, int width, int height) {
        float[] hsv = new float[3];
        Color.colorToHSV(accent, hsv);
        hsv[0] = (hsv[0] + SECOND_HUE_SHIFT + 360f) % 360f;
        int second = Color.HSVToColor(hsv);
        for (int i = 0; i < LIGHTS.length; i++) {
            float[] light = LIGHTS[i];
            int color = i == 1 ? second : accent;
            paints[i].setShader(new RadialGradient(light[0] * width, light[1] * height, light[2] * width,
                    RowGlass.alpha(color, light[3]), color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        }
    }
}
