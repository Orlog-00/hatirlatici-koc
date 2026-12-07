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
        int xp = Progress.xp(a);
        int lvl = Progress.level(xp);
        int s0 = Progress.levelStart(lvl), s1 = Progress.levelStart(lvl + 1);
        TextView lt = Ui.tv(a, "Seviye " + lvl + " · " + Progress.rank(lvl) + "     " + xp + " / " + s1 + " XP", 13, Ui.TXT, true);
        lt.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 4));
        sc.addView(lt);
        sc.addView(Ui.bar(a, 100 * (xp - s0) / Math.max(1, s1 - s0), Ui.WARN));
        int[] si = Progress.streakInfo(a);
        TextView fz = Ui.tv(a, "🧊 Seri koruma hakkın: " + si[1] + "  (tek günlük aksamayı affeder; her 7 aktif günde 1 kazanırsın, en fazla 2)", 11.5f, Ui.SUB, false);
        fz.setPadding(0, Ui.dp(a, 6), 0, 0);
        sc.addView(fz);
        Ui.add(pg, sc);

        LinearLayout qr = Ui.row(a);
        Ui.addW(qr, Ui.btn(a, "⏱ Odak", 0xFF0E7490, v -> Focus.show(a)));
        Ui.addW(qr, Ui.btn(a, "📊 Hafta özeti", 0xFF7C3AED, v -> WeeklyUi.show(a)));
        Ui.add(pg, qr);

        if (Store.get(a, "backup_uri", "").isEmpty() && "1".equals(Store.get(a, "onboarded", "0"))) {
            LinearLayout bw = Ui.card(a);
            bw.addView(Ui.tv(a, "⚠ Yedek yok", 14, Ui.WARN, true));
            bw.addView(Ui.tv(a, "Uygulamayı silersen tüm görev, seri ve kayıtların gider. Bir yedek dosyası seçmen yeterli.", 12.5f, Ui.SUB, false));
            bw.addView(Ui.btn(a, "Yedeği ayarla", Ui.CARD2, v -> a.showTab(4)));
            Ui.add(pg, bw);
        }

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

        Templates.quickAdd(a, pg, () -> show(a));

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

        reflectCard(a, pg);
        planCard(a, pg);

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

        heatmap(a, pg);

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

    static final String[] MOODS = {"😞", "😕", "😐", "🙂", "😄"};

    /** Gün sonu notu: bugün nasıldı + tek cümle. Günde bir kez, değiştirilemez. */
    static void reflectCard(final MainActivity a, LinearLayout pg) {
        LinearLayout c = Ui.card(a);
        if (Progress.reflectedToday(a)) {
            org.json.JSONArray ar = Store.arr(a, Progress.REFL);
            JSONObject last = ar.optJSONObject(ar.length() - 1);
            c.addView(Ui.tv(a, "🌙 Bugünün notu kaydedildi " + (last == null ? "" : MOODS[Math.max(0, Math.min(4, last.optInt("mood") - 1))]), 14, Ui.OK, true));
            if (last != null && !last.optString("note").isEmpty()) c.addView(Ui.tv(a, last.optString("note"), 13, Ui.SUB, false));
            Ui.add(pg, c);
            return;
        }
        c.addView(Ui.tv(a, "🌙 Gün sonu: bugün nasıldı?", 14, Color.WHITE, true));
        final int[] mood = {3};
        final TextView[] chips = new TextView[5];
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        for (int i = 0; i < 5; i++) {
            final int k = i;
            chips[i] = Ui.chip(a, MOODS[i], i == 2, v -> {
                mood[0] = k + 1;
                for (int j = 0; j < 5; j++) chips[j].setBackground(Ui.round(a, j == k ? Ui.ACC : Ui.CARD2, 20));
            });
            chips[i].setTextSize(20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 5);
            row.addView(chips[i], lp);
        }
        c.addView(row);
        final android.widget.EditText et = Ui.et(a, "Bir cümle: bugün ne öğrendin / neye şükrettin?", false);
        c.addView(et);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = Ui.dp(a, 8);
        c.addView(Ui.btn(a, "Kaydet (+5 XP)", 0xFF047857, v -> {
            Progress.addReflection(a, mood[0], et.getText().toString().trim());
            a.celebrate("Günü kapattın, aferin");
            show(a);
        }), bp);
        Ui.add(pg, c);
    }

    /** Koçtan günün planı (yapay zekâ). Gün boyunca saklanır. */
    static void planCard(final MainActivity a, LinearLayout pg) {
        String day = String.valueOf(Progress.today());
        if (day.equals(Store.get(a, "plan_day", ""))) {
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "🧠 Koçun bugünkü planı", 14, Color.WHITE, true));
            TextView t = Ui.tv(a, Store.get(a, "plan_text", ""), 13.5f, Ui.TXT, false);
            t.setPadding(0, Ui.dp(a, 6), 0, 0);
            t.setTextIsSelectable(true);
            c.addView(t);
            Ui.add(pg, c);
            return;
        }
        Ui.add(pg, Ui.btn(a, "🧠 Koçtan bugünün planını iste", 0xFF7C3AED, v -> {
            if (a.key().isEmpty()) {
                a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
                return;
            }
            long now = System.currentTimeMillis();
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (Task t : Store.tasks(a)) {
                if (t.status(now) == Task.ACTIVE && n < 8) {
                    sb.append("- ").append(t.title).append(" (").append(Ui.remain(t.deadline - now)).append(")\n");
                    n++;
                }
            }
            StringBuilder cs = new StringBuilder();
            for (JSONObject o : CoachUi.careers(a)) {
                if ("active".equals(o.optString("status", "active"))) {
                    cs.append("- ").append(o.optString("name")).append(": ").append(o.optString("goal")).append(" (%").append(CoachUi.latestPct(a, o.optString("id"))).append(")\n");
                }
            }
            String user = "Aktif görevlerim:\n" + (sb.length() == 0 ? "(yok)\n" : sb) + "Kariyer hedeflerim:\n" + (cs.length() == 0 ? "(yok)\n" : cs)
                    + "Seri: " + Progress.streak(a) + " gün. Şu an saat " + new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date())
                    + ". Bana bugün için gerçekçi, kısa bir plan yaz: en fazla 5 madde, her biri tek satır ve saat aralığıyla. En sonda tek cümlelik motivasyon ekle.";
            org.json.JSONArray msgs = new org.json.JSONArray();
            try {
                JSONObject m = new JSONObject();
                m.put("role", "user");
                m.put("content", user);
                msgs.put(m);
            } catch (Exception e) {
                return;
            }
            a.aiChat("Sen samimi ama net konuşan bir kişisel koçsun. Türkçe yaz. Düz metin kullan; markdown simgeleri (**, #) kullanma.", msgs, 700, "Plan hazırlanıyor…", (txt, err) -> {
                if (txt == null || txt.trim().isEmpty()) return;
                Store.put(a, "plan_day", String.valueOf(Progress.today()));
                Store.put(a, "plan_text", txt.trim());
                show(a);
            });
        }));
    }

    /** Son 12 haftanın aktiflik haritası (GitHub tarzı). */
    static void heatmap(MainActivity a, LinearLayout pg) {
        java.util.Set<Long> days = Progress.loadDays(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "📅 Son 12 hafta · " + days.size() + " aktif gün", 14, Color.WHITE, true));
        Calendar cal = Calendar.getInstance();
        int dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 0 = Pazartesi
        long monday = Progress.today() - dow;
        LinearLayout grid = Ui.col(a);
        grid.setPadding(0, Ui.dp(a, 10), 0, 0);
        String[] dn = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};
        for (int d = 0; d < 7; d++) {
            LinearLayout r = Ui.row(a);
            TextView lb = Ui.tv(a, dn[d], 9.5f, Ui.SUB, false);
            r.addView(lb, new LinearLayout.LayoutParams(Ui.dp(a, 28), -2));
            for (int w = 0; w < 12; w++) {
                long dd = monday - 7L * (11 - w) + d;
                int col = dd > Progress.today() ? 0x00000000 : days.contains(dd) ? Ui.ACC : Ui.CARD2;
                android.view.View cell = new android.view.View(a);
                cell.setBackground(Ui.round(a, col, 3));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 17), 1f);
                lp.setMargins(Ui.dp(a, 2), Ui.dp(a, 2), Ui.dp(a, 2), Ui.dp(a, 2));
                r.addView(cell, lp);
            }
            grid.addView(r);
        }
        c.addView(grid);
        Ui.add(pg, c);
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
