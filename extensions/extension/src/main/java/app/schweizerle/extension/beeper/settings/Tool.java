package app.schweizerle.extension.beeper.settings;

import java.util.ArrayList;
import java.util.List;

/** What the studio can edit, and the screen of Beeper it belongs to. */
enum Tool {
    INBOX_LOOKS(Screen.INBOX, "Looks", SectionIcon.Glyph.LOOKS),
    INBOX_SCENE(Screen.INBOX, "Hintergrund", SectionIcon.Glyph.PICTURE),
    HEADER(Screen.INBOX, "Kopfzeile", SectionIcon.Glyph.HEADER),
    ROWS(Screen.INBOX, "Zeilen", SectionIcon.Glyph.LIST),
    DECOR(Screen.INBOX, "Dekor", SectionIcon.Glyph.DECOR),
    CHAT_LOOKS(Screen.CHAT, "Looks", SectionIcon.Glyph.LOOKS),
    CHAT_SCENE(Screen.CHAT, "Hintergrund", SectionIcon.Glyph.PICTURE),
    BUBBLES(Screen.CHAT, "Blasen", SectionIcon.Glyph.BUBBLES),
    MOMENTS(Screen.CHAT, "Momente", SectionIcon.Glyph.MOMENTS),
    DETAILS(Screen.CHAT, "Details", SectionIcon.Glyph.DETAILS),
    MENU_LOOKS(Screen.MENUS, "Looks", SectionIcon.Glyph.LOOKS),
    TILES(Screen.MENUS, "Kacheln", SectionIcon.Glyph.TILES),
    POPUP(Screen.MENUS, "Dropdowns", SectionIcon.Glyph.POPUP),
    CORNERS(Screen.MENUS, "Ecken", SectionIcon.Glyph.CORNERS);

    enum Screen {
        INBOX("Postfach"), CHAT("Chat"), MENUS("Menüs");

        final String title;

        Screen(String title) {
            this.title = title;
        }

        List<Tool> tools() {
            List<Tool> tools = new ArrayList<>();
            for (Tool tool : Tool.values()) if (tool.screen == this) tools.add(tool);
            return tools;
        }
    }

    final Screen screen;
    final String title;
    final SectionIcon.Glyph glyph;

    Tool(Screen screen, String title, SectionIcon.Glyph glyph) {
        this.screen = screen;
        this.title = title;
        this.glyph = glyph;
    }

    /** Pages come and go with new versions. A name that is not known any more opens the first one. */
    static Tool named(String name) {
        for (Tool tool : values()) if (tool.name().equals(name)) return tool;
        return INBOX_LOOKS;
    }

    boolean isLooks() {
        return this == INBOX_LOOKS || this == CHAT_LOOKS || this == MENU_LOOKS;
    }
}
