package app.schweizerle.extension.beeper;

import android.graphics.Bitmap;

/** The main colour of the open chat's profile picture, for the small moments inside a chat. */
final class ChatTone {
    private static final int GRID = 8;
    /** How much of the theme's accent stays in the contact's colour. */
    private static final float ACCENT_SHARE = .25f;

    private static int contact;

    private ChatTone() {
    }

    static void reset() {
        contact = 0;
    }

    static void read(Bitmap picture) {
        try {
            Bitmap small = Bitmap.createScaledBitmap(picture, GRID, GRID, true);
            int[] pixels = new int[GRID * GRID];
            small.getPixels(pixels, 0, GRID, 0, 0, GRID, GRID);
            int[] pair = PortraitPalette.extract(pixels);
            contact = pair == null ? 0 : RowTint.harmonize(pair[0], RowTint.PRIMARY_VALUE);
        } catch (RuntimeException e) {
            contact = 0;
        }
        ChatMoments.refresh();
    }

    /** Readable on the current theme. Falls back to the theme's accent. */
    static int color() {
        int accent = SchemeColors.primaryColor();
        if (accent == 0) accent = 0xFF9CB8E8;
        return contact == 0 ? accent | 0xFF000000
                : RowGlass.blend(RowGlass.onPaper(contact, SchemeColors.baseColor()), accent, ACCENT_SHARE);
    }
}
