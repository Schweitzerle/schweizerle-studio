package app.schweizerle.extension.beeper;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.PixelCopy;
import android.view.View;
import android.view.WindowInsets;

import app.schweizerle.extension.beeper.settings.PatchSettingsActivity;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Shows a local print or the blurred avatar of the open chat behind the whole window.
 *
 * The app draws a background shader in the message area only. That shader is replaced by one that
 * samples the avatar, and the same picture is drawn as the window background, which shows through
 * the top bar once the patch "Translucent surfaces" makes it transparent. Both use window
 * coordinates, so the two layers line up.
 *
 * The avatar is read from the screen (the header of the chat). Obfuscation hides where the app
 * keeps the image, and a blurred backdrop does not need more than those few pixels.
 */
@SuppressWarnings("unused")
public final class AvatarBackdrop {

    private static final String SHADER_NAME = "schweizerle-avatar-backdrop";

    private static final String SHADER_SOURCE =
            "uniform float2 iResolution;\n"
                    + "uniform float iTime;\n"
                    + "uniform shader uAvatar;\n"
                    + "uniform float2 uAvatarSize;\n"
                    + "uniform float2 uWindow;\n"
                    + "uniform float uClock;\n"
                    + "uniform float uFade;\n"
                    + "uniform float uStrength;\n"
                    + "uniform float uSaturation;\n"
                    + "uniform float uBrightness;\n"
                    + "uniform float uDrift, uBlur, uDay;\n"
                    // Night dims the picture toward black, day lifts it toward white by the same measure.
                    + "vec3 tone(vec3 c) { return mix(c*uBrightness, 1.-(1.-c)*uBrightness*.74, uDay); }\n"
                    + "uniform vec3 uBase;\n"
                    + "vec4 main(vec2 fragCoord) {\n"
                    // The message area ends at the bottom of the window; shift to window coordinates.
                    + "    vec2 c = fragCoord + vec2(0.0, uWindow.y - iResolution.y) - 0.5 * uWindow;\n"
                    + "    float t = uClock + iTime * 0.0;\n"
                    + "    float a = uDrift * 0.10 * sin(t * 0.13);\n"
                    + "    c = vec2(c.x * cos(a) - c.y * sin(a), c.x * sin(a) + c.y * cos(a));\n"
                    + "    c += uDrift * 0.03 * uWindow * vec2(sin(t * 0.11), cos(t * 0.09));\n"
                    + "    float scale = (1.13 + .15*uBlur) * max(uWindow.x / uAvatarSize.x, uWindow.y / uAvatarSize.y);\n"
                    + "    vec3 img = uAvatar.eval(c / scale + 0.5 * uAvatarSize).rgb;\n"
                    + "    float luma = dot(img, vec3(0.299, 0.587, 0.114));\n"
                    + "    img = tone(clamp(mix(vec3(luma), img, uSaturation), 0.0, 1.0));\n"
                    + "    vec2 uv = (fragCoord + vec2(0,uWindow.y-iResolution.y)) / max(uWindow,vec2(1));\n"
                    + "    float rim = smoothstep(.16,.68,length((uv-.5)*vec2(.91,1.26)));\n"
                    // The corners borrow colour from the same portrait. Leave sharp photos intact.
                    + "    vec3 spill = uAvatar.eval((.13+.74*uv)*uAvatarSize).rgb;\n"
                    + "    float brightness = dot(spill,vec3(.299,.587,.114));\n"
                    + "    spill = tone(clamp(mix(vec3(brightness),spill,uSaturation),0.,1.));\n"
                    + "    img = mix(img,spill,.56*rim*uBlur);\n"
                    + "    vec3 bg = mix(uBase, img, uStrength*uFade*(1.-.27*uBlur*(1.-rim)));\n"
                    + "    return vec4(bg, 1.0);\n"
                    + "}\n";

    /** Header avatar: centre in dp from the left edge and from the bottom of the status bar. */
    private static final float AVATAR_CENTER_X_DP = 75.4f;
    private static final float AVATAR_CENTER_Y_DP = 32f;
    /** Half the side of the square that fits inside the round avatar. */
    private static final float AVATAR_SAMPLE_HALF_DP = 13f;

    private static final int SAMPLE_SIZE_PX = 48;
    private static final int BLUR_RADIUS_PX = 4;
    private static final int BLUR_PASSES = 3;
    /** The avatar loads after the screen opens, so it is read a few times. */
    private static final long[] CAPTURE_DELAYS_MS = {300L, 900L, 2500L};

    private static final long CHAT_CLOSED_AFTER_MS = 350L;
    private static final long CLOSE_CHECK_MARGIN_MS = 20L;
    private static final Runnable CLOSE_CHECK = AvatarBackdrop::redrawBackground;
    private static final float FADE_PER_MS = 1f / 500f;
    private static final float CLOCK_PERIOD_S = 3600f;
    private static final float CHANNEL_MAX = 255f;
    private static final float MIN_BRIGHTNESS = 0.12f;

    private static final int FULL_SIDE_PX = 720;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Executor WORKER = Executors.newSingleThreadExecutor();
    private static final AvatarLibrary LIBRARY = new AvatarLibrary();

    private static Boolean enabled;
    private static boolean glassBars;
    private static String chatScene;
    private static String listScene;
    private static float printOpacity;
    private static float grain;
    private static float strength;
    private static float saturation;
    private static float drift;
    private static float brightness;
    private static float blurAmount;
    private static boolean fromFile;

    private static WeakReference<RuntimeShader> currentShader = new WeakReference<>(null);
    private static Bitmap avatar;
    private static BitmapShader avatarShader;
    private static BitmapShader boundShader;
    private static WeakReference<BackdropDrawable> drawable = new WeakReference<>(null);
    private static long lastContentDrawMs;
    private static boolean nativeChat;
    private static float fade;
    private static long lastFadeStepMs, avatarStart;

    static void resetSettings() {
        MAIN.removeCallbacks(CLOSE_CHECK);
        currentShader.clear();
        ChatMotion.begin(false);
        drawable.clear();
        avatar = null;
        avatarShader = null;
        boundShader = null;
        lastContentDrawMs = 0;
        nativeChat = false;
        fade = 0;
        enabled = null;
    }

    private AvatarBackdrop() {
    }

    // region Hooks

    /** Makes the name of the selected shader non-empty, so the app continues to the lookup. */
    public static String shaderName(String name) {
        if (isEnabled()) return SHADER_NAME;
        // A stock background can be static, with no shader frames to observe.
        if (glassBars && !nativeChat) {
            nativeChat = true;
            redrawBackground();
        }
        return name;
    }

    static void inboxComposed() {
        if (nativeChat) {
            nativeChat = false;
            redrawBackground();
        }
    }

    /** Replaces the source the app found for the selected shader. */
    public static Object shaderSource(Object source) {
        return isEnabled() ? sourceCode() : source;
    }

    private static String sourceCode() {
        return ChatMotion.wrap(Opal.SCENE.equals(chatScene) ? Opal.SOURCE :
                Landscape.isPrint(chatScene) ? Landscape.SOURCE : SHADER_SOURCE);
    }

    /** Called when the app prepares a new background shader, which happens when a chat opens. */
    public static void onShaderSetup(RuntimeShader shader) {
        try {
            if (shader == null || !isEnabled() || currentShader.get() == shader) {
                return;
            }
            currentShader = new WeakReference<>(shader);
            redrawBackground();
            ChatMotion.begin(drift > 0);
            boundShader = null;
            fromFile = false;
            avatar = null;
            avatarShader = null;
            ChatTone.reset();
            if (Opal.SCENE.equals(chatScene)) return;
            if (Landscape.isPrint(chatScene)) {
                Landscape.bind(shader, chatScene);
                return;
            }
            bind(shader, placeholder(), 1f, 1f);
            for (long delay : CAPTURE_DELAYS_MS) {
                MAIN.postDelayed(() -> capture(shader), delay);
            }
        } catch (RuntimeException e) {
            // A shader that is not the backdrop shader, such as a preview. Leave it alone.
        }
    }

    /** Called before every frame of the message area. */
    public static void onDraw(RuntimeShader shader) {
        try {
            if (shader == null || !isEnabled() || currentShader.get() != shader) {
                return;
            }
            if (lastContentDrawMs == 0L) Log.i("SchweizerlePatches", "Glass pass backdrop ready");
            lastContentDrawMs = SystemClock.uptimeMillis();
            Activity activity = Host.resumedActivity();
            if (activity == null || activity instanceof PatchSettingsActivity) {
                return;
            }
            View decor = activity.getWindow().getDecorView();
            BackdropDrawable background = ensureDrawable(activity);
            stepFade();
            if (avatarShader != null && boundShader != avatarShader) {
                bind(shader, avatarShader, avatar.getWidth(), avatar.getHeight());
                boundShader = avatarShader;
            }
            applyUniforms(shader, decor.getWidth(), decor.getHeight());
            background.invalidateSelf();
            // When the chat closes, nothing draws the window background again. This check after the
            // last chat frame starts the fade-out; every new chat frame pushes it back.
            MAIN.removeCallbacks(CLOSE_CHECK);
            MAIN.postDelayed(CLOSE_CHECK, CHAT_CLOSED_AFTER_MS + CLOSE_CHECK_MARGIN_MS);
        } catch (RuntimeException e) {
            // Never let the backdrop break the chat.
        }
    }

    // endregion

    private static boolean isEnabled() {
        if (android.os.Build.VERSION.SDK_INT < 33) return false;
        if (enabled == null) {
            SharedPreferences preferences = PatchSettings.preferences();
            if (preferences == null) {
                return false;
            }
            chatScene = preferences.getString(PatchSettings.KEY_CHAT_SCENE, Landscape.PHOTO);
            listScene = preferences.getString(PatchSettings.KEY_LIST_BACKGROUND, PatchSettings.DEFAULT_LIST_BACKGROUND);
            grain = preferences.getFloat(PatchSettings.KEY_GRAIN, PatchSettings.DEFAULT_GRAIN);
            printOpacity = preferences.getFloat(PatchSettings.KEY_PRINT_OPACITY, PatchSettings.DEFAULT_PRINT_OPACITY);
            strength = preferences.getFloat(PatchSettings.KEY_BACKDROP_STRENGTH, PatchSettings.DEFAULT_BACKDROP_STRENGTH);
            saturation = preferences.getFloat(PatchSettings.KEY_BACKDROP_SATURATION, PatchSettings.DEFAULT_BACKDROP_SATURATION);
            brightness = preferences.getFloat(PatchSettings.KEY_BACKDROP_BRIGHTNESS, PatchSettings.DEFAULT_BACKDROP_BRIGHTNESS);
            blurAmount = preferences.getFloat(PatchSettings.KEY_BACKDROP_BLUR, PatchSettings.DEFAULT_BACKDROP_BLUR);
            drift = preferences.getBoolean(PatchSettings.KEY_BACKDROP_DRIFT, true) ? 1f : 0f;
            enabled = preferences.getBoolean(PatchSettings.KEY_BACKDROP, true);
            glassBars = PatchSettings.glassBars(preferences);
            Log.i("SchweizerlePatches", "Glass pass setup: backdrop=" + enabled
                    + " glass=" + Surfaces.isGlass() + " optics=" + Optics.enabled());
            Host.ensureTracking();
        }
        return enabled;
    }

    static void invalidateInbox() {
        BackdropDrawable current = drawable.get();
        Activity owner = current == null ? Host.resumedActivity() : current.activity.get();
        if (owner != null && !owner.isDestroyed()) owner.getWindow().getDecorView().postInvalidateOnAnimation();
    }

    static void redrawBackground() {
        BackdropDrawable current = drawable.get();
        if (current != null) {
            current.invalidateSelf();
        }
    }

    /** Whether a chat is open or its backdrop is still fading out. */
    static boolean showsChat() {
        return chatIsOpen() || fade > 0f;
    }

    static boolean inConversation() {
        return nativeChat || showsChat();
    }

    private static boolean chatIsOpen() {
        return SystemClock.uptimeMillis() - lastContentDrawMs < CHAT_CLOSED_AFTER_MS;
    }

    /** Moves the fade toward 1 while a chat with a captured avatar is open, toward 0 otherwise. */
    private static void stepFade() {
        long now = SystemClock.uptimeMillis();
        float step = Math.min(64L, now - lastFadeStepMs) * FADE_PER_MS;
        lastFadeStepMs = now;
        float target = chatIsOpen() && (avatarShader != null || Landscape.isPrint(chatScene) || Opal.SCENE.equals(chatScene)) ? 1f : 0f;
        if (!Landscape.motion(true)) {
            fade = target;
            return;
        }
        fade = target > fade ? Math.min(target, fade + step) : Math.max(target, fade - step);
    }

    private static void applyUniforms(RuntimeShader shader, float windowWidth, float windowHeight) {
        int base = SchemeColors.baseColor();
        ChatMotion.bind(shader, drift > 0);
        if (Landscape.isPrint(chatScene)) {
            Landscape.uniforms(shader, windowWidth, windowHeight, base, printOpacity * fade, grain, drift > 0);
            return;
        }
        if (Opal.SCENE.equals(chatScene)) {
            Opal.uniforms(shader, windowWidth, windowHeight, base, printOpacity * fade, drift > 0);
            return;
        }
        float reveal = Landscape.motion(true) ? Math.min(1f, (SystemClock.uptimeMillis() - avatarStart) / 500f) : 1f;
        photoUniforms(shader, windowWidth, windowHeight, base, blurAmount,
                avatarShader == null ? 0f : strength * reveal, saturation, brightness, drift > 0, fade);
    }

    private static void photoUniforms(RuntimeShader shader, float w, float h, int base, float blur,
                                      float strength, float saturation, float brightness, boolean motion, float fade) {
        shader.setFloatUniform("uBlur", blur);
        shader.setFloatUniform("uWindow", w, h);
        shader.setFloatUniform("uClock", (SystemClock.uptimeMillis() / 1000f) % CLOCK_PERIOD_S);
        shader.setFloatUniform("uFade", fade);
        shader.setFloatUniform("uStrength", strength);
        shader.setFloatUniform("uSaturation", saturation);
        shader.setFloatUniform("uDrift", Landscape.motion(motion) ? 1f : 0f);
        shader.setFloatUniform("uBrightness", brightness);
        shader.setFloatUniform("uDay", SchemeColors.isDark(base) ? 0f : 1f);
        shader.setFloatUniform("uBase",
                Color.red(base) / CHANNEL_MAX, Color.green(base) / CHANNEL_MAX, Color.blue(base) / CHANNEL_MAX);
    }

    /** Same shader and blur as the chat, but the only input is a locally drawn illustration. */
    public static final class Sample {
        private final Bitmap original;
        private final RuntimeShader shader = new RuntimeShader(SHADER_SOURCE);
        private final Paint brush = new Paint();
        private float lastBlur = -1;

        public Sample(Bitmap original) {
            this.original = original;
        }

        public void draw(Canvas c, float w, float h, int base, float amount, float intensity,
                         float color, float luminance, boolean motion) {
            if (lastBlur != amount) {
                int side = Math.min(original.getWidth(), pictureSize(amount));
                Bitmap small = Bitmap.createScaledBitmap(original, side, side, true)
                        .copy(Bitmap.Config.ARGB_8888, true);
                blur(small, blurRadius(amount));
                BitmapShader image = new BitmapShader(small, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                image.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
                bind(shader, image, side, side);
                lastBlur = amount;
            }
            shader.setFloatUniform("iResolution", w,h);
            shader.setFloatUniform("iTime",0f);
            photoUniforms(shader,w,h,base,amount,intensity,color,luminance,motion,1f);
            brush.setShader(shader);
            c.drawRect(0,0,w,h,brush);
        }
    }

    private static int pictureSize(float amount) {
        return Math.round(FULL_SIDE_PX / (1f + amount * (FULL_SIDE_PX / (float) SAMPLE_SIZE_PX - 1f)));
    }

    private static int blurRadius(float amount) {
        return Math.round(BLUR_RADIUS_PX * Math.min(1f, amount * 4f));
    }

    private static void bind(RuntimeShader shader, BitmapShader image, float width, float height) {
        shader.setInputShader("uAvatar", image);
        shader.setFloatUniform("uAvatarSize", width, height);
    }

    private static BitmapShader placeholder() {
        Bitmap pixel = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        pixel.eraseColor(SchemeColors.baseColor());
        return new BitmapShader(pixel, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    /** Installs the window background on an activity of the app. Called when one comes to the front. */
    static void attach(Activity activity) {
        // The aurora alone also needs the window background; isEnabled() runs first for its setup.
        if (activity instanceof PatchSettingsActivity) return;
        InboxFlow.attach(activity.getWindow().getDecorView());
        if (!isEnabled() && !glassBars) {
            return;
        }
        BackdropDrawable current = drawable.get();
        if (current != null && current.getCallback() == null) drawable.clear();
        ensureDrawable(activity).invalidateSelf();
    }

    private static BackdropDrawable ensureDrawable(Activity activity) {
        BackdropDrawable current = drawable.get();
        if (current == null || current.activity.get() != activity) {
            current = new BackdropDrawable(activity);
            activity.getWindow().setBackgroundDrawable(current);
            drawable = new WeakReference<>(current);
        }
        return current;
    }

    // region Avatar capture

    private static void capture(RuntimeShader shader) {
        Activity activity = Host.resumedActivity();
        if (activity == null || currentShader.get() != shader || !chatIsOpen()) {
            return;
        }
        View decor = activity.getWindow().getDecorView();
        WindowInsets insets = decor.getRootWindowInsets();
        if (insets == null || decor.getWidth() == 0) {
            return;
        }
        float density = activity.getResources().getDisplayMetrics().density;
        int centerX = Math.round(AVATAR_CENTER_X_DP * density);
        int centerY = insets.getInsets(WindowInsets.Type.statusBars()).top + Math.round(AVATAR_CENTER_Y_DP * density);
        int half = Math.round(AVATAR_SAMPLE_HALF_DP * density);
        Rect area = new Rect(centerX - half, centerY - half, centerX + half, centerY + half);

        Bitmap sample = Bitmap.createBitmap(SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, Bitmap.Config.ARGB_8888);
        try {
            PixelCopy.request(activity.getWindow(), area, sample, result -> {
                if (result == PixelCopy.SUCCESS && currentShader.get() == shader && isBrightEnough(sample)) {
                    Bitmap sharp = sample.copy(Bitmap.Config.ARGB_8888, false);
                    if (!fromFile) {
                        blur(sample, Math.round(BLUR_RADIUS_PX * blurAmount));
                        show(sample);
                    }
                    Context context = activity.getApplicationContext();
                    WORKER.execute(() -> loadFromFile(context, shader, sharp));
                }
            }, MAIN);
        } catch (IllegalArgumentException e) {
            // The window has no surface right now. A later attempt may succeed.
        }
    }

    private static void show(Bitmap picture) {
        if (avatarShader == null) avatarStart = SystemClock.uptimeMillis();
        avatar = picture;
        ChatTone.read(picture);
        BitmapShader image = new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        image.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
        avatarShader = image;
    }

    /**
     * Background thread: replaces the small screen sample by the avatar's own file, blurred as
     * much as the blur option says. With no blur the picture is shown as it is.
     */
    private static void loadFromFile(Context context, RuntimeShader shader, Bitmap sample) {
        try {
            File file = LIBRARY.find(context, sample);
            if (file == null) {
                return;
            }
            // More blur needs fewer pixels: the picture is shrunk first, then blurred a little.
            int side = pictureSize(blurAmount);
            Bitmap decoded = AvatarLibrary.decode(file, side);
            if (decoded == null) {
                return;
            }
            int crop = Math.min(decoded.getWidth(), decoded.getHeight());
            Bitmap square = Bitmap.createBitmap(decoded, (decoded.getWidth() - crop) / 2,
                    (decoded.getHeight() - crop) / 2, crop, crop);
            Bitmap picture = Bitmap.createScaledBitmap(square, side, side, true)
                    .copy(Bitmap.Config.ARGB_8888, true);
            blur(picture, blurRadius(blurAmount));
            MAIN.post(() -> {
                if (currentShader.get() == shader) {
                    fromFile = true;
                    show(picture);
                }
            });
        } catch (RuntimeException | OutOfMemoryError e) {
            Log.w("SchweizerlePatches", "Avatar file not usable", e);
        }
    }

    /** An empty header is as dark as the bar. Such a sample is not an avatar. */
    private static boolean isBrightEnough(Bitmap sample) {
        int[] pixels = pixels(sample);
        float[] hsv = new float[3];
        float brightest = 0f;
        for (int pixel : pixels) {
            Color.colorToHSV(pixel, hsv);
            brightest = Math.max(brightest, hsv[2]);
        }
        return brightest >= MIN_BRIGHTNESS;
    }

    private static int[] pixels(Bitmap bitmap) {
        int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        return pixels;
    }

    /** Box blur, repeated, which approximates a Gaussian blur. Edges are clamped. */
    private static void blur(Bitmap bitmap, int radius) {
        if (radius <= 0) {
            return;
        }
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] source = pixels(bitmap);
        int[] target = new int[source.length];
        for (int pass = 0; pass < BLUR_PASSES; pass++) {
            blurLines(source, target, width, height, 1, width, radius);
            blurLines(target, source, height, width, width, 1, radius);
        }
        bitmap.setPixels(source, 0, width, 0, 0, width, height);
    }

    /** Blurs along lines of {@code length} pixels spaced {@code step} apart in the array. */
    private static void blurLines(int[] source, int[] target, int length, int lines, int step, int lineStep,
                                  int radius) {
        int window = 2 * radius + 1;
        for (int line = 0; line < lines; line++) {
            int start = line * lineStep;
            for (int i = 0; i < length; i++) {
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int k = -radius; k <= radius; k++) {
                    int pixel = source[start + Math.max(0, Math.min(length - 1, i + k)) * step];
                    red += Color.red(pixel);
                    green += Color.green(pixel);
                    blue += Color.blue(pixel);
                }
                target[start + i * step] = Color.rgb(red / window, green / window, blue / window);
            }
        }
    }

    // endregion

    /** Window background: the base color of the app, and over it the same picture as the chat. */
    private static final class BackdropDrawable extends Drawable {

        final WeakReference<Activity> activity;
        private final Paint paint = new Paint();
        private final RuntimeShader shader = new RuntimeShader(sourceCode());
        private final Landscape print = glassBars && Landscape.isPrint(listScene) ? new Landscape() : null;
        private BitmapShader bound;
        private final InboxHeader header = new InboxHeader();
        private long revealStart;
        private final float light, reach, detail;
        private final String finish;

        private void drawHeader(Canvas c, Rect bounds) {
            Activity owner = activity.get();
            if (owner == null || !glassBars) return;
            float dp = owner.getResources().getDisplayMetrics().density;
            WindowInsets insets = owner.getWindow().getDecorView().getRootWindowInsets();
            int top = insets == null ? Math.round(24*dp) : insets.getInsets(WindowInsets.Type.statusBars()).top;
            long now = SystemClock.uptimeMillis();
            if (revealStart == 0) {
                revealStart = now;
                Log.i("SchweizerlePatches", "Glass pass header " + Surfaces.barStyle());
            }
            float progress = Surfaces.BARS_FADE.equals(Surfaces.barStyle()) && Landscape.motion(true)
                    ? Math.min(1f,(now-revealStart)/780f) : 1f;
            header.draw(c, bounds.width(), top, dp, SchemeColors.baseColor(), SchemeColors.primaryColor(),
                    Surfaces.barStyle(), progress, InboxFlow.left, InboxFlow.right, light, reach, finish, detail);
            if (progress < 1f) invalidateSelf();
        }

        BackdropDrawable(Activity activity) {
            this.activity = new WeakReference<>(activity);
            SharedPreferences prefs = PatchSettings.preferences(activity);
            light = prefs.getFloat(PatchSettings.KEY_HEADER_LIGHT,PatchSettings.DEFAULT_LIGHT);
            reach = prefs.getFloat(PatchSettings.KEY_HEADER_REACH,PatchSettings.DEFAULT_REACH);
            boolean link = prefs.getBoolean(PatchSettings.KEY_LINK_FINISH,true);
            finish = prefs.getString(link ? PatchSettings.KEY_INBOX_FINISH : PatchSettings.KEY_HEADER_FINISH,
                    InboxFinish.NONE);
            detail = prefs.getFloat(link ? PatchSettings.KEY_INBOX_DETAIL : PatchSettings.KEY_HEADER_DETAIL,
                    PatchSettings.DEFAULT_DETAIL);
            if (Landscape.isPrint(chatScene) && Boolean.TRUE.equals(enabled)) {
                Landscape.bind(shader, chatScene);
            } else if (Landscape.PHOTO.equals(chatScene)) {
                bind(shader, placeholder(), 1f, 1f);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawColor(SchemeColors.baseColor());

            if (!chatIsOpen()) {
                // Pre-draw saw the previous fade. Schedule one more pass at zero so
                // returning to a stationary inbox restores the header and particles.
                boolean closing = fade > 0;
                stepFade();
                if (closing && fade == 0) invalidateSelf();
            }
            Rect bounds = getBounds();
            if (chatIsOpen()) revealStart = 0;
            if (fade <= 0f) {
                if (chatIsOpen() || nativeChat) return;
                if (print != null) {
                    print.draw(canvas, listScene, bounds.width(), bounds.height(), SchemeColors.baseColor(),
                            printOpacity, grain, false);
                } else if (glassBars && Aurora.isOn()) {
                    Aurora.draw(canvas, bounds);
                }
                if (InboxFlow.mounted()) drawHeader(canvas, bounds);
                return;
            }
            if (Landscape.PHOTO.equals(chatScene) && bound != avatarShader) {
                if (avatarShader == null) bind(shader, placeholder(), 1f, 1f);
                else bind(shader, avatarShader, avatar.getWidth(), avatar.getHeight());
                bound = avatarShader;
            }
            shader.setFloatUniform("iResolution", bounds.width(), bounds.height());
            shader.setFloatUniform("iTime", 0f);
            applyUniforms(shader, bounds.width(), bounds.height());
            paint.setShader(shader);
            canvas.drawRect(bounds, paint);
            if (!chatIsOpen()) {
                invalidateSelf();
            }
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
