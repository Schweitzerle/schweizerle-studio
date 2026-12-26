package app.schweizerle.extension.beeper.settings;

import android.content.SharedPreferences;
import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.MenuSurface;

import app.schweizerle.extension.beeper.Aurora;
import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.Badges;
import app.schweizerle.extension.beeper.Bubbles;
import app.schweizerle.extension.beeper.DayPill;
import app.schweizerle.extension.beeper.Optics;
import app.schweizerle.extension.beeper.Opal;
import app.schweizerle.extension.beeper.PatchSettings;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.Surfaces;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The options shown on the settings screen, with their ranges and defaults. */
final class Options {

    static final class Toggle {
        final String key;
        final String title;
        final String summary;

        Toggle(String key, String title, String summary) {
            this.key = key;
            this.title = title;
            this.summary = summary;
        }

        boolean get(Draft draft) {
            return (Boolean) draft.data.get(key);
        }
    }

    static final class Range {
        final String key;
        final String title;
        final float min;
        final float max;
        final float defaultValue;

        Range(String key, String title, float min, float max, float defaultValue) {
            this.key = key;
            this.title = title;
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        float get(Draft draft) {
            return (Float) draft.data.get(key);
        }
    }

    static final class Choice {
        final String key;
        final String title;
        final String defaultValue;
        final String[] values;
        final String[] labels;

        Choice(String key, String title, String defaultValue, String[] values, String[] labels) {
            this.key = key;
            this.title = title;
            this.defaultValue = defaultValue;
            this.values = values;
            this.labels = labels;
        }

        String get(Draft draft) {
            return (String) draft.data.get(key);
        }
    }

    static final Choice FINISH = new Choice(PatchSettings.KEY_FINISH, "Glasschliff",
            Optics.PRISM, new String[]{Optics.CLEAR, Optics.SATIN, Optics.PRISM},
            new String[]{"Klar", "Satin", "Prisma"});
    static final Range DEPTH = new Range(PatchSettings.KEY_DEPTH, "Licht und Tiefe",
            0f, 1f, PatchSettings.DEFAULT_DEPTH);
    static final Choice BUBBLE_TINT = new Choice(PatchSettings.KEY_BUBBLE_TINT, "Farbe gesendeter Nachrichten",
            Bubbles.THEME, new String[]{Bubbles.THEME, Bubbles.ICE, Bubbles.JADE, Bubbles.CLAY},
            new String[]{"Beeper", "Eis", "Jade", "Ton"});
    static final Choice CHAT_SCENE = new Choice(PatchSettings.KEY_CHAT_SCENE, "Motiv im Chat",
            Landscape.PHOTO, new String[]{Landscape.PHOTO, Opal.SCENE, Landscape.FJORD, Landscape.DUNE},
            new String[]{"Profilbild", "Opal", "Fjord", "Düne"});
    static final Choice DAY_STYLE = new Choice(PatchSettings.KEY_DAY_STYLE, "Datum und neue Nachrichten",
            DayPill.SKY, new String[]{DayPill.SKY, DayPill.GLASS, DayPill.ORIGINAL},
            new String[]{"Himmel", "Glas", "Beeper"});
    static final Toggle DAY_TICK = new Toggle(PatchSettings.KEY_DAY_TICK, "Tageswechsel spüren",
            "Ein leises Ticken, wenn du beim Scrollen einen neuen Tag erreichst.");
    static final Toggle REPLY = new Toggle(PatchSettings.KEY_REPLY, "Antworten mit Glastropfen",
            "Der Ring schließt sich, während du an einer Nachricht ziehst.");
    static final Range GRAIN = new Range(PatchSettings.KEY_GRAIN, "Papierkörnung",
            0f, 1f, PatchSettings.DEFAULT_GRAIN);
    static final Range PRINT_OPACITY = new Range(PatchSettings.KEY_PRINT_OPACITY, "Deckkraft des Motivs",
            0.1f, 1f, PatchSettings.DEFAULT_PRINT_OPACITY);
    static final Choice BADGE_STYLE = new Choice(PatchSettings.KEY_BADGE_STYLE, "Messenger-Logo",
            PatchSettings.DEFAULT_BADGE_STYLE,
            new String[]{Badges.STYLE_GLASS, Badges.STYLE_ORIGINAL, Badges.STYLE_HIDDEN},
            new String[]{"Glas", "Original", "Aus"});
    static final Choice LIST_STYLE = new Choice(PatchSettings.KEY_LIST_STYLE, "Zeilen",
            PatchSettings.DEFAULT_LIST_STYLE,
            new String[]{RowGlass.LIST_WAVE, RowGlass.LIST_TRACK, RowGlass.LIST_LENS,
                    RowGlass.LIST_SILK, RowGlass.LIST_FOCUS, RowGlass.LIST_AMBIENT, RowGlass.LIST_PLAIN, RowGlass.LIST_SHEET, RowGlass.LIST_OFF},
            new String[]{"Welle", "Spur", "Linse", "Seide", "Fokus", "Ambient", "Linien", "Glas", "Beeper"});
    static final Choice LIST_BACKGROUND = new Choice(PatchSettings.KEY_LIST_BACKGROUND, "Motiv im Postfach",
            PatchSettings.DEFAULT_LIST_BACKGROUND,
            new String[]{Aurora.SOLID, Aurora.AURORA, Landscape.FJORD, Landscape.DUNE},
            new String[]{"Uni", "Aurora", "Fjord", "Düne"});
    static final Choice BAR_STYLE = new Choice(PatchSettings.KEY_BAR_STYLE, "Kopfzeile im Postfach",
            PatchSettings.DEFAULT_BAR_STYLE,
            new String[]{Surfaces.BARS_CONTACT, Surfaces.BARS_MIST, Surfaces.BARS_FADE,
                    Surfaces.BARS_SOLID, Surfaces.BARS_FLOATING, Surfaces.BARS_CLEAR},
            new String[]{"Kontakt", "Nebel", "Welle", "Deckend", "Frei", "Klar"});
    static final Choice INBOX_FINISH = new Choice(PatchSettings.KEY_INBOX_FINISH, "Material im Postfach",
            InboxFinish.NONE,
            new String[]{InboxFinish.NONE, InboxFinish.PHOTO, InboxFinish.PAPER,
                    InboxFinish.FELT, InboxFinish.NEON, InboxFinish.ASTRAL, InboxFinish.SAKURA, InboxFinish.REEF},
            new String[]{"Pur", "Sofortbild", "Papier", "Filz", "Neon", "Astral", "Sakura", "Riff"});
    static final Toggle PARTICLES = new Toggle(PatchSettings.KEY_PARTICLES,"Partikel bewegen",
            "Streiche zum Ausprobieren durch die Vorschau. Die Bewegung gilt für Liste und Kopfzeile.");
    static final Range DENSITY = new Range(PatchSettings.KEY_DENSITY,"Dichte",.1f,1f,PatchSettings.DEFAULT_DENSITY);
    static final Range FORCE = new Range(PatchSettings.KEY_FORCE,"Fingerkraft",0f,1f,PatchSettings.DEFAULT_FORCE);
    static final Choice TILES = new Choice(PatchSettings.KEY_TILES,"Beeper-Einstellungen",MenuSurface.LIST,
            new String[]{MenuSurface.LIST,MenuSurface.SILK,MenuSurface.CARDS,MenuSurface.ORIGINAL},
            new String[]{"Liste","Seide","Karten","Beeper"});
    static final Choice POPUP = new Choice(PatchSettings.KEY_POPUP,"Dropdowns",MenuSurface.OPAL,
            new String[]{MenuSurface.OPAL,MenuSurface.ASTRAL,MenuSurface.ORIGINAL},
            new String[]{"Opal","Astral","Beeper"});
    static final Range MENU_TINT = new Range(PatchSettings.KEY_MENU_TINT,"Akzentstärke",0f,1f,PatchSettings.DEFAULT_MENU_TINT);
    static final Toggle LINK_FINISH = new Toggle(PatchSettings.KEY_LINK_FINISH,
            "Material der Liste", "Verwendet oben dieselbe Textur und Stärke wie in den Zeilen.");
    static final Choice HEADER_FINISH = new Choice(PatchSettings.KEY_HEADER_FINISH,"Dekor der Kopfzeile",
            InboxFinish.NONE,INBOX_FINISH.values,INBOX_FINISH.labels);
    static final Range HEADER_DETAIL = new Range(PatchSettings.KEY_HEADER_DETAIL,"Dekorstärke",0f,1f,PatchSettings.DEFAULT_DETAIL);
    static final Range INBOX_DETAIL = new Range(PatchSettings.KEY_INBOX_DETAIL,"Materialstärke",0f,1f,PatchSettings.DEFAULT_DETAIL);
    static final Range HEADER_LIGHT = new Range(PatchSettings.KEY_HEADER_LIGHT,"Lichtstärke",0f,1f,PatchSettings.DEFAULT_LIGHT);
    static final Range HEADER_REACH = new Range(PatchSettings.KEY_HEADER_REACH,"Reichweite",0f,1f,PatchSettings.DEFAULT_REACH);
    static final Choice MATERIAL = new Choice(PatchSettings.KEY_MATERIAL, "Material",
            PatchSettings.DEFAULT_MATERIAL,
            new String[]{Surfaces.MATERIAL_GLASS, Surfaces.MATERIAL_SOLID},
            new String[]{"Glas", "Deckend"});

    static final Toggle BACKDROP = new Toggle(PatchSettings.KEY_BACKDROP,
            "Chat gestalten", "Ausgeschaltet gilt dein Beeper-Hintergrund.");
    static final Toggle GLASS_BARS = new Toggle(PatchSettings.KEY_GLASS_BARS,
            "Transparente Flächen", "Zeigt das Motiv hinter Liste und Kopfzeile.");
    static final Toggle DRIFT = new Toggle(PatchSettings.KEY_BACKDROP_DRIFT,
            "Sanfte Bewegung", "Das Licht reagiert auf Scrollen und neue Nachrichten.");

    static final Range PROFILE_MIX = new Range(PatchSettings.KEY_PROFILE_MIX, "Profilfarben",
            0f, 1f, PatchSettings.DEFAULT_PROFILE_MIX);
    static final Range LIST_TINT = new Range(PatchSettings.KEY_LIST_TINT_STRENGTH, "Leuchtkraft",
            0.2f, 1.0f, PatchSettings.DEFAULT_LIST_TINT_STRENGTH);
    static final Range BLUR = new Range(PatchSettings.KEY_BACKDROP_BLUR, "Unschärfe",
            0.0f, 1.0f, PatchSettings.DEFAULT_BACKDROP_BLUR);
    static final Range STRENGTH = new Range(PatchSettings.KEY_BACKDROP_STRENGTH, "Intensität",
            0.2f, 1.0f, PatchSettings.DEFAULT_BACKDROP_STRENGTH);
    static final Range BRIGHTNESS = new Range(PatchSettings.KEY_BACKDROP_BRIGHTNESS, "Helligkeit",
            0.2f, 1.0f, PatchSettings.DEFAULT_BACKDROP_BRIGHTNESS);
    static final Range SATURATION = new Range(PatchSettings.KEY_BACKDROP_SATURATION, "Sättigung",
            0.0f, 2.0f, PatchSettings.DEFAULT_BACKDROP_SATURATION);
    static final Range SURFACE_OPACITY = new Range(PatchSettings.KEY_SURFACE_OPACITY, "Empfangen und Eingabefeld",
            0.2f, 1.0f, PatchSettings.DEFAULT_SURFACE_OPACITY);
    static final Range OWN_BUBBLE_OPACITY = new Range(PatchSettings.KEY_OWN_BUBBLE_OPACITY, "Gesendet",
            0.2f, 1.0f, PatchSettings.DEFAULT_OWN_BUBBLE_OPACITY);
    static final Range CORNER_SCALE = new Range(PatchSettings.KEY_CORNER_SCALE, "Eckenradius",
            0.0f, 2.5f, PatchSettings.DEFAULT_CORNER_SCALE);

    static final List<Toggle> TOGGLES = Arrays.asList(BACKDROP, GLASS_BARS, DRIFT, LINK_FINISH, PARTICLES, DAY_TICK, REPLY);
    static final List<Choice> CHOICES = Arrays.asList(FINISH, BUBBLE_TINT, CHAT_SCENE, DAY_STYLE, LIST_STYLE, LIST_BACKGROUND, BAR_STYLE, INBOX_FINISH, HEADER_FINISH, MATERIAL, BADGE_STYLE, TILES, POPUP);
    static final List<Range> RANGES = Arrays.asList(DEPTH, GRAIN, PRINT_OPACITY, LIST_TINT, PROFILE_MIX, INBOX_DETAIL, HEADER_DETAIL, HEADER_LIGHT, HEADER_REACH, BLUR, STRENGTH, BRIGHTNESS, SATURATION,
            SURFACE_OPACITY, OWN_BUBBLE_OPACITY, CORNER_SCALE, DENSITY, FORCE, MENU_TINT);

    /** A named set of values. Options it does not name keep their default. */
    static final class Preset {
        final String name;
        final Map<String, Object> values;

        Preset(String name, Map<String, Object> values) {
            this.name = name;
            this.values = values;
        }
    }

    /** Lumen keeps the original defaults for existing installs. */
    static final List<Preset> PRESETS = Arrays.asList(
            new Preset("Fjord", values(
                    PatchSettings.KEY_CHAT_SCENE, Landscape.FJORD,
                    PatchSettings.KEY_LIST_BACKGROUND, Landscape.FJORD,
                    PatchSettings.KEY_LIST_STYLE, RowGlass.LIST_PLAIN,
                    PatchSettings.KEY_BUBBLE_TINT, Bubbles.ICE,
                    PatchSettings.KEY_OWN_BUBBLE_OPACITY, 0.81f,
                    PatchSettings.KEY_SURFACE_OPACITY, 0.7f,
                    PatchSettings.KEY_CORNER_SCALE, 0.82f)),
            new Preset("Düne", values(
                    PatchSettings.KEY_CHAT_SCENE, Landscape.DUNE,
                    PatchSettings.KEY_LIST_BACKGROUND, Landscape.DUNE,
                    PatchSettings.KEY_LIST_STYLE, RowGlass.LIST_SHEET,
                    PatchSettings.KEY_GRAIN, 0.8f,
                    PatchSettings.KEY_BUBBLE_TINT, Bubbles.CLAY,
                    PatchSettings.KEY_OWN_BUBBLE_OPACITY, 0.85f,
                    PatchSettings.KEY_SURFACE_OPACITY, 0.74f)),
            new Preset("Graphit", values(
                    PatchSettings.KEY_LIST_STYLE, RowGlass.LIST_PLAIN,
                    PatchSettings.KEY_LIST_BACKGROUND, Aurora.SOLID,
                    PatchSettings.KEY_BAR_STYLE, Surfaces.BARS_SOLID,
                    PatchSettings.KEY_MATERIAL, Surfaces.MATERIAL_SOLID,
                    PatchSettings.KEY_DAY_STYLE, DayPill.GLASS,
                    PatchSettings.KEY_BACKDROP_STRENGTH, 0.6f,
                    PatchSettings.KEY_BACKDROP_BRIGHTNESS, 0.35f,
                    PatchSettings.KEY_BACKDROP_SATURATION, 1.0f,
                    PatchSettings.KEY_BACKDROP_DRIFT, false)),
            new Preset("Lumen", Collections.emptyMap()),
            new Preset("Ambient", values(
                    PatchSettings.KEY_LIST_STYLE, RowGlass.LIST_AMBIENT,
                    PatchSettings.KEY_LIST_BACKGROUND, Aurora.SOLID,
                    PatchSettings.KEY_BAR_STYLE, Surfaces.BARS_FADE)),
            new Preset("Classic", values(
                    PatchSettings.KEY_BACKDROP, false,
                    PatchSettings.KEY_DAY_STYLE, DayPill.ORIGINAL,
                    PatchSettings.KEY_REPLY, false,
                    PatchSettings.KEY_GLASS_BARS, false,
                    PatchSettings.KEY_LIST_STYLE, RowGlass.LIST_OFF,
                    PatchSettings.KEY_LIST_BACKGROUND, Aurora.SOLID,
                    PatchSettings.KEY_MATERIAL, Surfaces.MATERIAL_SOLID,
                    PatchSettings.KEY_BADGE_STYLE, Badges.STYLE_ORIGINAL)));

    private static Map<String, Object> values(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return Collections.unmodifiableMap(map);
    }

    /** A complete, normalized set of options. No writes during slider gestures or preview. */
    static final class Draft {
        final HashMap<String, Object> data = new HashMap<>();

        Draft(Map<String, ?> source) {
            for (Toggle toggle : TOGGLES) {
                Object value = source.get(toggle.key);
                data.put(toggle.key, !(value instanceof Boolean) || (Boolean) value);
            }
            // Preserve visibility for settings saved before independent list backgrounds.
            if (!source.containsKey(CHAT_SCENE.key) && !BACKDROP.get(this)) data.put(GLASS_BARS.key, false);
            for (Choice choice : CHOICES) {
                Object value = source.get(choice.key);
                data.put(choice.key, Arrays.asList(choice.values).contains(value) ? value : choice.defaultValue);
            }
            for (Range range : RANGES) {
                Object value = source.get(range.key);
                float number = value instanceof Float ? (Float) value : range.defaultValue;
                data.put(range.key, Float.isFinite(number)
                        ? Math.max(range.min, Math.min(range.max, number)) : range.defaultValue);
            }
        }

        void useContact() {
            data.put(BACKDROP.key, true);
            data.put(CHAT_SCENE.key, Landscape.PHOTO);
        }

        void tryOpal() {
            data.put(BACKDROP.key, true);
            data.put(CHAT_SCENE.key, Opal.SCENE);
            data.put(DRIFT.key, true);
            data.put(MATERIAL.key, Surfaces.MATERIAL_GLASS);
            data.put(FINISH.key, Optics.PRISM);
            if (DEPTH.get(this) == 0f) data.put(DEPTH.key, DEPTH.defaultValue);
        }

        boolean save(SharedPreferences.Editor editor) {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                Object value = entry.getValue();
                if (value instanceof Boolean) editor.putBoolean(entry.getKey(), (Boolean) value);
                else if (value instanceof Float) editor.putFloat(entry.getKey(), (Float) value);
                else editor.putString(entry.getKey(), (String) value);
            }
            return editor.commit();
        }
    }

    private Options() {}
}
