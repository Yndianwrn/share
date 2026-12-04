
package com.share;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.view.View;

import java.io.File;

public abstract class PhotoActivity extends BaseActivity {

    protected String photoPath;

    protected void exportSaved(String photo) {
        if (photo == null || !PublicPhoto.configured(this)) {
            return;
        }

        try {
            PublicPhoto.export(this, photo);
        } catch (Exception e) {
            toast("Foto privat tersimpan; ekspor publik akan dicoba kembali.");
        }
    }

    protected void setupPhoto(Bundle b, String existing) {

        photoPath = b == null
                ? existing
                : b.getString("photoPath", existing);

        preview(this, photoPath);

        View photo = findViewById(R.id.photo);

        if (photo != null) {
            photo.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(i, 101);
            });
        }
    }

    public static void preview(Activity a, String path) {

        ImageView image = a.findViewById(R.id.avatar);

        if (image == null) return;

        image.setClipToOutline(true);

        if (path != null) {
            File file = new File(a.getFilesDir(), path);

            if (file.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());

                if (bitmap != null) {
                    image.setImageBitmap(bitmap);
                }
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        b.putString("photoPath", photoPath);
        super.onSaveInstanceState(b);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);

        if (result != RESULT_OK || data == null) return;

        if (request == 101 && data.getData() != null) {

            Intent i = new Intent(this, CropActivity.class);
            i.setData(data.getData());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivityForResult(i, 102);

        } else if (request == 102) {

            photoPath = data.getStringExtra("photo");
            preview(this, photoPath);
        }
    }
}
