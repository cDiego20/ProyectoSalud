package mx.pulsodiario.app.view;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.function.LongConsumer;

final class HistoryAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final LongConsumer onEdit;
    private final LongConsumer onDelete;
    private final DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
    private final NumberFormat numbers = NumberFormat.getNumberInstance();
    private List<Reading> readings = Collections.emptyList();

    HistoryAdapter(Context context, LongConsumer onEdit, LongConsumer onDelete) {
        this.onEdit = onEdit;
        this.onDelete = onDelete;
        inflater = LayoutInflater.from(context);
        numbers.setMaximumFractionDigits(2);
        numbers.setGroupingUsed(false);
    }

    void show(List<Reading> readings) {
        if (this.readings == readings) return;
        this.readings = readings;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return readings.size();
    }

    @Override
    public Reading getItem(int position) {
        return readings.get(position);
    }

    @Override
    public long getItemId(int position) {
        if (position < 0 || position >= readings.size()) return AdapterView.INVALID_ROW_ID;
        return getItem(position).id();
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View row, ViewGroup parent) {
        if (row == null) row = inflater.inflate(R.layout.item_history, parent, false);

        Reading reading = getItem(position);
        Context context = row.getContext();
        String date = dates.format(new Date(reading.recordedAt()));
        String pressure = numbers.format(reading.systolic()) + "/" + numbers.format(reading.diastolic());
        String glucose = numbers.format(reading.glucose());
        String oxygen = numbers.format(reading.oxygen());

        ((TextView) row.findViewById(R.id.reading_date)).setText(date);
        ((TextView) row.findViewById(R.id.reading_pressure)).setText(pressure);
        ((TextView) row.findViewById(R.id.reading_oxygen)).setText(
                context.getString(R.string.reading_value_spo2, oxygen));
        ((TextView) row.findViewById(R.id.reading_glucose)).setText(glucose);

        TextView note = row.findViewById(R.id.history_note);
        note.setText(reading.note());
        note.setVisibility(reading.note().isEmpty() ? View.GONE : View.VISIBLE);

        View surface = row.findViewById(R.id.history_row_content);
        surface.setOnClickListener(view -> onEdit.accept(reading.id()));
        surface.setOnLongClickListener(view -> {
            onDelete.accept(reading.id());
            return true;
        });
        String description = context.getString(R.string.edit_access_description,
                date, pressure, oxygen, glucose);
        if (!reading.note().isEmpty()) description += " " + context.getString(R.string.note_access, reading.note());
        surface.setContentDescription(description);
        ViewCompat.replaceAccessibilityAction(surface,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                context.getString(R.string.edit_reading), (view, arguments) -> surface.performClick());

        View delete = row.findViewById(R.id.history_delete);
        delete.setOnClickListener(view -> onDelete.accept(reading.id()));
        delete.setContentDescription(context.getString(R.string.trash_access_description, date));
        return row;
    }
}
