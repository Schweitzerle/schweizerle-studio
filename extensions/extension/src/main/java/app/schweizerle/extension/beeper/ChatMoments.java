package app.schweizerle.extension.beeper;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Small elements inside a chat that the patches draw: the dates, the line above new messages, the reply sign. */
final class ChatMoments {
    private static final int FAMILY = 0xE;
    private static final int KIND_SHIFT = 12;
    private static final int VALUE_MASK = 0xFFF;
    static final int DAY_FLOATING = 1, DAY_INLINE = 2, REPLY = 3, UNREAD = 4;

    private ChatMoments() {
    }

    /** The colour that makes a shape one of these elements. The value is up to the element. */
    static int marker(int kind, int value) {
        return RowGlass.tag(FAMILY) | (kind << KIND_SHIFT) | (value & VALUE_MASK);
    }

    static boolean draw(Canvas canvas, float left, float top, float right, float bottom, Paint paint) {
        int tag = RowGlass.tagged(paint, FAMILY);
        if (tag < 0) return false;
        try {
            switch (tag >> KIND_SHIFT) {
                case DAY_FLOATING:
                    DayPill.drawFloating(canvas, left, top, right, bottom);
                    break;
                case DAY_INLINE:
                    DayPill.drawInline(canvas, left, top, right, bottom, tag & VALUE_MASK);
                    break;
                case REPLY:
                    ReplyPuck.draw(canvas, left, top, right, bottom);
                    break;
                case UNREAD:
                    Horizon.draw(canvas, left, top, right, bottom);
                    break;
                default:
                    break;
            }
        } catch (RuntimeException e) {
            // The text or icon on top stays usable without its background.
        }
        return true;
    }

    /** The contact's colour or the theme changed. */
    static void refresh() {
        DayPill.refresh();
        ReplyPuck.refresh();
        Horizon.refresh();
    }

    static void resetSettings() {
        DayPill.resetSettings();
        ReplyPuck.resetSettings();
        ChatTone.reset();
    }
}
