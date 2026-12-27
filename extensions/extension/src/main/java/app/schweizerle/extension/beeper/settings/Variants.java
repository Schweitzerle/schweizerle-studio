package app.schweizerle.extension.beeper.settings;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import app.schweizerle.extension.beeper.Badges;
import app.schweizerle.extension.beeper.Bubbles;
import app.schweizerle.extension.beeper.ChatDetails;
import app.schweizerle.extension.beeper.ChatMotion;
import app.schweizerle.extension.beeper.DayPill;
import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.MenuSurface;
import app.schweizerle.extension.beeper.Optics;
import app.schweizerle.extension.beeper.Reactions;
import app.schweizerle.extension.beeper.ReplyLine;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.ScenePainter;
import app.schweizerle.extension.beeper.Surfaces;
import app.schweizerle.extension.beeper.TypingDrops;
import app.schweizerle.extension.beeper.VoiceWave;

import static app.schweizerle.extension.beeper.settings.Options.*;

/**
 * The cards of each rail. A card sets everything it needs, so "Beeper" is one of the choices and
 * not a separate switch that hides them.
 */
final class Variants {

    /** One card: a name, a sentence about it and the values it sets. */
    static final class Variant {
        final String label, hint;
        final Map<String, Object> values;

        Variant(String label, String hint, Object... pairs) {
            this.label = label;
            this.hint = hint;
            values = values(pairs);
        }

        boolean isIn(Draft draft) {
            return draft.data.entrySet().containsAll(values.entrySet());
        }
    }

    static final List<Variant> INBOX_SCENES = list(
            scene(LIST_BACKGROUND, GLASS_BARS, "Uni", "Die ruhige Farbe deines Beeper-Themes.", ScenePainter.NONE),
            scene(LIST_BACKGROUND, GLASS_BARS, "Nordlicht", "Lichtvorhänge in deiner Themefarbe. Sie ziehen, solange du scrollst.", ScenePainter.AURORA),
            scene(LIST_BACKGROUND, GLASS_BARS, "Tinte", "Seidige Falten wie Tinte im Wasser.", ScenePainter.INK),
            scene(LIST_BACKGROUND, GLASS_BARS, "Opal", "Lichtbänder mit dem Schimmer von Perlmutt.", ScenePainter.OPAL),
            scene(LIST_BACKGROUND, GLASS_BARS, "Fjord", "Berge und Wasser. Sonne, Mond und Himmel folgen der Uhrzeit.", ScenePainter.FJORD),
            scene(LIST_BACKGROUND, GLASS_BARS, "Düne", "Sandwellen, über denen die Sonne wirklich auf- und untergeht.", ScenePainter.DUNE),
            new Variant("Beeper", "Beepers eigene Flächen. Kopfzeile und Zeilen bleiben deckend.", GLASS_BARS.key, false));

    static final List<Variant> CHAT_SCENES = list(
            scene(CHAT_SCENE, BACKDROP, "Profilbild", "Jeder Chat leuchtet in den Farben seines Profilbilds.", ScenePainter.PHOTO),
            scene(CHAT_SCENE, BACKDROP, "Regen", "Tropfen laufen über die Scheibe, dahinter das Profilbild.", ScenePainter.RAIN),
            scene(CHAT_SCENE, BACKDROP, "Nordlicht", "Lichtvorhänge in den beiden Farben des Kontakts.", ScenePainter.NORD),
            scene(CHAT_SCENE, BACKDROP, "Tinte", "Zwei Farben des Kontakts, die ineinanderfließen.", ScenePainter.INK),
            scene(CHAT_SCENE, BACKDROP, "Opal", "Lichtbänder mit dem Schimmer von Perlmutt.", ScenePainter.OPAL),
            scene(CHAT_SCENE, BACKDROP, "Fjord", "Berge und Wasser. Sonne, Mond und Himmel folgen der Uhrzeit.", ScenePainter.FJORD),
            scene(CHAT_SCENE, BACKDROP, "Düne", "Sandwellen, über denen die Sonne wirklich auf- und untergeht.", ScenePainter.DUNE),
            new Variant("Beeper", "Der Hintergrund, den du in Beeper eingestellt hast.", BACKDROP.key, false));

    static final List<Variant> HEADERS = list(
            scene(BAR_STYLE, GLASS_BARS, "Kontakt", "Die Farben folgen beim Scrollen den obersten Chats.", Surfaces.BARS_CONTACT),
            scene(BAR_STYLE, GLASS_BARS, "Nebel", "Ein weicher Verlauf aus den Themefarben.", Surfaces.BARS_MIST),
            scene(BAR_STYLE, GLASS_BARS, "Welle", "Geschwungene Lichtbänder.", Surfaces.BARS_FADE),
            scene(BAR_STYLE, GLASS_BARS, "Frei", "Eine schwebende Leiste mit abgerundeten Ecken.", Surfaces.BARS_FLOATING),
            scene(BAR_STYLE, GLASS_BARS, "Deckend", "Ruhige Fläche mit feiner Unterkante.", Surfaces.BARS_SOLID),
            scene(BAR_STYLE, GLASS_BARS, "Klar", "Der Hintergrund reicht ungestört bis nach oben.", Surfaces.BARS_CLEAR),
            new Variant("Beeper", "Beepers eigene Leiste. Damit ist auch der Hintergrund im Postfach aus.", GLASS_BARS.key, false));

    static final List<Variant> ROWS = list(
            choice(LIST_STYLE, "Glas", "Eine durchgehende Glasfläche verbindet die Zeilen.", RowGlass.LIST_SHEET),
            choice(LIST_STYLE, "Welle", "Lichtwellen in den Farben des Profilbilds.", RowGlass.LIST_WAVE),
            choice(LIST_STYLE, "Linse", "Jede Zeile ist eine geschliffene Glaslinse.", RowGlass.LIST_LENS),
            choice(LIST_STYLE, "Seide", "Sanft getönte Karten mit einer schmalen Lichtkante.", RowGlass.LIST_SILK),
            choice(LIST_STYLE, "Spur", "Ein Lichtfaden läuft von Bild zu Bild. Ungelesenes glüht.", RowGlass.LIST_TRACK),
            choice(LIST_STYLE, "Fokus", "Nur Ungelesenes liegt auf Glas, beleuchtet von seinem Profilbild.", RowGlass.LIST_FOCUS),
            choice(LIST_STYLE, "Ambient", "Zwei Farben leuchten vom Profilbild bis zur Uhrzeit.", RowGlass.LIST_AMBIENT),
            choice(LIST_STYLE, "Linien", "Feine Linien, die an beiden Enden auslaufen.", RowGlass.LIST_PLAIN),
            choice(LIST_STYLE, "Beeper", "Beeper zeichnet die Zeilen im Original.", RowGlass.LIST_OFF));

    static final List<Variant> DECORS = list(
            choice(INBOX_FINISH, "Pur", "Nur die gewählten Zeilen.", InboxFinish.NONE),
            choice(INBOX_FINISH, "Sakura", "Kirschblüten treiben im Wind und bleiben an den Profilbildern liegen.", InboxFinish.SAKURA),
            choice(INBOX_FINISH, "Glühwürmchen", "Eine Wiese bei Nacht. Halte den Finger still, dann kommen sie zu dir.", InboxFinish.FIREFLY),
            choice(INBOX_FINISH, "Schnee", "Kristalle fallen, Schnee bleibt auf Zeilen und Profilbildern liegen.", InboxFinish.SNOW),
            choice(INBOX_FINISH, "Glut", "Funken steigen auf, glühende Kohle beleuchtet die Bilder von unten.", InboxFinish.EMBER),
            choice(INBOX_FINISH, "Riff", "Wasserlicht auf dem Meeresgrund und schillernde Blasen.", InboxFinish.REEF),
            choice(INBOX_FINISH, "Astral", "Kleine Planeten kreisen um die Profilbilder, Sterne funkeln.", InboxFinish.ASTRAL),
            choice(INBOX_FINISH, "Neon", "Leuchtröhren um die Profilbilder. Nur Ungelesenes brennt.", InboxFinish.NEON),
            choice(INBOX_FINISH, "Papier", "Handgeschöpftes Papier mit gerissenem Rand.", InboxFinish.PAPER),
            choice(INBOX_FINISH, "Filz", "Wollfilz in den Profilfarben, von Hand genäht.", InboxFinish.FELT));
    static final List<Variant> HEADER_DECORS = headerDecors();

    static final List<Variant> GLASS = list(
            glass("Prisma", "Der Rand bricht den Hintergrund und zerlegt das Licht in Farben.", Optics.PRISM),
            glass("Satin", "Mattiertes Glas. Der Rand bricht weich und ohne Farbsaum.", Optics.SATIN),
            glass("Klar", "Durchsichtig und flach, ohne Schliff.", Optics.CLEAR),
            new Variant("Deckend", "Satte Flächen ohne Durchsicht.", MATERIAL.key, Surfaces.MATERIAL_SOLID));

    static final List<Variant> DATES = list(
            choice(DAY_STYLE, "Himmel", "Sonne und Mond wandern beim Scrollen durch den Tag. Zieh in der Vorschau am Datum.", DayPill.SKY),
            choice(DAY_STYLE, "Glas", "Glas in der Farbe des Profilbilds, mit einem Lichtstreifen beim Tageswechsel.", DayPill.GLASS),
            choice(DAY_STYLE, "Beeper", "Datum und Trennlinie im Original.", DayPill.ORIGINAL));

    static final List<Variant> TILES = list(
            choice(Options.TILES, "Liste", "Glas, das vom Symbol aus leuchtet, oder der Zeilenstil deines Postfachs.", MenuSurface.LIST),
            choice(Options.TILES, "Seide", "Breite Lichtfalten in der Themefarbe.", MenuSurface.SILK),
            choice(Options.TILES, "Karten", "Einzelne Karten mit geschliffener Kante.", MenuSurface.CARDS),
            choice(Options.TILES, "Beeper", "Beepers bisherige Flächen.", MenuSurface.ORIGINAL));

    static final List<Variant> POPUPS = list(
            choice(Options.POPUP, "Opal", "Geschliffene Kante mit Licht in den Farben des Themes.", MenuSurface.OPAL),
            choice(Options.POPUP, "Astral", "Violetter Nebel und goldene Sterne.", MenuSurface.ASTRAL),
            choice(Options.POPUP, "Beeper", "Beepers bisherige Dropdowns.", MenuSurface.ORIGINAL));

    /** Compact choices without a picture of their own: the stage shows the difference. */
    static final List<Variant> TINTS = list(
            choice(BUBBLE_TINT, "Beeper", "", Bubbles.THEME), choice(BUBBLE_TINT, "Eis", "", Bubbles.ICE),
            choice(BUBBLE_TINT, "Jade", "", Bubbles.JADE), choice(BUBBLE_TINT, "Ton", "", Bubbles.CLAY));
    static final List<Variant> LOGOS = list(
            choice(BADGE_STYLE, "Glas", "", Badges.STYLE_GLASS), choice(BADGE_STYLE, "Original", "", Badges.STYLE_ORIGINAL),
            choice(BADGE_STYLE, "Aus", "", Badges.STYLE_HIDDEN));
    static final List<Variant> REACTION_CHIPS = list(
            choice(REACTIONS, "Glas", "", Reactions.GLASS), choice(REACTIONS, "Farbe", "", Reactions.COLOR),
            choice(REACTIONS, "Beeper", "", ChatDetails.ORIGINAL));
    static final List<Variant> TYPING_SIGNS = list(
            choice(TYPING, "Tropfen", "", TypingDrops.DROPS), choice(TYPING, "Welle", "", TypingDrops.WAVE),
            choice(TYPING, "Beeper", "", ChatDetails.ORIGINAL));
    static final List<Variant> REPLY_LINES = list(
            choice(REPLY_LINE, "Licht", "", ReplyLine.LIGHT), choice(REPLY_LINE, "Fein", "", ReplyLine.FINE),
            choice(REPLY_LINE, "Beeper", "", ChatDetails.ORIGINAL));
    static final List<Variant> VOICE_BARS = list(
            choice(VOICE, "Woge", "", VoiceWave.TIDE), choice(VOICE, "Zweifarbig", "", VoiceWave.DUO),
            choice(VOICE, "Beeper", "", ChatDetails.ORIGINAL));
    static final List<Variant> RIPPLES = list(
            choice(WAVES, "Aus", "Der Hintergrund bleibt ruhig.", ChatMotion.WAVES_OFF),
            choice(WAVES, "Nachrichten", "Jede neue Nachricht schlägt eine Welle in den Hintergrund.", ChatMotion.WAVES_MESSAGES),
            choice(WAVES, "Auch beim Tippen", "Nachrichten und dein Finger schlagen Wellen. Tippe in der Vorschau auf den Hintergrund.", ChatMotion.WAVES_TOUCH));

    private Variants() {
    }

    static Variant selected(List<Variant> variants, Draft draft) {
        for (Variant variant : variants) if (variant.isIn(draft)) return variant;
        return variants.get(0);
    }

    private static Variant choice(Choice choice, String label, String hint, String value) {
        return new Variant(label, hint, choice.key, value);
    }

    private static Variant scene(Choice scene, Toggle visible, String label, String hint, String value) {
        return new Variant(label, hint, scene.key, value, visible.key, true);
    }

    private static Variant glass(String label, String hint, String finish) {
        return new Variant(label, hint, MATERIAL.key, Surfaces.MATERIAL_GLASS, FINISH.key, finish);
    }

    private static List<Variant> headerDecors() {
        Variant[] all = new Variant[DECORS.size() + 1];
        all[0] = new Variant("Wie Zeilen", "Dasselbe Dekor wie in der Liste.", LINK_FINISH.key, true);
        for (int i = 0; i < DECORS.size(); i++) {
            Variant row = DECORS.get(i);
            all[i + 1] = new Variant(row.label, "Eigenes Dekor nur für die Kopfzeile.",
                    LINK_FINISH.key, false, HEADER_FINISH.key, row.values.get(INBOX_FINISH.key));
        }
        return list(all);
    }

    private static List<Variant> list(Variant... variants) {
        return Collections.unmodifiableList(Arrays.asList(variants));
    }
}
