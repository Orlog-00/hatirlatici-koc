package com.koc.hatirlatici;

import android.graphics.Color;
import android.widget.LinearLayout;

import java.util.List;
import java.util.UUID;

/** Hazır görev şablonları ve hızlı görev ekleme. */
public class Templates {
    // başlık, aralık (dk), başlangıç saati, bitiş saati
    static final Object[][] T = {
            {"💧 Su iç", 120, 9, 21},
            {"🏃 Spor yap", 1440, 17, 19},
            {"📚 Kitap oku (20 dk)", 1440, 21, 23},
            {"🧘 Nefes / meditasyon (5 dk)", 1440, 8, 10},
            {"🚶 Kalk, 5 dk yürü", 120, 10, 18},
            {"📖 Ders çalış", 1440, 19, 22},
            {"📝 Günü planla", 1440, 8, 9},
            {"😴 Uyku hazırlığı: ekranı bırak", 1440, 22, 23},
            {"💊 Vitamin / ilaç", 1440, 8, 9},
            {"🧹 Odanı topla", 1440, 18, 20},
            {"🌐 Yabancı dil çalış (15 dk)", 1440, 19, 22},
            {"🙏 Bugün şükrettiğin 3 şey", 1440, 21, 23}
    };

    static Task make(String title, long everyMs, int sh, int eh, long durMs) {
        Task t = new Task();
        long now = System.currentTimeMillis();
        t.id = UUID.randomUUID().toString();
        t.title = title;
        t.created = now;
        t.deadline = now + durMs;
        t.everyMs = everyMs;
        t.startHour = sh;
        t.endHour = eh;
        t.next = Math.min(t.adjust(now + 60000L), t.deadline);
        return t;
    }

    static void save(MainActivity a, Task t) {
        List<Task> ts = Store.tasks(a);
        ts.add(t);
        Store.saveTasks(a, ts);
        Scheduler.schedule(a, t);
        Notifier.updateTaskCard(a);
    }

    public static void show(final MainActivity a) {
        LinearLayout pg = a.pageCol("Hazır görevler", () -> a.showTab(1));
        pg.addView(Ui.tv(a, "Tek dokunuşla ekle. Ses, titreşim ve saatleri sonra görevin ✎ tuşundan değiştirebilirsin.", 13, Ui.SUB, false));
        pg.addView(Ui.label(a, "NE KADAR SÜRE HATIRLATSIN?"));
        String[] dn = {"1 hafta", "2 hafta", "1 ay", "3 ay"};
        final long[] dm = {7, 14, 30, 90};
        final int[] sel = {1};
        Ui.add(pg, Ui.spin(a, dn, 1, i -> sel[0] = i));
        for (final Object[] o : T) {
            LinearLayout c = Ui.card(a);
            LinearLayout r = Ui.row(a);
            LinearLayout tx = Ui.col(a);
            tx.addView(Ui.tv(a, (String) o[0], 15, Color.WHITE, true));
            int min = (Integer) o[1];
            tx.addView(Ui.tv(a, (min >= 1440 ? "her gün " : Ui.every(min * 60000L) + " ") + String.format("%02d:00-%02d:00", (Integer) o[2], (Integer) o[3]), 12, Ui.SUB, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(Ui.btn(a, "Ekle", Ui.ACC, v -> {
                save(a, make((String) o[0], (Integer) o[1] * 60000L, (Integer) o[2], (Integer) o[3], dm[sel[0]] * 86400000L));
                a.toast("Eklendi ✅");
            }));
            c.addView(r);
            Ui.add(pg, c);
        }
    }

    /** Bugün ekranındaki hızlı ekleme: yaz, süre seç, ekle. */
    public static void quickAdd(final MainActivity a, LinearLayout pg, final Runnable after) {
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "⚡ Hızlı görev", 14, Color.WHITE, true));
        final android.widget.EditText et = Ui.et(a, "Ne yapacaksın?", false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(a, 8);
        c.addView(et, lp);
        final String[] dn = {"1 saat içinde", "3 saat içinde", "Bugün bitsin", "Yarına kadar", "3 gün", "1 hafta"};
        final long[] dur = {3600000L, 3 * 3600000L, 0, 86400000L, 3 * 86400000L, 7 * 86400000L};
        final long[] ev = {15 * 60000L, 3600000L, 2 * 3600000L, 6 * 3600000L, 12 * 3600000L, 86400000L};
        final int[] sel = {0};
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = Ui.dp(a, 8);
        c.addView(Ui.spin(a, dn, 0, i -> sel[0] = i), sp);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(a, 8);
        c.addView(Ui.btn(a, "Ekle", 0xFF047857, v -> {
            String title = et.getText().toString().trim();
            if (title.isEmpty()) {
                a.toast("Önce görevi yaz.");
                return;
            }
            long d = dur[sel[0]];
            if (d == 0) {
                d = Progress.todayStart() + 23L * 3600000L - System.currentTimeMillis();
                if (d < 3600000L) d = 3 * 3600000L;
            }
            Task t = make(title, ev[sel[0]], sel[0] <= 2 ? 0 : 8, sel[0] <= 2 ? 24 : 23, d);
            save(a, t);
            a.toast("Eklendi. İlk uyarı: " + Ui.fmtShort(t.next));
            after.run();
        }), bp);
        Ui.add(pg, c);
    }
}
