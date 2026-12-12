
package com.share;

import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import android.util.Log;

public class DashboardActivity extends BaseActivity {

    private boolean asked, picking;
    private String exporting, exported;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        layout(R.layout.activity_dashboard);

        if (b != null) {
            asked = b.getBoolean("asked");
            picking = b.getBoolean("picking");
        }

        // Tombol kelola data barang
        findViewById(R.id.menu_barang).setOnClickListener(
                v -> go(BarangActivity.class, false)
        );

        // Tombol edit profil
        findViewById(R.id.submit).setOnClickListener(
                v -> go(EditProfileActivity.class, false)
        );

        // Tombol logout
        findViewById(R.id.link).setOnClickListener(v -> {
            session.logout();
            go(LoginActivity.class, true);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        b.putBoolean("asked", asked);
        b.putBoolean("picking", picking);

        super.onSaveInstanceState(b);
    }

    @Override
    protected void onResume() {
        super.onResume();

        String[] p = db.profile(session.id());

        // Periksa sesi pengguna
        if (p == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }

        // Tampilkan foto profil
        PhotoActivity.preview(this, p[3]);

        // Tampilkan informasi profil
        TextView profile = findViewById(R.id.profile);

        profile.setText(
                "Halo, " + p[0] + "!\n\n" +
                        "Nama: " + p[0] + "\n" +
                        "Email: " + p[1] + "\n" +
                        "Username: " + p[2] + "\n\n" +
                        "Status: Sesi aktif"
        );

        if (p[3] == null || picking) {
            return;
        }

        // Periksa izin penyimpanan
        if (PublicPhoto.configured(this)) {
            exportPhoto(p[3]);

        } else if (!asked) {

            asked = true;

            new android.app.AlertDialog.Builder(this)
                    .setTitle("Izin penyimpanan foto")
                    .setMessage(
                            "Pilih folder Prak Image Android " +
                                    "(atau folder praktikum pilihan Anda), " +
                                    "tekan Gunakan folder ini, lalu Izinkan. " +
                                    "Subfolder project dibuat otomatis."
                    )
                    .setPositiveButton("Lanjut", (d, w) -> {
                        picking = true;
                        PublicPhoto.choose(this);
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
        }
    }

    // Ekspor foto ke folder publik
    private void exportPhoto(String photo) {

        if (photo == null ||
                photo.equals(exporting) ||
                photo.equals(exported)) {
            return;
        }

        exporting = photo;

        worker.execute(() -> {

            try {

                PublicPhoto.export(this, photo);

                runOnUiThread(() -> {

                    exporting = null;
                    exported = photo;

                    if (!isFinishing() && !isDestroyed()) {
                        toast("Foto tersimpan di folder project");
                    }
                });

            } catch (Exception e) {

                Log.e("PublicPhoto", "Export failed", e);

                runOnUiThread(() -> {

                    exporting = null;

                    if (!isFinishing() && !isDestroyed()) {

                        new android.app.AlertDialog.Builder(this)
                                .setTitle("Ekspor foto gagal")
                                .setMessage(String.valueOf(e.getMessage()))
                                .setPositiveButton(
                                        "Pilih ulang folder",
                                        (d, w) -> {
                                            picking = true;
                                            PublicPhoto.choose(this);
                                        }
                                )
                                .setNegativeButton("Nanti", null)
                                .show();
                    }
                });
            }
        });
    }

    @Override
    protected void onActivityResult(
            int request,
            int result,
            Intent data) {

        super.onActivityResult(request, result, data);

        if (request == PublicPhoto.PICK_FOLDER) {

            picking = false;

            if (result == RESULT_OK && data != null) {

                try {

                    PublicPhoto.remember(this, data);

                    exported = null;

                    String[] profile = db.profile(session.id());

                    if (profile != null) {
                        exportPhoto(profile[3]);
                    }

                } catch (Exception e) {

                    Log.e("PublicPhoto", "Permission failed", e);

                    toast("Izin folder gagal: " + e.getMessage());
                }
            }
        }
    }
}
