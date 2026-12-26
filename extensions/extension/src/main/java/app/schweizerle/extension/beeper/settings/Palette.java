package app.schweizerle.extension.beeper.settings;

/** Colors of the settings screen, taken from the SchweizerleLab brand. It follows Beeper's light or dark theme. */
final class Palette {
    static boolean dark = true;
    static int BACKGROUND, CARD;
    /** Sunken track of segmented controls, switches and sliders. */
    static int FIELD;
    /** The raised thumb of a segmented control. */
    static int RAISED;
    /** Filled secondary button on a card. */
    static int BUTTON;
    static int HAIRLINE;
    /** Fine outline around the preview. */
    static int FRAME;
    static int INK, MUTED, ACCENT, ACCENT_SOFT, ON_ACCENT;
    static int LIVE, LAMP_OFF, TRACK_ON, SHADOW;

    static {
        use(true);
    }

    private Palette() {
    }

    static void use(boolean night) {
        dark = night;
        BACKGROUND = night ? 0xFF0C1013 : 0xFFEDF1F3;
        CARD = night ? 0xFF151B20 : 0xFFFFFFFF;
        FIELD = night ? 0xFF0B0D10 : 0xFFE0E7EA;
        RAISED = night ? 0xFF29373F : 0xFFFFFFFF;
        BUTTON = night ? 0xFF29373F : 0xFFD9ECE8;
        HAIRLINE = night ? 0x14FFFFFF : 0x1A16202E;
        FRAME = night ? 0x30FFFFFF : 0x2616202E;
        INK = night ? 0xFFEDEAE4 : 0xFF141D21;
        MUTED = night ? 0xFFA4B1BA : 0xFF51616A;
        ACCENT = night ? 0xFF9CE3D7 : 0xFF0A6A5F;
        ACCENT_SOFT = night ? 0x129CE3D7 : 0x140A6A5F;
        ON_ACCENT = night ? 0xFF0C2727 : 0xFFFFFFFF;
        LIVE = night ? 0xFF78DEBF : 0xFF12876B;
        LAMP_OFF = night ? 0xFF4A4E54 : 0xFF8B989F;
        TRACK_ON = night ? 0xFF173A26 : 0xFFB9E2D4;
        SHADOW = night ? 0x66000000 : 0x33101A2A;
    }
}
