package com.koc.hatirlatici;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Ana ekran widget'ı: seri, günün sözü ve en yakın 3 görev. */
public class Widget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, build(c));
    }

    public static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews v = build(c);
            for (int id : ids) m.updateAppWidget(id, v);
        } catch (Exception e) {
            // yoksay
        }
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.l_widget);
        int st = Progress.streak(c);
        v.setTextViewText(R.id.w_streak, (st > 0 ? "🔥 " + st + " günlük seri" : "🔥 Bugün seriyi başlat") + "  ·  Hatırlatıcı Koç");
        v.setTextViewText(R.id.w_quote, TodayUi.quoteOfDay(c).text);
        long now = System.currentTimeMillis();
        List<Task> act = new ArrayList<>();
        for (Task t : Store.tasks(c)) if (t.status(now) == Task.ACTIVE) act.add(t);
        Collections.sort(act, new Comparator<Task>() {
            @Override
            public int compare(Task a, Task b) {
                return Long.compare(a.deadline, b.deadline);
            }
        });
        int[] ids = {R.id.w_t1, R.id.w_t2, R.id.w_t3};
        for (int i = 0; i < 3; i++) {
            if (i < act.size()) {
                Task t = act.get(i);
                v.setTextViewText(ids[i], (i == 0 ? "▶ " : "• ") + t.title + " — " + Ui.remain(t.deadline - now));
            } else {
                v.setTextViewText(ids[i], i == 0 ? "Aktif görev yok. Dokun ve ekle." : "");
            }
        }
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("tab", 0);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 7795, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
