package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.schweizerle.extension.beeper.DayPill;
import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.MenuSurface;
import app.schweizerle.extension.beeper.Optics;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.ScenePainter;
import app.schweizerle.extension.beeper.Surfaces;
import app.schweizerle.extension.beeper.settings.Variants.Variant;

import static app.schweizerle.extension.beeper.settings.Options.*;

/** The options of one tool: a rail of pictures first, then only what matters for the chosen one. */
final class ToolPanel extends LinearLayout {
    interface Host {
        Draft draft();

        /** A value moves under the finger. */
        void onLive(Draft next);

        /** The finger let go. One step for undo. */
        void onCommit();

        /** Another card was chosen. */
        void onPick(Draft next);

        List<Look> looks();

        void onSaveLook();

        void onRemoveLook(Look look);
    }

    /** A complete set of values with a name. Slots are the user's own. */
    static final class Look {
        final String name;
        final Draft draft;
        final int slot;

        Look(String name, Draft draft, int slot) {
            this.name = name;
            this.draft = draft;
            this.slot = slot;
        }
    }

    private static final int SIDE = 16, TITLE = 86, COLUMNS_MAX_FONT_SCALE = 130;

    private final Host host;
    private final List<Rail> rails = new ArrayList<>();
    private final StageArt art;
    private Tool tool;
    private TextView hint;
    private LinearLayout details;
    private List<Variant> variants;

    ToolPanel(Context context, Host host, boolean night) {
        super(context);
        this.host = host;
        art = new StageArt(night);
        setOrientation(VERTICAL);
    }

    void show(Tool next) {
        tool = next;
        rails.clear();
        removeAllViews();
        hint = null;
        variants = null;
        if (tool.isLooks()) {
            looks();
            return;
        }
        if (needsShaders(tool) && Build.VERSION.SDK_INT < 33) {
            note(this, "Dieser Bereich benötigt Android 13 oder höher.");
            return;
        }
        variants = variants(tool);
        if (variants != null) {
            boolean scene = tool == Tool.INBOX_SCENE || tool == Tool.CHAT_SCENE;
            addView(rail(tool, variants, scene ? 86 : 116, scene ? 104 : 74), Ui.margins(getContext(), 0, 12, 0));
            hint = Ui.label(getContext(), "", 13, Palette.MUTED);
            addView(hint, Ui.margins(getContext(), SIDE, 8, 0));
        }
        details = Ui.column(getContext());
        addView(details, Ui.margins(getContext(), 0, 0, 14));
        refresh(false);
    }

    /** Follows the draft after a card was chosen or a step was undone. */
    void refresh(boolean pictures) {
        for (Rail rail : rails) rail.refresh(pictures);
        if (tool.isLooks() || details == null) return;
        Draft d = host.draft();
        if (hint != null) hint.setText(Variants.selected(variants, d).hint);
        // The rail stays. Rails of the details are built again together with them.
        while (rails.size() > (variants == null ? 0 : 1)) rails.remove(rails.size() - 1);
        details.removeAllViews();
        fill(d);
    }

    /** Only the pictures and the selection. The control under the finger stays as it is. */
    void refreshPictures() {
        for (Rail rail : rails) rail.refresh(true);
    }

    private static boolean needsShaders(Tool tool) {
        return tool == Tool.INBOX_SCENE || tool == Tool.HEADER || tool == Tool.CHAT_SCENE
                || tool == Tool.DETAILS || tool == Tool.MOMENTS;
    }

    private static List<Variant> variants(Tool tool) {
        switch (tool) {
            case INBOX_SCENE:
                return Variants.INBOX_SCENES;
            case HEADER:
                return Variants.HEADERS;
            case ROWS:
                return Variants.ROWS;
            case DECOR:
                return Variants.DECORS;
            case CHAT_SCENE:
                return Variants.CHAT_SCENES;
            case BUBBLES:
                return Variants.GLASS;
            case MOMENTS:
                return Variants.DATES;
            case TILES:
                return Variants.TILES;
            case POPUP:
                return Variants.POPUPS;
            default:
                return null;
        }
    }

    // region Details

    private void fill(Draft d) {
        switch (tool) {
            case INBOX_SCENE:
                if (Landscape.isPrint(StageArt.scene(d, Tool.Screen.INBOX))) controls(LIST_OPACITY, GRAIN);
                else if (StageArt.scene(d, Tool.Screen.INBOX) != null) controls(LIST_OPACITY);
                break;
            case HEADER:
                header(d);
                break;
            case ROWS:
                if (!RowGlass.LIST_OFF.equals(LIST_STYLE.get(d))) controls(PROFILE_MIX, LIST_TINT);
                compact("Messenger-Logo", Variants.LOGOS);
                break;
            case DECOR:
                decor(d);
                break;
            case CHAT_SCENE:
                chatScene(StageArt.scene(d, Tool.Screen.CHAT));
                break;
            case BUBBLES:
                bubbles(d);
                break;
            case MOMENTS:
                if (DayPill.ORIGINAL.equals(DAY_STYLE.get(d))) controls(REPLY);
                else controls(DAY_TICK, REPLY);
                if (REPLY.get(d)) note(details, "Zieh in der Vorschau die unterste Nachricht nach rechts.");
                break;
            case DETAILS:
                aligned("Reaktionen", Variants.REACTION_CHIPS);
                aligned("Tippen", Variants.TYPING_SIGNS);
                aligned("Antworten", Variants.REPLY_LINES);
                aligned("Sprache", Variants.VOICE_BARS);
                controls(LINKS, VEIL);
                note(details, "Tippe in der Vorschau auf eine Reaktion oder die Sprachnachricht. "
                        + "Licht beim Halten: So sieht es hinter einer Nachricht aus, die du gedrückt hältst.");
                break;
            case TILES:
                if (!MenuSurface.ORIGINAL.equals(Options.TILES.get(d))) controls(MENU_TINT);
                break;
            case POPUP:
                if (!MenuSurface.ORIGINAL.equals(Options.POPUP.get(d))) controls(MENU_TINT);
                break;
            case CORNERS:
                controls(CORNER_SCALE);
                note(details, "Gilt überall in Beeper: Nachrichten, Eingabefeld, Kacheln und Dropdowns. 100 % ist das Original.");
                break;
            default:
                break;
        }
    }

    private void header(Draft d) {
        String style = BAR_STYLE.get(d);
        if (!GLASS_BARS.get(d) || Surfaces.BARS_CLEAR.equals(style)) return;
        if (Surfaces.BARS_CONTACT.equals(style) || Surfaces.BARS_MIST.equals(style) || Surfaces.BARS_FADE.equals(style)) {
            controls(HEADER_LIGHT, HEADER_REACH);
        }
        heading("Dekor der Kopfzeile");
        details.addView(rail(Tool.HEADER, Variants.HEADER_DECORS, 116, 74), Ui.margins(getContext(), 0, 8, 0));
        rails.get(rails.size() - 1).refresh(false);
        if (!LINK_FINISH.get(d) && !InboxFinish.NONE.equals(HEADER_FINISH.get(d))) controls(HEADER_DETAIL);
    }

    private void decor(Draft d) {
        String finish = INBOX_FINISH.get(d);
        if (InboxFinish.NONE.equals(finish)) return;
        if (!InboxFinish.animated(finish)) controls(INBOX_DETAIL);
        else if (PARTICLES.get(d)) controls(INBOX_DETAIL, PARTICLES, DENSITY, FORCE);
        else controls(INBOX_DETAIL, PARTICLES);
        if (RowGlass.LIST_OFF.equals(LIST_STYLE.get(d))) {
            note(details, "Beeper zeichnet die Zeilen gerade selbst. Das Dekor erscheint nur in der Kopfzeile.");
        }
    }

    private void chatScene(String scene) {
        if (ScenePainter.PHOTO.equals(scene)) controls(BLUR, STRENGTH, BRIGHTNESS, SATURATION);
        else if (ScenePainter.RAIN.equals(scene)) controls(STRENGTH, BRIGHTNESS, SATURATION);
        else if (Landscape.isPrint(scene)) controls(PRINT_OPACITY, GRAIN);
        else if (scene != null) controls(PRINT_OPACITY);
        if (scene == null) return;
        compact("Wellen", Variants.RIPPLES);
        note(details, Variants.selected(Variants.RIPPLES, host.draft()).hint);
        controls(DRIFT);
    }

    private void bubbles(Draft d) {
        compact("Farbe deiner Nachrichten", Variants.TINTS);
        if (!StageArt.glass(d)) controls(CORNER_SCALE);
        else if (Optics.CLEAR.equals(FINISH.get(d))) controls(OWN_BUBBLE_OPACITY, SURFACE_OPACITY, CORNER_SCALE);
        else controls(DEPTH, CORNER_SCALE, OWN_BUBBLE_OPACITY, SURFACE_OPACITY);
    }

    // endregion
    // region Parts

    private Rail rail(Tool window, List<Variant> cards, int width, int height) {
        Rail rail = new Rail(getContext(), art, window, width, height, new Rail.Source() {
            @Override
            public Draft draft(int index) {
                return host.draft().with(cards.get(index).values);
            }

            @Override
            public boolean isSelected(int index) {
                return cards.get(index).isIn(host.draft());
            }

            @Override
            public void onPick(int index) {
                host.onPick(host.draft().with(cards.get(index).values));
            }
        });
        for (Variant card : cards) rail.add(card.label);
        rails.add(rail);
        return rail;
    }

    private void looks() {
        List<Look> looks = host.looks();
        Rail rail = new Rail(getContext(), art, tool, 92, 122, new Rail.Source() {
            @Override
            public Draft draft(int index) {
                return looks.get(index).draft;
            }

            @Override
            public boolean isSelected(int index) {
                return looks.get(index).draft.data.equals(host.draft().data);
            }

            @Override
            public void onPick(int index) {
                host.onPick(new Draft(looks.get(index).draft.data));
            }
        });
        for (Look look : looks) {
            View card = rail.add(look.name);
            if (look.slot < 0) continue;
            card.setOnLongClickListener(v -> {
                host.onRemoveLook(look);
                return true;
            });
        }
        rail.place(saveCard());
        rails.add(rail);
        addView(rail, Ui.margins(getContext(), 0, 14, 0));
        note(this, "Ein Look gilt für Postfach, Chat und Menüs. Eigene Looks löschst du mit langem Druck.");
        rail.refresh(false);
    }

    private View saveCard() {
        LinearLayout card = Ui.column(getContext());
        SectionIcon plus = new SectionIcon(getContext(), SectionIcon.Glyph.PLUS);
        plus.setBackground(Ui.rounded(getContext(), Palette.FIELD, Palette.HAIRLINE, 18));
        card.addView(plus, Ui.MATCH, Ui.dp(getContext(), 122));
        TextView caption = Ui.label(getContext(), "Sichern", 12, Palette.MUTED);
        caption.setTypeface(Ui.MEDIUM);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
        card.addView(caption);
        card.setContentDescription("Aktuellen Look sichern");
        card.setOnClickListener(v -> host.onSaveLook());
        return card;
    }

    /** Sliders and switches in two columns. With large text they stand below each other. */
    private void controls(Object... options) {
        float font = getResources().getConfiguration().fontScale * 100;
        int columns = options.length > 1 && font <= COLUMNS_MAX_FONT_SCALE ? 2 : 1;
        LinearLayout row = null;
        for (int i = 0; i < options.length; i++) {
            if (i % columns == 0) {
                row = Ui.row(getContext());
                details.addView(row, Ui.margins(getContext(), SIDE, 9, 0));
            }
            LayoutParams size = Ui.weight();
            if (i % columns != 0) size.leftMargin = Ui.dp(getContext(), 9);
            row.addView(options[i] instanceof Range ? slider((Range) options[i]) : toggle((Toggle) options[i]), size);
        }
        if (columns == 2 && options.length % 2 == 1) {
            LayoutParams gap = Ui.weight();
            gap.leftMargin = Ui.dp(getContext(), 9);
            row.addView(new View(getContext()), gap);
        }
    }

    private View slider(Range option) {
        LevelSlider slider = new LevelSlider(getContext(), option);
        slider.setFraction((option.get(host.draft()) - option.min) / (option.max - option.min));
        slider.onCommit(host::onCommit);
        slider.setListener(fraction -> {
            float value = Math.round(100 * (option.min + (option.max - option.min) * fraction)) / 100f;
            if (option.get(host.draft()) != value) host.onLive(host.draft().with(values(option.key, value)));
        });
        return slider;
    }

    private View toggle(Toggle option) {
        LinearLayout tile = Ui.row(getContext());
        tile.setBackground(Ui.rounded(getContext(), Palette.FIELD, 0, 13));
        tile.setPadding(Ui.dp(getContext(), 13), 0, Ui.dp(getContext(), 3), 0);
        tile.setMinimumHeight(Ui.dp(getContext(), LevelSlider.HEIGHT_DP));
        TextView title = Ui.label(getContext(), option.title, 13.5f, Palette.INK);
        title.setTypeface(Ui.MEDIUM);
        tile.addView(title, Ui.weight());
        LampToggle lamp = new LampToggle(getContext());
        lamp.setOn(option.get(host.draft()));
        tile.setStateDescription(lamp.isOn() ? "An" : "Aus");
        tile.addView(lamp, Ui.dp(getContext(), 54), Ui.dp(getContext(), 44));
        tile.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            lamp.setOn(!lamp.isOn(), true);
            tile.setStateDescription(lamp.isOn() ? "An" : "Aus");
            host.onLive(host.draft().with(values(option.key, lamp.isOn())));
            host.onCommit();
            if (option == PARTICLES || option == REPLY) refresh(false);
        });
        return tile;
    }

    /** A few words next to each other, for choices the stage shows better than a card could. */
    private void compact(String title, List<Variant> choices) {
        heading(title);
        details.addView(segments(choices), Ui.margins(getContext(), SIDE, 6, 0));
    }

    /** The same with the title in front, so several choices line up below each other. */
    private void aligned(String title, List<Variant> choices) {
        if (getResources().getConfiguration().fontScale * 100 > COLUMNS_MAX_FONT_SCALE) {
            compact(title, choices);
            return;
        }
        LinearLayout row = Ui.row(getContext());
        TextView view = Ui.label(getContext(), title, 13, Palette.INK);
        view.setTypeface(Ui.MEDIUM);
        view.setAccessibilityHeading(true);
        row.addView(view, Ui.dp(getContext(), TITLE), Ui.WRAP);
        row.addView(segments(choices), Ui.weight());
        details.addView(row, Ui.margins(getContext(), SIDE, 8, 0));
    }

    private SegmentedControl segments(List<Variant> choices) {
        SegmentedControl control = new SegmentedControl(getContext(),
                choices.stream().map(choice -> choice.label).toArray(String[]::new));
        control.setSelected(choices.indexOf(Variants.selected(choices, host.draft())), false);
        control.setListener(index -> host.onPick(host.draft().with(choices.get(index).values)));
        return control;
    }

    private void heading(String title) {
        TextView view = Ui.label(getContext(), title, 13, Palette.INK);
        view.setTypeface(Ui.MEDIUM);
        view.setAccessibilityHeading(true);
        details.addView(view, Ui.margins(getContext(), SIDE, 14, 0));
    }

    private void note(LinearLayout parent, String message) {
        parent.addView(Ui.label(getContext(), message, 13, Palette.MUTED), Ui.margins(getContext(), SIDE, 10, 0));
    }

    // endregion
}
