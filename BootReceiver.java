package com.koc.hatirlatici;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Telefon yeniden açılınca veya uygulama güncellenince alarmları ve bildirim kartlarını yeniden kurar. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Scheduler.scheduleAll(c);
        DailyReceiver.schedule(c);
        if ("1".equals(Store.get(c, "lockcard", "0"))) {
            Notifier.lockCard(c, Quotes.next(c), System.nanoTime());
        }
        try {
            Notifier.updateTaskCard(c);
        } catch (Exception e) {
            // yoksay
        }
    }
}
