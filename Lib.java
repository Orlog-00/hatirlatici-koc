package com.koc.hatirlatici;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Uygulamaya gömülü (çevrimdışı) dil içeriği: res/raw içindeki d_v{dil}.json (kelime ve cümleler)
 * ve d_g{dil}.json (dilbilgisi konuları). Dosyası olmayan dillerde null/boş döner; uygulama
 * o zaman yapay zekâ ile üretmeye devam eder.
 */
public class Lib {
    private static final Map<String, JSONObject> RAW = new HashMap<>();
    private static final Map<String, JSONArray> CONV = new HashMap<>();

    static synchronized JSONObject load(Context c, String pre, int lang) {
        String key = pre + lang;
        if (RAW.containsKey(key)) return RAW.get(key);
        JSONObject o = null;
        try {
            int id = c.getResources().getIdentifier(key, "raw", c.getPackageName());
            if (id != 0) {
                InputStream in = c.getResources().openRawResource(id);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[16384];
                int n;
                while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                in.close();
                o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
            }
        } catch (Throwable e) {
            o = null;
        }
        RAW.put(key, o);
        return o;
    }

    static boolean has(Context c, int lang) {
        return load(c, "d_g", lang) != null || load(c, "d_v", lang) != null;
    }

    /** Kelimeler: [{w,tr,ex,extr,rom}] */
    static synchronized JSONArray words(Context c, int lang, String lv) {
        String key = "w" + lang + lv;
        if (CONV.containsKey(key)) return CONV.get(key);
        JSONArray out = new JSONArray();
        try {
            JSONObject v = load(c, "d_v", lang);
            JSONArray ar = v == null ? null : v.getJSONObject("words").optJSONArray(lv);
            for (int i = 0; ar != null && i < ar.length(); i++) {
                JSONArray w = ar.getJSONArray(i);
                JSONObject it = new JSONObject();
                it.put("w", w.optString(0));
                it.put("tr", w.optString(1));
                it.put("ex", w.optString(2));
                it.put("extr", w.optString(3));
                it.put("rom", w.optString(4));
                out.put(it);
            }
        } catch (Throwable e) {
            // boş kalır
        }
        CONV.put(key, out);
        return out;
    }

    /** Cümleler: [{w,tr}] */
    static synchronized JSONArray phrases(Context c, int lang, String lv) {
        String key = "p" + lang + lv;
        if (CONV.containsKey(key)) return CONV.get(key);
        JSONArray out = new JSONArray();
        try {
            JSONObject v = load(c, "d_v", lang);
            JSONArray ar = v == null ? null : v.getJSONObject("phrases").optJSONArray(lv);
            for (int i = 0; ar != null && i < ar.length(); i++) {
                JSONArray w = ar.getJSONArray(i);
                JSONObject it = new JSONObject();
                it.put("w", w.optString(0));
                it.put("tr", w.optString(1));
                out.put(it);
            }
        } catch (Throwable e) {
            // boş kalır
        }
        CONV.put(key, out);
        return out;
    }

    /** O seviyedeki konu başlıkları (yoksa boş liste). */
    static List<String> topics(Context c, int lang, String lv) {
        List<String> l = new ArrayList<>();
        JSONObject g = load(c, "d_g", lang);
        JSONArray ar = g == null ? null : g.optJSONArray(lv);
        for (int i = 0; ar != null && i < ar.length(); i++) {
            JSONObject t = ar.optJSONObject(i);
            if (t != null) l.add(t.optString("t"));
        }
        return l;
    }

    static JSONObject topic(Context c, int lang, String lv, String title) {
        JSONObject g = load(c, "d_g", lang);
        JSONArray ar = g == null ? null : g.optJSONArray(lv);
        for (int i = 0; ar != null && i < ar.length(); i++) {
            JSONObject t = ar.optJSONObject(i);
            if (t != null && title.equals(t.optString("t"))) return t;
        }
        return null;
    }

    /** Seviye sınavı için o seviyedeki tüm konu sorularından rastgele n soru. */
    static List<Mcq.Q> examPool(Context c, int lang, String lv, int n) {
        List<Mcq.Q> all = new ArrayList<>();
        JSONObject g = load(c, "d_g", lang);
        JSONArray ar = g == null ? null : g.optJSONArray(lv);
        for (int i = 0; ar != null && i < ar.length(); i++) {
            JSONObject t = ar.optJSONObject(i);
            if (t == null) continue;
            all.addAll(questions(t.optJSONArray("q"), lv));
        }
        java.util.Collections.shuffle(all);
        return new ArrayList<>(all.subList(0, Math.min(n, all.size())));
    }

    static List<Mcq.Q> questions(JSONArray qa, String lv) {
        List<Mcq.Q> qs = new ArrayList<>();
        for (int i = 0; qa != null && i < qa.length(); i++) {
            JSONObject o = qa.optJSONObject(i);
            JSONArray oa = o == null ? null : o.optJSONArray("o");
            if (oa == null || oa.length() != 4) continue;
            Mcq.Q q = new Mcq.Q();
            q.q = o.optString("q");
            q.explain = o.optString("e");
            q.level = lv;
            q.opts = new String[4];
            for (int k = 0; k < 4; k++) q.opts[k] = oa.optString(k);
            q.ans = Math.max(0, Math.min(3, o.optInt("a")));
            qs.add(q);
        }
        return qs;
    }
}
