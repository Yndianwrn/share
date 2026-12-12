package com.share;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.util.Locale;

public class BarangActivity extends BaseActivity {

    private long userId;
    private LinearLayout listContainer;
    private TextView emptyView;
    private TextView summaryView;
    private final NumberFormat currencyFormat =
            NumberFormat.getIntegerInstance(new Locale("id", "ID"));

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        layout(R.layout.activity_barang);

        listContainer = findViewById(R.id.list_barang);
        emptyView = findViewById(R.id.empty_view);
        summaryView = findViewById(R.id.tv_summary);

        if (!ensureSession()) {
            return;
        }

        findViewById(R.id.btn_tambah).setOnClickListener(
                v -> showFormDialog(-1, "", "", "", "")
        );

        findViewById(R.id.btn_kembali).setOnClickListener(
                v -> finish()
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ensureSession()) {
            loadBarang();
        }
    }

    private boolean ensureSession() {
        userId = session.id();
        String[] profile = db.profile(userId);
        if (userId <= 0 || profile == null) {
            session.logout();
            go(LoginActivity.class, true);
            finish();
            return false;
        }

        TextView subtitle = findViewById(R.id.tv_subtitle);
        if (subtitle != null) {
            subtitle.setText("Inventaris milik " + profile[0]);
        }
        return true;
    }

    // READ: Memindai Cursor hasil query WHERE user_id=? lalu merender kartu UI
    private void loadBarang() {
        listContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int count = 0;

        try (Cursor cursor = db.bacaBarang(userId)) {
            int idxId = cursor.getColumnIndexOrThrow("id");
            int idxKode = cursor.getColumnIndexOrThrow("kode");
            int idxNama = cursor.getColumnIndexOrThrow("nama");
            int idxStok = cursor.getColumnIndexOrThrow("stok");
            int idxHarga = cursor.getColumnIndexOrThrow("harga");

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idxId);
                String kode = cursor.getString(idxKode);
                String nama = cursor.getString(idxNama);
                int stok = cursor.getInt(idxStok);
                int harga = cursor.getInt(idxHarga);

                View card = inflater.inflate(R.layout.item_barang, listContainer, false);

                TextView tvNama = card.findViewById(R.id.tv_nama);
                TextView tvKode = card.findViewById(R.id.tv_kode);
                TextView tvDetail = card.findViewById(R.id.tv_detail);

                tvNama.setText(nama);
                tvKode.setText(kode);
                tvDetail.setText(
                        "Stok: " + stok + "  •  Harga: Rp " + currencyFormat.format(harga)
                );

                card.findViewById(R.id.btn_ubah).setOnClickListener(v ->
                        showFormDialog(
                                id,
                                kode,
                                nama,
                                String.valueOf(stok),
                                String.valueOf(harga)
                        )
                );

                card.findViewById(R.id.btn_hapus).setOnClickListener(v ->
                        confirmDelete(id, nama)
                );

                listContainer.addView(card);
                count++;
            }
        }

        summaryView.setText("Daftar Barang (" + count + ")");
        emptyView.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    // CREATE & UPDATE: Satu form dengan kepribadian ganda (id == -1 vs id > 0)
    private void showFormDialog(long id, String kode, String nama, String stok, String harga) {
        View formView = LayoutInflater.from(this).inflate(R.layout.form_barang, null);

        TextView formTitle = formView.findViewById(R.id.form_title);
        EditText etKode = formView.findViewById(R.id.et_kode);
        EditText etNama = formView.findViewById(R.id.et_nama);
        EditText etStok = formView.findViewById(R.id.et_stok);
        EditText etHarga = formView.findViewById(R.id.et_harga);
        Button btnSimpan = formView.findViewById(R.id.btn_simpan);
        Button btnBatal = formView.findViewById(R.id.btn_batal);

        boolean isCreate = (id == -1);
        formTitle.setText(isCreate ? "Tambah Barang" : "Ubah Barang");
        btnSimpan.setText(isCreate ? "SIMPAN" : "UBAH");

        if (!isCreate) {
            etKode.setText(kode);
            etNama.setText(nama);
            etStok.setText(stok);
            etHarga.setText(harga);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(formView)
                .create();

        btnBatal.setOnClickListener(v -> dialog.dismiss());

        btnSimpan.setOnClickListener(v -> {
            String kodeVal = etKode.getText().toString().trim();
            String namaVal = etNama.getText().toString().trim();
            String stokStr = etStok.getText().toString().trim();
            String hargaStr = etHarga.getText().toString().trim();

            if (kodeVal.isEmpty()) {
                etKode.setError("Kode barang tidak boleh kosong");
                etKode.requestFocus();
                return;
            }

            if (namaVal.isEmpty()) {
                etNama.setError("Nama barang tidak boleh kosong");
                etNama.requestFocus();
                return;
            }

            int stokVal = parseNonNegativeInt(etStok, stokStr, "Stok");
            if (stokVal < 0) {
                return;
            }

            int hargaVal = parseNonNegativeInt(etHarga, hargaStr, "Harga");
            if (hargaVal < 0) {
                return;
            }

            ContentValues values = new ContentValues();
            if (isCreate) {
                values.put("user_id", userId);
            }
            values.put("kode", kodeVal);
            values.put("nama", namaVal);
            values.put("stok", stokVal);
            values.put("harga", hargaVal);

            try {
                boolean ok = (id == -1)
                        ? db.tambahBarang(values) > 0
                        : db.ubahBarang(values, id, userId) > 0;

                if (ok) {
                    dialog.dismiss();
                    toast(isCreate ? "Barang berhasil ditambahkan" : "Barang berhasil diubah");
                    loadBarang();
                } else {
                    toast("Gagal menyimpan data barang");
                }
            } catch (Exception e) {
                toast("Terjadi kesalahan saat menyimpan data");
            }
        });

        dialog.show();
    }

    private int parseNonNegativeInt(EditText field, String raw, String label) {
        if (raw.isEmpty()) {
            field.setError(label + " tidak boleh kosong");
            field.requestFocus();
            return -1;
        }
        int parsed;
        try {
            parsed = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            field.setError(label + " harus berupa angka bulat");
            field.requestFocus();
            return -1;
        }
        if (parsed < 0) {
            field.setError(label + " tidak boleh negatif");
            field.requestFocus();
            return -1;
        }
        return parsed;
    }

    // DELETE: Konfirmasi AlertDialog sebelum eksekusi db.hapusBarang()
    private void confirmDelete(long id, String nama) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Barang Ini?")
                .setMessage("Data \"" + nama + "\" akan dihapus secara permanen.")
                .setPositiveButton("YA", (d, w) -> {
                    int deleted = db.hapusBarang(id, userId);
                    if (deleted > 0) {
                        toast("Barang berhasil dihapus");
                        loadBarang();
                    } else {
                        toast("Gagal menghapus barang");
                    }
                })
                .setNegativeButton("TIDAK", null)
                .show();
    }
}
