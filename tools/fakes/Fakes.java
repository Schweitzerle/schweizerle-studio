import app.schweizerle.extension.beeper.BeeperFakes;

/** Beeper's classes sit in the default package, which named packages cannot import. */
public final class Fakes implements BeeperFakes {
    @Override public Object modifier() {
        return new Object() {
            @Override public String toString() { return "modifier"; }
        };
    }

    @Override public int lastColor() {
        return (int) (x38.color >>> 32);
    }

    @Override public Object date(long time) {
        return new yw2(time);
    }

    @Override public Object message(long time) {
        return new lx2() {
            @Override public long j() { return time; }
        };
    }
}
