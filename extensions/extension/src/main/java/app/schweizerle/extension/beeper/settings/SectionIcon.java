package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Hand-drawn line icons on a shared 24-unit grid. */
final class SectionIcon extends View {
    enum Glyph { LOOKS, LIST, LAYOUT, BUBBLES, PICTURE, UNDO, REDO, BOOKMARK, COMPARE, THEME }

    private final Glyph glyph;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    SectionIcon(Context context, Glyph glyph) {
        super(context);
        this.glyph = glyph;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(1.7f);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = Math.min(Math.min(getWidth(), getHeight()), 23 * getResources().getDisplayMetrics().density);
        canvas.save();
        canvas.translate((getWidth() - size) / 2, (getHeight() - size) / 2);
        canvas.scale(size / 24, size / 24);
        line.setColor(isSelected() ? Palette.ACCENT : Palette.MUTED);
        path.rewind();
        switch (glyph) {
            case LOOKS:
                canvas.drawCircle(8, 14, 6, line);
                canvas.drawCircle(16, 14, 6, line);
                canvas.drawCircle(12, 8, 6, line);
                break;
            case LIST:
                for (int i = 0; i < 3; i++) {
                    float y = 5 + i * 7;
                    canvas.drawCircle(4, y, 1.4f, line);
                    canvas.drawLine(10, y, i == 2 ? 17 : 21, y, line);
                }
                break;
            case LAYOUT:
                rect.set(3, 3, 21, 21);
                canvas.drawRoundRect(rect, 4, 4, line);
                canvas.drawLine(3, 9, 21, 9, line);
                canvas.drawLine(10, 9, 10, 21, line);
                break;
            case BUBBLES:
                rect.set(2, 4, 16, 11);
                canvas.drawRoundRect(rect, 3.5f, 3.5f, line);
                rect.set(8, 14, 22, 21);
                canvas.drawRoundRect(rect, 3.5f, 3.5f, line);
                break;
            case PICTURE:
                rect.set(2, 3, 22, 21);
                canvas.drawRoundRect(rect, 4, 4, line);
                canvas.drawCircle(8, 9, 2, line);
                path.moveTo(5, 20);
                path.lineTo(15, 10);
                path.lineTo(22, 17);
                break;
            case BOOKMARK:
                path.moveTo(5, 21);
                path.lineTo(5, 5);
                path.quadTo(5, 3, 7, 3);
                path.lineTo(17, 3);
                path.quadTo(19, 3, 19, 5);
                path.lineTo(19, 21);
                path.lineTo(12, 16);
                path.close();
                break;
            case UNDO:
            case REDO:
                if (glyph == Glyph.REDO) canvas.scale(-1, 1, 12, 12);
                path.moveTo(8, 4);
                path.lineTo(3, 9);
                path.lineTo(8, 14);
                path.moveTo(3, 9);
                path.lineTo(15, 9);
                path.cubicTo(22, 9, 22, 19, 15, 19);
                path.lineTo(10, 19);
                break;
            case THEME:
                // A sun by day, a crescent by night. Selected means dark.
                if (isSelected()) {
                    path.moveTo(20, 14.2f);
                    path.cubicTo(13, 17.5f, 6.5f, 11, 9.8f, 4);
                    path.cubicTo(-.5f, 8, 3, 21, 12.4f, 21);
                    path.cubicTo(16, 21, 19, 18, 20, 14.2f);
                    path.close();
                } else {
                    canvas.drawCircle(12, 12, 4.2f, line);
                    for (int i = 0; i < 8; i++) {
                        canvas.drawLine(12, 2.6f, 12, 4.6f, line);
                        canvas.rotate(45, 12, 12);
                    }
                }
                break;
            case COMPARE:
                canvas.drawCircle(12, 12, 9, line);
                canvas.drawLine(12, 3, 12, 21, line);
                line.setStyle(Paint.Style.FILL);
                canvas.drawArc(3, 3, 21, 21, -90, 180, true, line);
                line.setStyle(Paint.Style.STROKE);
                break;
        }
        canvas.drawPath(path, line);
        canvas.restore();
    }
}
