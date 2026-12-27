package app.schweizerle.extension.beeper.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import app.schweizerle.extension.beeper.Landscape;
import app.schweizerle.extension.beeper.PatchSettings;
import app.schweizerle.extension.beeper.SchemeColors;

import static app.schweizerle.extension.beeper.settings.Options.*;

/**
 * The studio: a live picture of Beeper, below it the tools of the shown screen and the options of
 * one tool. Everything is a draft until it is applied, and the draft survives recreation.
 */
public final class PatchSettingsActivity extends Activity implements ToolPanel.Host {
    private static final int SLOTS = 3, ICON_DP = 44;
    private static final float PANEL_DP = 272f, PANEL_SHARE = .335f;
    private static final String SLOT_FILE = "schweizerle_look_", SLOT_NAME = "name";

    private Draft active, draft;
    private History history;
    private Tool tool = Tool.INBOX_LOOKS;
    private final Map<Tool.Screen, Tool> lastTool = new EnumMap<>(Tool.Screen.class);
    /** Whether the stage shows dark mode. The studio itself follows Beeper. */
    private boolean night;
    private StageView stage;
    private ToolPanel panel;
    private ScrollView scroll;
    private LinearLayout dockHolder;
    private TabStrip screens, dock;
    private TextView lookName, apply;
    private SectionIcon undo, redo, compare, theme;

    // region Lifecycle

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
            tool = Tool.valueOf(saved.getString("tool"));
            night = saved.getBoolean("night");
        }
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
        out.putString("tool", tool.name());
        out.putBoolean("night", night);
    }

    @Override
    public void onBackPressed() {
        back();
    }

    private void back() {
        if (active.data.equals(draft.data)) {
            finish();
            return;
        }
        dialog().setTitle("Look übernehmen?")
                .setMessage("Du hast " + currentName() + " noch nicht übernommen.")
                .setNegativeButton("Verwerfen", (dialog, which) -> finish())
                .setNeutralButton("Weiter bearbeiten", null)
                .setPositiveButton("Übernehmen", (dialog, which) -> applyDraft()).show();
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

    // endregion
    // region Layout

    private void build() {
        Configuration size = getResources().getConfiguration();
        boolean wide = size.screenWidthDp > size.screenHeightDp && size.screenWidthDp >= 560;
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Palette.BACKGROUND);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(edges.left, edges.top, edges.right, edges.bottom);
            return insets;
        });
        root.addView(topBar());
        stage = new StageView(this, draft, active, tool.screen, night, this::pickedOnStage);
        stage.setBackground(Ui.rounded(this, Palette.FIELD, 0, 26));
        stage.setForeground(Ui.rounded(this, 0, Palette.HAIRLINE, 26));
        LinearLayout desk = Ui.column(this);
        desk.addView(screenBar());
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(Ui.dp(this, 22));
        int panelHeight = Ui.dp(this, Math.min(PANEL_DP, size.screenHeightDp * PANEL_SHARE));
        LinearLayout sheet = Ui.column(this);
        sheet.setBackgroundColor(Palette.CARD);
        sheet.addView(scroll, wide ? new LinearLayout.LayoutParams(Ui.MATCH, 0, 1)
                : new LinearLayout.LayoutParams(Ui.MATCH, panelHeight));
        dockHolder = Ui.column(this);
        sheet.addView(dockHolder);
        desk.addView(sheet, wide ? new LinearLayout.LayoutParams(Ui.MATCH, 0, 1) : new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        LinearLayout.LayoutParams stageSize = wide ? new LinearLayout.LayoutParams(0, Ui.MATCH, 1)
                : new LinearLayout.LayoutParams(Ui.MATCH, 0, 1);
        stageSize.setMargins(Ui.dp(this, 14), 0, Ui.dp(this, 14), wide ? Ui.dp(this, 14) : 0);
        LinearLayout body = root;
        if (wide) {
            body = Ui.row(this);
            root.addView(body, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1));
        }
        body.addView(stage, stageSize);
        body.addView(desk, wide ? new LinearLayout.LayoutParams(0, Ui.MATCH, 1) : new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        buildPanel();
        buildDock();
        updateActions();
        setContentView(root);
        root.post(this::styleSystemBars);
    }

    private void styleSystemBars() {
        int bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        WindowInsetsController system = getWindow().getInsetsController();
        if (system != null) system.setSystemBarsAppearance(Palette.dark ? 0 : bars, bars);
    }

    private View topBar() {
        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 10));
        bar.addView(new MarkView(this), Ui.dp(this, 30), Ui.dp(this, 30));
        LinearLayout names = Ui.column(this);
        names.setPadding(Ui.dp(this, 11), 0, 0, 0);
        TextView title = Ui.label(this, "Studio", 18, Palette.INK);
        title.setTypeface(Ui.MEDIUM);
        title.setAccessibilityHeading(true);
        names.addView(title);
        lookName = Ui.label(this, "", 13, Palette.MUTED);
        lookName.setSingleLine();
        names.addView(lookName);
        bar.addView(names, Ui.weight());
        undo = icon(SectionIcon.Glyph.UNDO, "Rückgängig", v -> step(-1));
        redo = icon(SectionIcon.Glyph.REDO, "Wiederholen", v -> step(1));
        bar.addView(undo);
        bar.addView(redo);
        apply = Ui.label(this, "", 14.5f, Palette.ACCENT);
        apply.setTypeface(Ui.MEDIUM);
        apply.setGravity(Gravity.CENTER);
        apply.setMinimumHeight(Ui.dp(this, 44));
        apply.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        apply.setOnClickListener(v -> applyDraft());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
        size.leftMargin = Ui.dp(this, 6);
        bar.addView(apply, size);
        return bar;
    }

    private View screenBar() {
        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2));
        Tool.Screen[] all = Tool.Screen.values();
        String[] titles = new String[all.length];
        for (int i = 0; i < all.length; i++) titles[i] = all[i].title;
        screens = new TabStrip(this, titles, null, index -> {
            if (all[index] != tool.screen) open(lastTool.getOrDefault(all[index], all[index].tools().get(0)), true);
        });
        screens.select(tool.screen.ordinal(), false);
        bar.addView(screens);
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        compare = icon(SectionIcon.Glyph.COMPARE, "Mit dem aktiven Look vergleichen", v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            stage.compare(!stage.isComparing());
            updateActions();
        });
        theme = icon(SectionIcon.Glyph.THEME, "Vorschau in Hell oder Dunkel", v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            night = !night;
            stage.theme(night, 1f, 1f);
            buildPanel();
            updateActions();
        });
        bar.addView(compare);
        bar.addView(theme);
        return bar;
    }

    private SectionIcon icon(SectionIcon.Glyph glyph, String name, View.OnClickListener click) {
        SectionIcon icon = new SectionIcon(this, glyph);
        icon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, ICON_DP), Ui.dp(this, ICON_DP)));
        icon.setContentDescription(name);
        icon.setOnClickListener(click);
        return icon;
    }

    private void buildPanel() {
        panel = new ToolPanel(this, this, night);
        scroll.removeAllViews();
        scroll.addView(panel);
        panel.show(tool);
    }

    private void buildDock() {
        List<Tool> tools = tool.screen.tools();
        String[] titles = new String[tools.size()];
        SectionIcon.Glyph[] glyphs = new SectionIcon.Glyph[tools.size()];
        for (int i = 0; i < titles.length; i++) {
            titles[i] = tools.get(i).title;
            glyphs[i] = tools.get(i).glyph;
        }
        dock = new TabStrip(this, titles, glyphs, index -> open(tools.get(index), true));
        dock.select(tools.indexOf(tool), false);
        dockHolder.removeAllViews();
        dockHolder.addView(dock, new LinearLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
    }

    // endregion
    // region Tools

    private void pickedOnStage(Tool picked) {
        if (picked != tool) stage.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        open(picked, true);
    }

    private void open(Tool next, boolean focus) {
        boolean moved = next.screen != tool.screen, changed = next != tool;
        int direction = Integer.signum(next.ordinal() - tool.ordinal());
        lastTool.put(tool.screen, tool);
        tool = next;
        if (moved) {
            screens.select(tool.screen.ordinal(), true);
            buildDock();
            stage.reveal(draft, tool.screen, .14f + .22f * tool.screen.ordinal(), 1f);
        } else {
            dock.select(tool.screen.tools().indexOf(tool), true);
        }
        stage.prepare(tool);
        if (focus && !moved) stage.focus(tool);
        if (!changed) return;
        panel.show(tool);
        scroll.scrollTo(0, 0);
        slideIn(direction);
    }

    private void slideIn(int direction) {
        panel.animate().cancel();
        if (!Landscape.motion(true)) return;
        panel.setTranslationX(Ui.dp(this, 22) * direction);
        panel.setAlpha(.2f);
        panel.animate().translationX(0).alpha(1).setDuration(210).start();
    }

    private void step(int direction) {
        draft = history.move(direction);
        stage.reveal(draft, tool.screen, .72f, 0f);
        panel.refresh(true);
        updateActions();
    }

    @Override
    public Draft draft() {
        return draft;
    }

    @Override
    public void onLive(Draft next) {
        draft = next;
        if (stage.isComparing()) stage.compare(false);
        stage.update(draft);
        updateActions();
    }

    @Override
    public void onCommit() {
        history.record(draft);
        panel.refreshPictures();
        updateActions();
    }

    @Override
    public void onPick(Draft next) {
        draft = next;
        history.record(draft);
        stage.compare(false);
        if (tool == Tool.CHAT_SCENE) stage.revealFromAvatar(draft);
        else stage.reveal(draft, tool.screen, .5f, 1f);
        panel.refresh(!tool.isLooks());
        updateActions();
    }

    private void updateActions() {
        boolean changed = !active.data.equals(draft.data);
        apply.setText(changed ? "Übernehmen" : "Fertig");
        apply.setTextColor(changed ? Palette.ON_ACCENT : Palette.ACCENT);
        apply.setBackground(Ui.rounded(this, changed ? Palette.ACCENT : Palette.BUTTON, 0, 13));
        enable(undo, history.canUndo());
        enable(redo, history.canRedo());
        enable(compare, changed);
        compare.setSelected(stage.isComparing());
        compare.setStateDescription(stage.isComparing() ? "Aktiver Look" : "Entwurf");
        theme.setSelected(night);
        theme.setStateDescription(night ? "Dunkel" : "Hell");
        lookName.setText(stage.isComparing() ? "Vorher" : currentName());
    }

    private static void enable(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : .32f);
    }

    // endregion
    // region Looks

    @Override
    public List<ToolPanel.Look> looks() {
        List<ToolPanel.Look> looks = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            SharedPreferences saved = slot(slot);
            if (saved.contains(SLOT_NAME)) looks.add(new ToolPanel.Look("Meins " + (slot + 1), new Draft(saved.getAll()), slot));
        }
        for (Preset preset : PRESETS) looks.add(new ToolPanel.Look(preset.name, new Draft(preset.values), -1));
        return looks;
    }

    private SharedPreferences slot(int index) {
        return getSharedPreferences(SLOT_FILE + index, MODE_PRIVATE);
    }

    private String currentName() {
        for (ToolPanel.Look look : looks()) if (look.draft.data.equals(draft.data)) return look.name;
        return "Eigener Look";
    }

    @Override
    public void onSaveLook() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!slot(slot).contains(SLOT_NAME)) {
                saveTo(slot);
                return;
            }
        }
        String[] names = new String[SLOTS];
        for (int slot = 0; slot < SLOTS; slot++) names[slot] = "Meins " + (slot + 1);
        dialog().setTitle("Welchen Look ersetzen?").setItems(names, (dialog, slot) -> saveTo(slot))
                .setNegativeButton("Abbrechen", null).show();
    }

    private void saveTo(int slot) {
        boolean saved = draft.save(slot(slot).edit().putString(SLOT_NAME, currentName()));
        Toast.makeText(this, saved ? "Als „Meins " + (slot + 1) + "“ gesichert" : "Speichern fehlgeschlagen",
                Toast.LENGTH_SHORT).show();
        panel.show(tool);
        updateActions();
    }

    @Override
    public void onRemoveLook(ToolPanel.Look look) {
        dialog().setTitle(look.name + " löschen?").setMessage("Der gesicherte Look wird von diesem Gerät entfernt.")
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Löschen", (dialog, which) -> {
                    slot(look.slot).edit().clear().apply();
                    panel.show(tool);
                    updateActions();
                }).show();
    }

    // endregion
}
