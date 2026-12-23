package com.example.bigclock;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.nio.file.*;

public class MainActivity extends Activity {
    private ImageView preview;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(20, 20, 24));
        root.setFitsSystemWindows(true);
        root.setPadding(48, 48, 48, 48);

        preview = new ImageView(this);
        root.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));

        button(root, "Загрузить шрифт (.ttf / .otf)", () -> startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1));
        button(root, "В одну строку / в две", () -> {
            SharedPreferences s = getSharedPreferences("s", 0);
            s.edit().putBoolean("stacked", !s.getBoolean("stacked", false)).apply();
            refresh();
        });
        button(root, "Сменить цвет", () -> {
            int[] colors = {Color.WHITE, Color.BLACK, 0xFFFF5A36, 0xFF7CC4FF, 0xFFB6F27C};
            SharedPreferences s = getSharedPreferences("s", 0);
            int n = (s.getInt("colorIndex", 0) + 1) % colors.length;
            s.edit().putInt("colorIndex", n).putInt("color", colors[n]).apply();
            refresh();
        });
        setContentView(root);
        refresh();
    }

    private void button(LinearLayout root, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        root.addView(btn);
    }

    private void refresh() {
        preview.setImageBitmap(ClockWidget.render(this));
        ClockWidget.updateAll(this);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        File tmp = new File(getFilesDir(), "font.tmp");
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            Files.copy(in, tmp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Typeface.createFromFile(tmp); // throws if not a font
            Files.move(tmp.toPath(), ClockWidget.fontFile(this).toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            refresh();
        } catch (IOException | RuntimeException e) {
            Toast.makeText(this, "Не удалось открыть шрифт", Toast.LENGTH_LONG).show();
        }
    }
}
