
package com.share;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;
import android.view.View;
import android.view.WindowInsets;
import android.text.method.PasswordTransformationMethod;

import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public abstract class BaseActivity extends Activity {

    protected DatabaseHelper db;
    protected SessionManager session;

    protected final ExecutorService worker =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        db = new DatabaseHelper(this);
        session = new SessionManager(this);
    }

    protected void layout(int resource) {
        setContentView(resource);

        View root = findViewById(R.id.root);

        if (root == null) return;

        root.setOnApplyWindowInsetsListener((v, insets) -> {

            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars =
                        insets.getInsets(
                                WindowInsets.Type.systemBars()
                                        | WindowInsets.Type.ime()
                        );

                v.setPadding(
                        bars.left, bars.top,
                        bars.right, bars.bottom
                );

            } else {
                v.setPadding(
                        insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),
                        insets.getSystemWindowInsetBottom()
                );
            }

            return insets;
        });

        root.requestApplyInsets();

        toggle(R.id.password, R.id.show_password);
        toggle(R.id.confirm, R.id.show_confirm);

        if (root instanceof ScrollView) {
            root.getViewTreeObserver()
                    .addOnGlobalLayoutListener(() -> {
                        View focused = getCurrentFocus();

                        if (focused instanceof EditText) {
                            android.graphics.Rect rect =
                                    new android.graphics.Rect();

                            focused.getDrawingRect(rect);
                            focused.requestRectangleOnScreen(rect, false);
                        }
                    });
        }
    }

    private void toggle(int field, int check) {
        EditText e = findViewById(field);
        CheckBox c = findViewById(check);

        if (e != null && c != null) {
            c.setOnCheckedChangeListener((v, on) -> {
                e.setTransformationMethod(
                        on ? null :
                                PasswordTransformationMethod.getInstance()
                );

                e.setSelection(e.length());
            });
        }
    }

    protected String value(int id) {
        return ((EditText) findViewById(id))
                .getText().toString().trim();
    }

    protected String password(int id) {
        return ((EditText) findViewById(id))
                .getText().toString();
    }

    protected void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    protected void go(Class<?> target, boolean clear) {
        Intent i = new Intent(this, target);

        if (clear) {
            i.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );
        }

        startActivity(i);
    }

    protected boolean valid(String n, String e, String u) {

        if (u.contains("@")) {
            toast("Username tidak boleh mengandung @");
            return false;
        }

        if (n.isEmpty() || u.isEmpty() ||
                !android.util.Patterns.EMAIL_ADDRESS
                        .matcher(e).matches()) {

            toast("Lengkapi nama, email valid dan username");
            return false;
        }

        return true;
    }

    protected void task(View button, Runnable job) {
        button.setEnabled(false);

        worker.execute(() -> {
            try {
                job.run();

            } catch (Exception e) {
                runOnUiThread(() -> toast("Operasi gagal"));

            } finally {
                runOnUiThread(() -> button.setEnabled(true));
            }
        });
    }

    @Override
    protected void onDestroy() {
        db.close();
        worker.shutdownNow();
        super.onDestroy();
    }
}
