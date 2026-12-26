package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** A slider: a sunken rounded track, an accent fill and a raised knob. Reports a fraction 0..1. */
final class LineSlider extends View {

    interface Listener {
        void onChanged(float fraction);
    }

    private static final float TRACK_DP = 6f;
    private static final float KNOB_DP = 11f;
    private static final float KNOB_PRESSED_DP = 13f;
    private static final float SIDE_DP = 13f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean pressed;
    private final float density;
    private float fraction;
    private Listener listener;
    private final int touchSlop;
    private float downX;
    private float downY;
    private boolean dragging;
    private Runnable onCommit;

    void onCommit(Runnable action) { onCommit = action; }

    private final float min;
    private final float max;

    LineSlider(Context context, Options.Range option) {
        super(context);
        min = option.min;
        max = option.max;
        setContentDescription(option.title);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        density = context.getResources().getDisplayMetrics().density;
        paint.setStrokeCap(Paint.Cap.ROUND);
        knob.setColor(Palette.INK);
        knob.setShadowLayer(4f * density, 0f, 1f * density, Palette.SHADOW);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    void setFraction(float fraction) {
        this.fraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /**
     * A drag only starts once the finger moves sideways, so a vertical swipe that starts on the
     * slider still scrolls the page. A tap without movement jumps to that spot.
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                pressed = true;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) {
                    float dx = Math.abs(event.getX() - downX);
                    float dy = Math.abs(event.getY() - downY);
                    if (dx > touchSlop && dx > dy) {
                        dragging = true;
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                }
                if (dragging) {
                    moveTo(event.getX());
                }
                return true;
            case MotionEvent.ACTION_UP:
                moveTo(event.getX());
                // fall through to finish one history step
            case MotionEvent.ACTION_CANCEL:
                if (onCommit != null) onCommit.run();
                dragging = false;
                pressed = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void moveTo(float x) {
        float side = SIDE_DP * density;
        change((x - side) / (getWidth() - 2 * side));
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo node) {
        super.onInitializeAccessibilityNodeInfo(node);
        node.setClassName("android.widget.SeekBar");
        node.setRangeInfo(new AccessibilityNodeInfo.RangeInfo(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
                min * 100, max * 100, Math.round((min + fraction * (max - min)) * 100)));
        node.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
        node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
        node.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (!isEnabled()) return false;
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            change(fraction + (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? .05f : -.05f));
            return true;
        }
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId() && args != null) {
            change((args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE) / 100 - min) / (max - min));
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            change(fraction + (code == KeyEvent.KEYCODE_DPAD_LEFT ? -.05f : .05f));
            return true;
        }
        return super.onKeyDown(code, event);
    }

    private void change(float value) {
        setFraction(value);
        if (listener != null) {
            listener.onChanged(fraction);
            if (!pressed && onCommit != null) onCommit.run();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float side = SIDE_DP * density;
        float y = getHeight() / 2f;
        float knobX = side + (getWidth() - 2 * side) * fraction;
        paint.setStrokeWidth(TRACK_DP * density);
        paint.setColor(Palette.FIELD);
        canvas.drawLine(side, y, getWidth() - side, y, paint);
        paint.setColor(Palette.ACCENT);
        canvas.drawLine(side, y, knobX, y, paint);
        canvas.drawCircle(knobX, y, (pressed ? KNOB_PRESSED_DP : KNOB_DP) * density, knob);
    }
}
