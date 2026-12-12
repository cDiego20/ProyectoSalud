package mx.pulsodiario.app.view;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;
import mx.pulsodiario.app.model.Summary;
import mx.pulsodiario.app.viewmodel.HealthViewModel.State;
import mx.pulsodiario.app.viewmodel.HealthViewModel.Status;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;

final class HomeScreen {
    private final ScrollView root;
    private final Context context;
    private final TrendChartView chart;
    private final ComparisonPanel comparison;
    private final NumberFormat average = NumberFormat.getNumberInstance();
    private final NumberFormat exact = NumberFormat.getNumberInstance();
    private final DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
    private List<Reading> readings = Collections.emptyList();
    private TrendChartView.Metric metric;
    private long selectedId;

    HomeScreen(View view, TrendChartView.Metric initialMetric, long initialPoint,
               Runnable add, Runnable retry) {
        root = (ScrollView) view;
        context = view.getContext();
        metric = initialMetric;
        selectedId = initialPoint;
        chart = root.findViewById(R.id.trend_chart);
        comparison = new ComparisonPanel(root.findViewById(R.id.comparison));
        chart.setOnSelected(this::renderPoint);
        root.findViewById(R.id.point_older).setOnClickListener(button -> chart.advance(-1));
        root.findViewById(R.id.point_newer).setOnClickListener(button -> chart.advance(1));
        root.findViewById(R.id.home_add).setOnClickListener(button -> add.run());
        root.findViewById(R.id.retry).setOnClickListener(button -> retry.run());
        average.setMaximumFractionDigits(1);
        average.setGroupingUsed(false);
        exact.setMaximumFractionDigits(2);
        exact.setGroupingUsed(false);

        metricRow(R.id.glucose_metric, R.string.metric_glucose_short, R.string.unit_glucose,
                R.drawable.ic_drop, R.drawable.bg_sugar, R.color.sugar);
        metricRow(R.id.pressure_metric, R.string.metric_pressure, R.string.unit_pressure,
                R.drawable.ic_pulse, R.drawable.bg_pressure, R.color.pressure);
        metricRow(R.id.oxygen_metric, R.string.metric_oxygen, R.string.unit_oxygen,
                R.drawable.ic_oxygen, R.drawable.bg_oxygen, R.color.oxygen);

        RadioGroup selection = root.findViewById(R.id.trend_metric);
        selection.check(switch (metric) {
            case GLUCOSE -> R.id.trend_glucose;
            case PRESSURE -> R.id.trend_pressure;
            case OXYGEN -> R.id.trend_oxygen;
        });
        selection.setOnCheckedChangeListener((group, checked) -> {
            if (checked == R.id.trend_pressure) metric = TrendChartView.Metric.PRESSURE;
            else if (checked == R.id.trend_oxygen) metric = TrendChartView.Metric.OXYGEN;
            else metric = TrendChartView.Metric.GLUCOSE;
            renderChart();
        });
        linkToChart(R.id.glucose_metric, R.id.trend_glucose, R.string.metric_glucose_short, selection);
        linkToChart(R.id.pressure_metric, R.id.trend_pressure, R.string.metric_pressure, selection);
        linkToChart(R.id.oxygen_metric, R.id.trend_oxygen, R.string.metric_oxygen, selection);
    }

    TrendChartView.Metric metric() {
        return metric;
    }

    long selectedId() {
        return selectedId;
    }

    void render(State state) {
        readings = state.readings();
        boolean failed = state.status() == Status.LOAD_FAILED;
        visible(root.findViewById(R.id.home_error), failed);
        visible(root.findViewById(R.id.retry), failed);
        root.findViewById(R.id.home_add).setEnabled(!state.status().busy() && !failed);
        int count = readings.size();
        text(R.id.home_count).setText(context.getResources().getQuantityString(R.plurals.reading_count, count, count));

        String latest = context.getString(R.string.no_recordings);
        if (state.status() == Status.LOADING) latest = context.getString(R.string.loading);
        else if (count > 0) latest = context.getString(R.string.last_taken, date(readings.get(0)));
        visible(text(R.id.last_taken), !failed);
        text(R.id.last_taken).setText(latest);

        if (count == 0) {
            String blank = context.getString(R.string.empty_value);
            metricValue(R.id.glucose_metric, blank);
            metricValue(R.id.pressure_metric, blank);
            metricValue(R.id.oxygen_metric, blank);
        } else {
            Summary summary = Summary.from(readings);
            metricValue(R.id.glucose_metric, average.format(summary.glucose()));
            metricValue(R.id.pressure_metric,
                    average.format(summary.systolic()) + "/" + average.format(summary.diastolic()));
            metricValue(R.id.oxygen_metric, average.format(summary.oxygen()));
        }
        comparison.show(readings);
        renderChart();
    }

    private void renderChart() {
        boolean hasReadings = !readings.isEmpty();
        visible(chart, hasReadings);
        visible(root.findViewById(R.id.trend_metric), hasReadings);
        visible(root.findViewById(R.id.point_panel), hasReadings);
        visible(text(R.id.chart_empty), !hasReadings);
        visible(text(R.id.chart_legend), hasReadings && metric == TrendChartView.Metric.PRESSURE);
        TextView caption = text(R.id.trend_caption);
        visible(caption, hasReadings);
        if (hasReadings) {
            int points = Math.min(TrendChartView.LIMIT, readings.size());
            caption.setText(context.getResources().getQuantityString(R.plurals.trend_window, points, points,
                    readings.size(), context.getString(metric.unit)));
        }
        chart.show(readings, metric, selectedId);
    }

    private void renderPoint(Reading reading, boolean older, boolean newer) {
        selectedId = reading.id();
        String value = exact.format(metric.value(reading));
        if (metric == TrendChartView.Metric.PRESSURE) value += "/" + exact.format(reading.diastolic());
        text(R.id.point_date).setText(date(reading));
        text(R.id.point_value).setText(context.getString(
                R.string.chart_selected_value, value, context.getString(metric.unit)));
        enableArrow(R.id.point_older, older);
        enableArrow(R.id.point_newer, newer);
    }

    private void enableArrow(int id, boolean enabled) {
        View arrow = root.findViewById(id);
        arrow.setEnabled(enabled);
        arrow.setAlpha(enabled ? 1f : 0.4f);
    }

    private void linkToChart(int rowId, int chartId, int name, RadioGroup selection) {
        View row = root.findViewById(rowId);
        View panel = root.findViewById(R.id.trend_panel);
        row.setOnClickListener(view -> {
            selection.check(chartId);
            root.smoothScrollTo(0, panel.getTop());
        });
        ViewCompat.replaceAccessibilityAction(row,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                context.getString(R.string.metric_chart_link, context.getString(name)),
                (view, arguments) -> view.performClick());
    }

    private void metricRow(int rowId, int name, int unit, int symbol, int background, int tint) {
        View row = root.findViewById(rowId);
        ((TextView) row.findViewById(R.id.metric_name)).setText(name);
        ((TextView) row.findViewById(R.id.metric_unit)).setText(unit);
        ((TextView) row.findViewById(R.id.metric_value)).setTextColor(context.getColor(tint));
        ImageView icon = row.findViewById(R.id.metric_icon);
        icon.setBackgroundResource(background);
        icon.setImageResource(symbol);
        icon.setColorFilter(context.getColor(tint));
    }

    private void metricValue(int rowId, String value) {
        View row = root.findViewById(rowId);
        ((TextView) row.findViewById(R.id.metric_value)).setText(value);
    }

    private String date(Reading reading) {
        return dates.format(new Date(reading.recordedAt()));
    }

    private TextView text(int id) {
        return root.findViewById(id);
    }

    private void visible(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
