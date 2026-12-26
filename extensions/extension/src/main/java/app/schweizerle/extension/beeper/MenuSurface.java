package app.schweizerle.extension.beeper;

import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import static app.schweizerle.extension.beeper.RowGlass.alpha;
import static app.schweizerle.extension.beeper.RowGlass.blend;

/** Only the two native containers tagged by the preference and dropdown hooks. */
public final class MenuSurface {
    public static final String LIST = "list", ORIGINAL = "original", SILK = "silk", CARDS = "cards",
            OPAL = "opal", ASTRAL = "astral";
    private static final int FAMILY = 0xF, TILE = 2, POPUP = 3;
    private static final Paint BRUSH = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private static final RectF BOX = new RectF();
    private static String tileStyle, popupStyle;
    private static float tint, detail;
    private static String list, finish;

    private MenuSurface() {}

    static void reset() { tileStyle = popupStyle = null; }

    private static void load() {
        if (tileStyle != null) return;
        SharedPreferences p = PatchSettings.preferences();
        if (p == null) return;
        list = p.getString(PatchSettings.KEY_LIST_STYLE,PatchSettings.DEFAULT_LIST_STYLE);
        finish = p.getString(PatchSettings.KEY_INBOX_FINISH,InboxFinish.NONE);
        detail = p.getFloat(PatchSettings.KEY_INBOX_DETAIL,PatchSettings.DEFAULT_DETAIL);
        tileStyle = p.getString(PatchSettings.KEY_TILES,LIST);
        popupStyle = p.getString(PatchSettings.KEY_POPUP,OPAL);
        tint = p.getFloat(PatchSettings.KEY_MENU_TINT,PatchSettings.DEFAULT_MENU_TINT);
    }

    public static long tile(long original) {
        load();
        return tileStyle == null || ORIGINAL.equals(tileStyle) ? original : SchemeColors.fromArgb(RowGlass.tag(FAMILY) | TILE);
    }

    public static long cover(long original) {
        load();
        return popupStyle == null || ORIGINAL.equals(popupStyle) ? original : 0L;
    }

    public static long popup(long original) {
        load();
        return popupStyle == null || ORIGINAL.equals(popupStyle) ? original : SchemeColors.fromArgb(RowGlass.tag(FAMILY) | POPUP);
    }

    static boolean draw(Canvas c, Path shape, float l, float t, float r, float b, float radius, Paint paint) {
        int tag = RowGlass.tagged(paint, FAMILY);
        if (tag != TILE && tag != POPUP) return false;
        if (shape != null) shape.computeBounds(BOX,true);
        else BOX.set(l,t,r,b);
        if (BOX.isEmpty()) return true;
        load();
        c.save();
        if (shape != null) c.clipPath(shape);
        float dp = Resources.getSystem().getDisplayMetrics().density;
        if (tag==TILE && LIST.equals(tileStyle)) {
            listTile(c,BOX,dp,radius,list,finish,detail,tint,SchemeColors.baseColor(),SchemeColors.primaryColor());
            c.restore();
            return true;
        }
        render(c,BOX,dp,radius,
                tag == POPUP,tag == POPUP ? popupStyle : tileStyle,tint,
                SchemeColors.baseColor(),SchemeColors.primaryColor());
        c.restore();
        return true;
    }

    /** Mirror the selected row treatment at the native icon position. No contact data in Settings. */
    public static void listTile(Canvas c, RectF box, float dp, float radius, String style, String material,
                                float strength, float amount, int base, int accent) {
        if (RowGlass.LIST_OFF.equals(style) || box.width()<180*dp || box.height()<44*dp) {
            render(c,box,dp,radius,false,ORIGINAL,amount,base,accent);
            return;
        }
        c.save();
        c.translate(box.left,box.top);
        float w=box.width(), h=box.height();
        if (radius>0) {
            Path outline=new Path();
            outline.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
            c.clipPath(outline);
        }
        if (Resources.getSystem().getConfiguration().getLayoutDirection()==1) c.scale(-1,1,w*.5f,h*.5f);
        boolean dark=Color.luminance(base)<.42;
        int ground=blend(base,dark ? Color.WHITE : Color.BLACK,.034f);
        BRUSH.setShader(null);
        BRUSH.setStyle(Paint.Style.FILL);
        BRUSH.setColor(ground);
        c.drawRect(0,0,w,h,BRUSH);
        int echo=blend(accent,dark ? 0xffa0caff : 0xff405697,.46f);
        new InboxSurface(style,accent,echo,amount*.69f,1,true,w,h,dp,ground,accent,material,strength,true)
                .draw(c,0,0);
        c.restore();
    }

    /** Preview uses the same paint in logical dp. Compose retains its own shape and ripple. */
    public static void render(Canvas c, RectF box, float dp, float radius, boolean popup,
                              String style, float amount, int base, int accent) {
        c.save();
        c.translate(box.left,box.top);
        c.scale(dp,dp);
        float w=box.width()/dp, h=box.height()/dp;
        float rad=radius/dp;
        Paint p=BRUSH;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        boolean dark=Color.luminance(base)<.42;
        int ink=dark ? Color.WHITE : Color.BLACK;
        int stone=blend(base,ink,dark ? .052f : .042f);
        if (ORIGINAL.equals(style)) {
            p.setColor(stone);
            c.drawRoundRect(0,0,w,h,rad,rad,p);
            p.setShader(new LinearGradient(0,0,0,h*.54f,0x14ffffff,0x00ffffff,Shader.TileMode.CLAMP));
            c.drawRoundRect(0,0,w,h,rad,rad,p);
        } else if (!popup) {
            boolean cards=CARDS.equals(style);
            float inset=cards ? 2 : 0;
            float corner=cards ? Math.min(h*.38f,18) : rad;
            int wash=blend(stone,accent,amount*(cards ? .25f : .12f));
            p.setColor(Color.WHITE);
            p.setShader(new LinearGradient(0,0,w*.85f,h*.24f,
                    new int[]{wash,blend(stone,accent,.024f*amount),stone},
                    new float[]{0,.44f,1},Shader.TileMode.CLAMP));
            c.drawRoundRect(inset,inset,w-inset,h-inset,corner,corner,p);
            p.setShader(null);
            if (cards) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(.75f);
                p.setColor(alpha(accent,.24f*amount));
                c.drawRoundRect(2.5f,2.5f,w-2.5f,h-2.5f,corner,corner,p);
            }
            // Native settings icons are centred 28dp from the start in a single-line row.
            if (h >= 46 && h <= 64 && w > 210) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(accent,(cards ? .22f : .115f)*amount));
                float x=Resources.getSystem().getConfiguration().getLayoutDirection()==1 ? w-28 : 28;
                c.drawRoundRect(x-17,h/2-17,x+17,h/2+17,cards ? 11 : 17,cards ? 11 : 17,p);
            }
        } else {
            // Opaque all the way to the native clip, even above a very bright chat.
            boolean stars=ASTRAL.equals(style);
            int blue=dark ? 0xff8277fc : 0xff766bd4;
            int rim=stars ? (dark ? 0xfffcd590 : 0xff884919) : (dark ? 0xff6ce2dc : 0xff006982);
            p.setColor(Color.WHITE);
            p.setShader(new LinearGradient(0,0,w,h,new int[]{blend(stone,stars ? blue : accent,.27f*amount),
                    stone,blend(stone,rim,.14f*amount)},new float[]{0,.6f,1},Shader.TileMode.CLAMP));
            c.drawRoundRect(0,0,w,h,rad,rad,p);
            p.setShader(null);
            p.setColor(alpha(rim,.78f*amount));
            if (stars) {
                for (int i=0;i<18;i++) {
                    float x=12+(w-24)*((i*37)%101)/101f;
                    float y=4+(i*17)%7;
                    if ((i&1)==0) y=h-y;
                    if (i%5==1) {
                        c.drawOval(x-.65f,y-2.7f,x+.65f,y+2.7f,p);
                        c.drawOval(x-2,y-.5f,x+2,y+.5f,p);
                    } else c.drawCircle(x,y,.44f+(i%3)*.22f,p);
                }
            } else {
                p.setShader(new LinearGradient(0,0,w,0,alpha(accent,.92f*amount),alpha(rim,.62f*amount),Shader.TileMode.CLAMP));
                p.setAlpha(255);
                c.drawRoundRect(w*.12f,1,w*.88f,2.2f,1,1,p);
            }
        }
        p.setShader(null);
        c.restore();
    }
}
