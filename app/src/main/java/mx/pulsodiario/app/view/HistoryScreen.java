package mx.pulsodiario.app.view;

import android.content.Context;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;
import mx.pulsodiario.app.model.ReadingPeriod;
import mx.pulsodiario.app.viewmodel.HealthViewModel.State;
import mx.pulsodiario.app.viewmodel.HealthViewModel.Status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

final class HistoryScreen {
    private final View root;
    private final Context context;
    private final SwipeListView list;
    private final HistoryAdapter adapter;
    private final RadioGroup filters;
    private ReadingPeriod period;
    private State state;
    private boolean exportInProgress;

    HistoryScreen(View root, ReadingPeriod initialPeriod, Runnable onAdd,
                  LongConsumer onEdit, LongConsumer onDelete, Consumer<ReadingPeriod> onExport) {
        this.root = root;
        context = root.getContext();
        period = initialPeriod;
        adapter = new HistoryAdapter(context, onEdit, onDelete);
        list = root.findViewById(R.id.history_list);
        list.setAdapter(adapter);
        list.setOnSwipe(onDelete);
        filters = root.findViewById(R.id.history_period);
        root.findViewById(R.id.history_export).setOnClickListener(view -> onExport.accept(period));
        root.findViewById(R.id.history_add).setOnClickListener(view -> {
            if (period == ReadingPeriod.ALL || state.readings().isEmpty()) onAdd.run();
            else filters.check(R.id.period_all);
        });

        filters.check(switch (period) {
            case ALL -> R.id.period_all;
            case WEEK -> R.id.period_week;
            case MONTH -> R.id.period_month;
        });
        filters.setOnCheckedChangeListener((group, selected) -> {
            ReadingPeriod next;
            if (selected == R.id.period_week) next = ReadingPeriod.WEEK;
            else if (selected == R.id.period_month) next = ReadingPeriod.MONTH;
            else next = ReadingPeriod.ALL;
            if (next == period) return;
            period = next;
            render(state, exportInProgress);
            if (adapter.getCount() > 0) list.setSelection(0);
        });
    }

    ReadingPeriod period() {
        return period;
    }

    void render(State newState, boolean exportInProgress) {
        state = newState;
        this.exportInProgress = exportInProgress;
        List<Reading> all = state.readings();
        ZoneId timezone = ZoneId.systemDefault();
        List<Reading> shown = period.filter(all, LocalDate.now(timezone), timezone);
        adapter.show(shown);

        boolean hasAny = !all.isEmpty();
        boolean hasResults = !shown.isEmpty();
        boolean loading = state.status() == Status.LOADING;
        boolean failed = state.status() == Status.LOAD_FAILED;

        String count;
        if (loading) count = context.getString(R.string.loading);
        else if (failed) count = context.getString(R.string.load_failed);
        else if (period == ReadingPeriod.ALL) count = context.getResources().getQuantityString(
                R.plurals.reading_count, shown.size(), shown.size());
        else count = context.getString(R.string.filtered_count, shown.size(), all.size());
        text(R.id.history_count).setText(count);

        View export = root.findViewById(R.id.history_export);
        visible(export, hasResults);
        export.setEnabled(!state.status().busy() && !exportInProgress);
        visible(filters, hasAny);
        visible(list, hasResults);
        visible(root.findViewById(R.id.history_hint), hasResults);
        visible(root.findViewById(R.id.empty_history), !hasResults && !loading && !failed);
        text(R.id.empty_history_title).setText(hasAny ? R.string.no_period_title : R.string.empty_history);
        text(R.id.empty_history_body).setText(hasAny ? R.string.no_period_body : R.string.missing_history);
        text(R.id.history_add).setText(hasAny ? R.string.clear_period : R.string.all_add);
        root.findViewById(R.id.history_add).setEnabled(!state.status().busy());
    }

    private TextView text(int id) {
        return root.findViewById(id);
    }

    private void visible(View view, boolean show) {
        view.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}
