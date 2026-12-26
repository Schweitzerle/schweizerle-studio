package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.os.SystemClock;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import app.schweizerle.extension.beeper.AvatarBackdrop;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import app.schweizerle.extension.beeper.MenuSurface;
import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.ParticleLayer;

import app.schweizerle.extension.beeper.Aurora;
import app.schweizerle.extension.beeper.Badges;
import app.schweizerle.extension.beeper.Bubbles;
import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.Opal;
import app.schweizerle.extension.beeper.Optics;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.RowTint;
import app.schweizerle.extension.beeper.Surfaces;
import app.schweizerle.extension.beeper.InboxHeader;
import app.schweizerle.extension.beeper.SchemeColors;

import static app.schweizerle.extension.beeper.settings.Options.*;

/** One live stage, plus small stationary cover illustrations in the look picker. */
final class PreviewView extends FrameLayout {
    private final ParticleLayer particles;
    private boolean menus;
    private float downX, downY;
    private boolean swiping;
    private int primary, base, ink, surface, secondary;
    private boolean dark;
    private final ChatStage stage;
    private static final String[] NAMES = {"Mila", "Boulderclub", "Tom"};
    private static final String[] MESSAGES = {"Kaffee am Hafen?", "Heute wieder um sieben?", "Perfekt, bis später!"};
    private static final String[] TIMES = {"18:42", "17:56", "16:02"};
    private static final int[] AVATARS = {0xfff8a783, 0xff74b6b0, 0xffafa3eb};
    private static final int[] DETAILS = {0xff335b78, 0xffffefbf, 0xffe79770};
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect bounds = new Rect();
    private final Path path = new Path();
    private AvatarBackdrop.Sample photo;
    private final boolean cover;
    private Landscape landscape;
    private final InboxHeader header = new InboxHeader();
    private Opal opal;
    private Draft draft;
    private boolean chat;
    private int first, previous;
    private long swapped;
    private static final int[] TONES = new int[3], ECHOES = new int[3];
    static {
        for (int i=0; i<TONES.length; i++) {
            TONES[i] = RowTint.harmonize(AVATARS[i], RowTint.PRIMARY_VALUE);
            ECHOES[i] = RowTint.harmonize(DETAILS[i], RowTint.SECONDARY_VALUE);
        }
    }
    PreviewView(Context context, Draft values, boolean cover) {
        super(context);
        setWillNotDraw(false);
        theme(Palette.dark);
        stage=cover ? null : new ChatStage(this);
        particles=cover ? null : new ParticleLayer(context,true);
        if (!cover) addView(particles,new LayoutParams(-1,-1));
        draft = values;
        this.cover = cover;
        text.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        if (!cover) setOnClickListener(v -> {
            previous = first;
            first = (first+1)%3;
            swapped = Landscape.motion(true) ? SystemClock.uptimeMillis() : 0;
            invalidate();
        });
        setClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Beeper's own colours if this is the theme it shows, otherwise a matching counterpart. */
    void theme(boolean night) {
        int accent = SchemeColors.primaryColor() == 0 ? 0xffa6d9fc : SchemeColors.primaryColor();
        if (SchemeColors.primaryColor() != 0 && SchemeColors.isKnown() && SchemeColors.isDark() == night) {
            primary = accent;
            base = SchemeColors.baseColor();
        } else {
            float[] hsv = new float[3];
            Color.colorToHSV(accent, hsv);
            hsv[1] = night ? Math.min(.42f, hsv[1]) : Math.max(.62f, hsv[1]);
            hsv[2] = night ? .97f : .56f;
            primary = Color.HSVToColor(hsv);
            base = RowGlass.blend(night ? 0xff10141b : 0xfffbfcfe, primary, .035f);
        }
        dark = night;
        ink = dark ? 0xfff5f8ff : 0xff19232d;
        surface = RowGlass.blend(base, primary, .12f);
        secondary = RowGlass.blend(ink, base, .2f);
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (stage!=null && chat && !menus && stage.touch(event, draft)) return true;
        if (particles!=null && particles.getVisibility()==VISIBLE) {
            particles.motion(event);
            if (!isClickable()) return true;
            if (event.getActionMasked()==MotionEvent.ACTION_DOWN) {
                downX=event.getX();
                downY=event.getY();
                swiping=false;
            } else if (!swiping && event.getActionMasked()==MotionEvent.ACTION_MOVE
                    && Math.hypot(event.getX()-downX,event.getY()-downY)
                       > android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                // In the studio only, dragging stars should not cycle the contact on release.
                MotionEvent cancel=MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.onTouchEvent(cancel);
                cancel.recycle();
                swiping=true;
            }
            if (swiping) return true;
        }
        return super.onTouchEvent(event);
    }

    void update(Draft values, boolean showChat, boolean animate, boolean showMenus) {
        menus=showMenus;
        draft = values;
        chat = showChat;
        String rows=INBOX_FINISH.get(draft);
        boolean link=LINK_FINISH.get(draft);
        String top=link ? rows : HEADER_FINISH.get(draft);
        if (!seeThrough() || Surfaces.BARS_CLEAR.equals(BAR_STYLE.get(draft))) top=InboxFinish.NONE;
        if (RowGlass.LIST_OFF.equals(LIST_STYLE.get(draft))) rows=InboxFinish.NONE;
        particles.configure(rows,top,INBOX_DETAIL.get(draft),(link ? INBOX_DETAIL : HEADER_DETAIL).get(draft),
                DENSITY.get(draft),FORCE.get(draft),base);
        particles.show(!menus && !chat && PARTICLES.get(draft));
        boolean interactive = !menus && !cover && !chat && seeThrough() && Surfaces.BARS_CONTACT.equals(BAR_STYLE.get(draft));
        setClickable(interactive);
        setImportantForAccessibility(interactive ? IMPORTANT_FOR_ACCESSIBILITY_YES : IMPORTANT_FOR_ACCESSIBILITY_NO);
        setContentDescription(interactive ? "Nächste Kontaktfarbe anzeigen" : null);
        if (animate && Landscape.motion(true)) {
            setAlpha(.58f);
            animate().alpha(1).setDuration(240).start();
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0 || getHeight() == 0) return;
        SchemeColors.sample(base);
        Optics.sample(glass() ? FINISH.get(draft) : Optics.CLEAR, DEPTH.get(draft));
        try {
            render(c);
        } finally {
            SchemeColors.sample(0);
            Optics.sample(null, 0);
        }
    }

    private void render(Canvas c) {
        c.save();
        int w = getWidth(), h = getHeight();
        String scene = chat ? CHAT_SCENE.get(draft) : LIST_BACKGROUND.get(draft);
        boolean backdrop = BACKDROP.get(draft);
        boolean visible = android.os.Build.VERSION.SDK_INT >= 33 && (chat ? backdrop : seeThrough());
        boolean motion = chat && visible && Landscape.motion(DRIFT.get(draft));
        c.drawColor(base);
        if (menus) {
            float scale=Math.min(w/350f,h/242f);
            c.translate((w-scale*350)/2,(h-scale*242)/2);
            c.scale(scale,scale);
            drawMenus(c);
            c.restore();
            return;
        }
        if (visible && Landscape.isPrint(scene)) {
            if (landscape == null) landscape = new Landscape();
            landscape.draw(c, scene, w, h, base, cover ? 1f : PRINT_OPACITY.get(draft), GRAIN.get(draft), motion);
        } else if (chat && visible) {
            if (Opal.SCENE.equals(scene)) {
                if (opal == null) opal = new Opal();
                opal.draw(c, w, h, base, PRINT_OPACITY.get(draft), motion);
            } else drawPhoto(c, w, h, motion);
        } else if (visible && Aurora.AURORA.equals(scene)) {
            bounds.set(0, 0, w, h);
            Aurora.drawPreview(c, bounds, primary);
        }
        if (cover) {
            if (!Landscape.isPrint(scene)) drawCover(c, w, h);
        } else {
            // Preserve a whole conversation even when the editor uses a compact preview.
            float scale = Math.min(w / 350f, h / 242f);
            c.translate((w - scale * 350) / 2f, (h - scale * 242) / 2f);
            c.scale(scale, scale);
            if (chat) drawChat(c);
            else drawInbox(c);
        }
        c.restore();
        if (motion && isShown() && hasWindowFocus()) postInvalidateDelayed(40);
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && chat) invalidate();
    }

    private boolean seeThrough() {
        return android.os.Build.VERSION.SDK_INT >= 33 && GLASS_BARS.get(draft);
    }

    private boolean glass() {
        return Surfaces.MATERIAL_GLASS.equals(MATERIAL.get(draft));
    }

    private void drawCover(Canvas c, int w, int h) {
        String style = LIST_STYLE.get(draft);
        c.scale(w / 100f, h / 74f);
        boolean ambient = RowGlass.LIST_AMBIENT.equals(style);
        boolean lumen = RowGlass.LIST_SHEET.equals(style);
        c.drawColor(0xff0e1520);
        if (ambient) {
            for (int i = 0; i < 3; i++) {
                float x = 20 + i * 31, y = 52 - i * 16;
                int color = i == 0 ? 0xffc15f43 : i == 1 ? 0xffec985e : 0xffffe3aa;
                p.setShader(new RadialGradient(x, y, 35, color, color & 0x00ffffff, CLAMP));
                c.drawRect(0, 0, 100, 74, p);
                p.setShader(null);
                p.setColor(color);
                c.drawCircle(x, y, 8, p);
            }
            return;
        }
        if (lumen) {
            for (int i = 0; i < 5; i++) {
                float y = 12 + i * 13;
                path.rewind();
                path.moveTo(-2, y);
                path.cubicTo(45, y + 41, 52, y - 45, 104, y - 8);
                path.lineTo(105, 80);
                path.lineTo(-2, 80);
                path.close();
                p.setShader(new LinearGradient(16, y - 7, 85, y + 10,
                        new int[]{0xff6353ab, 0xff98e8ec, 0xff164278}, null, CLAMP));
                c.drawPath(path, p);
                p.setShader(null);
            }
            return;
        }
        c.rotate(-26, 50, 37);
        for (int i = 0; i < 7; i++) {
            float y = i * 18 - 24;
            p.setShader(new LinearGradient(0, y, 0, y + 18, 0xff434954, 0xff10151e, CLAMP));
            c.drawRect(-30, y, 130, y + 18, p);
            p.setShader(null);
            p.setColor(0x66ffffff);
            c.drawLine(-30, y, 130, y, p);
        }
        if (RowGlass.LIST_OFF.equals(style)) {
            p.setColor(primary);
            c.drawRoundRect(27, 21, 73, 53, 14, 14, p);
            p.setColor(base);
            for (int x = 40; x <= 60; x += 10) c.drawCircle(x, 37, 2.5f, p);
        }
    }

    private void drawInbox(Canvas c) {
        drawBar(c);
        label(c, "Postfach", 20, 32, 18, ink, true);
        p.setColor(ink);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.7f);
        c.drawCircle(319, 24, 6, p);
        c.drawLine(323, 28, 328, 33, p);
        p.setStyle(Paint.Style.FILL);
        for (int row = 0; row < 3; row++) {
            int i = (row+first)%3;
            float y = 81 + row * 63;
            int tone = TONES[i], detail = ECHOES[i];
            float mix = PROFILE_MIX.get(draft);
            String style = LIST_STYLE.get(draft);
            if (!RowGlass.LIST_OFF.equals(style)) {
                RowGlass.drawPreviewRow(c, y - 31.5f, style, tone, detail, LIST_TINT.get(draft), mix, i == 0, base, primary,
                        INBOX_FINISH.get(draft),INBOX_DETAIL.get(draft));
            }
            portrait(c, 46, y, i);
            label(c, NAMES[i], 83, y - 3, 15, ink, i == 0);
            label(c, MESSAGES[i], 83, y + 16, 13, secondary, false);
            label(c, TIMES[i], 291, y - 6, 11, i == 0 ? primary : secondary, false);
            if (i == 0) {
                rect.set(302, y + 2, 323, y + 21);
                if (RowGlass.usesAvatar(style)) {
                    RowGlass.drawPreviewBadge(c, rect, RowGlass.blend(primary,tone,mix), primary, base);
                } else {
                    p.setColor(primary);
                    c.drawRoundRect(rect, 10, 10, p);
                }
                label(c, "2", 309, y + 16, 12, base, true);
            }
        }
    }

    private void portrait(Canvas c, float x, float y, int i) {
        avatar(c,x,y,i,p,path);
        String badge = BADGE_STYLE.get(draft);
        if (Badges.STYLE_HIDDEN.equals(badge)) return;
        p.setColor(Badges.STYLE_GLASS.equals(badge) ? Badges.ringColor() : base);
        c.drawCircle(x + 16, y + 16, 8, p);
        p.setColor(i == 0 ? 0xff46d18f : 0xff77baff);
        c.drawCircle(x + 16, y + 16, 5, p);
    }

    static void avatar(Canvas c, float x, float y, int i, Paint p, Path path) {
        c.save();
        c.translate(x, y);
        p.setColor(AVATARS[i]);
        c.drawCircle(0, 0, 22, p);
        path.rewind();
        path.addCircle(0, 0, 22, Path.Direction.CW);
        c.clipPath(path);
        if (i == 1) {
            p.setColor(0xffffefbf);
            c.drawCircle(9, -8, 6, p);
            path.rewind();
            path.moveTo(-26, 12);
            path.lineTo(-7, -13);
            path.lineTo(5, 6);
            path.lineTo(12, -3);
            path.lineTo(28, 13);
            path.lineTo(0, 36);
            path.close();
            p.setColor(0xff20404d);
            c.drawPath(path, p);
        } else {
            int hair = i == 0 ? 0xff522639 : 0xff302949;
            p.setColor(hair);
            c.drawRoundRect(-13, -16, 12, i == 0 ? 15 : 2, 12, 12, p);
            p.setColor(i == 0 ? 0xff335b78 : 0xff624684);
            c.drawCircle(0, 25, 16, p);
            p.setColor(i == 0 ? 0xffffce9e : 0xffe79770);
            c.drawRoundRect(-4, 1, 4, 13, 4, 4, p);
            c.drawOval(-9, -11, 10, 9, p);
            p.setColor(hair);
            c.drawOval(-12, -14, 6, -6, p);
            c.drawCircle(-2, -1, 1.15f, p);
            c.drawCircle(6, -1, 1.15f, p);
        }
        c.restore();
    }

    private void drawBar(Canvas c) {
        rect.set(0,0,350,49);
        if (seeThrough()) {
            if (!chat) {
                float t = swapped == 0 ? 1f : Math.min(1f,(SystemClock.uptimeMillis()-swapped)/320f);
                if (t < 1f) postInvalidateOnAnimation();
                t = 1-(1-t)*(1-t)*(1-t);
                header.draw(c,350,0,1,base,primary,BAR_STYLE.get(draft),1f,
                        RowGlass.blend(TONES[previous],TONES[first],t),
                        RowGlass.blend(TONES[(previous+1)%3],TONES[(first+1)%3],t),
                        HEADER_LIGHT.get(draft),HEADER_REACH.get(draft),
                        (LINK_FINISH.get(draft) ? INBOX_FINISH : HEADER_FINISH).get(draft),
                        (LINK_FINISH.get(draft) ? INBOX_DETAIL : HEADER_DETAIL).get(draft));
            }
        }
        else {
            p.setColor(base);
            c.drawRect(rect, p);
        }
    }

    private void drawMenus(Canvas c) {
        label(c,"Einstellungen",18,32,18,ink,true);
        p.setColor(ink);
        p.setStyle(Paint.Style.FILL);
        for (int i=0;i<3;i++) c.drawCircle(324,17+6*i,1.65f,p);
        String[] items={"Darstellung","Konten","Speicher"};
        float amount=MENU_TINT.get(draft);
        for (int i=0;i<3;i++) {
            float y=81+60*i;
            rect.set(12,y-29,338,y+29);
            if (MenuSurface.LIST.equals(TILES.get(draft))) {
                MenuSurface.listTile(c,rect,1,7,LIST_STYLE.get(draft),INBOX_FINISH.get(draft),
                        INBOX_DETAIL.get(draft),amount,base,primary);
            } else MenuSurface.render(c,rect,1,7,false,TILES.get(draft),amount,base,primary);
            label(c,items[i],69,y+5,14,ink,false);
            p.setColor(ink);
            p.setStrokeWidth(1.55f);
            p.setStyle(Paint.Style.STROKE);
            if (i==0) {
                for (int n=-1;n<=1;n++) {
                    float x=n==0 ? 44 : 37;
                    c.drawLine(31,y+n*6,x-2,y+n*6,p);
                    c.drawLine(x+2,y+n*6,49,y+n*6,p);
                    c.drawCircle(x,y+n*6,2,p);
                }
            } else if (i==1) {
                c.drawCircle(40,y-4,4,p);
                c.drawArc(32,y+2,48,y+13,180,180,false,p);
            } else {
                for (int n=-1;n<=1;n++) c.drawRoundRect(31,y+6*n-1.6f,49,y+6*n+1.6f,1,1,p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        rect.set(180,43,332,147);
        p.setColor(base);
        p.setShadowLayer(9,0,4,dark ? 0x80000000 : 0x401b2940);
        c.drawRoundRect(rect,13,13,p);
        p.clearShadowLayer();
        MenuSurface.render(c,rect,1,13,true,POPUP.get(draft),amount,base,primary);
        label(c,"Sortieren",200,80,14,ink,false);
        label(c,"Alle anzeigen",200,121,14,ink,false);
    }

    private void drawChat(Canvas c) {
        float r = 18 * CORNER_SCALE.get(draft);
        int panel = glass() ? alpha(surface, SURFACE_OPACITY.get(draft)) : surface;
        int own = glass() ? Bubbles.own(primary, base, OWN_BUBBLE_OPACITY.get(draft))
                : RowGlass.blend(primary, base, Bubbles.SOLID_OWN_DEPTH);
        String tint = BUBBLE_TINT.get(draft);
        if (!Bubbles.THEME.equals(tint)) {
            own = Bubbles.tinted(tint, dark, glass() ? OWN_BUBBLE_OPACITY.get(draft) : 1f);
        }
        drawBar(c);
        label(c, "‹", 15, 33, 25, ink, false);
        c.save();
        c.translate(51, 25);
        c.scale(.72f, .72f);
        portrait(c, 0, 0, 0);
        c.restore();
        label(c, NAMES[0], 78, 31, 16, ink, true);
        stage.date(c, draft, base, primary, RowGlass.onPaper(TONES[0], base), ink, text);
        float shift = stage.shift();
        if (shift > 0) stage.puck(c, draft, 34, 101, base, RowGlass.onPaper(TONES[0], base), ink);
        c.save();
        c.translate(shift, 0);
        message(c, 16, 81, 162, r, panel, primary, dark);
        label(c, MESSAGES[0], 30, 106, 14, ink, false);
        c.restore();
        // The same decision as in the chat: Beeper's own ink on strong colour, else what reads best.
        boolean themeInk = Bubbles.THEME.equals(tint) && (!glass() || OWN_BUBBLE_OPACITY.get(draft) >= .75f);
        boolean light = themeInk ? !dark : Bubbles.THEME.equals(tint) ? Bubbles.takesLightText(own, base) : dark;
        message(c, 157, 129, 177, r, own, own, light);
        label(c, "Bin gleich bei dir!", 172, 154, 14, light ? 0xfff5f8ff : 0xff14212d, false);
        rect.set(16, 183, 334, 227);
        if (glass()) Surfaces.previewDock(c, rect, r, base, primary);
        p.setColor(glass() ? alpha(surface, .45f * SURFACE_OPACITY.get(draft)) : panel);
        c.drawRoundRect(rect, r, r, p);
        label(c, "+", 31, 212, 21, ink, false);
        label(c, "Nachricht", 59, 210, 14, secondary, false);
        label(c, "↑", 300, 212, 21, primary, true);
    }

    private void message(Canvas c, float x, float y, float w, float radius, int color, int tint, boolean lightInk) {
        rect.set(x, y, x + w, y + 40);
        path.rewind();
        path.addRoundRect(rect, radius, radius, Path.Direction.CW);
        p.setColor(color);
        c.drawPath(path, p);
        if (glass()) Optics.illuminate(c, path, rect, radius, 1f, tint, lightInk, FINISH.get(draft), DEPTH.get(draft));
    }

    private void drawPhoto(Canvas c, float w, float h, boolean motion) {
        if (photo == null) {
            Bitmap illustration = Bitmap.createBitmap(264,264,Bitmap.Config.ARGB_8888);
            illustration.eraseColor(AVATARS[0]);
            Canvas picture = new Canvas(illustration);
            picture.scale(6,6);
            avatar(picture,22,22,0,p,path);
            photo = new AvatarBackdrop.Sample(illustration);
        }
        photo.draw(c,w,h,base,BLUR.get(draft),STRENGTH.get(draft),SATURATION.get(draft),BRIGHTNESS.get(draft),motion);
    }

    private static int alpha(int color, float a) {
        return (Math.round(255 * a) << 24) | (color & 0xffffff);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, boolean bold) {
        text.setTextSize(size);
        text.setColor(color);
        text.setFakeBoldText(bold);
        c.drawText(s, x, y, text);
    }
}
