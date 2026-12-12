package mx.pulsodiario.app.viewmodel;

import android.content.ContentResolver;
import android.database.sqlite.SQLiteException;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import mx.pulsodiario.app.model.Reading;
import mx.pulsodiario.app.model.ReadingStore;
import mx.pulsodiario.app.model.ReadingCsv;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HealthViewModel extends ViewModel {
    public enum Status {
        LOADING, READY, SAVING, SAVED, DELETING, DELETED, LOAD_FAILED, SAVE_FAILED, DELETE_FAILED;

        public boolean busy() {
            return this == LOADING || this == SAVING || this == DELETING;
        }
    }

    public enum CsvStatus { IDLE, WRITING, DONE, FAILED }

    public record State(List<Reading> readings, Status status) {
    }

    private final ReadingStore store;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final MutableLiveData<CsvStatus> csvStatus = new MutableLiveData<>(CsvStatus.IDLE);

    public HealthViewModel(ReadingStore store) {
        this.store = store;
        refresh();
    }

    public LiveData<State> state() {
        return state;
    }

    public void refresh() {
        change(Status.LOADING, Status.READY, Status.LOAD_FAILED, null);
    }

    public void save(Reading reading) {
        change(Status.SAVING, Status.SAVED, Status.SAVE_FAILED, () -> store.save(reading));
    }

    public void delete(long id) {
        change(Status.DELETING, Status.DELETED, Status.DELETE_FAILED, () -> store.delete(id));
    }

    public void acknowledge() {
        State current = state.getValue();
        state.setValue(new State(current.readings(), Status.READY));
    }

    public LiveData<CsvStatus> csvStatus() {
        return csvStatus;
    }

    public void acknowledgeCsv() {
        csvStatus.setValue(CsvStatus.IDLE);
    }

    public void writeCsv(ContentResolver resolver, Uri uri, List<Reading> rows, ZoneId zone) {
        if (csvStatus.getValue() == CsvStatus.WRITING) return;
        csvStatus.setValue(CsvStatus.WRITING);
        executor.execute(() -> {
            try (OutputStream stream = resolver.openOutputStream(uri, "wt")) {
                if (stream == null) throw new IOException("Destino del CSV no disponible");
                OutputStreamWriter writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8);
                ReadingCsv.write(writer, rows, zone);
                writer.flush();
            } catch (IOException | SecurityException | IllegalArgumentException error) {
                Log.e("PulsoDiario", "Guardar CSV", error);
                csvStatus.postValue(CsvStatus.FAILED);
                return;
            }
            csvStatus.postValue(CsvStatus.DONE);
        });
    }

    private void change(Status busy, Status done, Status failed, Runnable write) {
        State current = state.getValue();
        if (current != null && current.status().busy()) return;
        List<Reading> previous = current == null ? Collections.emptyList() : current.readings();
        state.setValue(new State(previous, busy));
        executor.execute(() -> {
            try {
                List<Reading> readings = write == null ? store.all() : store.writeAndReadAll(write);
                state.postValue(new State(readings, done));
            } catch (SQLiteException error) {
                Log.e("PulsoDiario", "Operación de almacenamiento", error);
                state.postValue(new State(previous, failed));
            }
        });
    }

    @Override
    protected void onCleared() {
        executor.execute(store::close);
        executor.shutdown();
    }
}
