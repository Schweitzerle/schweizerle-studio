package app.schweizerle.extension.beeper;

/** Independent of Android's clock, touch dispatcher and render thread. */
public final class ParticleFieldTest {
    public static void main(String[] args) {
        ParticleField field=new ParticleField();
        field.advance(0,390,800,.6f,0);
        int n=field.count;
        assert n>60 && n<field.points.length;
        ParticleField.Speck s=field.points[0];
        float x=s.x,y=s.y;
        field.push(x-9,y,0,20,0);
        assert s.vx==0 && s.vy==0;
        field.push(x-9,y+90,0,180,1);
        assert s.vx>0 : "A flick should push to the right of a vertical path";
        for (int i=0;i<100;i++) field.push(x-9,y+90,0,180,1);
        assert Math.hypot(s.vx,s.vy)<521;
        field.advance(.016f,390,800,.6f,0);
        assert s.dx>1;
        for (int i=0;i<240;i++) field.advance(.016f,390,800,.6f,0);
        assert Math.hypot(s.dx,s.dy)<.1 : "Impulse did not settle";
        assert s.x!=x || s.y!=y;
        field.advance(1,2700,2700,1,-1);
        assert field.count==field.points.length;
        for (int direction=-1;direction<=1;direction++) {
            field.advance(.04f,390,800,.1f,direction);
            assert field.count<n;
            for (ParticleField.Speck point:field.points)
                assert Float.isFinite(point.x) && Float.isFinite(point.y);
        }
        System.out.println("Particles: swept flick, zero force, velocity cap, decay, density OK");
    }
}
