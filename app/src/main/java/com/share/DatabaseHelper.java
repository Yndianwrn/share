
package com.share;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;

public class DatabaseHelper extends SQLiteOpenHelper {

    public DatabaseHelper(Context c) {
        super(c, "db_authentication.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "nama TEXT NOT NULL, " +
                        "email TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        "username TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                        "password_hash TEXT NOT NULL, " +
                        "photo TEXT)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN photo TEXT");
        }
    }

    private ContentValues values(String nama, String email, String username) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("email", email);
        v.put("username", username);
        return v;
    }

    public boolean emailExists(String email) {
        return exists("email", email);
    }

    public boolean usernameExists(String username) {
        return exists("username", username);
    }

    private boolean exists(String column, String value) {
        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"id"},
                column + "=?",
                new String[]{value},
                null, null, null, "1")) {
            return c.moveToFirst();
        }
    }

    public long register(String nama, String email,
                         String username, String password, String photo) {

        ContentValues v = values(nama, email, username);
        v.put("password_hash", PasswordHelper.hash(password));
        v.put("photo", photo);

        try {
            return getWritableDatabase().insertOrThrow("users", null, v);
        } catch (SQLiteConstraintException e) {
            return -1;
        }
    }

    public long login(String username, String password) {
        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"id", "password_hash"},
                "(email=? OR username=?)",
                new String[]{username, username},
                null, null, null)) {

            if (c.moveToFirst()) {
                return PasswordHelper.verify(password, c.getString(1))
                        ? c.getLong(0) : -1;
            }
        }
        return -1;
    }

    public String[] profile(long id) {
        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"nama", "email", "username", "photo"},
                "id=?",
                new String[]{String.valueOf(id)},
                null, null, null)) {

            if (c.moveToFirst()) {
                return new String[]{
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3)
                };
            }
        }
        return null;
    }

    public boolean update(long id, String nama, String email,
                          String username, String photo) {

        ContentValues v = values(nama, email, username);
        v.put("photo", photo);

        try {
            return getWritableDatabase().update(
                    "users", v, "id=?",
                    new String[]{String.valueOf(id)}) == 1;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }
}
