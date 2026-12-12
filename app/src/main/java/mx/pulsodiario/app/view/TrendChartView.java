package mx.pulsodiario.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import mx.pulsodiario.app.R;
import mx.pulsodiario.app.model.Reading;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class TrendChartView extends View {
    static final int LIMIT = 7;

    interface OnSelected {
        void select(Reading reading, boolean hasOlder, boolean hasNewer);
    }

    enum Metric {
        GLUCOSE(R.string.metric_glucose_short, R.string.unit_glucose, R.color.sugar),
        PRESSURE(R.string.metric_pressure, R.string.unit_pressure, R.color.pressure),
        OXYGEN(R.string.metric_oxygen, R.string.unit_oxygen, R.color.oxygen);

        final int name;
        final int unit;
        final int color;

        Metric(int name, int unit, int color) {
            this.name = name;
            this.unit = unit;
            this.color = color;
        }

        double value(Reading reading) {
            return switch (this) {
                case GLUCOSE -> reading.glucose();
                case PRESSURE -> reading.systolic();
                case OXYGEN -> reading.oxygen();
            };
        }
    }

    private final Paint highlight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int touchSlop;
    private OnSelected listener;
    private int selectedIndex;
    private float downX;
    private float downY;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path area = new Path();
    private final Paint areaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final NumberFormat numbers = NumberFormat.getNumberInstance();
    private final DateFormat endpoint = new SimpleDateFormat("d/M HH:mm", Locale.getDefault());
    private final DateFormat details = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM);

    private List<Reading> readings = Collections.emptyList();
    private Metric metric = Metric.GLUCOSE;
    private double lower;
    private double upper;
    private final double[] ticks = new double[3];
    private final String[] tickLabels = new String[3];
    private String firstDate = "";
    private String lastDate = "";

    public TrendChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        numbers.setMaximumFractionDigits(2);
        numbers.setGroupingUsed(false);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        highlight.setColor(context.getColor(R.color.brand));
        highlight.setStrokeWidth(dp(1.5f));
        label.setColor(context.getColor(R.color.muted));
        label.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11,
                getResources().getDisplayMetrics()));
        grid.setColor(context.getColor(R.color.border));
        grid.setStrokeWidth(dp(1));
        line.setStrokeWidth(dp(2.5f));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setOnSelected(OnSelected onSelected) {
        listener = onSelected;
    }

    void show(List<Reading> newestFirst, Metric selected, long readingId) {
        metric = selected;
        readings = new ArrayList<>(newestFirst.subList(0, Math.min(LIMIT, newestFirst.size())));
        Collections.reverse(readings);
        if (!readings.isEmpty()) {
            calculateScale();
            firstDate = endpoint.format(new Date(readings.get(0).recordedAt()));
            lastDate = endpoint.format(new Date(readings.get(readings.size() - 1).recordedAt()));
            int index = readings.size() - 1;
            for (int i = 0; i < readings.size(); i++) {
                if (readings.get(i).id() == readingId) index = i;
            }
            select(index);
        } else {
            setContentDescription(null);
            invalidate();
        }
    }

    private void calculateScale() {
        double minimum = Double.POSITIVE_INFINITY;
        double maximum = Double.NEGATIVE_INFINITY;
        for (Reading reading : readings) {
            double value = metric.value(reading);
            minimum = Math.min(minimum, value);
            maximum = Math.max(maximum, value);
            if (metric == Metric.PRESSURE) {
                minimum = Math.min(minimum, reading.diastolic());
                maximum = Math.max(maximum, reading.diastolic());
            }
        }

        double padding = Math.max(1, (maximum - minimum) * 0.12);
        lower = Math.max(0, Math.floor(minimum - padding));
        upper = Math.ceil(maximum + padding);
        if (metric == Metric.OXYGEN) upper = Math.min(100, upper);
        double step = (upper - lower) / 2;
        for (int i = 0; i < ticks.length; i++) {
            ticks[i] = lower + i * step;
            tickLabels[i] = numbers.format(ticks[i]);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (readings.isEmpty()) return;

        float left = plotLeft();
        float right = getWidth() - dp(6);
        float top = label.getTextSize();
        float bottom = getHeight() - label.getTextSize() - dp(12);
        if (right <= left || bottom <= top) return;

        label.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < ticks.length; i++) {
            float y = y(ticks[i], top, bottom);
            canvas.drawLine(left, y, right, y, grid);
            canvas.drawText(tickLabels[i], 0, y - (label.ascent() + label.descent()) / 2, label);
        }
        float marker = x(selectedIndex, left + dp(4), right - dp(4));
        highlight.setAlpha(88);
        canvas.drawLine(marker, top, marker, bottom, highlight);
        if (metric == Metric.PRESSURE) {
            plot(canvas, left, top, right, bottom, true, R.color.diastolic_line);
        }
        plot(canvas, left, top, right, bottom, false, metric.color);

        float dateY = getHeight() - dp(4);
        if (firstDate.equals(lastDate) || label.measureText(firstDate + lastDate) + dp(16) > right - left) {
            label.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(lastDate, (left + right) / 2, dateY, label);
        } else {
            canvas.drawText(firstDate, left, dateY, label);
            label.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(lastDate, right, dateY, label);
        }
    }

    private void plot(Canvas canvas, float left, float top, float right, float bottom,
                      boolean diastolic, int color) {
        float start = left + dp(4);
        float end = right - dp(4);
        path.reset();
        for (int i = 0; i < readings.size(); i++) {
            float x = x(i, start, end);
            float y = y(value(i, diastolic), top, bottom);
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }

        int tone = getContext().getColor(color);
        if (metric != Metric.PRESSURE && readings.size() > 1) {
            area.set(path);
            area.lineTo(x(readings.size() - 1, start, end), bottom);
            area.lineTo(x(0, start, end), bottom);
            area.close();
            areaPaint.setColor(tone);
            areaPaint.setAlpha(34);
            canvas.drawPath(area, areaPaint);
        }
        line.setColor(tone);
        line.setStyle(Paint.Style.STROKE);
        canvas.drawPath(path, line);
        line.setStyle(Paint.Style.FILL);
        for (int i = 0; i < readings.size(); i++) {
            float dotX = x(i, start, end);
            float dotY = y(value(i, diastolic), top, bottom);
            if (i == selectedIndex) {
                highlight.setAlpha(255);
                highlight.setColor(getContext().getColor(R.color.surface));
                canvas.drawCircle(dotX, dotY, dp(7), highlight);
                highlight.setColor(getContext().getColor(R.color.brand));
            }
            canvas.drawCircle(dotX, dotY, dp(i == selectedIndex ? 5 : 3.5f), line);
        }
    }

    private float x(int index, float left, float right) {
        if (readings.size() == 1) return (left + right) / 2;
        long first = readings.get(0).recordedAt();
        long span = readings.get(readings.size() - 1).recordedAt() - first;
        double fraction = span == 0
                ? (double) index / (readings.size() - 1)
                : (double) (readings.get(index).recordedAt() - first) / span;
        return left + (float) fraction * (right - left);
    }

    private float y(double value, float top, float bottom) {
        return bottom - (float) ((value - lower) / (upper - lower)) * (bottom - top);
    }

    private double value(int index, boolean diastolic) {
        Reading reading = readings.get(index);
        return diastolic ? reading.diastolic() : metric.value(reading);
    }

    @Override
    public boolean onTouchEvent(MotionEvent motion) {
        if (readings.isEmpty()) return super.onTouchEvent(motion);
        switch (motion.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                downX = motion.getX();
                downY = motion.getY();
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                if (Math.abs(motion.getY() - downY) <= touchSlop
                        && Math.abs(motion.getX() - downX) <= touchSlop) {
                    select(closestPoint(motion.getX()));
                    performClick();
                }
                return true;
            }
            default -> {
                return true;
            }
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    void advance(int direction) {
        int index = selectedIndex + direction;
        if (index >= 0 && index < readings.size()) select(index);
    }

    private void select(int index) {
        selectedIndex = index;
        Reading reading = readings.get(index);
        Context context = getContext();
        String date = details.format(new Date(reading.recordedAt()));
        String unit = context.getString(metric.unit);
        String point = metric == Metric.PRESSURE
                ? context.getString(R.string.chart_pressure_point, date,
                numbers.format(reading.systolic()), numbers.format(reading.diastolic()), unit)
                : context.getString(R.string.chart_point, date, numbers.format(metric.value(reading)), unit);
        setContentDescription(context.getString(R.string.chart_description, context.getString(metric.name), point));
        if (listener != null) listener.select(reading, index > 0, index < readings.size() - 1);
        invalidate();
    }

    private int closestPoint(float targetX) {
        float left = plotLeft() + dp(4);
        float right = getWidth() - dp(10);
        int best = 0;
        float bestDistance = Float.POSITIVE_INFINITY;
        for (int i = 0; i < readings.size(); i++) {
            float distance = Math.abs(x(i, left, right) - targetX);
            if (distance <= bestDistance) {
                best = i;
                bestDistance = distance;
            }
        }
        return best;
    }

    private float plotLeft() {
        float left = dp(8);
        for (String tickLabel : tickLabels) left = Math.max(left, label.measureText(tickLabel) + dp(8));
        return left;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
