package com.koc.hatirlatici;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Günlük dil hedefi hatırlatması: hedef tamamlanmadıysa akşam bir bildirim gönderir. */
public class DailyReceiver extends BroadcastReceiver {
    static final int ID = 7790;

    public static int hour(Context c) {
        try {
            return Math.max(6, Math.min(23, Integer.parseInt(Store.get(c, "lang_hour", "20"))));
        } catch (Exception e) {
            return 20;
        }
    }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, DailyReceiver.class);
        i.setAction("koc.DAILY");
        return PendingIntent.getBroadcast(c, 7791, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (!"1".equals(Store.get(c, "lang_remind", "1")) || !Progress.hasActiveLang(c)) {
            am.cancel(pi(c));
            return;
        }
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, hour(c));
        t.set(Calendar.MINUTE, 0);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis() + 60000L) t.add(Calendar.DAY_OF_YEAR, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi(c));
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        try {
            if ("1".equals(Store.get(c, "lang_remind", "1")) && Progress.hasActiveLang(c)) {
                int left = Progress.langGoal(c) - Progress.lessonsToday(c);
                if (left > 0) {
                    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                    nm.createNotificationChannel(new NotificationChannel("daily", "Günlük dil hedefi", NotificationManager.IMPORTANCE_DEFAULT));
                    int st = Progress.streak(c);
                    String body = left + " ders/alıştırma kaldı." + (st > 0 ? " 🔥 " + st + " günlük serin bozulmasın!" : " Bugün başla, seri kur!");
                    Intent open = new Intent(c, MainActivity.class);
                    open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    open.putExtra("tab", 3);
                    PendingIntent p = PendingIntent.getActivity(c, 7792, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    nm.notify(ID, new Notification.Builder(c, "daily")
                            .setSmallIcon(R.drawable.ic_notif)
                            .setContentTitle("🌍 Bugünkü dil hedefin")
                            .setContentText(body)
                            .setContentIntent(p)
                            .setAutoCancel(true)
                            .build());
                }
            }
        } catch (Exception e) {
            // yoksay
        }
        schedule(c);
    }
}
