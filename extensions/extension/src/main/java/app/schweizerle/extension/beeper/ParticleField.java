package app.schweizerle.extension.beeper;

import java.util.Random;

/** Damped motion in dp. Touch impulses are integrated over distance, independent of sample rate. */
final class ParticleField {
    static final class Speck {
        final float u, v, phase, speed, size;
        float x, y, dx, dy, vx, vy;
        Speck(Random r) {
            u = r.nextFloat();
            v = r.nextFloat();
            phase = r.nextFloat()*6.283f;
            speed = .46f+r.nextFloat()*.66f;
            size = .5f+r.nextFloat();
        }
    }

    final Speck[] points = new Speck[136];
    int count;
    private float time;

    ParticleField() {
        Random random = new Random(75013);
        for (int i=0;i<points.length;i++) points[i]=new Speck(random);
    }

    void advance(float dt, float width, float height, float density, int direction) {
        dt = Math.min(.05f,Math.max(0,dt));
        time += dt;
        count = Math.min(points.length,Math.round(width*height*density/2220f));
        float drag = (float)Math.exp(-5.4f*dt);
        for (int i=0;i<count;i++) {
            Speck s=points[i];
            float t=time*s.speed+s.phase;
            s.vx=(s.vx-14*s.dx*dt)*drag;
            s.vy=(s.vy-14*s.dy*dt)*drag;
            s.dx+=s.vx*dt;
            s.dy+=s.vy*dt;
            float y=s.v*height;
            if (direction!=0) y+=direction*time*11*s.speed;
            y-=(float)Math.floor(y/height)*height;
            s.x=s.u*width+10*(float)Math.sin(t)+s.dx;
            s.y=y+6*(float)Math.cos(t*.83f)+s.dy;
        }
    }

    void push(float x, float y, float mx, float my, float force) {
        float distance=(float)Math.hypot(mx,my);
        if (force<=0 || distance<.01f) return;
        // Test the entire swept segment, including quick flicks between two frames.
        for (int i=0;i<count;i++) {
            Speck s=points[i];
            float a=s.x-x, b=s.y-y;
            float f=Math.max(0,Math.min(1,-(a*mx+b*my)/(distance*distance)));
            a+=mx*f;
            b+=my*f;
            float d=(float)Math.sqrt(a*a+b*b);
            if (d>=96) continue;
            float falloff=1-d/96;
            float impulse=force*falloff*falloff*Math.min(64,distance)*11;
            float spin=(i%2==0 ? .4f : -.4f);
            float nx=d<1 ? (i%2==0 ? 1 : -1) : a/d;
            float ny=d<1 ? 0 : b/d;
            s.vx+=impulse*(nx-spin*ny+.24f*mx/distance);
            s.vy+=impulse*(ny+spin*nx+.24f*my/distance);
            float limit=520/Math.max(520,(float)Math.hypot(s.vx,s.vy));
            s.vx*=limit;
            s.vy*=limit;
        }
    }
}
