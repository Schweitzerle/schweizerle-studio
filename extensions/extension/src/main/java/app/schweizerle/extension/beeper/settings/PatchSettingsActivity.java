package app.schweizerle.extension.beeper.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.Optics;
import app.schweizerle.extension.beeper.Opal;
import app.schweizerle.extension.beeper.DayPill;
import app.schweizerle.extension.beeper.PatchSettings;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.SchemeColors;
import app.schweizerle.extension.beeper.Surfaces;

import static app.schweizerle.extension.beeper.settings.Options.*;

/** A local draft survives recreation. Only the explicit apply action writes active settings. */
public final class PatchSettingsActivity extends Activity {
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private enum Page {
        HOME("Looks", SectionIcon.Glyph.LOOKS),
        WALL("Motive", SectionIcon.Glyph.PICTURE),
        LIST("Liste", SectionIcon.Glyph.LIST),
        CHAT("Blasen", SectionIcon.Glyph.BUBBLES),
        LAYOUT("Layout", SectionIcon.Glyph.LAYOUT);

        final String title;
        final SectionIcon.Glyph icon;
        Page(String title, SectionIcon.Glyph icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    private Draft active;
    private Draft draft;
    private History history;
    private final List<Draft> looks = new ArrayList<>();
    private final List<View> covers = new ArrayList<>();
    private final List<LinearLayout> tools = new ArrayList<>();
    private Page page = Page.HOME;
    private boolean chat;
    private int inboxSection;
    private final ArrayList<String> expanded = new ArrayList<>();
    private String picked;
    private int pickedOffset;
    private boolean comparing;
    /** Whether the preview shows the draft in dark mode. The studio itself follows Beeper. */
    private boolean night;
    private int chatSection;
    private ScrollView scroll;
    private LinearLayout controls;
    private PreviewView preview;
    private SegmentedControl tabs, layoutTabs;
    private boolean menus = true;
    private TextView apply;
    private TextView lookTitle, title;
    private SectionIcon undo, redo, compare, theme;
    private View indicator;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        night = SchemeColors.isKnown() ? SchemeColors.isDark()
                : (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
        Palette.use(night);
        active = new Draft(PatchSettings.preferences(this).getAll());
        history = saved == null ? new History(active) : (History) saved.getSerializable("history");
        draft = history.move(0);
        if (saved != null) {
            page = Page.valueOf(saved.getString("page"));
            chat = saved.getBoolean("chat");
            if (saved.containsKey("expanded")) expanded.addAll(saved.getStringArrayList("expanded"));
            menus = saved.getBoolean("menus",true);
            inboxSection = saved.getInt("inboxSection");
            chatSection = saved.getInt("chatSection");
            night = saved.getBoolean("night");
        }
        for (Preset preset : PRESETS) looks.add(new Draft(preset.values));
        getWindow().setDecorFitsSystemWindows(false);
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        build();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        history.record(draft);
        out.putSerializable("history", history);
        out.putString("page", page.name());
        out.putBoolean("chat", chat);
        out.putBoolean("menus",menus);
        out.putStringArrayList("expanded",expanded);
        out.putInt("inboxSection",inboxSection);
        out.putInt("chatSection",chatSection);
        out.putBoolean("night",night);
    }

    @Override
    public void onBackPressed() {
        back();
    }

    private void back() {
        if (active.data.equals(draft.data)) {
            finish();
        } else {
            dialog().setTitle("Änderungen übernehmen?")
                    .setMessage("Alle fünf Bereiche gehören zu einem Entwurf.")
                    .setNegativeButton("Verwerfen", (dialog, which) -> finish())
                    .setNeutralButton("Weiter bearbeiten", null)
                    .setPositiveButton("Übernehmen", (dialog, which) -> applyDraft()).show();
        }
    }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this, Palette.dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
    }

    private void applyDraft() {
        if (!active.data.equals(draft.data)) {
            if (!draft.save(PatchSettings.preferences(this).edit())) {
                Toast.makeText(this, "Speichern fehlgeschlagen", Toast.LENGTH_LONG).show();
                return;
            }
            PatchSettings.applyToHost();
        }
        finish();
    }

    private void open(Page target) {
        if (page == target) return;
        int direction = Integer.signum(target.ordinal() - page.ordinal());
        page = target;
        if (page != Page.HOME) chat = page == Page.WALL || page == Page.CHAT;
        tabs.setSelected(chat ? 1 : 0, true);
        highlight(true);
        populate();
        scroll.scrollTo(0, 0);
        controls.animate().cancel();
        controls.setTranslationX(dp(12) * direction);
        controls.setAlpha(.35f);
        controls.animate().translationX(0).alpha(1).setDuration(185).start();
    }

    private void build() {
        LinearLayout root = column();
        root.setBackgroundColor(Palette.BACKGROUND);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(edges.left, edges.top, edges.right, edges.bottom);
            return insets;
        });
        LinearLayout header = row();
        header.setPadding(dp(16), dp(6), dp(16), dp(8));
        header.addView(new MarkView(this), dp(32), dp(32));
        title = heading("Studio");
        title.setTextSize(23);
        title.setLetterSpacing(-.025f);
        title.setPadding(dp(9), 0, 0, 0);
        header.addView(title, weight());
        header.addView(icon(SectionIcon.Glyph.BOOKMARK, "Favoriten", v -> favorites()));
        apply = action("", v -> applyDraft());
        apply.setPadding(dp(14), 0, dp(14), 0);
        header.addView(apply);
        root.addView(header);

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = column();
        scroll.addView(body);
        int width = getResources().getConfiguration().screenWidthDp;
        int height = getResources().getConfiguration().screenHeightDp;
        boolean pinned = height >= 610 && getResources().getConfiguration().fontScale < 1.6f;
        LinearLayout stage = column();
        stage.setPadding(dp(16), 0, dp(16), dp(6));
        preview = new PreviewView(this, draft, false);
        preview.theme(night);
        preview.setBackground(rounded(Palette.FIELD, 0, 22));
        preview.setClipToOutline(true);
        preview.setForeground(rounded(0, Palette.FRAME, 22));
        int previewWidth = Math.min(420, width - 32);
        if (pinned) previewWidth = Math.min(previewWidth, Math.round(height * .45f));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(
                dp(previewWidth), dp(Math.round(previewWidth * 242f / 350)));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        stage.addView(preview, size);

        LinearLayout toolbar = row();
        tabs = new SegmentedControl(this, new String[]{"Postfach", "Chat"});
        tabs.setSelected(chat ? 1 : 0, false);
        tabs.setListener(i -> {
            chat = i == 1;
            updatePreview(true);
            if (page == Page.WALL) {
                scroll.scrollTo(0, 0);
                populate();
            }
        });
        toolbar.addView(tabs, weight());
        layoutTabs = new SegmentedControl(this,new String[]{"Menüs","Leisten"});
        layoutTabs.setSelected(menus ? 0 : 1,false);
        layoutTabs.setListener(i -> {
            menus = i == 0;
            populate();
            scroll.scrollTo(0,0);
        });
        toolbar.addView(layoutTabs,weight());
        undo = icon(SectionIcon.Glyph.UNDO, "Rückgängig", v -> move(-1));
        redo = icon(SectionIcon.Glyph.REDO, "Wiederholen", v -> move(1));
        compare = icon(SectionIcon.Glyph.COMPARE, "Mit aktivem Look vergleichen", v -> {
            comparing = !comparing;
            updatePreview(true);
        });
        theme = icon(SectionIcon.Glyph.THEME, "Vorschau in Hell oder Dunkel", v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            night = !night;
            preview.theme(night);
            updatePreview(true);
        });
        // Four tools and both tabs have to fit next to each other on a small phone.
        int tool = dp(width < 350 ? 40 : 44);
        for (SectionIcon icon : new SectionIcon[]{undo, redo, compare, theme}) icon.getLayoutParams().width = tool;
        toolbar.addView(theme);
        toolbar.addView(undo);
        toolbar.addView(redo);
        toolbar.addView(compare);
        stage.addView(toolbar, margins(9, 0));
        if (pinned) root.addView(stage);
        else body.addView(stage);
        controls = column();
        controls.setPadding(dp(16), 0, dp(16), dp(18));
        body.addView(controls);
        root.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1));
        root.addView(navigation());
        populate();
        setContentView(root);
        int bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        root.post(() -> {
            WindowInsetsController system = getWindow().getInsetsController();
            if (system != null) system.setSystemBarsAppearance(Palette.dark ? 0 : bars, bars);
        });
    }

    private SectionIcon icon(SectionIcon.Glyph glyph, String name, View.OnClickListener click) {
        SectionIcon icon = new SectionIcon(this, glyph);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        icon.setContentDescription(name);
        icon.setOnClickListener(click);
        return icon;
    }

    private View navigation() {
        LinearLayout nav = column();
        nav.setBackgroundColor(Palette.CARD);
        indicator = new View(this);
        indicator.setBackground(rounded(Palette.ACCENT, 0, 2));
        nav.addView(indicator, dp(30), dp(3));
        LinearLayout strip = row();
        for (Page item : Page.values()) {
            LinearLayout button = column();
            button.setGravity(Gravity.CENTER);
            button.setPadding(0, dp(6), 0, dp(9));
            button.setMinimumHeight(dp(66));
            button.addView(new SectionIcon(this, item.icon), dp(32), dp(32));
            TextView name = label(item.title, 12, Palette.MUTED);
            name.setGravity(Gravity.CENTER);
            name.setTypeface(MEDIUM);
            button.addView(name);
            button.setOnClickListener(v -> {
                if (page != item) v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                open(item);
            });
            strip.addView(button, weight());
            tools.add(button);
        }
        strip.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> highlight(false));
        nav.addView(strip);
        return nav;
    }

    private void highlight(boolean animate) {
        for (int i = 0; i < tools.size(); i++) {
            LinearLayout button = tools.get(i);
            boolean selected = i == page.ordinal();
            button.setSelected(selected);
            ((TextView) button.getChildAt(1)).setTextColor(selected ? Palette.ACCENT : Palette.MUTED);
            if (selected) {
                float x = button.getLeft() + (button.getWidth() - indicator.getWidth()) / 2f;
                indicator.animate().cancel();
                if (animate) indicator.animate().translationX(x).setDuration(220).start();
                else indicator.setTranslationX(x);
            }
        }
    }

    private void move(int direction) {
        draft = history.move(direction);
        populate();
    }

    private void commitStep() {
        history.record(draft);
        updateActions();
    }

    private void updateActions() {
        boolean changed = !active.data.equals(draft.data);
        if (apply.getBackground() == null || apply.isSelected() != changed) {
            apply.setSelected(changed);
            apply.setText(changed ? "Übernehmen" : "Fertig");
            apply.setTextColor(changed ? Palette.ON_ACCENT : Palette.ACCENT);
            apply.setBackground(rounded(changed ? Palette.ACCENT : Palette.BUTTON, 0, 15));
        }
        enable(undo, history.canUndo());
        enable(redo, history.canRedo());
        enable(compare, changed);
    }

    private void enable(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : .32f);
    }

    private void updatePreview(boolean animate) {
        boolean layout = page == Page.LAYOUT;
        tabs.setVisibility(layout ? View.GONE : View.VISIBLE);
        layoutTabs.setVisibility(layout ? View.VISIBLE : View.GONE);
        preview.update(comparing ? active : draft, chat, animate, layout && menus);
        title.setText(comparing ? "Vorher" : "Studio");
        compare.setSelected(comparing);
        theme.setSelected(night);
        theme.setStateDescription(night ? "Dunkel" : "Hell");
        compare.setStateDescription(comparing ? "Aktiver Look" : "Entwurf");
        if (lookTitle != null) lookTitle.setText(comparing ? "Vorher" : currentName());
    }

    private String currentName() {
        for (int i = 0; i < looks.size(); i++) {
            if (looks.get(i).data.equals(draft.data)) return PRESETS.get(i).name;
        }
        return "Eigener Look";
    }

    private void populate() {
        controls.removeAllViews();
        covers.clear();
        lookTitle = null;
        if (page == Page.HOME) {
            home();
        } else {
            LinearLayout panel = column();
            panel.setBackground(rounded(Palette.CARD, Palette.HAIRLINE, 20));
            panel.setPadding(dp(16), dp(8), dp(16), dp(12));
            controls.addView(panel, margins(12, 0));
            if (Build.VERSION.SDK_INT < 33 && (page == Page.WALL || (page == Page.LAYOUT && !menus))) {
                note(panel, "Motive und transparente Leisten benötigen Android 13 oder höher.");
                if (page == Page.LAYOUT) slider(panel, CORNER_SCALE);
                refresh(false);
                return;
            }
            switch (page) {
                case WALL:
                    if (chat) {
                        toggle(panel, BACKDROP);
                        if (!BACKDROP.get(draft)) {
                            panel.addView(contactAction());
                            break;
                        }
                        choice(panel, CHAT_SCENE);
                        if (Landscape.PHOTO.equals(CHAT_SCENE.get(draft))) {
                            slider(panel, BLUR);
                            slider(panel, STRENGTH);
                            slider(panel, BRIGHTNESS);
                            slider(panel, SATURATION);
                            note(panel, "Jeder Chat nutzt sein eigenes Profilbild. Der Patch liest den Bildausschnitt im Chatkopf und sucht lokal im Avatar-Cache. Hier siehst du Beispielfarben.");
                        } else if (Opal.SCENE.equals(CHAT_SCENE.get(draft))) slider(panel, PRINT_OPACITY);
                        else printControls(panel);
                        toggle(panel, DRIFT);
                    } else {
                        if (!GLASS_BARS.get(draft)) {
                            note(panel, "Das Motiv wird sichtbar, wenn du transparente Flächen aktivierst.");
                            panel.addView(action("Transparente Flächen aktivieren", v -> {
                                draft.data.put(GLASS_BARS.key, true);
                                commitStep();
                                populate();
                            }));
                            break;
                        }
                        choice(panel, LIST_BACKGROUND);
                        if (Landscape.isPrint(LIST_BACKGROUND.get(draft))) printControls(panel);
                    }
                    break;
                case LIST:
                    inboxControls(panel);
                    break;
                case CHAT:
                    SegmentedControl parts = new SegmentedControl(this, new String[]{"Nachrichten", "Datum & Antwort"});
                    parts.setSelected(chatSection, false);
                    parts.setListener(section -> {
                        chatSection = section;
                        showChat();
                        populate();
                        scroll.scrollTo(0, 0);
                    });
                    panel.addView(parts, margins(6, 5));
                    if (chatSection == 1) {
                        momentControls(panel);
                        break;
                    }
                    if (Build.VERSION.SDK_INT >= 33) panel.addView(contactAction(), margins(6, 2));
                    choice(panel, BUBBLE_TINT);
                    choice(panel, MATERIAL);
                    if (Surfaces.MATERIAL_GLASS.equals(MATERIAL.get(draft))) {
                        if (Build.VERSION.SDK_INT >= 33) {
                            choice(panel, FINISH);
                            if (!Optics.CLEAR.equals(FINISH.get(draft))) slider(panel, DEPTH);
                        }
                        slider(panel, OWN_BUBBLE_OPACITY);
                        slider(panel, SURFACE_OPACITY);
                        note(panel, "Eigene Blasenfarben in Beeper können diese Werte überschreiben.");
                    }
                    if (Build.VERSION.SDK_INT >= 33 && (!BACKDROP.get(draft)
                            || !Surfaces.MATERIAL_GLASS.equals(MATERIAL.get(draft)))) {
                        TextView tryOpal = action("Opal und Prisma testen", v -> {
                            draft.tryOpal();
                            commitStep();
                            chat = true;
                            tabs.setSelected(1, true);
                            populate();
                            scroll.scrollTo(0, 0);
                        });
                        tryOpal.setBackground(rounded(Palette.BUTTON, 0, 14));
                        panel.addView(tryOpal, margins(12, 4));
                        note(panel, "Zeigt bewegte Lichtbänder und Glas in der Vorschau. Ein Schritt zurück macht beides rückgängig.");
                    }
                    break;
                case LAYOUT:
                    if (menus) {
                        choice(panel,TILES);
                        choice(panel,POPUP);
                        if (!"original".equals(TILES.get(draft)) || !"original".equals(POPUP.get(draft)))
                            slider(panel,MENU_TINT);
                        note(panel,"„Liste“ übernimmt deinen Zeilenstil mit den Farben des Beeper-Themes. „Beeper“ behält die bisherigen Flächen.");
                        break;
                    }
                    toggle(panel, GLASS_BARS);
                    if (GLASS_BARS.get(draft)) {
                        headerControls(panel);
                        note(panel, "Im Chat reicht das Kontaktbild oder Motiv bis an den oberen Rand.");
                    }

                    slider(panel, CORNER_SCALE);
                    note(panel, "100 % entspricht den Radien deines Beeper-Themes.");
                    break;
            }
        }
        refresh(false);
    }

    private View contactAction() {
        boolean activePhoto = BACKDROP.get(draft) && Landscape.PHOTO.equals(CHAT_SCENE.get(draft));
        TextView button = action(activePhoto ? "Profilbild und Unschärfe" : "Profilbild als Chat-Hintergrund", v -> {
            if (!activePhoto) {
                draft.useContact();
                commitStep();
            }
            if (page != Page.WALL) open(Page.WALL);
            else populate();
            scroll.scrollTo(0, 0);
        });
        button.setBackground(rounded(Palette.BUTTON, 0, 14));
        return button;
    }

    private void showInbox() {
        if (!chat) return;
        chat = false;
        tabs.setSelected(0, true);
    }

    private void showChat() {
        if (chat) return;
        chat = true;
        tabs.setSelected(1, true);
    }

    private void momentControls(LinearLayout panel) {
        if (Build.VERSION.SDK_INT < 33) {
            note(panel, "Datum und Antwort-Geste benötigen Android 13 oder höher.");
            return;
        }
        choice(panel, DAY_STYLE);
        String style = DAY_STYLE.get(draft);
        note(panel, DayPill.SKY.equals(style)
                ? "Das Datum trägt das Licht der Uhrzeit. Sonne und Mond wandern beim Scrollen durch den Tag. Streiche in der Vorschau über das Datum. Über neuen Nachrichten geht ein Lichtstreifen auf."
                : DayPill.GLASS.equals(style)
                ? "Glas in der Farbe des Profilbilds. Beim Tageswechsel läuft ein Lichtstreifen darüber."
                : "Beeper zeichnet Datum und Trennlinie im Original.");
        if (!DayPill.ORIGINAL.equals(style)) toggle(panel, DAY_TICK);
        toggle(panel, REPLY);
        if (REPLY.get(draft)) note(panel, "Ziehe in der Vorschau eine Nachricht zur Seite.");
    }

    private void inboxControls(LinearLayout panel) {
        SegmentedControl parts = new SegmentedControl(this,new String[]{"Zeilen","Material","Kopfzeile"});
        parts.setSelected(inboxSection,false);
        parts.setListener(section -> {
            inboxSection = section;
            showInbox();
            populate();
            scroll.scrollTo(0,0);
        });
        panel.addView(parts,margins(6,5));
        if (inboxSection == 2) {
            if (Build.VERSION.SDK_INT < 33) {
                note(panel,"Die Kopfzeile benötigt Android 13 oder höher.");
                return;
            }
            if (!GLASS_BARS.get(draft)) toggle(panel,GLASS_BARS);
            else headerControls(panel);
        } else if (inboxSection == 1) {
            gallery(panel,INBOX_FINISH,new String[]{
                    "Nur die gewählte Zeilenform und ihre Profilfarben.",
                    "Ein leicht gedrehter Rahmen aus warmem Fotopapier mit Klebestreifen.",
                    "Raue Ränder, Falten und feine Fasern wie in einem alten Skizzenbuch.",
                    "Weicher Filz mit gestickter Naht und eingefasstem Profilbild.",
                    "Leuchtende Leiterbahnen und eine Skyline über dem Postfach.",
                    "Goldene Umlaufbahnen, Sternenstaub und eine Mondsichel.",
                    "Kirschblüten am Profilbild und Blätter, die im Wind tanzen.",
                    "Türkise Strömungen und aufsteigende Luftblasen."
            });
            if (!InboxFinish.NONE.equals(INBOX_FINISH.get(draft))) {
                slider(panel,INBOX_DETAIL);
                if (InboxFinish.animated(INBOX_FINISH.get(draft))) particleControls(panel);
                if (RowGlass.LIST_OFF.equals(LIST_STYLE.get(draft))) {
                    note(panel,"Bei Originalzeilen bleibt das Material auf die Kopfzeile beschränkt.");
                }
            }
        } else {
            inboxStyles(panel);
            if (!RowGlass.LIST_OFF.equals(LIST_STYLE.get(draft))) {
                slider(panel,PROFILE_MIX);
                note(panel,"Links bleibt die Themefarbe. Rechts kommen beide Farbtöne aus dem Profilbild.");
                slider(panel,LIST_TINT);
            }
            choice(panel,BADGE_STYLE);
        }
    }

    private void particleControls(LinearLayout panel) {
        toggle(panel,PARTICLES);
        if (PARTICLES.get(draft)) {
            slider(panel,DENSITY);
            slider(panel,FORCE);
            note(panel,"Bei 0 % Fingerkraft treiben die Partikel ungestört weiter.");
        }
    }

    private void headerControls(LinearLayout panel) {
        gallery(panel,BAR_STYLE,new String[]{
                "Die Farben folgen beim Scrollen den oberen Chats. Tippe auf die Vorschau zum Ausprobieren.",
                "Ein weicher Verlauf aus den Themefarben ohne Wellen.",
                "Geschwungene Lichtbänder. Das ist der bisherige Verlauf.",
                "Ruhige Fläche mit feiner Unterkante.",
                "Eine schwebende Leiste mit abgerundeten Ecken.",
                "Das Postfachmotiv reicht ohne zusätzliche Ebene bis nach oben."
        });
        String mode = BAR_STYLE.get(draft);
        if (Surfaces.BARS_CONTACT.equals(mode) || Surfaces.BARS_MIST.equals(mode)
                || Surfaces.BARS_FADE.equals(mode)) {
            slider(panel,HEADER_LIGHT);
            slider(panel,HEADER_REACH);
        }
        if (!Surfaces.BARS_CLEAR.equals(mode)) {
            toggle(panel,LINK_FINISH);
            if (!LINK_FINISH.get(draft)) {
                gallery(panel,HEADER_FINISH,new String[]{
                        "Ohne Dekor.", "Drei belichtete Bilder auf einem Filmstreifen.",
                        "Eine gefaltete Papierschwalbe.", "Eine handgenähte Linie.",
                        "Die Lichter der Stadt.", "Ein goldener Mond und sein Sternenfeld.",
                        "Ein Zweig mit Kirschblüten.", "Eine Strömung aus Licht und Luftblasen."
                });
                if (!InboxFinish.NONE.equals(HEADER_FINISH.get(draft))) slider(panel,HEADER_DETAIL);
                if (InboxFinish.animated(HEADER_FINISH.get(draft))) particleControls(panel);
            }
        }
    }

    private void inboxStyles(LinearLayout panel) {
        String[] explain = {
                "Lichtwellen in den Farben des Profilbilds.",
                "Zwei feine Lichtbögen verbinden die Profilbilder.",
                "Das Profilbild sitzt in einer geschliffenen Glaslinse.",
                "Sanft getönte Karten mit einer schmalen Lichtkante.",
                "Ein Lichtstreifen hebt ungelesene Chats hervor.",
                "Zwei Farben leuchten vom Profilbild bis zur Uhrzeit.",
                "Feine Linien laufen an beiden Enden aus.",
                "Eine durchgehende Glasfläche verbindet die Zeilen.",
                "Beeper zeichnet die Zeilen im Original."
        };
        gallery(panel,LIST_STYLE,explain);
    }

    private void gallery(LinearLayout panel, Choice option, String[] explain) {
        int current = java.util.Arrays.asList(option.values).indexOf(option.get(draft));
        boolean all = expanded.contains(option.key);
        LinearLayout heading = row();
        String category = option==LIST_STYLE ? "Zeilenstil" : option==BAR_STYLE ? "Kopfzeile"
                : option==HEADER_FINISH ? "Dekor" : "Material";
        TextView name = label(category+"  ·  "+option.labels[current],14,Palette.INK);
        name.setTypeface(MEDIUM);
        heading.addView(name,weight());
        TextView more = action(all ? "Kompakt" : "Alle " + option.values.length, v -> {
            if (all) expanded.remove(option.key);
            else expanded.add(option.key);
            populate();
        });
        more.setTextSize(13);
        more.setMinimumWidth(dp(60));
        more.setContentDescription((all ? "Vorschaukarussell für " : "Alle Varianten für ") + name.getText());
        heading.addView(more);
        panel.addView(heading);

        int columns = getResources().getConfiguration().fontScale > 1.25f
                || getResources().getConfiguration().screenWidthDp < 350 ? 2 : 3;
        int tileWidth = dp(Math.round(115 * Math.max(1,getResources().getConfiguration().fontScale)));
        HorizontalScrollView rail = all ? null : new HorizontalScrollView(this);
        LinearLayout strip = row();
        if (rail != null) {
            rail.setHorizontalScrollBarEnabled(false);
            rail.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            rail.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            rail.addView(strip);
            panel.addView(rail,margins(0,0));
        }
        for (int i=0; i<option.values.length; i++) {
            if (all && i%columns==0) {
                strip=row();
                panel.addView(strip,margins(i==0 ? 0 : 7,0));
            }
            int index=i;
            boolean selected=i==current;
            LinearLayout tile=column();
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(4),dp(4),dp(4),dp(5));
            tile.setBackground(rounded(selected ? Palette.RAISED : Palette.FIELD,
                    selected ? Palette.ACCENT : Palette.HAIRLINE,15));
            StyleSample sample=new StyleSample(this,option,i);
            sample.setBackground(rounded(Palette.FIELD,0,11));
            sample.setClipToOutline(true);
            tile.addView(sample,MATCH,dp(all ? 46 : 58));
            TextView caption=label(option.labels[i],13,selected ? Palette.ACCENT : Palette.INK);
            caption.setTypeface(MEDIUM);
            caption.setGravity(Gravity.CENTER);
            tile.addView(caption,margins(5,0));
            tile.setContentDescription(option.labels[i]+", "+(i+1)+" von "+option.values.length);
            tile.setSelected(selected);
            tile.setFocusable(true);
            tile.setOnClickListener(v -> {
                if (index==current) return;
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                showInbox();
                if (rail!=null) {
                    picked=option.key;
                    pickedOffset=rail.getScrollX();
                }
                draft.data.put(option.key,option.values[index]);
                commitStep();
                populate();
                updatePreview(true);
            });
            LinearLayout.LayoutParams lp=all ? weight() : new LinearLayout.LayoutParams(tileWidth,WRAP);
            if (all ? i%columns!=0 : i>0) lp.leftMargin=dp(7);
            strip.addView(tile,lp);
        }
        if (all) {
            for (int i=strip.getChildCount();i<columns;i++) {
                LinearLayout.LayoutParams gap=weight();
                gap.leftMargin=dp(7);
                strip.addView(new View(this),gap);
            }
        } else {
            // Opening, undo and rotation reveal the selection. A tap keeps the rail under
            // the finger, except when a partially visible swatch needs to come into view.
            View active=strip.getChildAt(current);
            int offset=option.key.equals(picked) ? pickedOffset : -1;
            if (offset>=0) picked=null;
            rail.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override public void onLayoutChange(View view,int l,int t,int r,int b,int ol,int ot,int or,int ob) {
                    if (r<=l) return;
                    rail.removeOnLayoutChangeListener(this);
                    if (offset<0) rail.scrollTo((active.getLeft()+active.getRight()-rail.getWidth())/2,0);
                    else {
                        rail.scrollTo(offset,0);
                        int target=Math.max(active.getRight()-rail.getWidth(),Math.min(active.getLeft(),offset));
                        if (Landscape.motion(true)) rail.smoothScrollTo(target,0);
                        else rail.scrollTo(target,0);
                    }
                }
            });
        }
        note(panel,explain[current]);
    }

    private void printControls(LinearLayout panel) {
        slider(panel, PRINT_OPACITY);
        slider(panel, GRAIN);
        note(panel, "Die Deckkraft gilt für alle Motive außer Profilbildern und Aurora. Fjord und Düne teilen sich die Körnung.");
    }

    private void home() {
        LinearLayout heading = row();
        heading.addView(heading("Looks"), weight());
        lookTitle = label("", 14, Palette.ACCENT);
        heading.addView(lookTitle);
        controls.addView(heading, margins(6, 4));
        int columns = getResources().getConfiguration().screenWidthDp < 350
                || getResources().getConfiguration().fontScale > 1.3f ? 2 : 3;
        LinearLayout strip = null;
        for (int i = 0; i < PRESETS.size(); i++) {
            if (i % columns == 0) {
                strip = row();
                controls.addView(strip, margins(10, 0));
            }
            Draft look = looks.get(i);
            String name = PRESETS.get(i).name;
            LinearLayout card = column();
            card.setPadding(dp(4), dp(4), dp(4), dp(8));
            PreviewView cover = new PreviewView(this, look, true);
            cover.setBackground(rounded(Palette.FIELD, 0, 12));
            cover.setClipToOutline(true);
            card.addView(cover, MATCH, dp(79));
            TextView text = label(name, 14, Palette.INK);
            text.setGravity(Gravity.CENTER);
            text.setTypeface(MEDIUM);
            card.addView(text, margins(7, 0));
            card.setContentDescription(name);
            card.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                draft = new Draft(look.data);
                commitStep();
                refresh(true);
            });
            covers.add(card);
            LinearLayout.LayoutParams size = weight();
            if (i % columns != 0) size.leftMargin = dp(10);
            strip.addView(card, size);
        }
        controls.addView(action("Meine Favoriten", v -> favorites()), margins(8, 0));
    }

    private void refresh(boolean animate) {
        comparing = false;
        updatePreview(animate);
        updateActions();
        for (int i = 0; i < covers.size(); i++) {
            boolean selected = looks.get(i).data.equals(draft.data);
            View card = covers.get(i);
            if (card.getBackground() == null || card.isSelected() != selected) {
                card.setSelected(selected);
                card.setBackground(rounded(selected ? Palette.ACCENT_SOFT : Palette.CARD,
                        selected ? Palette.ACCENT : Palette.HAIRLINE, 16));
            }
        }
    }

    private void favorites() {
        String[] names = new String[3];
        SharedPreferences[] slots = new SharedPreferences[3];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = getSharedPreferences("schweizerle_look_" + i, MODE_PRIVATE);
            names[i] = "Favorit " + (i + 1) + "   ·   " + slots[i].getString("name", "Frei");
        }
        dialog().setTitle("Meine Looks").setItems(names, (dialog, i) -> {
            SharedPreferences slot = slots[i];
            AlertDialog.Builder choice = dialog().setTitle("Favorit " + (i + 1));
            if (slot.contains("name")) {
                choice.setPositiveButton("Laden", (d, w) -> {
                    draft = new Draft(slot.getAll());
                    commitStep();
                    populate();
                });
            }
            choice.setMessage(slot.contains("name") ? "Gespeicherten Look laden oder durch den aktuellen Entwurf ersetzen?"
                    : "Aktuellen Entwurf auf diesem Gerät speichern?");
            choice.setNeutralButton(slot.contains("name") ? "Ersetzen" : "Speichern", (d, w) -> {
                String name = currentName();
                boolean ok = draft.save(slot.edit().putString("name", name));
                Toast.makeText(this, ok ? "Look gespeichert" : "Speichern fehlgeschlagen", Toast.LENGTH_SHORT).show();
            });
            choice.setNegativeButton("Abbrechen", null).show();
        }).show();
    }

    private void toggle(LinearLayout panel, Toggle option) {
        LinearLayout item = row();
        LinearLayout labels = column();
        labels.addView(label(option.title, 16, Palette.INK));
        labels.addView(label(option.summary, 13, Palette.MUTED));
        item.addView(labels, weight());
        item.setMinimumHeight(dp(72));
        LampToggle lamp = new LampToggle(this);
        lamp.setOn(option.get(draft));
        item.setStateDescription(lamp.isOn() ? "An" : "Aus");
        item.addView(lamp, dp(56), dp(44));
        item.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            lamp.setOn(!lamp.isOn(), true);
            item.setStateDescription(lamp.isOn() ? "An" : "Aus");
            draft.data.put(option.key, lamp.isOn());
            commitStep();
            if (option == BACKDROP || option == GLASS_BARS || option == LINK_FINISH || option == PARTICLES) populate();
            else refresh(false);
        });
        panel.addView(item);
    }

    private void choice(LinearLayout panel, Choice option) {
        panel.addView(label(option.title, 15, Palette.INK), margins(10, 7));
        SegmentedControl control = new SegmentedControl(this, option.labels);
        control.setSelected(java.util.Arrays.asList(option.values).indexOf(option.get(draft)), false);
        control.setListener(index -> {
            if (option == BAR_STYLE) showInbox();
            draft.data.put(option.key, option.values[index]);
            commitStep();
            if (option == BADGE_STYLE || option == BAR_STYLE || option == BUBBLE_TINT) refresh(true);
            else populate();
        });
        panel.addView(control, margins(0, 8));
    }

    private void slider(LinearLayout panel, Range option) {
        LinearLayout labels = row();
        labels.addView(label(option.title, 15, Palette.INK), weight());
        TextView value = label(Math.round(option.get(draft) * 100) + " %", 14, Palette.ACCENT);
        value.setFontFeatureSettings("tnum");
        labels.addView(value);
        panel.addView(labels, margins(14, 0));
        LineSlider slider = new LineSlider(this, option);
        slider.setFraction((option.get(draft) - option.min) / (option.max - option.min));
        slider.onCommit(this::commitStep);
        slider.setListener(fraction -> {
            int percent = Math.round(100 * (option.min + (option.max - option.min) * fraction));
            if (option.get(draft) == percent / 100f) return;
            if (option == LIST_TINT || option == PROFILE_MIX || option == INBOX_DETAIL || option == FORCE || option == DENSITY
                    || option == HEADER_LIGHT || option == HEADER_DETAIL || option == HEADER_REACH) showInbox();
            draft.data.put(option.key, percent / 100f);
            value.setText(percent + " %");
            refresh(false);
        });
        panel.addView(slider, MATCH, dp(48));
    }

    private void note(LinearLayout panel, String message) {
        panel.addView(label(message, 13, Palette.MUTED), margins(10, 10));
    }

    private TextView heading(String text) {
        TextView title = label(text, 19, Palette.INK);
        title.setAccessibilityHeading(true);
        title.setTypeface(MEDIUM);
        return title;
    }

    private TextView action(String title, View.OnClickListener click) {
        TextView view = label(title, 14, Palette.ACCENT);
        view.setGravity(Gravity.CENTER);
        view.setMinimumHeight(dp(48));
        view.setTypeface(MEDIUM);
        view.setOnClickListener(click);
        return view;
    }

    private TextView label(String value, int sizeSp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        return view;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, WRAP, 1);
    }

    private LinearLayout.LayoutParams margins(int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        params.setMargins(0, dp(top), 0, dp(bottom));
        return params;
    }

    private GradientDrawable rounded(int fill, int edge, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        if (edge != 0) shape.setStroke(edge == Palette.ACCENT ? dp(2) : Math.max(1, dp(1) / 2), edge);
        return shape;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
