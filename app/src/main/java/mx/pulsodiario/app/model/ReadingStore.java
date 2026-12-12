package mx.pulsodiario.app.model;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ReadingStore extends SQLiteOpenHelper {
    public ReadingStore(Context context) {
        super(context.getApplicationContext(), "pulso_diario.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("""
                CREATE TABLE readings (
                    id INTEGER PRIMARY KEY,
                    recorded_at INTEGER NOT NULL,
                    systolic INTEGER NOT NULL,
                    diastolic INTEGER NOT NULL,
                    oxygen REAL NOT NULL,
                    glucose REAL NOT NULL,
                    note TEXT NOT NULL DEFAULT ''
                )
                """);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1 && newVersion == 2) {
            db.execSQL("ALTER TABLE readings ADD COLUMN note TEXT NOT NULL DEFAULT ''");
            return;
        }
        throw new SQLiteException("No hay migración para esta versión");
    }

    public List<Reading> all() {
        List<Reading> result = new ArrayList<>();
        String sql = """
                SELECT id, recorded_at, systolic, diastolic, oxygen, glucose, note
                FROM readings ORDER BY recorded_at DESC, id DESC
                """;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.add(new Reading(cursor.getLong(0), cursor.getLong(1),
                        cursor.getInt(2), cursor.getInt(3), cursor.getDouble(4), cursor.getDouble(5), cursor.getString(6)));
            }
        }
        return Collections.unmodifiableList(result);
    }

    public List<Reading> writeAndReadAll(Runnable write) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            write.run();
            List<Reading> readings = all();
            db.setTransactionSuccessful();
            return readings;
        } finally {
            db.endTransaction();
        }
    }

    public void save(Reading reading) {
        ContentValues values = new ContentValues();
        values.put("recorded_at", reading.recordedAt());
        values.put("systolic", reading.systolic());
        values.put("diastolic", reading.diastolic());
        values.put("oxygen", reading.oxygen());
        values.put("glucose", reading.glucose());
        values.put("note", reading.note());

        SQLiteDatabase db = getWritableDatabase();
        if (reading.id() == 0) {
            db.insertOrThrow("readings", null, values);
        } else if (db.update("readings", values, "id = ?", idArgument(reading.id())) != 1) {
            throw new SQLiteException("La medición ya no está disponible");
        }
    }

    public void delete(long id) {
        if (getWritableDatabase().delete("readings", "id = ?", idArgument(id)) != 1) {
            throw new SQLiteException("La medición ya no está disponible");
        }
    }

    private String[] idArgument(long id) {
        return new String[]{Long.toString(id)};
    }
}
