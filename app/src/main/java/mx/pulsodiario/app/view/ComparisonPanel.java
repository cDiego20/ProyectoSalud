package mx.pulsodiario.app.view;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.List;

final class ComparisonPanel {
    private final View root;
    private final Context context;
    private final NumberFormat numbers = NumberFormat.getNumberInstance();
    private final DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);

    ComparisonPanel(View root) {
        this.root = root;
        context = root.getContext();
        numbers.setGroupingUsed(false);
        numbers.setMaximumFractionDigits(2);
    }

    void show(List<Reading> readings) {
        if (readings.size() < 2) {
            root.setVisibility(View.GONE);
            return;
        }
        Reading latest = readings.get(0);
        Reading previous = readings.get(1);
        TextView label = root.findViewById(R.id.comparison_dates);
        label.setText(context.getString(R.string.comparison_dates,
                dates.format(new Date(previous.recordedAt())), dates.format(new Date(latest.recordedAt()))));
        row(R.id.delta_glucose, R.string.metric_glucose_short, R.string.unit_glucose,
                delta(latest.glucose() - previous.glucose()));
        row(R.id.delta_pressure, R.string.metric_pressure_short, R.string.unit_pressure,
                context.getString(R.string.delta_pressure, delta(latest.systolic() - previous.systolic()),
                        delta(latest.diastolic() - previous.diastolic())));
        row(R.id.delta_oxygen, R.string.metric_oxygen_short, R.string.unit_percentage_points,
                delta(latest.oxygen() - previous.oxygen()));
        root.setVisibility(View.VISIBLE);
    }

    private String delta(double amount) {
        if (amount == 0) return numbers.format(0);
        return (amount > 0 ? "+" : "−") + numbers.format(Math.abs(amount));
    }

    private void row(int id, int metric, int unit, String value) {
        View row = root.findViewById(id);
        ((TextView) row.findViewById(R.id.delta_label)).setText(context.getString(
                R.string.comparison_metric, context.getString(metric), context.getString(unit)));
        ((TextView) row.findViewById(R.id.delta_value)).setText(value);
    }
}
