
package com.share;

import android.os.Bundle;
import android.widget.EditText;

public class EditProfileActivity extends PhotoActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        layout(R.layout.activity_edit_profile);

        long id = session.id();
        String[] p = db.profile(id);

        // Periksa data profil
        if (p == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }

        // Atur foto profil
        setupPhoto(b, p[3]);

        // Isi data profil ketika Activity pertama kali dibuka
        if (b == null) {
            ((EditText) findViewById(R.id.nama)).setText(p[0]);
            ((EditText) findViewById(R.id.email)).setText(p[1]);
            ((EditText) findViewById(R.id.username)).setText(p[2]);
        }

        // Tombol kembali
        findViewById(R.id.link).setOnClickListener(
                v -> finish()
        );

        // Tombol simpan perubahan
        findViewById(R.id.submit).setOnClickListener(v -> {

            String n = value(R.id.nama);
            String e = value(R.id.email);
            String u = value(R.id.username);

            if (!valid(n, e, u)) {
                return;
            }

            final String photo = photoPath;

            task(v, () -> {

                boolean ok = db.update(id, n, e, u, photo);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (ok) {

                        // Hapus foto lama jika foto diganti
                        if (p[3] != null && !p[3].equals(photo)) {
                            deleteFile(p[3]);
                        }

                        toast("Profil berhasil diperbarui");
                        finish();

                    } else {

                        toast(
                                "Gagal menyimpan: periksa email atau username"
                        );
                    }
                });
            });
        });
    }
}
