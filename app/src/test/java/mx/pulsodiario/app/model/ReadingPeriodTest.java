package mx.pulsodiario.app.model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class ReadingPeriodTest {
    private final LocalDate today = LocalDate.of(2026, 12, 3);
    private final ZoneId zone = ZoneId.of("America/Monterrey");

    @Test
    public void allKeepsTheFullOrderedHistory() {
        List<Reading> readings = List.of(atStartOfDay(1, 0), atStartOfDay(2, 60));
        assertSame(readings, ReadingPeriod.ALL.filter(readings, today, zone));
    }

    @Test
    public void sevenDaysIncludeTodayAndExactlySixEarlierDays() {
        Reading current = atStartOfDay(1, 0);
        Reading sixthDay = atStartOfDay(2, 6);
        Reading seventhDay = atStartOfDay(3, 7);
        Reading future = atStartOfDay(4, -1);
        assertEquals(List.of(current, sixthDay), ReadingPeriod.WEEK.filter(
                List.of(future, current, sixthDay, seventhDay), today, zone));
    }

    @Test
    public void thirtyDaysLeaveOutEarlierReadings() {
        Reading included = atStartOfDay(1, 29);
        Reading excluded = atStartOfDay(2, 30);
        assertEquals(List.of(included), ReadingPeriod.MONTH.filter(List.of(included, excluded), today, zone));
    }

    private Reading atStartOfDay(long id, int daysAgo) {
        long timestamp = today.minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli();
        return new Reading(id, timestamp, 120, 80, 98, 95, "");
    }
}
