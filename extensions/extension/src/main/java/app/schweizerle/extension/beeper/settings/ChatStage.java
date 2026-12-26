package app.schweizerle.extension.beeper.settings;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.OvershootInterpolator;

import app.schweizerle.extension.beeper.DayPill;
import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.ReplyPuck;

import static app.schweizerle.extension.beeper.settings.Options.*;

/** The two chat gestures to try out in the preview: scrolling through a day and pulling a message. */
final class ChatStage {
    private static final int DAY = 24 * 60;
    private static final String[] DAYS = {"Heute", "Gestern", "Mittwoch", "Dienstag"};
    /** Logical height that belongs to the date. Below it a drag pulls the message. */
    private static final float DATE_ZONE = 80f;
    private static final float PULL_DP = 62f;
    private static final float SWEEP_MS = 680f, POP_MS = 420f;

    private final View owner;
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Minutes since midnight today. Negative values are the days before. */
    private float clock = 18 * 60 + 42;
    private float pull;
    private boolean armed;
    private long armedAt, sweptAt;
    private float downX, downY, startClock;
    private boolean dragging, onDate;
    private ValueAnimator release;

    ChatStage(View owner) {
        this.owner = owner;
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(1.9f);
        icon.setStrokeCap(Paint.Cap.ROUND);
        icon.setStrokeJoin(Paint.Join.ROUND);
    }

    private float scale() {
        return Math.min(owner.getWidth() / 350f, owner.getHeight() / 242f);
    }

    boolean touch(MotionEvent event, Draft draft) {
        float scale = Math.max(.01f, scale());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                startClock = clock;
                dragging = false;
                onDate = downY / scale < DATE_ZONE;
                return onDate ? !DayPill.ORIGINAL.equals(DAY_STYLE.get(draft)) : REPLY.get(draft);
            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - downX, dy = event.getY() - downY;
                if (!dragging) {
                    int slop = ViewConfiguration.get(owner.getContext()).getScaledTouchSlop();
                    if (Math.abs(dx) < slop || Math.abs(dx) < Math.abs(dy)) return true;
                    dragging = true;
                    if (release != null) release.cancel();
                    owner.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (onDate) scrub(startClock + dx / scale * 5.2f, draft);
                else pull(Math.max(0, dx / scale / PULL_DP));
                owner.invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging && !onDate) letGo();
                dragging = false;
                return true;
            default:
                return true;
        }
    }

    private void scrub(float minutes, Draft draft) {
        int before = Math.floorDiv((int) Math.floor(clock), DAY);
        clock = Math.max(-(DAYS.length - 1) * DAY, Math.min(DAY - 1, minutes));
        if (Math.floorDiv((int) Math.floor(clock), DAY) != before) {
            sweptAt = SystemClock.uptimeMillis();
            if (DAY_TICK.get(draft)) owner.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    private void pull(float value) {
        // Past the point of no return the message resists.
        pull = value < 1 ? value : 1 + .22f * (1 - (float) Math.exp(1 - value));
        boolean now = value >= 1;
        if (now && !armed) {
            armedAt = SystemClock.uptimeMillis();
            owner.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
        }
        armed = now;
    }

    private void letGo() {
        armed = false;
        if (!Landscape.motion(true)) {
            pull = 0;
            owner.invalidate();
            return;
        }
        release = ValueAnimator.ofFloat(pull, 0);
        release.setDuration(340);
        release.setInterpolator(new OvershootInterpolator(1.1f));
        release.addUpdateListener(a -> {
            pull = Math.max(0, (float) a.getAnimatedValue());
            owner.invalidate();
        });
        release.start();
    }

    /** How far the pulled message has moved, in logical dp. */
    float shift() {
        return pull * PULL_DP;
    }

    void date(Canvas c, Draft draft, int base, int primary, int tone, int ink, Paint text) {
        String style = DAY_STYLE.get(draft);
        String day = DAYS[Math.min(DAYS.length - 1, -Math.floorDiv((int) Math.floor(clock), DAY))];
        text.setTextSize(12);
        text.setFakeBoldText(true);
        float width = text.measureText(day) + 30, height = 22;
        c.save();
        c.translate((350 - width) / 2, 53);
        if (DayPill.ORIGINAL.equals(style)) {
            text.setColor(app.schweizerle.extension.beeper.RowGlass.blend(base, primary, .16f));
            c.drawRoundRect(0, 0, width, height, 8, 8, text);
        } else {
            float sweep = sweptAt == 0 || !Landscape.motion(true) ? 1f
                    : Math.min(1f, (SystemClock.uptimeMillis() - sweptAt) / SWEEP_MS);
            DayPill.capsule(c, width, height, base, tone, style, clock, sweep);
            if (sweep < 1f) owner.postInvalidateOnAnimation();
        }
        text.setColor(ink);
        c.drawText(day, 15, 15.4f, text);
        c.restore();
    }

    void puck(Canvas c, Draft draft, float x, float y, int base, int tone, int ink) {
        if (!REPLY.get(draft)) return;
        float pop = armed ? Math.min(1f, (SystemClock.uptimeMillis() - armedAt) / POP_MS) : 0f;
        c.save();
        c.translate(x - 18, y - 18);
        ReplyPuck.paint(c, 36, 36, base, tone, Math.min(1f, pull), armed, pop);
        icon.setColor(ink);
        icon.setAlpha(Math.round(255 * Math.min(1f, pull * 1.4f)));
        c.drawLine(12, 17, 17, 12, icon);
        c.drawLine(12, 17, 17, 22, icon);
        c.drawLine(12, 17, 20, 17, icon);
        c.drawArc(16, 17, 24, 25, -90, 90, false, icon);
        c.restore();
        if (armed && pop < 1f) owner.postInvalidateOnAnimation();
    }
}
