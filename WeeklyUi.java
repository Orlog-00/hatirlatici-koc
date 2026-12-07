package com.koc.hatirlatici;

import android.graphics.Color;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Haftalık özet: son 7 günün sayıları, ruh hâli ortalaması ve (isteğe bağlı) koç yorumu. */
public class WeeklyUi {
    static final String SUMS = "week_sums";

    static void stat(MainActivity a, LinearLayout box, String icon, String label, String val) {
        LinearLayout r = Ui.row(a);
        r.setPadding(0, Ui.dp(a, 5), 0, Ui.dp(a, 5));
        r.addView(Ui.tv(a, icon, 18, Color.WHITE, false), new LinearLayout.LayoutParams(Ui.dp(a, 34), -2));
        r.addView(Ui.tv(a, label, 14, Ui.TXT, false), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(Ui.tv(a, val, 15, Color.WHITE, true));
        box.addView(r);
    }

    static String stats(MainActivity a) {
        int[] w = Progress.weekStats(a);
        return "Tamamlanan görev: " + w[0] + ", çözülen ders/sınav: " + w[1] + ", odak: " + w[2] + " dk, ilerleme kaydı: " + w[3]
                + ", gün sonu notu: " + w[4] + ", aktif gün: " + w[5] + "/7, seri: " + Progress.streak(a) + " gün, ruh hâli ortalaması: " + moodAvg(a);
    }

    static String moodAvg(MainActivity a) {
        long since = System.currentTimeMillis() - 7L * 86400000L;
        JSONArray rs = Store.arr(a, Progress.REFL);
        int n = 0, sum = 0;
        for (int i = 0; i < rs.length(); i++) {
            JSONObject o = rs.optJSONObject(i);
            if (o != null && o.optLong("ts") >= since) {
                n++;
                sum += o.optInt("mood");
            }
        }
        return n == 0 ? "-" : String.format("%.1f/5", sum / (double) n);
    }

    public static void show(final MainActivity a) {
        LinearLayout pg = a.pageCol("Hafta özeti", () -> TodayUi.show(a));
        int[] w = Progress.weekStats(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "Son 7 gün", 12, Ui.SUB, true));
        stat(a, c, "✅", "Tamamlanan görev", String.valueOf(w[0]));
        stat(a, c, "📘", "Ders / sınav / sınama", String.valueOf(w[1]));
        stat(a, c, "⏱", "Odak süresi", w[2] + " dk");
        stat(a, c, "🎯", "Koç ilerleme kaydı", String.valueOf(w[3]));
        stat(a, c, "🌙", "Gün sonu notu", w[4] + " · ort. " + moodAvg(a));
        stat(a, c, "🔥", "Aktif gün", w[5] + " / 7");
        stat(a, c, "⭐", "Toplam seviye", "Sv " + Progress.level(Progress.xp(a)) + " · " + Progress.xp(a) + " XP");
        Ui.add(pg, c);

        boolean[] l7 = Progress.last7(a);
        int best = 0;
        for (boolean b : l7) if (b) best++;
        TextView msg = Ui.tv(a, best >= 6 ? "Muhteşem bir hafta! Bu tempoyu koru." : best >= 4 ? "Güzel gidiyorsun. Bir iki gün daha ekleyebilirsin."
                : best >= 1 ? "Başlangıç yaptın. Gelecek hafta hedef: her gün küçük bir adım." : "Bu hafta sessiz geçmiş. Bugün tek bir küçük görevle yeniden başla.", 14, Ui.TXT, false);
        Ui.add(pg, msg);

        Ui.add(pg, Ui.btn(a, "🧠 Koç yorumu iste ve kaydet", 0xFF7C3AED, v -> {
            if (a.key().isEmpty()) {
                a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
                return;
            }
            StringBuilder notes = new StringBuilder();
            long since = System.currentTimeMillis() - 7L * 86400000L;
            JSONArray rs = Store.arr(a, Progress.REFL);
            for (int i = 0; i < rs.length(); i++) {
                JSONObject o = rs.optJSONObject(i);
                if (o != null && o.optLong("ts") >= since && !o.optString("note").isEmpty()) notes.append("- (").append(o.optInt("mood")).append("/5) ").append(o.optString("note")).append("\n");
            }
            String user = "Haftalık verilerim: " + stats(a) + "\nGün sonu notlarım:\n" + (notes.length() == 0 ? "(yok)\n" : notes)
                    + "Bu haftayı değerlendir: 1) kısa genel yorum, 2) iyi giden 2 şey, 3) geliştirilecek 2 şey, 4) gelecek hafta için 3 somut hedef. Samimi ve kısa ol.";
            JSONArray msgs = new JSONArray();
            try {
                JSONObject m = new JSONObject();
                m.put("role", "user");
                m.put("content", user);
                msgs.put(m);
            } catch (Exception e) {
                return;
            }
            a.aiChat("Sen destekleyici ama dürüst bir kişisel koçsun. Türkçe yaz, düz metin kullan; markdown simgeleri (**, #) kullanma.", msgs, 900, "Haftalık yorum hazırlanıyor…", (txt, err) -> {
                if (txt == null || txt.trim().isEmpty()) return;
                try {
                    JSONArray ar = Store.arr(a, SUMS);
                    JSONObject o = new JSONObject();
                    o.put("ts", System.currentTimeMillis());
                    o.put("stats", stats(a));
                    o.put("text", txt.trim());
                    ar.put(o);
                    Store.putArr(a, SUMS, ar);
                } catch (Exception e) {
                    a.toast("Kaydedilemedi.");
                }
                show(a);
            });
        }));

        JSONArray ar = Store.arr(a, SUMS);
        if (ar.length() > 0) pg.addView(Ui.label(a, "GEÇMİŞ HAFTALIK YORUMLAR (değiştirilemez)"));
        for (int i = ar.length() - 1; i >= 0; i--) {
            JSONObject o = ar.optJSONObject(i);
            if (o == null) continue;
            LinearLayout k = Ui.card(a);
            k.addView(Ui.tv(a, "📊 " + Ui.fmt(o.optLong("ts")), 12, Ui.SUB, true));
            k.addView(Ui.tv(a, o.optString("stats"), 11.5f, Ui.SUB, false));
            TextView t = Ui.tv(a, o.optString("text"), 14, Ui.TXT, false);
            t.setTextIsSelectable(true);
            t.setPadding(0, Ui.dp(a, 6), 0, 0);
            k.addView(t);
            Ui.add(pg, k);
        }
    }
}
