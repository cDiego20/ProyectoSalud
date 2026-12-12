package mx.pulsodiario.app.model;

import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class ReadingCsv {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss XXX", Locale.ROOT);

    private ReadingCsv() {
    }

    public static void write(Writer writer, List<Reading> readings, ZoneId zone) throws IOException {
        writer.write("\ufeffFecha y hora,Sistólica (mmHg),Diastólica (mmHg),SpO₂ (%),Glucosa (mg/dL),Nota\r\n");
        for (Reading reading : readings) {
            writer.write(DATE.format(Instant.ofEpochMilli(reading.recordedAt()).atZone(zone)));
            writer.write("," + reading.systolic() + "," + reading.diastolic());
            writer.write("," + number(reading.oxygen()) + "," + number(reading.glucose()) + ",");
            writer.write(quoteNote(reading.note()));
            writer.write("\r\n");
        }
    }

    private static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private static String quoteNote(String note) {
        String candidate = note.trim();
        if (!candidate.isEmpty() && "=+-@＝＋－＠".indexOf(candidate.charAt(0)) >= 0) {
            note = "'" + note;
        }
        return "\"" + note.replace("\"", "\"\"") + "\"";
    }
}
