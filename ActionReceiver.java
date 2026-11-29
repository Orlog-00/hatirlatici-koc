package com.koc.hatirlatici;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

/** Bildirimdeki "Yaptım" ve "10 dk ertele" düğmeleri. */
public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String id = intent.getStringExtra("id");
        String act = intent.getAction();
        if (id == null || act == null) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(id.hashCode());
        if ("koc.DONE".equals(act)) {
            Progress.completeTask(c, id);
        } else if ("koc.SNOOZE".equals(act)) {
            List<Task> ts = Store.tasks(c);
            for (Task t : ts) {
                if (t.id.equals(id) && !t.completed) {
                    long at = System.currentTimeMillis() + 10 * 60000L;
                    t.active = true;
                    t.next = Math.min(at, t.deadline);
                    Scheduler.schedule(c, t);
                    Store.saveTasks(c, ts);
                    break;
                }
            }
        }
        Notifier.updateTaskCard(c);
    }
}
