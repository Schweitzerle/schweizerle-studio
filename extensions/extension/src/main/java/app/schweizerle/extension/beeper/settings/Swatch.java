package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import static app.schweizerle.extension.beeper.settings.Options.Draft;

/** A card with the part of the stage a variant changes, drawn from the current draft. */
final class Swatch extends View {
    /** Size in dp of the screen the picture is cut from. */
    private static final float WIDTH = 340f, HEIGHT = 440f;

    private final StageArt art;
    private final Tool tool;
    private final float dp, radius;
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Draft draft, next;
    private boolean ready;

    Swatch(Context context, StageArt art, Tool tool, Draft draft, float radiusDp) {
        super(context);
        this.art = art;
        this.tool = tool;
        this.draft = draft;
        dp = getResources().getDisplayMetrics().density;
        radius = radiusDp;
        edge.setStyle(Paint.Style.STROKE);
        setBackground(Ui.rounded(context, Palette.FIELD, 0, Math.round(radius)));
        setClipToOutline(true);
        // The picture is kept, so neither the rail nor the stage draws it again.
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Remembers another draft. Returns false if the card would look the same. */
    boolean show(Draft wanted) {
        next = wanted.data.equals(draft.data) ? null : wanted;
        return next != null;
    }

    /** Draws the picture, which may take a moment. False if it is up to date. */
    boolean paint() {
        if (ready && next == null) return false;
        if (next != null) draft = next;
        next = null;
        ready = true;
        invalidate();
        return true;
    }

    /** The visible part of the screen: its left and top edge and its width, in dp. */
    private float[] window() {
        switch (tool) {
            case HEADER:
                return new float[]{0, 0, 190};
            case ROWS:
                return new float[]{0, StageArt.HEADER, 208};
            case DECOR:
                return new float[]{0, StageArt.HEADER - 4, 122};
            case BUBBLES:
                return new float[]{WIDTH - 172, art.chat.bubbles(WIDTH, HEIGHT).top - 8, 172};
            case MOMENTS:
                return new float[]{WIDTH / 2 - 76, StageArt.HEADER - 8, 152};
            case TILES:
                return new float[]{4, MenuArt.tiles(WIDTH).top + 42, 176};
            case POPUP:
                RectF popup = MenuArt.popup(WIDTH);
                return new float[]{popup.left - 14, popup.top - 3, 170};
            default:
                return new float[]{0, 0, WIDTH};
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (ready) picture(canvas);
        edge.setColor(isSelected() ? Palette.ACCENT : Palette.HAIRLINE);
        float line = (isSelected() ? 2.5f : 1f) * dp, r = radius * dp - line / 2;
        edge.setStrokeWidth(line);
        canvas.drawRoundRect(line / 2, line / 2, getWidth() - line / 2, getHeight() - line / 2, r, r, edge);
    }

    private void picture(Canvas canvas) {
        float[] window = window();
        art.menus.open = tool == Tool.TILES ? 0 : 1;
        float scale = getWidth() / window[2];
        // A whole screen keeps the proportions of its card.
        float height = window[2] == WIDTH ? getHeight() / scale : HEIGHT;
        canvas.save();
        canvas.scale(scale, scale);
        canvas.translate(-window[0], -window[1]);
        if (tool == Tool.INBOX_SCENE || tool == Tool.CHAT_SCENE) {
            art.backdrop(canvas, draft, tool.screen, WIDTH, height, false);
        } else {
            art.draw(canvas, draft, tool.screen, WIDTH, height, false);
        }
        canvas.restore();
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);
        invalidate();
    }
}
