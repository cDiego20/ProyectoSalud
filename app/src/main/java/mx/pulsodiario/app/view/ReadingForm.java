package mx.pulsodiario.app.view;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;

import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

final class ReadingForm {
    private static final Pattern INTEGER = Pattern.compile("[0-9]{1,3}");
    private static final Pattern DECIMAL = Pattern.compile("[0-9]{1,3}([.,][0-9]{1,2})?");

    private final EditText systolic;
    private final EditText diastolic;
    private final EditText oxygen;
    private final EditText glucose;
    private final EditText note;
    private final Button dateButton;
    private final Button timeButton;
    private final Button save;
    private final boolean editing;
    private final Context context;
    private long recordedAt = System.currentTimeMillis();
    private final TextView error;

    ReadingForm(View root, boolean editing, Runnable onSave) {
        this.editing = editing;
        context = root.getContext();
        systolic = root.findViewById(R.id.systolic);
        diastolic = root.findViewById(R.id.diastolic);
        oxygen = root.findViewById(R.id.oxygen);
        glucose = root.findViewById(R.id.glucose);
        note = root.findViewById(R.id.reading_note);
        dateButton = root.findViewById(R.id.recorded_date);
        timeButton = root.findViewById(R.id.recorded_time);
        save = root.findViewById(R.id.save);
        error = root.findViewById(R.id.form_error);

        dateButton.setOnClickListener(view -> showDatePicker());
        timeButton.setOnClickListener(view -> showTimePicker());
        setRecordedAt(recordedAt);

        save.setOnClickListener(view -> onSave.run());
    }

    void showReading(Reading reading) {
        setRecordedAt(reading.recordedAt());
        setDraft(new String[]{
                Integer.toString(reading.systolic()), Integer.toString(reading.diastolic()),
                number(reading.oxygen()), number(reading.glucose()), reading.note()
        });
    }

    String[] draft() {
        return new String[]{text(systolic), text(diastolic), text(oxygen), text(glucose), text(note)};
    }

    void setDraft(String[] draft) {
        systolic.setText(draft[0]);
        diastolic.setText(draft[1]);
        oxygen.setText(draft[2]);
        glucose.setText(draft[3]);
        note.setText(draft.length > 4 ? draft[4] : "");
    }

    Reading parse(long id) {
        if (recordedAt > System.currentTimeMillis()) {
            error.setText(R.string.future_reading);
            error.setVisibility(View.VISIBLE);
            timeButton.requestFocus();
            return null;
        }
        error.setVisibility(View.GONE);
        Integer systolicValue = pressure(systolic);
        Integer diastolicValue = pressure(diastolic);
        Double oxygenValue = decimal(oxygen, 0, 100, R.string.invalid_oxygen);
        Double glucoseValue = decimal(glucose, 0.01, 999.99, R.string.invalid_glucose);

        if (systolicValue == null) systolic.requestFocus();
        else if (diastolicValue == null) diastolic.requestFocus();
        else if (oxygenValue == null) oxygen.requestFocus();
        else if (glucoseValue == null) glucose.requestFocus();
        else return new Reading(id, recordedAt, systolicValue, diastolicValue, oxygenValue, glucoseValue, text(note));
        return null;
    }

    void setState(boolean ready, boolean saving, boolean failed) {
        for (EditText field : new EditText[]{systolic, diastolic, oxygen, glucose, note}) {
            field.setEnabled(ready);
        }
        dateButton.setEnabled(ready);
        timeButton.setEnabled(ready);
        save.setEnabled(ready);
        save.setAlpha(ready ? 1f : 0.65f);
        save.setText(saving ? R.string.saving : editing ? R.string.save_changes : R.string.save);
        error.setVisibility(failed ? View.VISIBLE : View.GONE);
        if (failed) error.setText(R.string.save_failed);
    }

    long recordedAt() {
        return recordedAt;
    }

    void setRecordedAt(long value) {
        recordedAt = value;
        Date date = new Date(value);
        String dateText = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date);
        String timeText = android.text.format.DateFormat.getTimeFormat(context).format(date);
        dateButton.setText(dateText);
        dateButton.setContentDescription(context.getString(R.string.form_date_action, dateText));
        timeButton.setText(timeText);
        timeButton.setContentDescription(context.getString(R.string.form_time_action, timeText));
    }

    private void showDatePicker() {
        Calendar date = selectedTime();
        DatePickerDialog picker = new DatePickerDialog(context, (view, year, month, day) -> {
            Calendar chosen = selectedTime();
            chosen.set(Calendar.DAY_OF_MONTH, 1);
            chosen.set(year, month, day);
            setRecordedAt(chosen.getTimeInMillis());
            error.setVisibility(View.GONE);
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private void showTimePicker() {
        Calendar time = selectedTime();
        new TimePickerDialog(context, (view, hour, minute) -> {
            Calendar chosen = selectedTime();
            chosen.set(Calendar.HOUR_OF_DAY, hour);
            chosen.set(Calendar.MINUTE, minute);
            chosen.set(Calendar.SECOND, 0);
            chosen.set(Calendar.MILLISECOND, 0);
            setRecordedAt(chosen.getTimeInMillis());
            error.setVisibility(View.GONE);
        }, time.get(Calendar.HOUR_OF_DAY), time.get(Calendar.MINUTE),
                android.text.format.DateFormat.is24HourFormat(context)).show();
    }

    private Calendar selectedTime() {
        Calendar selected = Calendar.getInstance();
        selected.setTimeInMillis(recordedAt);
        return selected;
    }

    private static Integer pressure(EditText field) {
        String text = text(field);
        int value = INTEGER.matcher(text).matches() ? Integer.parseInt(text) : 0;
        if (value > 0) {
            field.setError(null);
            return value;
        }
        field.setError(field.getResources().getString(
                text.isEmpty() ? R.string.required_field : R.string.invalid_pressure));
        return null;
    }

    private static Double decimal(EditText field, double minimum, double maximum, int error) {
        String text = text(field);
        if (DECIMAL.matcher(text).matches()) {
            double value = Double.parseDouble(text.replace(',', '.'));
            if (value >= minimum && value <= maximum) {
                field.setError(null);
                return value;
            }
        }
        field.setError(field.getResources().getString(text.isEmpty() ? R.string.required_field : error));
        return null;
    }

    private static String text(EditText field) {
        return field.getText().toString().trim();
    }

    private static String number(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
}
