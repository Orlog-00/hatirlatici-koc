package com.koc.hatirlatici;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** "Bugün" ana ekranı: seri, günün sözü, sıradaki görevler, günlük dil hedefi, kariyerler, rozetler. */
public class TodayUi {

    /** Gün boyunca sabit kalan söz (widget ile ortak). */
    public static Quotes.Q quoteOfDay(Context c) {
        String key = String.valueOf(Progress.today());
        Quotes.Q q = new Quotes.Q();
        if (key.equals(Store.get(c, "qod_day", ""))) {
            q.text = Store.get(c, "qod_text", "");
            q.author = Store.get(c, "qod_author", "");
            String cat = Store.get(c, "qod_cat", "b");
            q.cat = cat.isEmpty() ? 'b' : cat.charAt(0);
            if (!q.text.isEmpty()) return q;
        }
        q = Quotes.next(c);
        Store.put(c, "qod_day", key);
        Store.put(c, "qod_text", q.text);
        Store.put(c, "qod_author", q.author == null ? "" : q.author);
        Store.put(c, "qod_cat", String.valueOf(q.cat));
        return q;
    }

    static String greeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return "İyi geceler";
        if (h < 12) return "Günaydın";
        if (h < 18) return "İyi günler";
        return "İyi akşamlar";
    }

    public static void show(final MainActivity a) {
        String name = Store.get(a, "uname", "").trim();
        LinearLayout pg = a.pageCol(greeting() + (name.isEmpty() ? "" : ", " + name), null);

        // seri
        int st = Progress.streak(a);
        boolean actToday = Progress.activeToday(a);
        LinearLayout sc = Ui.card(a);
        LinearLayout top = Ui.row(a);
        TextView big = Ui.tv(a, "🔥 " + st, 34, Ui.WARN, true);
        top.addView(big);
        LinearLayout tx = Ui.col(a);
        tx.setPadding(Ui.dp(a, 12), 0, 0, 0);
        tx.addView(Ui.tv(a, st == 0 ? "Seriyi bugün başlat" : st + " günlük seri", 16, Color.WHITE, true));
        tx.addView(Ui.tv(a, actToday ? "Bugün tamam, harika! Yarın devam." : (st > 0 ? "Bozulmaması için bugün bir görev bitir ya da ders çöz." : "Bir görev bitir, ders çöz ya da ilerleme kaydı ekle."), 12.5f, Ui.SUB, false));
        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        sc.addView(top);
        LinearLayout dots = Ui.row(a);
        dots.setPadding(0, Ui.dp(a, 12), 0, 0);
        boolean[] l7 = Progress.last7(a);
        String[] dn = {"Paz", "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt"};
        Calendar cal = Calendar.getInstance();
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) cal.clone();
            d.add(Calendar.DAY_OF_YEAR, -(6 - i));
            LinearLayout cell = Ui.col(a);
            cell.setGravity(Gravity.CENTER);
            TextView dot = Ui.tv(a, l7[i] ? "✓" : "", 14, Color.WHITE, true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(Ui.round(a, l7[i] ? Ui.ACC : Ui.CARD2, 18));
            cell.addView(dot, new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.dp(a, 34)));
            TextView lb = Ui.tv(a, dn[d.get(Calendar.DAY_OF_WEEK) - 1], 10.5f, i == 6 ? Color.WHITE : Ui.SUB, false);
            lb.setGravity(Gravity.CENTER);
            cell.addView(lb);
            dots.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        sc.addView(dots);
        Ui.add(pg, sc);

        // günün sözü
        final Quotes.Q q = quoteOfDay(a);
        LinearLayout qc = Ui.card(a);
        qc.addView(Ui.tv(a, "💬 Günün sözü", 12, Ui.SUB, true));
        TextView qt = Ui.tv(a, q.text, 15, Ui.TXT, false);
        qt.setPadding(0, Ui.dp(a, 6), 0, 0);
        qc.addView(qt);
        if (q.author != null && !q.author.isEmpty()) qc.addView(Ui.tv(a, "— " + q.author, 12, Ui.SUB, false));
        qc.addView(Ui.tv(a, "Dokun: tam ekran aç", 11, Ui.SUB, false));
        qc.setOnClickListener(v -> a.showQuote(q.cat, q.text, q.author == null ? "" : q.author, System.nanoTime(), true, null, -1));
        Ui.add(pg, qc);

        // sıradaki görevler
        pg.addView(Ui.label(a, "SIRADAKİ GÖREVLER"));
        long now = System.currentTimeMillis();
        List<Task> act = new ArrayList<>();
        for (Task t : Store.tasks(a)) if (t.status(now) == Task.ACTIVE) act.add(t);
        Collections.sort(act, new Comparator<Task>() {
            @Override
            public int compare(Task x, Task y) {
                return Long.compare(x.deadline, y.deadline);
            }
        });
        if (act.isEmpty()) {
            LinearLayout e = Ui.card(a);
            e.addView(Ui.tv(a, "Aktif görev yok. Yeni bir görev ekleyip hedeflerine adım at.", 14, Ui.SUB, false));
            Ui.add(pg, e);
            Ui.add(pg, Ui.btn(a, "➕ Görev ekle", Ui.ACC, v -> {
                a.showTab(1);
                TasksUi.form(a, null);
            }));
        }
        for (int i = 0; i < Math.min(3, act.size()); i++) {
            final Task t = act.get(i);
            LinearLayout c = Ui.card(a);
            LinearLayout r = Ui.row(a);
            LinearLayout tl = Ui.col(a);
            tl.addView(Ui.tv(a, t.title, 16, Color.WHITE, true));
            tl.addView(Ui.tv(a, "⏳ " + Ui.remain(t.deadline - now) + " · sonraki uyarı " + Ui.fmtShort(t.next), 12, Ui.SUB, false));
            r.addView(tl, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(Ui.btn(a, "✔ Yaptım", 0xFF047857, v -> {
                Progress.completeTask(a, t.id);
                a.celebrate("Harika! Bir görev daha bitti");
                show(a);
            }));
            c.addView(r);
            Ui.add(pg, c);
        }
        if (act.size() > 3) {
            Ui.add(pg, Ui.btn(a, "Tüm görevler (" + act.size() + ")", Ui.CARD2, v -> a.showTab(1)));
        }

        // dil hedefi
        if (Progress.hasActiveLang(a)) {
            int goal = Progress.langGoal(a);
            int done = Progress.lessonsToday(a);
            LinearLayout lc = Ui.card(a);
            lc.addView(Ui.tv(a, "🌍 Bugünkü dil hedefi: " + Math.min(done, goal) + " / " + goal, 15, Color.WHITE, true));
            TextView sb = Ui.tv(a, done >= goal ? "Hedef tamam ✅" : "Bir ders, sınav ya da kelime sınaması çöz.", 12.5f, done >= goal ? Ui.OK : Ui.SUB, false);
            sb.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
            lc.addView(sb);
            lc.addView(Ui.bar(a, 100 * Math.min(done, goal) / goal, done >= goal ? Ui.OK : Ui.ACC));
            lc.setOnClickListener(v -> a.showTab(3));
            Ui.add(pg, lc);
        }

        // kariyerler
        List<JSONObject> cs = CoachUi.careers(a);
        int shown = 0;
        for (JSONObject o : cs) {
            if (!"active".equals(o.optString("status", "active"))) continue;
            if (shown == 0) pg.addView(Ui.label(a, "KARİYERLERİM"));
            if (shown >= 3) break;
            shown++;
            final String id = o.optString("id");
            int pct = CoachUi.latestPct(a, id);
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "🎯 " + o.optString("name") + " · %" + pct, 15, Color.WHITE, true));
            c.addView(Ui.bar(a, pct, Ui.OK));
            c.setOnClickListener(v -> {
                a.showTab(2);
                CoachUi.careerPage(a, id);
            });
            Ui.add(pg, c);
        }

        // rozetler
        LinearLayout bc = Ui.card(a);
        List<Progress.Badge> bl = Progress.badges(a);
        int earned = 0;
        StringBuilder ic = new StringBuilder();
        for (Progress.Badge b : bl) {
            if (b.earned) {
                earned++;
                ic.append(b.icon).append(' ');
            }
        }
        bc.addView(Ui.tv(a, "🏅 Rozetlerim: " + earned + " / " + bl.size(), 15, Color.WHITE, true));
        bc.addView(Ui.tv(a, earned == 0 ? "İlk rozetin için bir görev bitir." : ic.toString(), earned == 0 ? 12.5f : 22, Ui.SUB, false));
        bc.setOnClickListener(v -> badges(a));
        Ui.add(pg, bc);
    }

    static void badges(final MainActivity a) {
        LinearLayout pg = a.pageCol("Rozetlerim", () -> show(a));
        pg.addView(Ui.tv(a, "En uzun serin: " + Progress.bestStreak(a) + " gün · Tamamlanan görev: " + Progress.tasksDoneTotal(a)
                + " · Ders: " + Progress.lessonsTotal(a), 12.5f, Ui.SUB, false));
        for (Progress.Badge b : Progress.badges(a)) {
            LinearLayout c = Ui.card(a);
            c.setAlpha(b.earned ? 1f : 0.5f);
            LinearLayout r = Ui.row(a);
            r.addView(Ui.tv(a, b.earned ? b.icon : "🔒", 28, Color.WHITE, false));
            LinearLayout tx = Ui.col(a);
            tx.setPadding(Ui.dp(a, 12), 0, 0, 0);
            tx.addView(Ui.tv(a, b.name, 16, Color.WHITE, true));
            tx.addView(Ui.tv(a, b.desc, 12.5f, Ui.SUB, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(Ui.tv(a, b.prog, 12, b.earned ? Ui.OK : Ui.SUB, true));
            c.addView(r);
            Ui.add(pg, c);
        }
    }
}
