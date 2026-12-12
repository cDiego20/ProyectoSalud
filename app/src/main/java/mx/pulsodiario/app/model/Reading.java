package mx.pulsodiario.app.model;

public record Reading(long id, long recordedAt, int systolic, int diastolic,
                      double oxygen, double glucose, String note) {
}
