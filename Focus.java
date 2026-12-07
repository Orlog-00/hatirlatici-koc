package com.koc.hatirlatici;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Odak zamanlayıcısı (pomodoro): süre bitince bildirim, dakika XP ve seriye yazılır. */
public class Focus {
    static final String END = "focus_end", MIN = "focus_min", LABEL = "focus_label";

    static long end(Context c) {
        try {
            return Long.parseLong(Store.get(c, END, "0"));
        } catch (Exception e) {
            return 0;
        }
    }

    static int minutes(Context c) {
        try {
            return Integer.parseInt(Store.get(c, MIN, "25"));
        } catch (Exception e) {
            return 25;
        }
    }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, FocusReceiver.class);
        i.setAction("koc.FOCUS");
        return PendingIntent.getBroadcast(c, 7801, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void start(Context c, int min, String label) {
        long e = System.currentTimeMillis() + min * 60000L;
        Store.put(c, END, String.valueOf(e));
        Store.put(c, MIN, String.valueOf(min));
        Store.put(c, LABEL, label);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, e, pi(c));
        } catch (Exception ex) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, e, pi(c));
        }
    }

    public static void cancel(Context c) {
        Store.put(c, END, "0");
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c));
    }

    /** Süre dolduysa bir kez kaydeder ve bildirir. true: bu çağrıda tamamlandı. */
    public static synchronized boolean finish(Context c) {
        long e = end(c);
        if (e <= 0 || System.currentTimeMillis() < e - 2000) return false;
        int min = minutes(c);
        Store.put(c, END, "0");
        Progress.addFocus(c, min);
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("focus", "Odak zamanlayıcı", NotificationManager.IMPORTANCE_HIGH));
            Quotes.Q q = Quotes.next(c);
            Intent open = Notifier.openRaw(c, 'b', null, null, 0, false, null, -1, 0, false);
            PendingIntent p = PendingIntent.getActivity(c, 7802, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            nm.notify(7803, new Notification.Builder(c, "focus")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setContentTitle("⏱ Odak süresi bitti: " + min + " dk")
                    .setContentText("Harika iş! " + q.text)
                    .setStyle(new Notification.BigTextStyle().bigText("+" + min + " puan kazandın. " + q.text))
                    .setContentIntent(p)
                    .setAutoCancel(true)
                    .build());
            Sounds.playSound(c, 0);
            Sounds.vibrate(c, 0);
        } catch (Exception ex) {
            // bildirim gösterilemedi
        }
        Notifier.updateTaskCard(c);
        return true;
    }

    static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    public static void show(final MainActivity a) {
        Focus.finish(a);
        LinearLayout pg = a.pageCol("Odak", () -> TodayUi.show(a));
        long e = end(a);
        if (e > System.currentTimeMillis()) {
            running(a, pg, e);
            return;
        }
        a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        pg.addView(Ui.tv(a, "Tek işe odaklan. Süre bitene kadar telefonu bırak; bitince puan ve seri kazanırsın.", 13, Ui.SUB, false));
        LinearLayout st = Ui.card(a);
        st.addView(Ui.tv(a, "Bugün: " + Progress.focusMinutes(a, Progress.todayStart()) + " dk · Son 7 gün: "
                + Progress.focusMinutes(a, System.currentTimeMillis() - 7L * 86400000L) + " dk · Toplam: " + Progress.focusMinutes(a, 0) + " dk", 13.5f, Ui.TXT, false));
        Ui.add(pg, st);
        pg.addView(Ui.label(a, "NE ÜZERİNDE ÇALIŞACAKSIN? (isteğe bağlı)"));
        final EditText et = Ui.et(a, "Örn. Veri yapıları tekrarı", false);
        Ui.add(pg, et);
        pg.addView(Ui.label(a, "SÜRE"));
        final int[] sel = {minutes(a) == 15 || minutes(a) == 45 || minutes(a) == 60 ? minutes(a) : 25};
        final int[] opts = {15, 25, 45, 60};
        final TextView[] chips = new TextView[4];
        LinearLayout row = Ui.row(a);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            chips[i] = Ui.chip(a, opts[i] + " dk", opts[i] == sel[0], v -> {
                sel[0] = opts[k];
                for (int j = 0; j < 4; j++) chips[j].setBackground(Ui.round(a, opts[j] == sel[0] ? Ui.ACC : Ui.CARD2, 20));
            });
            chips[i].setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 6);
            row.addView(chips[i], lp);
        }
        Ui.add(pg, row);
        Ui.add(pg, Ui.btn(a, "▶ Başlat", 0xFF047857, v -> {
            start(a, sel[0], et.getText().toString().trim());
            show(a);
        }));
    }

    static void running(final MainActivity a, LinearLayout pg, final long end) {
        a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        String label = Store.get(a, LABEL, "");
        LinearLayout c = Ui.card(a);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(Ui.tv(a, label.isEmpty() ? "Odaktasın 🎯" : label, 16, Ui.SUB, true));
        final TextView t = Ui.tv(a, clock(end - System.currentTimeMillis()), 64, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(a, 16), 0, Ui.dp(a, 16));
        c.addView(t);
        Quotes.Q q = TodayUi.quoteOfDay(a);
        c.addView(Ui.tv(a, q.text, 13, Ui.SUB, false));
        Ui.add(pg, c);
        Ui.add(pg, Ui.btn(a, "Vazgeç (puan verilmez)", 0xFF7F1D1D, v -> {
            cancel(a);
            show(a);
        }));
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!t.isAttachedToWindow()) return;
            long left = end - System.currentTimeMillis();
            if (left <= 0) {
                Focus.finish(a);
                a.celebrate("Odak tamam! Puan kazandın");
                show(a);
                return;
            }
            t.setText(clock(left));
            t.postDelayed(tick[0], 1000);
        };
        t.postDelayed(tick[0], 1000);
    }
}
