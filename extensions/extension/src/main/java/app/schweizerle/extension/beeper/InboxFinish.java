package app.schweizerle.extension.beeper;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

import java.util.Random;

import static app.schweizerle.extension.beeper.RowGlass.alpha;
import static app.schweizerle.extension.beeper.RowGlass.blend;

/** Decorations live behind native content. All dimensions below are in dp. */
public final class InboxFinish {
    public static final String NONE = "none", PHOTO = "photo", PAPER = "paper",
            FELT = "felt", NEON = "neon", ASTRAL = "astral", SAKURA = "sakura", REEF = "reef";

    public static boolean animated(String kind) {
        return ASTRAL.equals(kind) || SAKURA.equals(kind) || REEF.equals(kind);
    }
    private static Bitmap fibres, pulp;
    private static final Shader.TileMode CLAMP = Shader.TileMode.CLAMP;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path path = new Path();
    private final String kind;
    private final float w, h, dp, amount, angle;
    private final int gold, color, echo, ink, base;
    private final boolean dark;
    private final Shader grain, sheet;
    private final float[] stars = new float[42];

    InboxFinish(String kind, float amount, float width, float height, float dp, int base, int tone, int other) {
        this.kind = kind;
        this.amount = amount;
        this.dp = dp;
        this.w = width/dp;
        this.h = height/dp;
        this.base = base;
        dark = Color.luminance(base) < .42;
        ink = dark ? 0xfffdf5ec : 0xff262433;
        gold = dark ? 0xffffce81 : 0xff895022;
        color = tone;
        echo = other;
        Random r = new Random(tone ^ (other * 31));
        angle = (r.nextBoolean() ? 1 : -1)*(2.2f + 3*r.nextFloat());
        for (int i=0; i<stars.length; i++) stars[i] = r.nextFloat();
        boolean felt = FELT.equals(kind);
        if (felt || PAPER.equals(kind) || PHOTO.equals(kind)) {
            BitmapShader tile = new BitmapShader(texture(felt),Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
            Matrix scale = new Matrix();
            scale.setScale(.45f,.45f);
            scale.postTranslate(stars[0]*80,stars[1]*80);
            tile.setLocalMatrix(scale);
            grain = tile;
        } else grain = null;
        int shade = felt ? blend(color,ink,.12f) : gold;
        sheet = new LinearGradient(0,0,w,h,new int[]{alpha(shade,.29f*amount),
                alpha(shade,.075f*amount),alpha(base,.10f*amount),alpha(shade,.19f*amount)},null,CLAMP);
    }

    /** A pair of small repeatable textures, independent of how many contacts are visible. */
    private static Bitmap texture(boolean felt) {
        Bitmap cached = felt ? fibres : pulp;
        if (cached != null) return cached;
        int n = 192;
        Bitmap tile = Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tile);
        Random random = new Random(felt ? 912 : 1580);
        Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i=0; i<(felt ? 13600 : 9400); i++) {
            float x = random.nextFloat()*n, y = random.nextFloat()*n;
            double a = random.nextFloat()*Math.PI*2;
            float length = felt ? 2+random.nextFloat()*9 : random.nextFloat()*2.5f;
            float dx = (float)Math.cos(a)*length, dy = (float)Math.sin(a)*length;
            brush.setColor(alpha(random.nextBoolean() ? 0xfffff2da : 0xff190e0c,random.nextFloat()*.33f));
            brush.setStrokeWidth(.48f+random.nextFloat());
            c.drawLine(x,y,x+dx,y+dy,brush);
            if (x+dx < 0 || x+dx >= n) {
                float shift = x+dx < 0 ? n : -n;
                c.drawLine(x+shift,y,x+dx+shift,y+dy,brush);
            }
            if (y+dy < 0 || y+dy >= n) {
                float shift = y+dy < 0 ? n : -n;
                c.drawLine(x,y+shift,x+dx,y+dy+shift,brush);
            }
        }
        if (felt) fibres = tile; else pulp = tile;
        return tile;
    }

    private Paint fill(int color, float a) {
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(color,a*amount));
        return p;
    }

    private Paint stroke(int color, float a, float width) {
        fill(color,a);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        return p;
    }

    private Paint texture(float a) {
        fill(0xffffffff,a);
        p.setShader(grain);
        return p;
    }

    private void star(Canvas c, float x, float y, float s, float a) {
        path.rewind();
        path.moveTo(x,y-s);
        path.quadTo(x+.09f*s,y-.12f*s,x+s*.74f,y);
        path.quadTo(x+.10f*s,y+.12f*s,x,y+s);
        path.quadTo(x-.10f*s,y+.12f*s,x-s*.74f,y);
        path.quadTo(x-.09f*s,y-.12f*s,x,y-s);
        c.drawPath(path,fill(gold,a));
    }

    private void stitch(Canvas c, float left, float y, float right) {
        for (float x=left; x<right-4; x+=7) {
            c.drawLine(x,y+.8f,x+4,y+.8f,stroke(0xff000000,.52f,1.3f));
            c.drawLine(x,y,x+4,y,stroke(ink,.52f,1));
        }
    }

    private void tape(Canvas c, float x, float y, float length) {
        c.save();
        c.rotate(-angle*1.6f,x,y);
        c.drawRect(x-length/2,y-3,x+length/2,y+3,fill(0xffe6c58e,.76f));
        c.drawRect(x-length/2,y-3,x+length/2,y+3,texture(.82f));
        c.drawLine(x-length/2,y-3,x+length/2,y-3,stroke(0xfffff4d0,.58f,.65f));
        c.restore();
    }

    private void paper(Canvas c, float x, float y) {
        path.rewind();
        path.moveTo(6,5);
        for (int i=0; i<40; i++) path.lineTo(7+(w-14)*i/39f,2+stars[i]*3);
        for (int i=0; i<40; i++) path.lineTo(w-7-(w-14)*i/39f,h-2-stars[39-i]*3);
        path.close();
        fill(ink,1).setShader(sheet);
        p.setAlpha(255);
        c.drawPath(path,p);
        c.drawPath(path,texture(.72f));
        c.drawPath(path,stroke(gold,.27f,.7f));
        // Light/dark pairs along a broken crease in the paper.
        path.rewind();
        path.moveTo(w*.68f,5);
        path.lineTo(w*.70f,h*.39f);
        path.lineTo(w*.79f,h-5);
        c.drawPath(path,stroke(0xff28120c,.25f,1.5f));
        c.save();
        c.translate(1,0);
        c.drawPath(path,stroke(0xffffedc5,.13f,.8f));
        c.restore();
        tape(c,x+3,6,36);
    }

    private void photo(Canvas c, float x, float y) {
        c.save();
        c.rotate(angle,x,y);
        float r = Math.min(28,y-5);
        c.drawRoundRect(x-r-1,y-r+1,x+r+1,y+r+5,2,2,fill(0xff000000,.62f));
        c.drawRoundRect(x-r,y-r-1,x+r,y+r+3,1.4f,1.4f,fill(0xffffe8be,1));
        c.drawRect(x-r,y-r-1,x+r,y+r+3,texture(1));
        c.drawRect(x-r+3,y-r+2,x+r-3,y+r-4,fill(blend(color,0xff261d1e,.65f),1));
        tape(c,x-4,y-r+1,26);
        c.restore();
    }

    private void circuit(Canvas c, float y, float right) {
        int cyan = dark ? 0xff49ffe4 : 0xff006673;
        int pink = dark ? 0xffff529e : 0xffad1850;
        path.rewind();
        path.moveTo(10,y+6);
        path.lineTo(10,y-4);
        path.lineTo(18,y-12);
        path.lineTo(18,y-21);
        path.lineTo(27,y-30);
        path.lineTo(46,y-30);
        c.drawPath(path,stroke(cyan,.15f,4));
        c.drawPath(path,stroke(cyan,.94f,1.1f));
        path.rewind();
        path.moveTo(right-5,h-25);
        path.lineTo(right-5,h-15);
        path.lineTo(right-14,h-6);
        path.lineTo(right-45,h-6);
        c.drawPath(path,stroke(pink,.24f,4));
        c.drawPath(path,stroke(pink,.92f,1.1f));
        for (int i=0;i<5;i++) {
            float x = right-69+i*4;
            c.drawLine(x,h-4,x+2,h-8,stroke(cyan,.72f-i*.09f,1.6f));
        }
    }

    private void blossom(Canvas c,float x,float y,float size) {
        int pink=dark ? 0xffffb0cb : 0xffb03e65;
        c.save();
        c.translate(x,y);
        c.scale(size,size);
        c.rotate(angle*5);
        path.rewind();
        path.moveTo(0,0);
        path.cubicTo(-.7f,-.5f,-.32f,-1.28f,0,-.8f);
        path.cubicTo(.32f,-1.28f,.7f,-.5f,0,0);
        for (int n=0;n<5;n++) {
            c.drawPath(path,fill(blend(pink,ink,n*.08f),.97f));
            c.rotate(72);
        }
        c.drawCircle(0,0,.2f,fill(gold,1));
        c.restore();
    }

    private void branch(Canvas c,float x,float y,float scale) {
        c.save();
        c.translate(x,y);
        c.scale(scale,scale);
        path.rewind();
        path.moveTo(0,0);
        path.cubicTo(16,-3,26,-28,53,-21);
        path.moveTo(25,-14);
        path.quadTo(39,-13,46,-7);
        c.drawPath(path,stroke(gold,.8f,1.3f));
        blossom(c,17,-8,5);
        blossom(c,36,-21,8);
        blossom(c,45,-8,6);
        blossom(c,53,-21,4);
        c.restore();
    }

    private void surf(Canvas c,float x,float y,float length) {
        int teal=dark ? 0xff5dffe4 : 0xff007578;
        for (int i=0;i<3;i++) {
            path.rewind();
            path.moveTo(x,y+i*2);
            path.cubicTo(x+.34f*length,y-17+i*3,x+.56f*length,y+12,x+length,y-8+i*3);
            c.drawPath(path,stroke(blend(teal,echo,.25f*i),.8f-.18f*i,1.1f));
        }
        for (int i=0;i<6;i++) {
            float bx=x+length*(.15f+.72f*stars[i]), by=y-8-stars[i+7]*10, r=1+stars[i+18]*2.7f;
            c.drawCircle(bx,by,r,stroke(teal,.84f,.7f));
            c.drawCircle(bx-r*.36f,by-r*.34f,.7f,fill(ink,.98f));
        }
    }

    void draw(Canvas c, float radius) {
        if (amount <= 0 || h < 42) return;
        c.save();
        c.scale(dp,dp);
        float x = Math.min(46,w*.25f), y = h*.5f;
        if (SAKURA.equals(kind)) {
            branch(c,9,h-7,.54f);
            blossom(c,x+18,y-18,6);
            blossom(c,x+25,y-10,3.8f);
        } else if (REEF.equals(kind)) {
            surf(c,8,h-8,68);
            c.drawArc(x-29,y-29,x+29,y+29,176,112,false,stroke(dark ? 0xff70ecdf : 0xff008182,.72f,.9f));
        } else if (PHOTO.equals(kind)) photo(c,x,y);
        else if (PAPER.equals(kind)) paper(c,x,y);
        else if (FELT.equals(kind)) {
            float r = radius > 0 ? radius/dp : 14;
            fill(ink,1).setShader(sheet);
            p.setAlpha(255);
            c.drawRoundRect(7,3,w-7,h-3,r,r,p);
            c.drawRoundRect(7,3,w-7,h-3,r,r,texture(.37f));
            stitch(c,77,h-7,w-22);
            c.drawCircle(x,y,Math.min(y-5,26),stroke(ink,.35f,1.4f));
        } else if (NEON.equals(kind)) circuit(c,y,w-6);
        else if (ASTRAL.equals(kind)) {
            c.save();
            c.rotate(angle*5,x,y);
            c.drawOval(x-34,y-19,x+34,y+19,stroke(gold,.67f,.8f));
            c.drawCircle(x,y,Math.min(27,y-4),stroke(gold,.65f,.7f));
            c.restore();
            star(c,x+22,y-17,5,.95f);
            star(c,x-28,y+9,3,.84f);
            for (int i=0;i<12;i++)
                c.drawCircle(78+stars[i]*(w-112),h-4-stars[i+14]*5,stars[i+28]*.78f+.28f,fill(gold,.59f));
        }
        c.restore();
    }

    void header(Canvas c, float inset) {
        if (amount <= 0) return;
        c.save();
        c.scale(dp,dp);
        float y = (inset/dp+h)*.5f;
        if (SAKURA.equals(kind)) {
            branch(c,w*.48f,y+14,1.35f);
            blossom(c,w*.72f,y-11,4);
            blossom(c,w*.43f,y+6,3);
        } else if (REEF.equals(kind)) {
            surf(c,w*.39f,y+10,w*.36f);
        } else if (ASTRAL.equals(kind)) {
            float x=w*.64f;
            path.rewind();
            path.moveTo(x+7,y-14);
            path.cubicTo(x-15,y-16,x-16,y+14,x+7,y+13);
            path.cubicTo(x-5,y+7,x-5,y-7,x+7,y-14);
            c.drawPath(path,fill(gold,.9f));
            c.save();
            c.rotate(-15,x,y);
            c.drawOval(x-43,y-8,x+43,y+8,stroke(gold,.64f,.65f));
            c.restore();
            for (int i=0;i<18;i++) {
                float sx = w*(.31f+.5f*stars[i]), sy = y+40*stars[i+18]-20;
                if (i%5==0) star(c,sx,sy,3+stars[i+9]*2,.85f);
                else c.drawCircle(sx,sy,.9f,fill(gold,.82f));
            }
        } else if (NEON.equals(kind)) {
            float horizon = h-4;
            c.drawCircle(.64f*w,horizon-12,13,fill(0xfffc3d9d,.49f));
            for (int i=0;i<21;i++) {
                float x=w*.35f+i*w*.021f, length=5+stars[i]*18;
                float top=horizon-length;
                c.drawRect(x,top,x+w*.021f,horizon,fill(0xff100c31,.88f));
                int neon = i%3==0 ? 0xffff3e90 : 0xff48f7ff;
                c.drawLine(x,top,x+w*.016f,top,stroke(neon,.92f,.9f));
                for (int n=0; n<4 && top+4+n*3<horizon; n++) {
                    if (stars[i+n]>.32f) c.drawLine(x+1.6f,top+3+n*3,x+4,top+3+n*3,stroke(neon,.7f,.8f));
                }
                if (i%4==0) c.drawLine(x,top-9,x,top+1,stroke(0xfff141bd,.74f,1));
            }
        } else if (FELT.equals(kind)) {
            stitch(c,w*.33f,y+4,w*.78f);
            c.drawCircle(w*.55f,y+4,10,fill(0xff180f16,.58f));
            c.drawCircle(w*.55f,y+3,9,fill(color,.94f));
            c.drawCircle(w*.55f,y+3,7,stroke(ink,.55f,.65f));
            for (int i=-1;i<=1;i+=2) {
                c.drawLine(w*.55f-3,y+3+i*3,w*.55f+3,y+3-i*3,stroke(base,.85f,1.3f));
            }
        } else if (PHOTO.equals(kind)) {
            c.translate(w*.61f,y);
            c.rotate(-8);
            c.drawRoundRect(-44,-12,44,12,1,1,fill(0xff120f13,.86f));
            for (int i=-1;i<=1;i++) {
                float x=i*27;
                c.drawRect(x-12,-8,x+12,8,fill(i == 0 ? gold : color,.44f));
                c.drawCircle(x+5,-3,2.6f,fill(0xffffebba,.86f));
                path.rewind();
                path.moveTo(x-12,7);
                path.lineTo(x-5,-3+i*2);
                path.lineTo(x+2,4);
                path.lineTo(x+7,1);
                path.lineTo(x+12,7);
                c.drawPath(path,fill(0xff31242b,.84f));
            }
            for (int i=-40;i<42;i+=6) {
                c.drawRect(i,-11,i+3,-9,fill(gold,.82f));
                c.drawRect(i,9,i+3,11,fill(gold,.82f));
            }
        } else if (PAPER.equals(kind)) {
            c.translate(w*.62f,y);
            c.rotate(-9);
            path.rewind();
            path.moveTo(-26,-13);
            path.lineTo(-2,1);
            path.lineTo(22,-6);
            path.lineTo(9,3);
            path.lineTo(16,7);
            path.lineTo(3,5);
            path.lineTo(-14,16);
            path.lineTo(-8,4);
            path.close();
            c.drawPath(path,fill(0xfff5daa4,.94f));
            c.drawPath(path,texture(.83f));
            path.rewind();
            path.moveTo(-26,-13);
            path.lineTo(4,4);
            path.lineTo(-8,4);
            path.close();
            c.drawPath(path,fill(0xff73452a,.5f));
            c.drawLine(-14,16,-2,2,stroke(0xff83513f,.64f,.9f));
        }
        c.restore();
    }
}
