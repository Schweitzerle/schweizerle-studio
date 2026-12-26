package app.schweizerle.extension.beeper;

/** What the chat stage needs from the stand-ins in tools/fakes. */
public interface BeeperFakes {
    Object modifier();
    int lastColor();
    Object date(long time);
    Object message(long time);
}
