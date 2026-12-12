package mx.pulsodiario.app.view;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;
import mx.pulsodiario.app.model.ReadingStore;
import mx.pulsodiario.app.model.ReadingPeriod;
import mx.pulsodiario.app.viewmodel.HealthViewModel;
import mx.pulsodiario.app.viewmodel.HealthViewModel.CsvStatus;
import mx.pulsodiario.app.viewmodel.HealthViewModel.State;
import mx.pulsodiario.app.viewmodel.HealthViewModel.Status;

import java.text.DateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

public final class MainActivity extends ComponentActivity {
    private enum Screen { ONBOARDING, LANDING, HOME, HISTORY, ADD, EDIT }

    private SharedPreferences preferences;
    private HealthViewModel viewModel;
    private FrameLayout container;
    private View content;
    private Screen screen;
    private Screen formOrigin = Screen.HOME;
    private TrendChartView.Metric metric = TrendChartView.Metric.GLUCOSE;
    private OnBackPressedCallback back;
    private long editId;
    private Reading original;
    private ReadingForm form;
    private String[] restoredDraft;
    private long restoredTime;
    private HomeScreen home;
    private HistoryScreen history;
    private OnboardingScreen onboarding;
    private HomeTour homeTour;
    private int restoredTourStep = -1;
    private ReadingPeriod period = ReadingPeriod.ALL;
    private long selectedPoint;
    private int welcomePage;
    private boolean replayingWelcome;
    private AlertDialog deleteDialog;
    private ActivityResultLauncher<String> createCsv;
    private ReadingPeriod exportPeriod;
    private Uri exportDestination;

    @Override
    protected void onCreate(Bundle saved) {
        setTheme(R.style.Theme_Pulso);
        super.onCreate(saved);
        setContentView(R.layout.activity_main);
        setupInsets();
        createCsv = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("text/csv"), this::onCsvDestination);

        preferences = getSharedPreferences("intro", MODE_PRIVATE);
        container = findViewById(R.id.page);
        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override
            @NonNull
            public <T extends ViewModel> T create(@NonNull Class<T> type) {
                return type.cast(new HealthViewModel(new ReadingStore(getApplicationContext())));
            }
        }).get(HealthViewModel.class);

        back = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, back);
        findViewById(R.id.back).setOnClickListener(view -> goBack());
        findViewById(R.id.top_add).setOnClickListener(view -> addReading());
        findViewById(R.id.top_landing).setOnClickListener(view -> show(Screen.LANDING));
        findViewById(R.id.top_help).setOnClickListener(view -> showHelp());
        findViewById(R.id.nav_home).setOnClickListener(view -> {
            if (screen != Screen.HOME) show(Screen.HOME);
        });
        findViewById(R.id.nav_history).setOnClickListener(view -> {
            if (screen != Screen.HISTORY) openHistory();
        });

        if (saved == null) {
            show(preferences.getBoolean("seen", false) ? Screen.LANDING : Screen.ONBOARDING);
        } else {
            editId = saved.getLong("editId");
            formOrigin = Screen.valueOf(saved.getString("formOrigin", Screen.HOME.name()));
            metric = TrendChartView.Metric.valueOf(saved.getString("metric", TrendChartView.Metric.GLUCOSE.name()));
            restoredDraft = saved.getStringArray("draft");
            restoredTime = saved.getLong("recordedAt");
            period = ReadingPeriod.valueOf(saved.getString("period", ReadingPeriod.ALL.name()));
            selectedPoint = saved.getLong("point");
            welcomePage = saved.getInt("welcomePage");
            replayingWelcome = saved.getBoolean("replayingWelcome");
            restoredTourStep = saved.getInt("homeTourStep", -1);
            String pendingPeriod = saved.getString("csvPeriod");
            if (pendingPeriod != null) exportPeriod = ReadingPeriod.valueOf(pendingPeriod);
            String pendingUri = saved.getString("csvUri");
            if (pendingUri != null) exportDestination = Uri.parse(pendingUri);
            show(Screen.valueOf(saved.getString("screen", Screen.LANDING.name())));
        }
        viewModel.state().observe(this, this::onStateChanged);
        viewModel.csvStatus().observe(this, this::onCsvStatus);
    }

    private void setupInsets() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        View root = findViewById(R.id.root);
        View tourLayer = findViewById(R.id.home_tour_layer);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            tourLayer.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        rememberScreen();
        out.putString("screen", screen.name());
        out.putString("period", period.name());
        out.putLong("point", selectedPoint);
        out.putInt("welcomePage", welcomePage);
        out.putBoolean("replayingWelcome", replayingWelcome);
        if (homeTour != null) out.putInt("homeTourStep", homeTour.step());
        if (exportPeriod != null) out.putString("csvPeriod", exportPeriod.name());
        if (exportDestination != null) out.putString("csvUri", exportDestination.toString());
        out.putString("formOrigin", formOrigin.name());
        out.putString("metric", metric.name());
        out.putLong("editId", editId);
        if (form != null) {
            out.putStringArray("draft", restoredDraft == null ? form.draft() : restoredDraft);
            out.putLong("recordedAt", restoredTime == 0 ? form.recordedAt() : restoredTime);
        }
        super.onSaveInstanceState(out);
    }

    @Override
    protected void onDestroy() {
        if (deleteDialog != null) deleteDialog.dismiss();
        if (homeTour != null) homeTour.close();
        super.onDestroy();
    }

    private void show(Screen next) {
        rememberScreen();
        if (homeTour != null) {
            homeTour.close();
            homeTour = null;
        }
        screen = next;
        original = null;
        form = null;
        home = null;
        history = null;
        onboarding = null;
        back.setEnabled(next != Screen.LANDING);
        visible(findViewById(R.id.top_bar), next != Screen.ONBOARDING && next != Screen.LANDING);
        visible(findViewById(R.id.top_landing), next == Screen.HOME || next == Screen.HISTORY);
        visible(findViewById(R.id.back), next == Screen.ADD || next == Screen.EDIT);
        visible(findViewById(R.id.bottom_nav), next == Screen.HOME || next == Screen.HISTORY);
        findViewById(R.id.nav_home).setSelected(next == Screen.HOME);
        findViewById(R.id.nav_history).setSelected(next == Screen.HISTORY);
        visible(findViewById(R.id.top_add), next == Screen.HISTORY);
        visible(findViewById(R.id.top_help), next == Screen.HOME);
        ((TextView) findViewById(R.id.top_title)).setText(switch (next) {
            case ADD -> R.string.new_reading;
            case EDIT -> R.string.edit_reading;
            case HOME, HISTORY, ONBOARDING, LANDING -> R.string.app_name;
        });

        int layout = switch (next) {
            case ONBOARDING -> R.layout.screen_onboarding;
            case LANDING -> R.layout.screen_landing;
            case HOME -> R.layout.screen_home;
            case HISTORY -> R.layout.screen_history;
            case ADD, EDIT -> R.layout.screen_form;
        };
        container.removeAllViews();
        content = getLayoutInflater().inflate(layout, container, false);
        container.addView(content);

        switch (next) {
            case ONBOARDING -> onboarding = new OnboardingScreen(content, welcomePage, this::finishWelcome);
            case LANDING -> content.findViewById(R.id.enter_dashboard).setOnClickListener(view -> show(Screen.HOME));
            case HOME -> home = new HomeScreen(content, metric, selectedPoint,
                    this::addReading, viewModel::refresh);
            case HISTORY -> history = new HistoryScreen(content, period,
                    this::addReading, this::editReading, this::confirmDelete, this::chooseCsvDestination);
            case ADD, EDIT -> {
                boolean editing = next == Screen.EDIT;
                form = new ReadingForm(content, editing, this::saveReading);
                text(R.id.form_caption).setText(editing ? R.string.form_edit_caption : R.string.form_new_caption);
                if (next == Screen.ADD) applyRestoredDraft();
            }
        }
        render(viewModel.state().getValue());
        if (next == Screen.HOME && (restoredTourStep >= 0 || !preferences.getBoolean("homeTourSeen", false))) {
            startHomeTour(Math.max(0, restoredTourStep));
            restoredTourStep = -1;
        }
    }

    private void showHelp() {
        String[] items = {getString(R.string.home_tour), getString(R.string.welcome_replay)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.help_title)
                .setItems(items, (dialog, selection) -> {
                    if (selection == 0) {
                        startHomeTour(0);
                    } else {
                        replayingWelcome = true;
                        welcomePage = 0;
                        show(Screen.ONBOARDING);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startHomeTour(int step) {
        if (screen != Screen.HOME || homeTour != null) return;
        homeTour = new HomeTour(findViewById(R.id.root), findViewById(R.id.home_tour_layer), step,
                this::finishHomeTour);
        back.setEnabled(true);
    }

    private void finishHomeTour() {
        preferences.edit().putBoolean("homeTourSeen", true).apply();
        homeTour.close();
        homeTour = null;
        back.setEnabled(screen != Screen.LANDING);
    }

    private void rememberScreen() {
        if (home != null) {
            metric = home.metric();
            selectedPoint = home.selectedId();
        }
        if (history != null) period = history.period();
        if (onboarding != null) welcomePage = onboarding.page();
    }

    private void finishWelcome() {
        preferences.edit().putBoolean("seen", true).apply();
        boolean returnToDashboard = replayingWelcome;
        replayingWelcome = false;
        show(returnToDashboard ? Screen.HOME : Screen.LANDING);
    }

    private void openHistory() {
        period = ReadingPeriod.ALL;
        show(Screen.HISTORY);
    }

    private void editReading(long id) {
        if (viewModel.state().getValue().status().busy()) return;
        editId = id;
        formOrigin = Screen.HISTORY;
        show(Screen.EDIT);
    }

    private void addReading() {
        if (viewModel.state().getValue().status().busy()) return;
        formOrigin = screen;
        editId = 0;
        show(Screen.ADD);
    }

    private void applyRestoredDraft() {
        if (restoredDraft != null) form.setDraft(restoredDraft);
        if (restoredTime != 0) form.setRecordedAt(restoredTime);
        restoredDraft = null;
        restoredTime = 0;
    }

    private void saveReading() {
        if (screen == Screen.EDIT && original == null) return;
        Reading reading = form.parse(editId);
        if (reading == null) return;

        hideKeyboard();
        viewModel.save(reading);
    }

    private void confirmDelete(long id) {
        if (viewModel.state().getValue().status().busy() || deleteDialog != null) return;
        Reading target = readingById(viewModel.state().getValue().readings(), id);
        if (target == null) return;
        deleteDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.delete_reading)
                .setMessage(getString(R.string.delete_message, dateAndTime(target)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_confirm, (dialog, item) -> viewModel.delete(id))
                .create();
        deleteDialog.setOnDismissListener(dialog -> deleteDialog = null);
        deleteDialog.show();
        deleteDialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(getColor(R.color.danger));
    }

    private void goBack() {
        if (homeTour != null) {
            homeTour.back();
            return;
        }
        if (screen == Screen.ONBOARDING) {
            if (!onboarding.goBack()) {
                if (replayingWelcome) finishWelcome();
                else finish();
            }
        } else if (screen == Screen.HOME) {
            show(Screen.LANDING);
        } else if (screen == Screen.HISTORY) {
            show(Screen.HOME);
        } else if ((screen == Screen.ADD || screen == Screen.EDIT)
                && viewModel.state().getValue().status() != Status.SAVING) {
            restoredDraft = null;
            restoredTime = 0;
            hideKeyboard();
            show(formOrigin);
        }
    }

    private void onStateChanged(State state) {
        switch (state.status()) {
            case SAVED -> {
                if (screen == Screen.ADD || screen == Screen.EDIT) show(formOrigin);
                toast(R.string.saved);
                viewModel.acknowledge();
            }
            case DELETED -> {
                toast(R.string.deleted);
                viewModel.acknowledge();
            }
            case DELETE_FAILED -> {
                toast(R.string.delete_failed);
                viewModel.acknowledge();
            }
            default -> render(state);
        }
        writePendingCsv(state);
    }

    private void chooseCsvDestination(ReadingPeriod selection) {
        if (exportInProgress()) return;
        exportPeriod = selection;
        render(viewModel.state().getValue());
        try {
            createCsv.launch("PulsoDiario-" + LocalDate.now() + ".csv");
        } catch (ActivityNotFoundException error) {
            exportPeriod = null;
            toast(R.string.csv_failed);
            render(viewModel.state().getValue());
        }
    }

    private void onCsvDestination(Uri destination) {
        exportDestination = destination;
        if (destination == null) exportPeriod = null;
        State state = viewModel.state().getValue();
        writePendingCsv(state);
        render(state);
    }

    private void writePendingCsv(State state) {
        if (exportDestination == null || exportPeriod == null || state.status().busy()) return;
        ZoneId zone = ZoneId.systemDefault();
        List<Reading> rows = exportPeriod.filter(state.readings(), LocalDate.now(zone), zone);
        Uri destination = exportDestination;
        exportDestination = null;
        exportPeriod = null;
        if (rows.isEmpty()) {
            toast(state.status() == Status.LOAD_FAILED ? R.string.csv_failed : R.string.csv_empty);
            render(state);
            return;
        }
        viewModel.writeCsv(getApplicationContext().getContentResolver(), destination, rows, zone);
    }

    private boolean exportInProgress() {
        return exportPeriod != null || viewModel.csvStatus().getValue() == CsvStatus.WRITING;
    }

    private void onCsvStatus(CsvStatus status) {
        if (status == CsvStatus.DONE || status == CsvStatus.FAILED) {
            toast(status == CsvStatus.DONE ? R.string.csv_saved : R.string.csv_failed);
            viewModel.acknowledgeCsv();
        } else if (history != null) {
            history.render(viewModel.state().getValue(), exportInProgress());
        }
    }

    private void render(State state) {
        List<Reading> readings = state.readings();
        findViewById(R.id.nav_history).setEnabled(
                state.status() != Status.LOADING && state.status() != Status.LOAD_FAILED);
        switch (screen) {
            case LANDING -> {
                TextView lastReading = text(R.id.landing_last_reading);
                visible(lastReading, !readings.isEmpty());
                if (!readings.isEmpty()) lastReading.setText(getString(R.string.last_taken, dateAndTime(readings.get(0))));
            }
            case HOME -> home.render(state);
            case HISTORY -> {
                history.render(state, exportInProgress());
                findViewById(R.id.top_add).setEnabled(!state.status().busy() && state.status() != Status.LOAD_FAILED);
            }
            case ADD, EDIT -> {
                if (screen == Screen.EDIT && original == null && state.status() != Status.LOADING) {
                    original = readingById(readings, editId);
                    if (original == null) {
                        toast(R.string.record_unavailable);
                        show(Screen.HISTORY);
                        return;
                    }
                    form.showReading(original);
                    applyRestoredDraft();
                }
                boolean canSave = !state.status().busy() && (screen == Screen.ADD || original != null);
                form.setState(canSave, state.status() == Status.SAVING, state.status() == Status.SAVE_FAILED);
                findViewById(R.id.back).setEnabled(state.status() != Status.SAVING);
            }
            case ONBOARDING -> {
                // The introduction does not depend on stored readings.
            }
        }
    }

    private String dateAndTime(Reading reading) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(reading.recordedAt()));
    }

    private Reading readingById(List<Reading> readings, long id) {
        for (Reading reading : readings) {
            if (reading.id() == id) return reading;
        }
        return null;
    }

    private TextView text(int id) {
        return content.findViewById(id);
    }

    private void visible(View view, boolean show) {
        view.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void hideKeyboard() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(container.getWindowToken(), 0);
        View focus = getCurrentFocus();
        if (focus != null) focus.clearFocus();
    }

    private void toast(int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
