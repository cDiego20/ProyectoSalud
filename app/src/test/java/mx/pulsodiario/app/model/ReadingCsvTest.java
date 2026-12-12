package mx.pulsodiario.app.model;

import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ReadingCsvTest {
    private final ZoneId zone = ZoneId.of("America/Monterrey");
    private final long time = Instant.parse("2026-12-04T12:00:00Z").toEpochMilli();

    @Test
    public void keepsUnitsDecimalsAndMultilineNotes() throws Exception {
        Reading reading = new Reading(1, time, 120, 80, 97.5, 95.25, "En casa, \"sentado\"\nDespués de caminar");
        StringWriter csv = new StringWriter();
        ReadingCsv.write(csv, List.of(reading), zone);
        assertTrue(csv.toString().startsWith("\ufeffFecha y hora,Sistólica (mmHg)"));
        String data = csv.toString().substring(csv.toString().indexOf("\r\n") + 2);
        assertEquals("2026-12-04 06:00:00 -06:00,120,80,97.5,95.25,"
                + "\"En casa, \"\"sentado\"\"\nDespués de caminar\"\r\n", data);
    }

    @Test
    public void protectsNotesThatLookLikeSpreadsheetFormulas() throws Exception {
        Reading reading = new Reading(1, time, 120, 80, 98, 95, " =1+1");
        StringWriter csv = new StringWriter();
        ReadingCsv.write(csv, List.of(reading), zone);
        assertTrue(csv.toString().endsWith(",\"' =1+1\"\r\n"));
    }
}
