package com.example.bigclock;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.text.format.DateFormat;
import android.widget.RemoteViews;
import java.io.File;
import java.util.Date;

public class ClockWidget extends AppWidgetProvider {
    @Override
    public void onReceive(Context c, Intent i) {
        updateAll(c);
    }

    @Override
    public void onDisabled(Context c) {
        c.getSystemService(AlarmManager.class).cancel(tick(c));
    }

    static File fontFile(Context c) {
        return new File(c.getFilesDir(), "font");
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        ComponentName name = new ComponentName(c, ClockWidget.class);
        if (m.getAppWidgetIds(name).length == 0) return;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setImageViewBitmap(R.id.clock, render(c));
        v.setOnClickPendingIntent(R.id.clock, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(name, v);

        long next = (System.currentTimeMillis() / 60000 + 1) * 60000;
        AlarmManager a = c.getSystemService(AlarmManager.class);
        if (a.canScheduleExactAlarms()) a.setExact(AlarmManager.RTC, next, tick(c));
        else a.set(AlarmManager.RTC, next, tick(c));
    }

    static PendingIntent tick(Context c) {
        Intent i = new Intent(c, ClockWidget.class).setAction("com.example.bigclock.TICK");
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_IMMUTABLE);
    }

    static Bitmap render(Context c) {
        SharedPreferences s = c.getSharedPreferences("s", 0);
        boolean stacked = s.getBoolean("stacked", false);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(s.getInt("color", Color.WHITE));
        p.setTextSize(400);
        try {
            if (fontFile(c).exists()) p.setTypeface(Typeface.createFromFile(fontFile(c)));
        } catch (RuntimeException ignored) { }

        String h = DateFormat.is24HourFormat(c) ? "HH" : "hh";
        Date now = new Date();
        String[] lines = stacked
                ? new String[]{DateFormat.format(h, now).toString(), DateFormat.format("mm", now).toString()}
                : new String[]{DateFormat.format(h + ":mm", now).toString()};

        Rect[] r = new Rect[lines.length];
        int gap = 40, w = 1, height = gap * (lines.length - 1);
        for (int n = 0; n < lines.length; n++) {
            r[n] = new Rect();
            p.getTextBounds(lines[n], 0, lines[n].length(), r[n]);
            w = Math.max(w, r[n].width());
            height += r[n].height();
        }
        height = Math.max(height, 1);
        // limit bitmap size so the widget host accepts it
        float k = Math.min(1f, Math.min(1000f / w, 1000f / height));
        Bitmap b = Bitmap.createBitmap(Math.max(1, (int) (w * k) + 8),
                Math.max(1, (int) (height * k) + 8), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        canvas.translate(4, 4);
        canvas.scale(k, k);
        float y = 0;
        for (int n = 0; n < lines.length; n++) {
            canvas.drawText(lines[n], (w - r[n].width()) / 2f - r[n].left, y - r[n].top, p);
            y += r[n].height() + gap;
        }
        return b;
    }
}
