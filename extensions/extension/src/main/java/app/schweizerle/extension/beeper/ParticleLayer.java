package app.schweizerle.extension.beeper;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import static app.schweizerle.extension.beeper.InboxFinish.*;
import static app.schweizerle.extension.beeper.PatchSettings.*;

/** A separate display list. A moving spark must not re-record the chat rows or wallpaper. */
public final class ParticleLayer extends View {
    private final ParticleField field = new ParticleField();
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path petal = new Path();
    private final boolean preview;
    private String rows=NONE, top=NONE;
    private float detail, headerDetail, density, force, scale, lastX, lastY;
    private boolean dark, dragging;
    private long clock, stirred;
    private float seconds;

    public ParticleLayer(Context context, boolean preview) {
        super(context);
        this.preview=preview;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setVisibility(INVISIBLE);
        petal.moveTo(0,3.8f);
        petal.cubicTo(-4,1,-2.5f,-4,-1,-3.6f);
        petal.lineTo(0,-2.4f);
        petal.lineTo(1,-3.6f);
        petal.cubicTo(3,-3.1f,3,1,0,3.8f);
    }

    static ParticleLayer create(View parent) {
        SharedPreferences p=preferences(parent.getContext());
        if (!p.getBoolean(KEY_PARTICLES,true)) return null;
        String finish=p.getString(KEY_INBOX_FINISH,NONE);
        boolean link=p.getBoolean(KEY_LINK_FINISH,true);
        String header=link ? finish : p.getString(KEY_HEADER_FINISH,NONE);
        if (!glassBars(p) || Surfaces.BARS_CLEAR.equals(Surfaces.barStyle())) header=NONE;
        if (RowGlass.LIST_OFF.equals(p.getString(KEY_LIST_STYLE,DEFAULT_LIST_STYLE))) finish=NONE;
        if (!animated(finish) && !animated(header)) return null;
        ParticleLayer layer=new ParticleLayer(parent.getContext(),false);
        layer.configure(finish,header,p.getFloat(KEY_INBOX_DETAIL,DEFAULT_DETAIL),
                p.getFloat(link ? KEY_INBOX_DETAIL : KEY_HEADER_DETAIL,DEFAULT_DETAIL),
                p.getFloat(KEY_DENSITY,DEFAULT_DENSITY),p.getFloat(KEY_FORCE,DEFAULT_FORCE),SchemeColors.baseColor());
        return layer;
    }

    public void configure(String finish, String header, float amount, float above, float density, float force, int base) {
        rows=finish;
        top=header;
        detail=amount;
        headerDetail=above;
        this.density=density;
        this.force=force;
        dark=Color.luminance(base)<.42;
        invalidate();
    }

    void tone(int base) {
        dark=SchemeColors.isDark(base);
        invalidate();
    }

    public void show(boolean enabled) {
        boolean visible=enabled && density>0 && Landscape.motion(true)
                && ((animated(rows) && detail>0) || (animated(top) && headerDetail>0));
        if (visible == (getVisibility()==VISIBLE)) return;
        clock=0;
        release();
        setVisibility(visible ? VISIBLE : INVISIBLE);
    }

    private void release() {
        dragging=false;
        lastX=lastY=0;
    }

    public void motion(MotionEvent event) {
        if (getVisibility()!=VISIBLE || scale<=0 || force<=0) return;
        int action=event.getActionMasked();
        if (event.getPointerCount()!=1 || (action!=MotionEvent.ACTION_MOVE && action!=MotionEvent.ACTION_DOWN)) {
            release();
            return;
        }
        float x=(preview ? event.getX() : event.getRawX())/scale;
        float y=(preview ? event.getY() : event.getRawY())/scale;
        if (action==MotionEvent.ACTION_MOVE && dragging) {
            field.push(x,y,x-lastX,y-lastY,force);
            stirred=SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }
        dragging=true;
        lastX=x;
        lastY=y;
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        release();
        clock=0;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (!hasWindowFocus() || !isShown() || !Landscape.motion(true) || getHeight()==0 || getWidth()==0) return;
        long now=SystemClock.uptimeMillis();
        float dt=clock==0 ? 0 : Math.min(.05f,(now-clock)*.001f);
        clock=now;
        seconds+=dt;
        scale=preview ? getWidth()/350f : getResources().getDisplayMetrics().density;
        float w=getWidth()/scale, h=getHeight()/scale;
        WindowInsets insets=getRootWindowInsets();
        float bar=preview ? 0 : insets==null ? 24 : insets.getSystemWindowInsetTop()/scale;
        float split=bar+(preview ? 49 : 64);
        float end=h-(preview ? 0 : 86);
        String main=animated(rows) ? rows : top;
        field.advance(dt,w,h,density,SAKURA.equals(main) ? 1 : REEF.equals(main) ? -1 : 0);
        c.save();
        c.scale(scale,scale);
        c.clipRect(0,bar,w,end);
        for (int i=0;i<field.count;i++) {
            ParticleField.Speck s=field.points[i];
            float x=s.x,y=s.y;
            boolean header=y<split;
            String style=header ? top : rows;
            if (!animated(style) || y<bar || y>end) continue;
            float wave=(float)Math.sin(s.phase+seconds*s.speed*2);
            float energy=Math.min(1,(Math.abs(s.vx)+Math.abs(s.vy))*.006f);
            // Keep the text column quiet. The wake is strongest between the avatar and title.
            float space=header ? (x>w*.32f && x<w*.82f ? 1 : .24f)
                    : (x<18 || (x>65 && x<82) || x>w-14 ? 1 : .38f);
            float a=(header ? headerDetail : detail)*Math.min(1,space*(.69f+.27f*wave)+energy*.52f);
            float r=s.size*(.86f+.16f*wave+.4f*energy);
            brush.setStyle(Paint.Style.FILL);
            if (SAKURA.equals(style)) {
                brush.setColor(RowGlass.alpha(dark ? 0xffffb9d1 : 0xffb23463,a));
                c.save();
                c.translate(x,y);
                c.rotate(60*seconds*s.speed+i*73);
                c.scale(r*.72f,r*.84f);
                c.drawPath(petal,brush);
                c.restore();
            } else if (REEF.equals(style)) {
                int sea=dark ? 0xff75ffeb : 0xff007581;
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(.72f);
                brush.setColor(RowGlass.alpha(sea,a*.76f));
                c.drawCircle(x,y,2.4f*r,brush);
                brush.setStyle(Paint.Style.FILL);
                brush.setColor(RowGlass.alpha(sea,a));
                c.drawCircle(x-r,y-r,.65f*r,brush);
            } else {
                int color=dark ? (i%3==0 ? 0xfffff0dd : 0xffffcf83) : 0xff945817;
                brush.setColor(RowGlass.alpha(color,a*.18f));
                c.drawCircle(x,y,2.5f*r,brush);
                brush.setColor(RowGlass.alpha(color,a));
                c.drawCircle(x,y,r,brush);
                if (i%5==1 || energy>.52f) {
                    c.drawOval(x-r*.48f,y-3.1f*r,x+r*.48f,y+3.1f*r,brush);
                    c.drawOval(x-2.3f*r,y-.45f*r,x+2.3f*r,y+.45f*r,brush);
                }
            }
        }
        c.restore();
        if (now-stirred<800) postInvalidateOnAnimation();
        else postInvalidateDelayed(38);
    }
}
