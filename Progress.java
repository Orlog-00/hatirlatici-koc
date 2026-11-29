package com.koc.hatirlatici;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

/** Seri (üst üste aktif gün), rozetler ve günlük hedefler. Kayıtlar Store'da, yedeğe dahil. */
public class Progress {
    static final String DAYS = "act_days", TOTAL = "done_total";

    public static class Badge {
        public String icon, name, desc;
        public boolean earned;
        public String prog = "";
    }

    static long day(long t) {
        return (t + TimeZone.getDefault().getOffset(t)) / 86400000L;
    }

    public static long today() {
        return day(System.currentTimeMillis());
    }

    /** Bugünü "aktif gün" olarak işaretler (görev bitti, ders çözüldü, ilerleme kaydı eklendi). */
    public static void mark(Context c) {
        Set<Long> s = loadDays(c);
        s.add(today());
        StringBuilder sb = new StringBuilder();
        long min = today() - 400;
        for (long d : s) {
            if (d < min) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(d);
        }
        Store.put(c, DAYS, sb.toString());
    }

    /** Bir görev tamamlandığında çağrılır. */
    public static void taskDone(Context c) {
        int n = 0;
        try {
            n = Integer.parseInt(Store.get(c, TOTAL, "0"));
        } catch (Exception e) {
            // 0
        }
        Store.put(c, TOTAL, String.valueOf(n + 1));
        mark(c);
    }

    static Set<Long> loadDays(Context c) {
        Set<Long> s = new HashSet<>();
        String d = Store.get(c, DAYS, "");
        if (!d.isEmpty()) {
            for (String x : d.split(",")) {
                try {
                    s.add(Long.parseLong(x.trim()));
                } catch (Exception e) {
                    // atla
                }
            }
        }
        for (Task t : Store.tasks(c)) if (t.completed && t.completedAt > 0) s.add(day(t.completedAt));
        JSONArray ls = Store.arr(c, LangUi.LESSONS);
        for (int i = 0; i < ls.length(); i++) {
            JSONObject o = ls.optJSONObject(i);
            if (o != null && o.optLong("ts") > 0) s.add(day(o.optLong("ts")));
        }
        JSONArray es = Store.arr(c, CoachUi.ENTRIES);
        for (int i = 0; i < es.length(); i++) {
            JSONObject o = es.optJSONObject(i);
            if (o != null && o.optLong("ts") > 0) s.add(day(o.optLong("ts")));
        }
        return s;
    }

    public static boolean activeToday(Context c) {
        return loadDays(c).contains(today());
    }

    /** Bugün dahil (ya da bugün henüz yoksa dünden başlayarak) üst üste aktif gün sayısı. */
    public static int streak(Context c) {
        Set<Long> s = loadDays(c);
        long d = today();
        if (!s.contains(d)) d--;
        int n = 0;
        while (s.contains(d)) {
            n++;
            d--;
        }
        return n;
    }

    public static int bestStreak(Context c) {
        Set<Long> s = loadDays(c);
        int best = 0;
        for (long d : s) {
            if (s.contains(d - 1)) continue;
            int n = 0;
            while (s.contains(d + n)) n++;
            best = Math.max(best, n);
        }
        return best;
    }

    /** Son 7 günün (eskiden yeniye) aktiflik durumu. */
    public static boolean[] last7(Context c) {
        Set<Long> s = loadDays(c);
        boolean[] r = new boolean[7];
        for (int i = 0; i < 7; i++) r[i] = s.contains(today() - (6 - i));
        return r;
    }

    public static int tasksDoneTotal(Context c) {
        int n = 0;
        for (Task t : Store.tasks(c)) if (t.completed) n++;
        try {
            n = Math.max(n, Integer.parseInt(Store.get(c, TOTAL, "0")));
        } catch (Exception e) {
            // yok
        }
        return n;
    }

    public static int lessonsTotal(Context c) {
        return Store.arr(c, LangUi.LESSONS).length();
    }

    public static int lessonsToday(Context c) {
        JSONArray ls = Store.arr(c, LangUi.LESSONS);
        int n = 0;
        for (int i = 0; i < ls.length(); i++) {
            JSONObject o = ls.optJSONObject(i);
            if (o != null && day(o.optLong("ts")) == today()) n++;
        }
        return n;
    }

    public static int langGoal(Context c) {
        try {
            return Math.max(1, Math.min(5, Integer.parseInt(Store.get(c, "lang_goal", "1"))));
        } catch (Exception e) {
            return 1;
        }
    }

    public static boolean hasActiveLang(Context c) {
        return Store.arr(c, LangUi.ACTIVE).length() > 0;
    }

    public static int entriesTotal(Context c) {
        return Store.arr(c, CoachUi.ENTRIES).length();
    }

    static Badge b(String icon, String name, String desc, int have, int need) {
        Badge x = new Badge();
        x.icon = icon;
        x.name = name;
        x.desc = desc;
        x.earned = have >= need;
        x.prog = x.earned ? "Kazanıldı" : Math.min(have, need) + " / " + need;
        return x;
    }

    public static List<Badge> badges(Context c) {
        int best = bestStreak(c);
        int td = tasksDoneTotal(c);
        int ls = lessonsTotal(c);
        int en = entriesTotal(c);
        List<Badge> l = new ArrayList<>();
        l.add(b("🌱", "İlk adım", "İlk görevini tamamla", td, 1));
        l.add(b("✅", "İstikrarlı", "10 görev tamamla", td, 10));
        l.add(b("🏆", "Görev ustası", "50 görev tamamla", td, 50));
        l.add(b("👑", "Durdurulamaz", "150 görev tamamla", td, 150));
        l.add(b("🔥", "3 gün seri", "3 gün üst üste aktif ol", best, 3));
        l.add(b("⚡", "Haftalık seri", "7 gün üst üste aktif ol", best, 7));
        l.add(b("💎", "İki hafta", "14 gün üst üste aktif ol", best, 14));
        l.add(b("🌟", "30 gün", "30 gün üst üste aktif ol", best, 30));
        l.add(b("📘", "Öğrenci", "İlk dil dersini bitir", ls, 1));
        l.add(b("🌍", "Dil sevdalısı", "25 dil dersi/sınavı çöz", ls, 25));
        l.add(b("🧭", "Kariyer yolcusu", "İlk ilerleme kaydını ekle", en, 1));
        l.add(b("📈", "Kararlı", "10 ilerleme kaydı ekle", en, 10));
        return l;
    }

    public static int earnedCount(Context c) {
        int n = 0;
        for (Badge x : badges(c)) if (x.earned) n++;
        return n;
    }

    /** Görevi tamamlanmış yapar (alarmı iptal eder, seriyi işler). */
    public static void completeTask(Context c, String id) {
        List<Task> ts = Store.tasks(c);
        for (Task t : ts) {
            if (t.id.equals(id) && !t.completed) {
                t.completed = true;
                t.completedAt = System.currentTimeMillis();
                t.active = false;
                Scheduler.cancel(c, t);
                Store.saveTasks(c, ts);
                taskDone(c);
                break;
            }
        }
        Notifier.updateTaskCard(c);
    }
}
