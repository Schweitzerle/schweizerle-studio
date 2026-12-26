package app.schweizerle.extension.beeper;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import static app.schweizerle.extension.beeper.RowGlass.*;

/** Gradients in local row coordinates. All paints and matrices are built off the draw path. */
final class InboxSurface {
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;
    private Paint face, rim, pool, reflection, rule;
    private Paint rail, glint;
    private Path wave, crest, undertow, thread, filament, spark;
    private Paint glow, threadInk, filamentInk, sparkInk, medallion;
    private Paint caustic, shade;
    private RectF lens, strip;
    private final RectF rect;
    private final InboxFinish decoration;
    private final float radius, width, height, dp;

    private static Paint brush(Shader shader) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(shader);
        return p;
    }

    private static Paint wash(float x, float y, float rx, float ry, int color, float level) {
        RadialGradient light = new RadialGradient(0, 0, 1, new int[]{
                alpha(color, level), alpha(color, level * .54f), alpha(color, level * .13f), alpha(color, 0)},
                new float[]{0, .34f, .71f, 1}, CLAMP);
        Matrix matrix = new Matrix();
        matrix.setScale(rx, ry);
        matrix.postTranslate(x, y);
        light.setLocalMatrix(matrix);
        return brush(light);
    }

    private static Paint gradient(float x1, float y1, float x2, float y2, int... stops) {
        return brush(new LinearGradient(x1, y1, x2, y2, stops, null, CLAMP));
    }

    InboxSurface(String style, int tone, int second, float strength, float mix, boolean unread,
                 float width, float height, float dp, int base, int accent, String finish, float detail) {
        this(style,tone,second,strength,mix,unread,width,height,dp,base,accent,finish,detail,false);
    }

    InboxSurface(String style, int tone, int second, float strength, float mix, boolean unread,
                 float width, float height, float dp, int base, int accent, String finish, float detail,
                 boolean preference) {
        this.width = width;
        this.height = height;
        this.dp = dp;
        boolean silk = LIST_SILK.equals(style);
        boolean focus = LIST_FOCUS.equals(style);
        boolean ambient = LIST_AMBIENT.equals(style);
        boolean sheet = LIST_SHEET.equals(style);
        boolean dark = Color.luminance(base) < .42f;
        int ink = dark ? Color.WHITE : 0xff152335;
        int hue = accent == 0 ? ink : accent;
        int local = tone == 0 ? hue : blend(hue,tone,mix);
        int echo = second == 0 ? hue : blend(hue,second,mix);
        decoration = preference || InboxFinish.NONE.equals(finish) || detail <= 0 ? null
                : new InboxFinish(finish,detail,width,height,dp,base,local,echo);
        int soft = blend(local,ink,.38f);
        int pearl = blend(echo,ink,.26f);
        float level = .15f + .85f * strength;
        float x = Math.min((preference ? 28 : 46) * dp, width * .25f);
        float y = height * .5f;
        boolean card = silk || focus && unread;
        float gutter = card ? 9 * dp : 0;
        float gap = Math.min(3 * dp, height * .08f);
        rect = new RectF(gutter, card ? gap : 0, width - gutter, card ? height - gap : height);
        radius = silk ? Math.min(20 * dp, rect.height() * .34f) : card ? 10*dp : 0;
        float a = level * (unread ? 1f : .78f);
        if (LIST_WAVE.equals(style)) {
            // The two folds meet under the message. Vary their lift with the portrait.
            float bend = .11f*(Color.red(local)-Color.blue(local))/255f;
            crest = new Path();
            crest.moveTo(0, (.76f+bend)*height);
            crest.cubicTo(.17f*width,1.18f*height,.30f*width,.78f*height,.60f*width,.83f*height);
            crest.cubicTo(.81f*width,.86f*height,.90f*width,(1.02f-bend)*height,width,.57f*height);
            wave = new Path(crest);
            wave.lineTo(width,0);
            wave.lineTo(0,0);
            wave.close();
            face = gradient(0,0,0,height,alpha(local,0),alpha(local,.035f*a),alpha(local,.11f*a),
                    alpha(local,.27f*a),alpha(echo,.55f*a));
            rim = edge(gradient(0,0,width,0,alpha(local,.65f*a),alpha(soft,.58f*a),
                    alpha(soft,.09f*a),alpha(echo,.18f*a),alpha(pearl,.70f*a)),.88f*dp);
            undertow = new Path();
            undertow.moveTo(0, (.48f-bend)*height);
            undertow.cubicTo(.18f*width,1.17f*height,.26f*width,.89f*height,.55f*width,.81f*height);
            undertow.cubicTo(.85f*width,.71f*height,.88f*width,.28f*height,width,.25f*height);
            undertow.lineTo(width,0);
            undertow.lineTo(0,0);
            undertow.close();
            caustic = gradient(0,0,0,height,alpha(echo,0),alpha(echo,.015f*a),
                    alpha(echo,.10f*a),alpha(pearl,.29f*a));
            // Keep the text column quiet while letting colour gather at the two ends.
            shade = wash(width*.46f,height*.58f,width*.48f,height*.42f,base,.43f*a);
            pool = wash(x,y,width*.54f,y,local,.56f*a);
            reflection = wash(width*.91f,y,width*.42f,y,echo,.36f*a);
        } else if (LIST_TRACK.equals(style) || LIST_LENS.equals(style)) {
            boolean track = LIST_TRACK.equals(style);
            float r = Math.min((preference ? 17 : 28)*dp, y-2*dp);
            lens = new RectF(x-r,y-r,x+r,y+r);
            if (track) {
                // Both ribbons cross the seam at x with a common tangent on successive rows.
                float bend = Math.min(r*.78f,height*.31f);
                thread = ribbon(x,bend,height);
                filament = ribbon(x,-bend*.52f,height);
                boolean astral = InboxFinish.ASTRAL.equals(finish);
                int seam = astral ? blend(hue,dark ? 0xffffce81 : 0xff92532a,.72f*detail) : hue;
                threadInk = edge(gradient(0,0,0,height,alpha(seam,.72f*level),alpha(soft,.94f*a),
                        alpha(local,.48f*a),alpha(pearl,.88f*a),alpha(seam,.72f*level)),1.28f*dp);
                filamentInk = edge(gradient(0,0,0,height,alpha(seam,.36f*level),alpha(echo,.69f*a),
                        alpha(soft,.69f*a),alpha(seam,.36f*level)),.72f*dp);
                glow = edge(gradient(0,0,0,height,alpha(seam,.11f*level),alpha(local,.18f*a),
                        alpha(seam,.11f*level)),4.6f*dp);
                if (astral && detail>0) {
                    float sx=x-bend*.42f, sy=height*.92f, size=2.7f*dp;
                    spark = new Path();
                    spark.moveTo(sx,sy-size);
                    spark.quadTo(sx,sy,sx+size*.74f,sy);
                    spark.quadTo(sx,sy,sx,sy+size);
                    spark.quadTo(sx,sy,sx-size*.74f,sy);
                    spark.quadTo(sx,sy,sx,sy-size);
                    sparkInk = new Paint(Paint.ANTI_ALIAS_FLAG);
                    sparkInk.setColor(alpha(seam,detail));
                }
                if (preference) {
                    medallion = new Paint(Paint.ANTI_ALIAS_FLAG);
                    medallion.setColor(blend(base,local,.16f*level));
                }
                pool = wash(x,y,136*dp,y,local,.53f*a);
                glint = edge(gradient(x-r,0,x+r,height,alpha(local,.84f*a),alpha(soft,.13f*a),
                        alpha(pearl,.85f*a)),1.25f*dp);
            } else {
                // Inset lozenge with a convex front, a coloured meniscus and a recessed lower lip.
                rect.set(9*dp, gap, width-9*dp, height-gap);
                face = gradient(0,gap,0,height-gap,alpha(ink,.195f*a),alpha(ink,.093f*a),
                        alpha(hue,.045f*a),alpha(base,.36f*a));
                rim = edge(gradient(0,0,width,height,alpha(soft,.57f*a),alpha(ink,.15f*a),
                        alpha(pearl,.45f*a)),.78f*dp);
                pool = wash(x,y,width*.52f,height*.74f,local,.52f*a);
                reflection = wash(width*.82f,gap,width*.48f,height*.86f,echo,.42f*a);
                glint = edge(gradient(x-r,0,x+r,height,alpha(ink,.97f*a),alpha(local,.38f*a),
                        alpha(ink,.07f*a),alpha(pearl,.96f*a)),2.35f*dp);
            }
        } else if (silk) {
            face = gradient(gutter, 0, width * .92f, height,
                    alpha(local,.41f*a), alpha(soft,.16f*a), alpha(ink,.064f*a), alpha(echo,.32f*a));
            rim = edge(gradient(gutter,0,width-gutter,height,
                    alpha(soft,.53f*a),alpha(ink,.12f*a),alpha(ink,.026f*a),alpha(pearl,.44f*a)),.72f*dp);
            reflection = wash(width*.29f,gap,width*.48f,height*.42f,ink,.126f*a);
            pool = wash(x,y,width*.40f,height*.73f,local,.32f*a);
        } else if (focus && unread) {
            face = gradient(0,0,width,0,alpha(local,.36f*level),alpha(local,.13f*level),alpha(hue,.03f*level));
            rail = gradient(0,0,0,height,alpha(local,.28f),alpha(soft,level),alpha(local,.35f));
            strip = new RectF(gutter,y*.52f,gutter+3.3f*dp,y*1.48f);
            pool = wash(x,y,width*.54f,y,local,.36f*level);
        } else if (focus) {
            pool = wash(x,y,96*dp,y,local,.29f*level);
        } else if (sheet) {
            // End both washes at zero alpha. The old uniform fill cut across the first row.
            face = gradient(0,0,0,height,alpha(local,0),alpha(ink,.062f*level),alpha(echo,0));
            pool = wash(x,y,width*.64f,y,local,.39f*a);
            reflection = wash(width*.87f,y,width*.48f,y,echo,.27f*a);
        } else if (ambient) {
            pool = wash(x,y,width*.77f,y,local,.63f*a);
            reflection = wash(width*.84f,y,width*.56f,y,echo,.41f*a);
        }
        if (sheet || LIST_PLAIN.equals(style)) {
            float opacity = (sheet ? .22f : .48f)*level;
            rule = gradient(67*dp,0,Math.max(68*dp,width-9*dp),0,alpha(soft,opacity),
                    alpha(local,opacity*.85f),alpha(echo,opacity*.65f),alpha(echo,0));
        }
    }

    private static Path ribbon(float x,float bend,float h) {
        Path path=new Path();
        path.moveTo(x,0);
        path.cubicTo(x+bend,h*.16f,x+bend,h*.34f,x,h*.5f);
        path.cubicTo(x-bend,h*.66f,x-bend,h*.84f,x,h);
        return path;
    }

    private static Paint edge(Paint paint, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(width,1f));
        return paint;
    }

    void draw(Canvas c, float left, float top) {
        c.save();
        c.translate(left, top);
        float r = lens != null && face != null ? rect.height()*.5f : radius;
        if (wave != null) c.drawPath(wave,face);
        else if (face != null) c.drawRoundRect(rect,r,r,face);
        if (pool != null) c.drawRoundRect(rect,r,r,pool);
        if (reflection != null) c.drawRoundRect(rect,r,r,reflection);
        if (undertow != null) c.drawPath(undertow,caustic);
        if (shade != null) c.drawRect(rect,shade);
        if (crest != null) c.drawPath(crest,rim);
        else if (rim != null) c.drawRoundRect(rect,r,r,rim);
        if (rail != null) c.drawRoundRect(strip, lens == null ? 2*dp : 0, lens == null ? 2*dp : 0, rail);
        if (thread != null) {
            c.drawPath(thread,glow);
            c.drawPath(filament,filamentInk);
            c.drawPath(thread,threadInk);
            if (spark!=null) c.drawPath(spark,sparkInk);
            if (medallion!=null) c.drawOval(lens,medallion);
        }
        if (glint != null) c.drawOval(lens,glint);
        if (decoration != null) decoration.draw(c,r);
        if (rule != null) c.drawRect(67*dp,height-Math.max(1f,.65f*dp),width-9*dp,height,rule);
        c.restore();
    }

    /** Header and composer use the same pigment as the rows, with a much longer falloff. */
    static void header(Canvas c, RectF b, float inset, float dp, int base, int accent, String mode) {
        float w = b.width(), h = b.height();
        if (w <= 0 || h <= 0) return;
        c.save();
        c.translate(b.left, b.top);
        int hue = accent == 0 ? base : accent;
        int soft = blend(hue, base, .35f);
        if (Surfaces.BARS_FLOATING.equals(mode)) {
            float margin = 10*dp;
            float y = inset + 2*dp;
            float r = Math.min(19*dp, (h-y)*.37f);
            c.drawRoundRect(margin,y,w-margin,h,r,r,gradient(0,y,w,h,
                    alpha(blend(base,hue,.15f),.94f),alpha(base,.84f),alpha(blend(base,hue,.08f),.9f)));
            Paint edge = gradient(margin,y,w-margin,h,alpha(hue,.32f),alpha(hue,.04f),alpha(hue,.13f));
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(dp*.65f);
            c.drawRoundRect(margin,y,w-margin,h,r,r,edge);
        } else {
            boolean solid = Surfaces.BARS_SOLID.equals(mode);
            int top = blend(base,hue,solid ? .035f : .105f);
            c.drawRect(0,0,w,h,solid ? gradient(0,0,0,h,top,base)
                    : gradient(0,0,0,h,alpha(top,.97f), alpha(top,.85f),
                    alpha(top,.64f), alpha(top,.26f),alpha(top,0)));
            c.drawRect(0,0,w,h,wash(w*.16f,inset*.6f,w*.82f,h-inset*.6f,soft,solid ? .06f : .15f));
            if (solid) c.drawRect(0,h-Math.max(1,.55f*dp),w,h,gradient(0,0,w,0,
                    alpha(hue,0),alpha(hue,.13f),alpha(hue,0)));
        }
        c.restore();
    }

    static void dock(Canvas c, RectF b, float r, float dp, int base, int accent) {
        int hue = accent == 0 ? base : accent;
        Paint fill = gradient(b.left,b.top,b.right,b.bottom,
                alpha(blend(base,hue,.18f),.92f),alpha(base,.79f),alpha(blend(base,hue,.12f),.9f));
        c.drawRoundRect(b,r,r,fill);
        Paint edge = gradient(b.left,b.top,b.right,b.bottom,
                alpha(hue,.48f),alpha(hue,.06f),alpha(hue,.12f),alpha(hue,.35f));
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp*.74f);
        c.drawRoundRect(b,r,r,edge);
    }
}
