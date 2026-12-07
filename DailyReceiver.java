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
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, hour(c));
        t.set(Calendar.MINUTE, 0);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis() + 60000L) t.add(Calendar.DAY_OF_YEAR, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi(c));
    }

    static void post(Context c, NotificationManager nm, int id, int tab, String open, String title, String body) {
        Intent i = Notifier.openRaw(c, 'b', null, null, 0, false, null, -1, tab, false);
        if (open != null) i.putExtra("open", open);
        PendingIntent p = PendingIntent.getActivity(c, 7800 + id % 100, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(id, new Notification.Builder(c, "daily")
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(p)
                .setAutoCancel(true)
                .build());
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("daily", "Günlük hatırlatmalar", NotificationManager.IMPORTANCE_DEFAULT));
            int st = Progress.streak(c);
            boolean sent = false;
            if ("1".equals(Store.get(c, "lang_remind", "1")) && Progress.hasActiveLang(c)) {
                int left = Progress.langGoal(c) - Progress.lessonsToday(c);
                if (left > 0) {
                    post(c, nm, ID, 3, null, "🌍 Bugünkü dil hedefin",
                            left + " ders/alıştırma kaldı." + (st > 0 ? " 🔥 " + st + " günlük serin bozulmasın!" : " Bugün başla, seri kur!"));
                    sent = true;
                }
            }
            if (!sent && st >= 2 && !Progress.activeToday(c)) {
                post(c, nm, 7796, 0, null, "🔥 " + st + " günlük serin tehlikede",
                        "Bugün küçük bir görev bitir ya da 5 dakikalık bir ders çöz, seri devam etsin.");
            }
            if (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                post(c, nm, 7797, 0, "weekly", "📊 Haftalık özetin hazır",
                        "Bu hafta kaç görev bitirdin, ne kadar odaklandın? Dokun ve gör.");
            }
            long last = 0;
            try {
                last = Long.parseLong(Store.get(c, "bak_remind", "0"));
            } catch (Exception e) {
                // 0
            }
            if (Store.get(c, "backup_uri", "").isEmpty() && "1".equals(Store.get(c, "onboarded", "0"))
                    && System.currentTimeMillis() - last > 7L * 86400000L) {
                Store.put(c, "bak_remind", String.valueOf(System.currentTimeMillis()));
                post(c, nm, 7798, 4, null, "💾 Verilerini yedekle",
                        "Yedek dosyası seçmedin. Uygulamayı silersen görevlerin ve serin gider. Ayarlar > Yedekleme.");
            }
        } catch (Exception e) {
            // yoksay
        }
        schedule(c);
    }
}
