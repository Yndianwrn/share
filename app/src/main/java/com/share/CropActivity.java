
package com.share;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.widget.*;
import android.view.*;

import java.io.*;
import java.util.UUID;

public class CropActivity extends Activity {

    private Bitmap bitmap;
    private ImageView image;
    private SeekBar zoom, x, y;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        try {
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                bitmap = ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(
                                getContentResolver(),
                                getIntent().getData()
                        ),
                        (decoder, info, source) -> {
                            int w = info.getSize().getWidth();
                            int h = info.getSize().getHeight();

                            float scale = Math.min(
                                    1f,
                                    2048f / Math.max(w, h)
                            );

                            decoder.setTargetSize(
                                    Math.max(1, (int)(w * scale)),
                                    Math.max(1, (int)(h * scale))
                            );

                            decoder.setAllocator(
                                    ImageDecoder.ALLOCATOR_SOFTWARE
                            );
                        }
                );
            } else {
                bitmap = BitmapFactory.decodeStream(
                        getContentResolver().openInputStream(
                                getIntent().getData()
                        )
                );
            }

            if (bitmap == null) throw new IOException();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Foto tidak dapat dibuka",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
            return;
        }

        ScrollView scroll = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        int pad = (int)(20 * getResources()
                .getDisplayMetrics().density);

        content.setPadding(pad, pad, pad, pad);
        scroll.addView(content);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("Crop foto profil • 1:1");
        title.setTextSize(24);
        content.addView(title);

        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);

        content.addView(
                image,
                new LinearLayout.LayoutParams(
                        -1,
                        (int)(280 * getResources()
                                .getDisplayMetrics().density)
                )
        );

        zoom = slider(content, "Zoom", 0);
        x = slider(content, "Posisi horizontal", 50);
        y = slider(content, "Posisi vertikal", 50);

        SeekBar.OnSeekBarChangeListener listener =
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar s, int p, boolean user) {
                        refresh();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar s) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar s) {}
                };

        zoom.setOnSeekBarChangeListener(listener);
        x.setOnSeekBarChangeListener(listener);
        y.setOnSeekBarChangeListener(listener);

        refresh();

        Button save = new Button(this);
        save.setText("Simpan crop");
        save.setBackgroundResource(R.drawable.bg_primary);
        save.setTextColor(Color.WHITE);

        content.addView(save);

        save.setOnClickListener(v -> {
            String name = "profile_" +
                    UUID.randomUUID() + ".jpg";

            try (FileOutputStream out =
                         openFileOutput(name, MODE_PRIVATE)) {

                if (!crop().compress(
                        Bitmap.CompressFormat.JPEG, 90, out)) {
                    throw new IOException();
                }

                Intent result = new Intent();
                result.putExtra("photo", name);

                setResult(RESULT_OK, result);
                finish();

            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Gagal menyimpan foto",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        Button cancel = new Button(this);
        cancel.setText("Batal");
        content.addView(cancel);

        cancel.setOnClickListener(v -> finish());
    }

    private SeekBar slider(
            LinearLayout c, String label, int value) {

        TextView t = new TextView(this);
        t.setText(label);
        c.addView(t);

        SeekBar s = new SeekBar(this);
        s.setMax(100);
        s.setProgress(value);
        c.addView(s);

        return s;
    }

    private Bitmap crop() {

        int w = bitmap.getWidth();
        int h = bitmap.getHeight();

        int size = Math.max(
                1,
                (int)(Math.min(w, h) /
                        (1 + zoom.getProgress() / 50f))
        );

        int left = (w - size) * x.getProgress() / 100;
        int top = (h - size) * y.getProgress() / 100;

        Bitmap cropped = Bitmap.createBitmap(
                bitmap, left, top, size, size
        );

        return Bitmap.createScaledBitmap(
                cropped, 512, 512, true
        );
    }

    private void refresh() {
        if (image != null && bitmap != null) {
            image.setImageBitmap(crop());
        }
    }

    @Override
    protected void onDestroy() {
        if (bitmap != null && !bitmap.isRecycled()) {
            bitmap.recycle();
        }
        super.onDestroy();
    }
}
