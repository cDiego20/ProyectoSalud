package mx.pulsodiario.app.model;

import java.util.List;

public record Summary(double systolic, double diastolic, double oxygen, double glucose) {
    public static Summary from(List<Reading> readings) {
        double systolic = 0;
        double diastolic = 0;
        double oxygen = 0;
        double glucose = 0;

        for (Reading reading : readings) {
            systolic += reading.systolic();
            diastolic += reading.diastolic();
            oxygen += reading.oxygen();
            glucose += reading.glucose();
        }

        int size = readings.size();
        if (size == 0) throw new IllegalArgumentException("Se necesita una medición");
        return new Summary(systolic / size, diastolic / size, oxygen / size, glucose / size);
    }
}
