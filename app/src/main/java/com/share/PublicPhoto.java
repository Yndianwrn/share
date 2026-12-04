
package com.share;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class PublicPhoto {

    public static final int PICK_FOLDER = 301;
    private static final String PROJECT = "SharePreferenceSQLite";
    private static final String PREF_NAME = "PhotoStorage";

    private PublicPhoto() {
        // Utility class
    }

    // Membuka pemilih folder
    public static void choose(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        );

        activity.startActivityForResult(intent, PICK_FOLDER);
    }

    // Menyimpan folder yang dipilih pengguna
    public static void remember(Activity activity, Intent data)
            throws Exception {

        if (data == null || data.getData() == null) {
            throw new IOException("Folder tidak dipilih");
        }

        Uri uri = data.getData();

        String documentId =
                DocumentsContract.getTreeDocumentId(uri);

        if (documentId == null || documentId.isEmpty()) {
            throw new IOException("Folder tidak valid");
        }

        int flags = data.getFlags() &
                (Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

        activity.getContentResolver()
                .takePersistableUriPermission(uri, flags);

        activity.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("tree", uri.toString())
                .apply();

        if (!configured(activity)) {
            throw new IOException(
                    "Izin baca dan tulis folder tidak diberikan"
            );
        }
    }

    // Memeriksa apakah folder sudah dikonfigurasi
    public static boolean configured(Context context) {

        String saved = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).getString("tree", null);

        if (saved == null) {
            return false;
        }

        for (android.content.UriPermission permission :
                context.getContentResolver()
                        .getPersistedUriPermissions()) {

            if (permission.getUri().toString().equals(saved)
                    && permission.isReadPermission()
                    && permission.isWritePermission()) {
                return true;
            }
        }

        return false;
    }

    // Mencari file atau folder berdasarkan nama
    private static Uri child(
            Context context,
            Uri tree,
            Uri parent,
            String name
    ) throws IOException {

        Uri children =
                DocumentsContract.buildChildDocumentsUriUsingTree(
                        tree,
                        DocumentsContract.getDocumentId(parent)
                );

        try (android.database.Cursor cursor =
                     context.getContentResolver().query(
                             children,
                             new String[]{
                                     DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                     DocumentsContract.Document.COLUMN_DISPLAY_NAME
                             },
                             null,
                             null,
                             null
                     )) {

            if (cursor == null) {
                throw new IOException("Folder tidak dapat dibaca");
            }

            while (cursor.moveToNext()) {
                String displayName = cursor.getString(1);

                if (name.equals(displayName)) {
                    return DocumentsContract.buildDocumentUriUsingTree(
                            tree,
                            cursor.getString(0)
                    );
                }
            }
        }

        return null;
    }

    // Menyalin foto ke folder pilihan pengguna
    public static void export(Context context, String name)
            throws Exception {

        if (name == null || name.trim().isEmpty()) {
            return;
        }

        String saved = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).getString("tree", null);

        if (saved == null || !configured(context)) {
            throw new IOException("Folder belum dipilih atau izinnya tidak tersedia");
        }

        Uri tree = Uri.parse(saved);

        String treeId =
                DocumentsContract.getTreeDocumentId(tree);

        Uri root =
                DocumentsContract.buildDocumentUriUsingTree(
                        tree,
                        treeId
                );

        // Mencari atau membuat folder project
        Uri directory;

        if (treeId.endsWith("/" + PROJECT)
                || treeId.endsWith(":" + PROJECT)) {

            directory = root;

        } else {

            directory = child(
                    context,
                    tree,
                    root,
                    PROJECT
            );

            if (directory == null) {
                directory = DocumentsContract.createDocument(
                        context.getContentResolver(),
                        root,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        PROJECT
                );
            }
        }

        if (directory == null) {
            throw new IOException("Gagal membuat folder project");
        }

        // Mencari atau membuat file foto
        Uri destination = child(
                context,
                tree,
                directory,
                name
        );

        boolean created = destination == null;

        if (created) {
            destination = DocumentsContract.createDocument(
                    context.getContentResolver(),
                    directory,
                    "image/jpeg",
                    name
            );
        }

        if (destination == null) {
            throw new IOException("Gagal membuat file foto");
        }

        // Menyalin foto dari penyimpanan internal aplikasi
        try (
                InputStream input = context.openFileInput(name);
                OutputStream output =
                        context.getContentResolver()
                                .openOutputStream(destination, "w")
        ) {

            if (output == null) {
                throw new IOException("Gagal membuka file tujuan");
            }

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();

        } catch (Exception e) {

            if (created) {
                try {
                    DocumentsContract.deleteDocument(
                            context.getContentResolver(),
                            destination
                    );
                } catch (Exception ignored) {
                }
            }

            throw e;
        }
    }
}
