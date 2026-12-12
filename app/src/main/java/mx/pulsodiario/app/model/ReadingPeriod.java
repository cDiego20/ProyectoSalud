package mx.pulsodiario.app.model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public enum ReadingPeriod {
    ALL(0), WEEK(7), MONTH(30);

    private final int days;

    ReadingPeriod(int days) {
        this.days = days;
    }

    public List<Reading> filter(List<Reading> readings, LocalDate today, ZoneId zone) {
        if (this == ALL) return readings;
        long start = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli();
        long end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        List<Reading> result = new ArrayList<>();
        for (Reading reading : readings) {
            if (reading.recordedAt() >= start && reading.recordedAt() < end) result.add(reading);
        }
        return result;
    }
}
