package com.koc.hatirlatici;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Yabancı dil sekmesi. Ana sayfa "öğrendiğim diller" listesidir; her dilin kendi bölümü vardır:
 * seviye sınavı + yol haritası, dilbilgisi dersleri (sesli/yazılı/sık hatalar) ve seviye sınavı,
 * en çok kullanılan kelimeler ve cümleler, hedef dilde sohbet, geçmiş.
 */
public class LangUi {
    static final String[] NAMES = {"İngilizce", "Almanca", "Fransızca", "İspanyolca", "İtalyanca", "Rusça", "Japonca", "Korece", "Arapça"};
    static final String[] EN = {"English", "German", "French", "Spanish", "Italian", "Russian", "Japanese", "Korean", "Arabic"};
    static final String[] TAGS = {"en-US", "de-DE", "fr-FR", "es-ES", "it-IT", "ru-RU", "ja-JP", "ko-KR", "ar-SA"};
    static final String[] LV = {"A1", "A2", "B1", "B2", "C1", "C2"};
    static final String TESTS = "lang_tests", CHATS = "lang_chats", LESSONS = "lang_lessons", ACTIVE = "lang_active", VOCAB = "lang_vocab";

    static final String[][] TOPICS = {
            {"Kişi zamirleri ve 'olmak' fiili", "Sayılar, saat ve tarihler", "Şimdiki zaman (temel fiil çekimi)",
                    "Tanımlık / artikel yapısı", "Çoğul isimler", "Olumsuz cümle kurma", "Soru cümleleri", "Sahiplik ve 'sahip olmak'",
                    "Selamlaşma ve tanışma kalıpları", "Renkler, aile ve günlük eşyalar", "Basit emir cümleleri", "Var / yok yapısı ve yer bildirme"},
            {"Geçmiş zaman (basit)", "Gelecek zaman ve planlar", "Karşılaştırma ve üstünlük", "Sıklık zarfları ve günlük rutin",
                    "Yardımcı / modal fiiller (yapabilmek, zorunda olmak)", "Edatlar ve yer-yön tarifi", "Sayılabilir-sayılamayan ve miktar", "Temel bağlaçlar",
                    "Şimdiki zamanın sürekli hali", "Zamir çeşitleri (nesne, iyelik)", "Alışveriş ve sipariş kalıpları", "Davet, öneri ve rica cümleleri"},
            {"Geçmişin şimdiyle ilişkisi (perfect yapıları)", "Geçmiş zamanların farkları", "Şart cümleleri (gerçek ve varsayımsal)",
                    "Edilgen çatı", "Dolaylı anlatım", "İlgi (bağıl) cümleleri", "Fiil + mastar / fiil + isim-fiil kalıpları", "Deyimsel / ayrılabilen fiil öbekleri",
                    "Soru ekleri ve dolaylı sorular", "Zarflar ve sıfat sıralaması", "Tavsiye, zorunluluk ve olasılık", "Bağlaçlarla uzun cümle kurma"},
            {"Karma şart cümleleri", "Edilgenin ileri kullanımı", "Gelecekte tamamlanmış ve sürmekte zamanlar", "Bağlayıcılar ve akademik geçişler",
                    "Sıfat / zarf yapıları ve vurgu", "Dilek ve varsayım kipleri", "Dolaylı sorular", "Anlatı zamanları",
                    "Kısaltılmış yan cümleler", "Kalıplaşmış ifadeler ve kolokasyonlar", "Tartışma ve görüş bildirme dili", "Resmî yazışma (e-posta, dilekçe)"},
            {"Devrik yapılar ve vurgu", "Resmî ve yazılı üslup", "Kalıp ifadeler ve deyimler", "Karmaşık yan cümleler",
                    "Soyut ve akademik ifadeler", "Modal ile çıkarım nüansları", "Eksiltili ve kısaltılmış yapılar", "Konuşma dili / resmî dil farkı",
                    "İroni, abartı ve ima dili", "Akademik makale yapısı", "Haber ve medya dili", "İleri düzey bağlaç ve geçişler"},
            {"Ustalık düzeyi nüanslar", "Edebî ve retorik yapılar", "Deyimler ve atasözleri", "Üslup ve ton ayarı",
                    "Uzmanlık alanı dili", "Belirsizlik ve ince anlam farkları", "Tartışmada ikna dili", "Yazılı anlatımda akıcılık"}
    };

    static List<String> topicsOf(MainActivity a, int lang, int li) {
        List<String> b = Lib.topics(a, lang, LV[li]);
        if (!b.isEmpty()) return b;
        return java.util.Arrays.asList(TOPICS[li]);
    }

    // ------------------------------------------------------------ veri

    static int sel(MainActivity a) {
        try {
            return Math.max(0, Math.min(NAMES.length - 1, Integer.parseInt(Store.get(a, "lang_sel", "0"))));
        } catch (Exception e) {
            return 0;
        }
    }

    static List<JSONObject> list(MainActivity a, String key, int lang) {
        List<JSONObject> l = new ArrayList<>();
        JSONArray ar = Store.arr(a, key);
        for (int i = 0; i < ar.length(); i++) {
            JSONObject o = ar.optJSONObject(i);
            if (o != null && o.optInt("lang", 0) == lang) l.add(o);
        }
        return l;
    }

    static void append(MainActivity a, String key, JSONObject o) {
        JSONArray ar = Store.arr(a, key);
        ar.put(o);
        Store.putArr(a, key, ar);
    }

    static JSONObject latestTest(MainActivity a, int lang) {
        List<JSONObject> t = list(a, TESTS, lang);
        return t.isEmpty() ? null : t.get(t.size() - 1);
    }

    static String level(MainActivity a, int lang) {
        JSONObject t = latestTest(a, lang);
        if (t != null && !t.optString("level").isEmpty()) return t.optString("level");
        String m = Store.get(a, "lang_manual_" + lang, "");
        return m.isEmpty() ? "A1" : m;
    }

    static int xp(MainActivity a, int lang) {
        int x = 0;
        for (JSONObject o : list(a, LESSONS, lang)) x += o.optInt("xp");
        return x;
    }

    static int lvIdx(String l) {
        for (int i = 0; i < LV.length; i++) if (LV[i].equals(l)) return i;
        return 0;
    }

    static boolean isActive(MainActivity a, int lang) {
        JSONArray ar = Store.arr(a, ACTIVE);
        for (int i = 0; i < ar.length(); i++) {
            JSONObject o = ar.optJSONObject(i);
            if (o != null && o.optInt("lang", -1) == lang) return true;
        }
        return false;
    }

    static void activate(MainActivity a, int lang) {
        if (isActive(a, lang)) return;
        try {
            JSONObject o = new JSONObject();
            o.put("lang", lang);
            o.put("started", System.currentTimeMillis());
            append(a, ACTIVE, o);
            DailyReceiver.schedule(a);
        } catch (Exception e) {
            // yoksay
        }
    }

    static void deactivate(MainActivity a, int lang) {
        JSONArray ar = Store.arr(a, ACTIVE);
        JSONArray out = new JSONArray();
        for (int i = 0; i < ar.length(); i++) {
            JSONObject o = ar.optJSONObject(i);
            if (o != null && o.optInt("lang", -1) != lang) out.put(o);
        }
        Store.putArr(a, ACTIVE, out);
        DailyReceiver.schedule(a);
    }

    static void saveLesson(MainActivity a, int lang, String lv, String topic, int correct, int total, int xp) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", UUID.randomUUID().toString());
            o.put("lang", lang);
            o.put("level", lv);
            o.put("topic", topic);
            o.put("ts", System.currentTimeMillis());
            o.put("correct", correct);
            o.put("total", total);
            o.put("xp", xp);
            append(a, LESSONS, o);
        } catch (Exception e) {
            a.toast("Sonuç kaydedilemedi.");
        }
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase().replaceAll("[^\\p{L}\\p{N}\\s]", "").replaceAll("\\s+", " ").trim();
    }

    // ------------------------------------------------------------ ana sayfa: öğrendiğim diller

    public static void show(final MainActivity a) {
        LinearLayout pg = a.pageCol("Dillerim", null);
        JSONArray ar = Store.arr(a, ACTIVE);
        pg.addView(Ui.tv(a, "Öğrenmeye başladığın diller burada. Birine dokununca o dilin bölümü (sınav, yol haritası, dilbilgisi, kelimeler, sohbet) açılır. Yeni dil için sağ alttaki +.", 13, Ui.SUB, false));
        if (ar.length() == 0) {
            LinearLayout e = Ui.card(a);
            e.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
            e.addView(Ui.tv(a, "Henüz dil eklemedin", 17, Color.WHITE, true));
            e.addView(Ui.tv(a, "+ tuşuna dokun, dilini seç, seviye belirleme sınavına gir ve sonucu kaydedip öğrenmeye başla.", 14, Ui.SUB, false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(a, 12);
            pg.addView(e, lp);
        }
        for (int i = 0; i < ar.length(); i++) {
            JSONObject o = ar.optJSONObject(i);
            if (o == null) continue;
            final int lang = o.optInt("lang");
            LinearLayout c = Ui.card(a);
            LinearLayout r = Ui.row(a);
            TextView badge = Ui.tv(a, level(a, lang), 22, Color.WHITE, true);
            badge.setBackground(Ui.round(a, Ui.ACC, 12));
            badge.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
            r.addView(badge);
            LinearLayout tx = Ui.col(a);
            tx.setPadding(Ui.dp(a, 12), 0, 0, 0);
            tx.addView(Ui.tv(a, NAMES[lang], 18, Color.WHITE, true));
            tx.addView(Ui.tv(a, "⭐ " + xp(a, lang) + " puan · " + list(a, LESSONS, lang).size() + " ders · başladın: " + Ui.fmtShort(o.optLong("started")), 12, Ui.SUB, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(Ui.tv(a, "›", 26, Ui.SUB, true));
            c.addView(r);
            c.setOnClickListener(v -> {
                Store.put(a, "lang_sel", String.valueOf(lang));
                workspace(a);
            });
            Ui.add(pg, c);
        }
        a.showFab("+", () -> addLang(a));
    }

    // ------------------------------------------------------------ yeni dil ekle

    static void addLang(final MainActivity a) {
        LinearLayout pg = a.pageCol("Yeni dil ekle", () -> show(a));
        final List<Integer> free = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) if (!isActive(a, i)) free.add(i);
        if (free.isEmpty()) {
            pg.addView(Ui.tv(a, "Listedeki tüm dilleri zaten ekledin.", 15, Ui.TXT, false));
            return;
        }
        String[] names = new String[free.size()];
        for (int i = 0; i < names.length; i++) names[i] = NAMES[free.get(i)];
        final int[] pick = {0};
        pg.addView(Ui.label(a, "HANGİ DİLİ ÖĞRENECEKSİN?"));
        Ui.add(pg, Ui.spin(a, names, 0, i -> pick[0] = i));

        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "1) Seviyeni belirle", 16, Color.WHITE, true));
        c.addView(Ui.tv(a, "30 soruluk dilbilgisi/kelime + okuma + dinleme + yazma + konuşma sınavı. Sonunda seviyen (örn. A2) ve yol haritan çıkar; "
                + "beğenirsen kaydedip bu dili öğrenmeye başlarsın.", 13, Ui.SUB, false));
        Ui.add(pg, c);
        Ui.add(pg, Ui.btn(a, "📝 Seviye belirleme sınavına gir", Ui.ACC, v -> {
            Store.put(a, "lang_sel", String.valueOf(free.get(pick[0])));
            examIntro(a);
        }));
        LinearLayout c2 = Ui.card(a);
        c2.addView(Ui.tv(a, "Ya da seviyeni kendin seç", 16, Color.WHITE, true));
        final int[] lv = {0};
        c2.addView(Ui.spin(a, LV, 0, i -> lv[0] = i));
        Ui.add(pg, c2);
        Ui.add(pg, Ui.btn(a, "Bu seviyeyle başla", 0xFF047857, v -> {
            int lang = free.get(pick[0]);
            Store.put(a, "lang_manual_" + lang, LV[lv[0]]);
            Store.put(a, "lang_sel", String.valueOf(lang));
            activate(a, lang);
            workspace(a);
        }));
    }

    // ------------------------------------------------------------ bir dilin bölümü

    static void workspace(final MainActivity a) {
        final int lang = sel(a);
        LinearLayout pg = a.pageCol(NAMES[lang], () -> show(a));
        String lv = level(a, lang);
        JSONObject t = latestTest(a, lang);

        LinearLayout lc = Ui.card(a);
        LinearLayout lr = Ui.row(a);
        TextView badge = Ui.tv(a, lv, 28, Color.WHITE, true);
        badge.setBackground(Ui.round(a, Ui.ACC, 14));
        badge.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 8));
        lr.addView(badge);
        LinearLayout lt = Ui.col(a);
        lt.setPadding(Ui.dp(a, 12), 0, 0, 0);
        lt.addView(Ui.tv(a, "Şu anki seviyen", 15, Color.WHITE, true));
        lt.addView(Ui.tv(a, t != null ? "Sınavla belirlendi: " + Ui.fmt(t.optLong("ts")) : "Seviyeni elle seçtin; sınavla doğrulayabilirsin.", 12, Ui.SUB, false));
        lt.addView(Ui.tv(a, "⭐ " + xp(a, lang) + " puan · " + list(a, LESSONS, lang).size() + " ders", 12, Ui.WARN, false));
        lr.addView(lt, new LinearLayout.LayoutParams(0, -2, 1f));
        lc.addView(lr);
        Ui.add(pg, lc);

        pg.addView(Ui.label(a, "SEVİYE VE YOL HARİTASI"));
        Ui.add(pg, Ui.btn(a, "🗺 Yol haritam ve zayıf yönlerim", 0xFF0E7490, v -> roadmap(a)));
        Ui.add(pg, Ui.btn(a, "📝 Seviye belirleme sınavını (tekrar) çöz", Ui.CARD2, v -> examIntro(a)));

        pg.addView(Ui.label(a, "DİLBİLGİSİ"));
        Ui.add(pg, Ui.btn(a, "📚 Konu anlatımı, örnekler ve alıştırmalar", 0xFF047857, v -> lessonList(a, lvIdx(level(a, lang)))));
        Ui.add(pg, Ui.btn(a, "🎯 İstediğin seviyede sınav (15 soru)", Ui.CARD2, v -> levelExam(a)));

        pg.addView(Ui.label(a, "KELİMELER VE CÜMLELER"));
        Ui.add(pg, Ui.btn(a, "🔤 En çok kullanılan kelimeler ve cümleler", 0xFF7C3AED, v -> vocabHome(a, lvIdx(level(a, lang)))));

        pg.addView(Ui.label(a, "KONUŞMA"));
        final boolean[] supported = {true};
        final android.widget.Button chat = Ui.btn(a, "💬 " + NAMES[lang] + " sohbet (sadece " + NAMES[lang] + ")", 0xFFB45309, null);
        chat.setOnClickListener(v -> {
            if (!supported[0]) {
                a.toast("Bu dilde konuşma sohbeti bu telefonda desteklenmiyor (" + NAMES[lang]
                        + " için sesli okuma verisi yok). Telefon Ayarları > Metin okuma bölümünden dil verisini indirebilirsin.");
                return;
            }
            scenarios(a);
        });
        Ui.add(pg, chat);
        a.ttsSupports(TAGS[lang], ok -> {
            if (!ok) {
                supported[0] = false;
                chat.setAlpha(0.45f);
                chat.setText("💬 " + NAMES[lang] + " sohbet · bu telefonda desteklenmiyor");
            }
        });

        Ui.add(pg, Ui.btn(a, "🎙 Telaffuz pratiği (söyle, puan al)", 0xFF0E7490, v -> pronounce(a)));

        pg.addView(Ui.label(a, "KAYITLAR"));
        Ui.add(pg, Ui.btn(a, "🕘 Geçmiş: sınavlar, dersler, sohbetler", Ui.CARD2, v -> history(a)));
        Ui.add(pg, Ui.btn(a, "Bu dili listemden kaldır", 0xFF7F1D1D, v -> new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle("Listeden kaldırılsın mı?")
                .setMessage(NAMES[lang] + " ana listenden kalkar. Sınav, ders ve sohbet kayıtların silinmez; dili tekrar eklersen geri gelir.")
                .setPositiveButton("Kaldır", (d, w) -> {
                    deactivate(a, lang);
                    show(a);
                })
                .setNegativeButton("Vazgeç", null).show()));
    }

    // ------------------------------------------------------------ seviye sınavı

    static class Ex {
        int lang;
        String est = "A1";
        String gr = "";
        String confNote = "";
        int rdC, rdT, liC, liT;
        String writing = "";
        List<String> wrong = new ArrayList<>();
        List<String[]> speak = new ArrayList<>();
        List<Mcq.Q> gq = new ArrayList<>();
        JSONObject pack;
    }

    static Runnable exitTo(final MainActivity a) {
        return () -> {
            if (isActive(a, sel(a))) workspace(a);
            else addLang(a);
        };
    }

    static LinearLayout examPage(final MainActivity a, String title) {
        return a.pageCol(title, () -> new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle("Sınavdan çıkılsın mı?")
                .setMessage("Çıkarsan bu sınavdaki ilerleme kaybolur.")
                .setPositiveButton("Çık", (d, w) -> {
                    a.stopListen();
                    a.stopSpeak();
                    exitTo(a).run();
                })
                .setNegativeButton("Devam et", null).show());
    }

    static void examIntro(final MainActivity a) {
        final int lang = sel(a);
        LinearLayout pg = a.pageCol(NAMES[lang] + " seviye sınavı", exitTo(a));
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "Gerçek sınav gibi 5 bölüm", 17, Color.WHITE, true));
        c.addView(Ui.tv(a, "1) Dilbilgisi ve kelime (30 soru, A1'den C1'e kolaydan zora)\n"
                + "2) Okuma anlama (metin + sorular)\n"
                + "3) Dinleme (metni sesli dinlersin, soruları cevaplarsın)\n"
                + "4) Yazma (kısa bir kompozisyon)\n"
                + "5) Konuşma (3 soruyu sesli cevaplarsın)\n\n"
                + "Her soruda cevabını seçtikten sonra \"ne kadar eminsin?\" diye sorulur (tahmin / biraz emin / çok emin). "
                + "Şans eseri bildiğin ile gerçekten bildiğin ayrılır; seviyen buna göre daha doğru çıkar.\n\n"
                + "İlk bölümdeki başarına göre diğer bölümler seviyene uyarlanır. Sonunda genel seviyen (A1–C2), "
                + "bölüm puanların, hata yaptığın yerler ve haftalık yol haritan çıkarılır ve kalıcı saklanır.\n\n"
                + "Süre: yaklaşık 30-40 dk. Sessiz bir yerde, mikrofon izniyle çöz. Çıkarsan ilerleme kaybolur.", 14, Ui.TXT, false));
        Ui.add(pg, c);
        Ui.add(pg, Ui.btn(a, "Sınava başla", Ui.ACC, v -> {
            if (a.key().isEmpty()) {
                a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
                return;
            }
            Ex ex = new Ex();
            ex.lang = lang;
            examGrammar(a, ex, 1);
        }));
    }

    static final String EXAMINER = "You are an expert CEFR language examiner. Output ONLY valid JSON, no markdown, no commentary. Never use double-quote characters inside string values (use single quotes).";

    static void examGrammar(final MainActivity a, final Ex ex, final int part) {
        String user = "Create part " + part + " of 2 of a placement test for learners of " + EN[ex.lang] + ". Write exactly 15 multiple-choice questions: "
                + "3 each for CEFR levels A1, A2, B1, B2, C1 in that order (easy to hard), mixing grammar and vocabulary"
                + (part == 2 ? " (use DIFFERENT topics and words than a typical first set: prepositions, word order, tenses, collocations, false friends, articles)" : "")
                + ". Questions and options must be in " + EN[ex.lang] + " (e.g. sentences with a blank ___ or short direct questions). "
                + "Exactly 4 options, exactly one correct. 'answer' is the 0-based index of the correct option. "
                + "'explain' is a one-sentence explanation in Turkish. JSON: "
                + "{\"questions\":[{\"level\":\"A1\",\"q\":\"...\",\"options\":[\"..\",\"..\",\"..\",\"..\"],\"answer\":0,\"explain\":\"...\"}]}";
        a.aiJson(EXAMINER, user, 5000, "Sınav hazırlanıyor… (" + part + "/2)", (o, err) -> {
            List<Mcq.Q> qs = o == null ? new ArrayList<>() : Mcq.parse(o.optJSONArray("questions"));
            if (qs.size() < 8) {
                if (err == null) a.toast("Sorular hazırlanamadı, tekrar dene.");
                exitTo(a).run();
                return;
            }
            ex.gq.addAll(qs);
            if (part == 1) examGrammar(a, ex, 2);
            else examGrammarRun(a, ex);
        });
    }

    static void examGrammarRun(final MainActivity a, final Ex ex) {
        LinearLayout pg = examPage(a, "Bölüm 1/5 · Dilbilgisi ve kelime");
        pg.addView(Ui.tv(a, ex.gq.size() + " soru. Her cevaptan sonra ne kadar emin olduğunu işaretle.", 12, Ui.SUB, false));
        LinearLayout host = Ui.col(a);
        pg.addView(host);
        Mcq.run(a, host, ex.gq, false, false, true, (all, correct, xp) -> {
            double[] wsum = new double[5];
            int[] n = new int[5];
            int overWrong = 0;
            int guessRight = 0;
            double[] cw = {0.5, 0.85, 1.0};
            for (Mcq.Q q : all) {
                int li = Math.min(4, lvIdx(q.level));
                n[li]++;
                int cf = Math.max(0, Math.min(2, q.conf));
                if (q.ok) {
                    wsum[li] += cw[cf];
                    if (cf == 0) guessRight++;
                } else {
                    ex.wrong.add("[" + q.level + "] " + q.q + " | doğru: " + q.opts[q.ans] + " | emin olma: " + cf + "/2");
                    if (cf == 2) overWrong++;
                }
            }
            StringBuilder sb = new StringBuilder();
            int run = 0;
            for (int i = 0; i < 5; i++) {
                sb.append(LV[i]).append(": ").append(String.format("%.1f", wsum[i])).append("/").append(n[i]).append("  ");
                if (n[i] > 0 && wsum[i] >= n[i] * 0.62 && run == i) run++;
            }
            ex.gr = sb.toString().trim() + " (doğru " + correct + "/" + all.size() + ", ağırlıklı)";
            ex.confNote = "Confident-but-wrong answers: " + overWrong + "; correct answers marked as guesses: " + guessRight;
            ex.est = LV[Math.max(0, Math.min(4, run == 0 ? 0 : run - 1))];
            examPack(a, ex);
        });
    }

    static void examPack(final MainActivity a, final Ex ex) {
        String user = "A learner of " + EN[ex.lang] + " has an estimated level of " + ex.est + ". Create the remaining placement test sections at about this level, all in "
                + EN[ex.lang] + ": (1) reading: a passage of 90-150 words and 4 multiple-choice questions; (2) listening: a short dialogue or monologue script "
                + "of 60-100 words and 3 multiple-choice questions that can only be answered by listening to it; (3) writing: one writing task prompt "
                + "(expect 60-100 words); (4) speaking: 3 speaking prompts of increasing difficulty. Multiple-choice format: exactly 4 options, 'answer' = 0-based "
                + "index of the correct option, 'explain' = one Turkish sentence. JSON: "
                + "{\"reading\":{\"text\":\"..\",\"questions\":[{\"q\":\"..\",\"options\":[\"..\",\"..\",\"..\",\"..\"],\"answer\":0,\"explain\":\"..\"}]},"
                + "\"listening\":{\"script\":\"..\",\"questions\":[...]},\"writing\":{\"prompt\":\"..\"},\"speaking\":{\"prompts\":[\"..\",\"..\",\"..\"]}}";
        a.aiJson(EXAMINER, user, 6000, "Okuma, dinleme, yazma ve konuşma bölümleri hazırlanıyor…", (o, err) -> {
            if (o == null || o.optJSONObject("reading") == null || o.optJSONObject("listening") == null) {
                if (err == null) a.toast("Bölümler hazırlanamadı, tekrar dene.");
                exitTo(a).run();
                return;
            }
            ex.pack = o;
            examReading(a, ex);
        });
    }

    static void examReading(final MainActivity a, final Ex ex) {
        JSONObject r = ex.pack.optJSONObject("reading");
        List<Mcq.Q> qs = Mcq.parse(r.optJSONArray("questions"));
        LinearLayout pg = examPage(a, "Bölüm 2/5 · Okuma");
        pg.addView(Ui.tv(a, "Metni oku, sonra soruları cevapla.", 13, Ui.SUB, false));
        LinearLayout c = Ui.card(a);
        TextView tx = Ui.tv(a, r.optString("text"), 15, Ui.TXT, false);
        tx.setTextIsSelectable(true);
        c.addView(tx);
        Ui.add(pg, c);
        LinearLayout host = Ui.col(a);
        pg.addView(host);
        ex.rdT = qs.size();
        if (qs.isEmpty()) {
            examListening(a, ex);
            return;
        }
        Mcq.run(a, host, qs, false, false, true, (all, correct, xp) -> {
            ex.rdC = correct;
            examListening(a, ex);
        });
    }

    static void examListening(final MainActivity a, final Ex ex) {
        final JSONObject l = ex.pack.optJSONObject("listening");
        List<Mcq.Q> qs = Mcq.parse(l.optJSONArray("questions"));
        LinearLayout pg = examPage(a, "Bölüm 3/5 · Dinleme");
        pg.addView(Ui.tv(a, "Metin yazılı gösterilmez. Dinle (istediğin kadar tekrar edebilirsin) ve soruları cevapla.", 13, Ui.SUB, false));
        LinearLayout r = Ui.row(a);
        Ui.addW(r, Ui.btn(a, "▶ Dinle", Ui.ACC, v -> a.speak(l.optString("script"), TAGS[ex.lang])));
        Ui.addW(r, Ui.btn(a, "⏹ Durdur", Ui.CARD2, v -> a.stopSpeak()));
        Ui.add(pg, r);
        LinearLayout host = Ui.col(a);
        pg.addView(host);
        ex.liT = qs.size();
        if (qs.isEmpty()) {
            examWriting(a, ex);
            return;
        }
        Mcq.run(a, host, qs, false, false, true, (all, correct, xp) -> {
            a.stopSpeak();
            ex.liC = correct;
            examWriting(a, ex);
        });
    }

    static void examWriting(final MainActivity a, final Ex ex) {
        JSONObject w = ex.pack.optJSONObject("writing");
        LinearLayout pg = examPage(a, "Bölüm 4/5 · Yazma");
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "Görev (" + NAMES[ex.lang] + " yaz):", 12, Ui.SUB, true));
        c.addView(Ui.tv(a, w == null ? "Write about your daily life." : w.optString("prompt"), 16, Color.WHITE, false));
        Ui.add(pg, c);
        final EditText et = Ui.et(a, NAMES[ex.lang] + " yaz (en az 40 karakter)…", true);
        et.setMinLines(8);
        Ui.add(pg, et);
        Ui.add(pg, Ui.btn(a, "Gönder ve devam et →", Ui.ACC, v -> {
            String t = et.getText().toString().trim();
            if (t.length() < 40) {
                a.toast("Biraz daha uzun yaz (en az 40 karakter).");
                return;
            }
            ex.writing = t;
            examSpeaking(a, ex, 0);
        }));
    }

    static void examSpeaking(final MainActivity a, final Ex ex, final int idx) {
        JSONObject sp = ex.pack.optJSONObject("speaking");
        JSONArray ps = sp == null ? null : sp.optJSONArray("prompts");
        final int total = ps == null ? 0 : Math.min(3, ps.length());
        if (idx >= total) {
            examFinish(a, ex);
            return;
        }
        final String prompt = ps.optString(idx);
        LinearLayout pg = examPage(a, "Bölüm 5/5 · Konuşma " + (idx + 1) + "/" + total);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "Soru:", 12, Ui.SUB, true));
        c.addView(Ui.tv(a, prompt, 17, Color.WHITE, true));
        Ui.add(pg, c);
        Ui.add(pg, Ui.btn(a, "🔊 Soruyu dinle", Ui.CARD2, v -> a.speak(prompt, TAGS[ex.lang])));
        final EditText et = Ui.et(a, "Konuştukların burada yazıya dökülür…", true);
        et.setMinLines(4);
        pg.addView(SpeechBox.build(a, et, TAGS[ex.lang]));
        Ui.add(pg, et);
        Ui.add(pg, Ui.btn(a, idx + 1 < total ? "Sonraki soru →" : "Sınavı bitir ve değerlendir", Ui.ACC, v -> {
            String t = et.getText().toString().trim();
            if (t.length() < 5) {
                a.toast("Önce soruyu cevapla (mikrofona dokun ya da yaz).");
                return;
            }
            a.stopListen();
            ex.speak.add(new String[]{prompt, t});
            examSpeaking(a, ex, idx + 1);
        }));
    }

    static void examFinish(final MainActivity a, final Ex ex) {
        StringBuilder d = new StringBuilder();
        d.append("Language: ").append(EN[ex.lang]).append("\n");
        d.append("Grammar/vocabulary (30 questions) weighted correct by level: ").append(ex.gr).append("\n");
        d.append("Answer-confidence signal (learner rated 0=guess,1=somewhat sure,2=very sure per question): ").append(ex.confNote).append("\n");
        d.append("Missed grammar questions:\n");
        for (String w : ex.wrong) d.append(" - ").append(w).append("\n");
        d.append("Reading: ").append(ex.rdC).append("/").append(ex.rdT).append("  Listening: ").append(ex.liC).append("/").append(ex.liT).append("\n");
        d.append("Writing task: ").append(ex.pack.optJSONObject("writing") == null ? "" : ex.pack.optJSONObject("writing").optString("prompt")).append("\n");
        d.append("Learner's writing:\n").append(ex.writing).append("\n");
        d.append("Speaking (transcribed by phone speech recognition, so ignore punctuation, capitalization and tiny recognition glitches):\n");
        for (String[] s : ex.speak) d.append(" Q: ").append(s[0]).append("\n A: ").append(s[1]).append("\n");
        String user = d + "\nEvaluate this learner like a CEFR examiner. Treat confident-but-wrong answers as misconceptions to fix and guessed-right answers as unstable knowledge. "
                + "Write all human-readable text in TURKISH (keep target-language examples in " + EN[ex.lang] + "). JSON only: "
                + "{\"level\":\"A1|A2|B1|B2|C1|C2\",\"scores\":{\"grammar\":0-100,\"reading\":0-100,\"listening\":0-100,\"writing\":0-100,\"speaking\":0-100},"
                + "\"summary\":\"3-4 sentences\",\"strengths\":[\"..\"],\"weak\":[{\"topic\":\"..\",\"detail\":\"specific mistakes seen, quote the learner's wrong sentence and give the corrected one\"}],"
                + "\"roadmap\":[{\"period\":\"1. hafta\",\"focus\":\"..\",\"tasks\":[\"concrete task with daily minutes\",\"..\"]}]} "
                + "Give 3-6 weak areas and a 4-6 period roadmap that starts from this learner's actual level and mistakes.";
        a.aiJson(EXAMINER, user, 4500, "Sonuçlar değerlendiriliyor ve yol haritası hazırlanıyor…", (o, err) -> {
            if (o == null) {
                new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                        .setTitle("Değerlendirme yapılamadı")
                        .setMessage("Cevapların hâlâ duruyor. İnternetini kontrol edip tekrar deneyebilirsin.")
                        .setCancelable(false)
                        .setPositiveButton("Tekrar dene", (dg, w) -> examFinish(a, ex))
                        .setNegativeButton("Çık", (dg, w) -> exitTo(a).run()).show();
                return;
            }
            try {
                String lv = o.optString("level");
                if (lvIdx(lv) == 0 && !"A1".equals(lv)) o.put("level", ex.est);
                o.put("id", UUID.randomUUID().toString());
                o.put("lang", ex.lang);
                o.put("ts", System.currentTimeMillis());
                o.put("gr", ex.gr);
                o.put("rd", ex.rdC + "/" + ex.rdT);
                o.put("li", ex.liC + "/" + ex.liT);
                o.put("writing", ex.writing);
                JSONArray sa = new JSONArray();
                for (String[] s : ex.speak) {
                    JSONObject so = new JSONObject();
                    so.put("q", s[0]);
                    so.put("a", s[1]);
                    sa.put(so);
                }
                o.put("speaking_log", sa);
                append(a, TESTS, o);
            } catch (Exception e) {
                a.toast("Sonuç kaydedilemedi.");
            }
            report(a, o, exitTo(a));
        });
    }

    // ------------------------------------------------------------ sonuç raporu / yol haritası

    static void report(final MainActivity a, final JSONObject t, Runnable back) {
        LinearLayout pg = a.pageCol("Sınav sonucu", back);
        final int lang = Math.max(0, Math.min(t.optInt("lang"), NAMES.length - 1));
        LinearLayout top = Ui.card(a);
        LinearLayout r = Ui.row(a);
        TextView badge = Ui.tv(a, t.optString("level", "?"), 34, Color.WHITE, true);
        badge.setBackground(Ui.round(a, Ui.ACC, 16));
        badge.setPadding(Ui.dp(a, 18), Ui.dp(a, 10), Ui.dp(a, 18), Ui.dp(a, 10));
        r.addView(badge);
        LinearLayout tx = Ui.col(a);
        tx.setPadding(Ui.dp(a, 12), 0, 0, 0);
        tx.addView(Ui.tv(a, NAMES[lang] + " genel seviyen", 16, Color.WHITE, true));
        tx.addView(Ui.tv(a, "📅 " + Ui.fmt(t.optLong("ts")), 12, Ui.SUB, false));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(r);
        TextView sm = Ui.tv(a, t.optString("summary"), 14, Ui.TXT, false);
        sm.setPadding(0, Ui.dp(a, 10), 0, 0);
        top.addView(sm);
        Ui.add(pg, top);

        if (!isActive(a, lang)) {
            Ui.add(pg, Ui.btn(a, "✅ Kaydet ve " + NAMES[lang] + " öğrenmeye başla", 0xFF047857, v -> {
                activate(a, lang);
                Store.put(a, "lang_sel", String.valueOf(lang));
                a.toast(NAMES[lang] + " dil listene eklendi.");
                workspace(a);
            }));
        }

        JSONObject sc = t.optJSONObject("scores");
        if (sc != null) {
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "Bölüm puanların", 15, Color.WHITE, true));
            String[] k = {"grammar", "reading", "listening", "writing", "speaking"};
            String[] n = {"Dilbilgisi / kelime", "Okuma", "Dinleme", "Yazma", "Konuşma"};
            for (int i = 0; i < 5; i++) {
                int v = sc.optInt(k[i]);
                TextView l = Ui.tv(a, n[i] + " — %" + v, 13, Ui.SUB, false);
                l.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 3));
                c.addView(l);
                c.addView(Ui.bar(a, v, v >= 70 ? Ui.OK : v >= 45 ? Ui.WARN : Ui.BAD));
            }
            Ui.add(pg, c);
        }
        JSONArray st = t.optJSONArray("strengths");
        if (st != null && st.length() > 0) {
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "💪 Güçlü yönlerin", 15, Ui.OK, true));
            for (int i = 0; i < st.length(); i++) c.addView(Ui.tv(a, "• " + st.optString(i), 14, Ui.TXT, false));
            Ui.add(pg, c);
        }
        JSONArray wk = t.optJSONArray("weak");
        if (wk != null && wk.length() > 0) {
            pg.addView(Ui.label(a, "NEREDE HATA YAPIYORSUN / NEYİ ÇALIŞMALISIN"));
            for (int i = 0; i < wk.length(); i++) {
                JSONObject w = wk.optJSONObject(i);
                if (w == null) continue;
                LinearLayout c = Ui.card(a);
                c.addView(Ui.tv(a, "⚠ " + w.optString("topic"), 15, Ui.WARN, true));
                TextView dt = Ui.tv(a, w.optString("detail"), 14, Ui.TXT, false);
                dt.setTextIsSelectable(true);
                c.addView(dt);
                Ui.add(pg, c);
            }
        }
        JSONArray rm = t.optJSONArray("roadmap");
        if (rm != null && rm.length() > 0) {
            pg.addView(Ui.label(a, "🗺 YOL HARİTAN"));
            for (int i = 0; i < rm.length(); i++) {
                JSONObject p = rm.optJSONObject(i);
                if (p == null) continue;
                LinearLayout c = Ui.card(a);
                c.addView(Ui.tv(a, p.optString("period") + " · " + p.optString("focus"), 15, Color.WHITE, true));
                JSONArray ts = p.optJSONArray("tasks");
                for (int k = 0; ts != null && k < ts.length(); k++) c.addView(Ui.tv(a, "☐ " + ts.optString(k), 14, Ui.TXT, false));
                Ui.add(pg, c);
            }
        }
        JSONArray sl = t.optJSONArray("speaking_log");
        if (sl != null && sl.length() > 0) {
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "🎤 Konuşma cevapların (kayıt)", 14, Ui.SUB, true));
            for (int i = 0; i < sl.length(); i++) {
                JSONObject so = sl.optJSONObject(i);
                if (so != null) c.addView(Ui.tv(a, "S: " + so.optString("q") + "\nC: " + so.optString("a") + "\n", 13, Ui.TXT, false));
            }
            if (!t.optString("writing").isEmpty()) c.addView(Ui.tv(a, "✍ Yazın:\n" + t.optString("writing"), 13, Ui.TXT, false));
            Ui.add(pg, c);
        }
        Ui.add(pg, Ui.btn(a, "📚 Zayıf konular için derslere git", 0xFF047857, v -> {
            Store.put(a, "lang_sel", String.valueOf(lang));
            lessonList(a, lvIdx(t.optString("level")));
        }));
    }

    static void roadmap(final MainActivity a) {
        JSONObject t = latestTest(a, sel(a));
        if (t == null) {
            LinearLayout pg = a.pageCol("Yol haritam", () -> workspace(a));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "Henüz seviye sınavı yok. Yol haritan sınav sonucuna göre yapay zekâ ile çıkarılır.", 15, Ui.TXT, false));
            Ui.add(pg, c);
            Ui.add(pg, Ui.btn(a, "📝 Sınava başla", Ui.ACC, v -> examIntro(a)));
            return;
        }
        report(a, t, () -> workspace(a));
    }

    // ------------------------------------------------------------ dilbilgisi dersleri

    static class Les {
        String explain = "";
        List<String[]> ex = new ArrayList<>();
        List<String> mistakes = new ArrayList<>();
        List<Mcq.Q> qs = new ArrayList<>();
        List<String[]> writing = new ArrayList<>();
    }

    static void lessonList(final MainActivity a, final int lvI) {
        final int lang = sel(a);
        final int mine = Math.min(5, lvIdx(level(a, lang)));
        final int li = Math.max(0, Math.min(5, lvI));
        LinearLayout pg = a.pageCol(NAMES[lang] + " · Dilbilgisi", () -> workspace(a));
        pg.addView(Ui.tv(a, "Her konuda: anlatım, sesli örnekler, sık yapılan hatalar, alıştırma soruları (yanlışlar sonda tekrar) ve yazma alıştırması. "
                + (Lib.has(a, lang) ? "Bu dilin dersleri uygulamanın içinde hazır: internet ve API anahtarı gerekmez. " : "")
                + "Alt seviyeler tekrar için, üst seviyeler ilerlemek için açıktır.", 12, Ui.SUB, false));
        LinearLayout cr = Ui.row(a);
        cr.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        for (int i = 0; i < 6; i++) {
            final int k = i;
            String lab = LV[i] + (i == mine ? " ★" : "");
            TextView ch = Ui.chip(a, lab, i == li, v -> lessonList(a, k));
            ch.setSingleLine(true);
            ch.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 5);
            cr.addView(ch, lp);
        }
        pg.addView(cr);
        pg.addView(Ui.tv(a, li < mine ? "Bu seviye senin seviyenin altında: tekrar için." : li == mine ? "★ Senin seviyen" : "Üst seviye: kendini zorlamak için.", 12, Ui.WARN, false));
        List<JSONObject> done = list(a, LESSONS, lang);
        for (final String topic : topicsOf(a, lang, li)) {
            int best = -1;
            int times = 0;
            for (JSONObject o : done) {
                if (LV[li].equals(o.optString("level")) && topic.equals(o.optString("topic"))) {
                    times++;
                    int p = o.optInt("total") == 0 ? 0 : 100 * o.optInt("correct") / o.optInt("total");
                    best = Math.max(best, p);
                }
            }
            LinearLayout c = Ui.card(a);
            LinearLayout r = Ui.row(a);
            r.addView(Ui.tv(a, best < 0 ? "○" : best >= 80 ? "✅" : "◐", 20, best >= 80 ? Ui.OK : Ui.SUB, true));
            LinearLayout tx = Ui.col(a);
            tx.setPadding(Ui.dp(a, 12), 0, 0, 0);
            tx.addView(Ui.tv(a, topic, 15, Color.WHITE, true));
            tx.addView(Ui.tv(a, best < 0 ? "Henüz çözülmedi" : "En iyi: %" + best + " · " + times + " kez", 12, Ui.SUB, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(r);
            c.setOnClickListener(v -> startLesson(a, lang, li, topic));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(a, 8);
            pg.addView(c, lp);
        }
    }

    static Les bundledLesson(MainActivity a, int lang, int li, String topic) {
        JSONObject t = Lib.topic(a, lang, LV[li], topic);
        if (t == null) return null;
        Les les = new Les();
        les.explain = t.optString("e");
        JSONArray xa = t.optJSONArray("x");
        for (int i = 0; xa != null && i < xa.length(); i++) {
            JSONArray p = xa.optJSONArray(i);
            if (p != null) les.ex.add(new String[]{p.optString(0), p.optString(1)});
        }
        JSONArray ma = t.optJSONArray("m");
        for (int i = 0; ma != null && i < ma.length(); i++) les.mistakes.add(ma.optString(i));
        les.qs = Lib.questions(t.optJSONArray("q"), LV[li]);
        List<String[]> w = new ArrayList<>();
        for (String[] e : les.ex) w.add(new String[]{e[1], e[0]});
        Collections.shuffle(w);
        les.writing = new ArrayList<>(w.subList(0, Math.min(4, w.size())));
        return les.qs.size() >= 4 ? les : null;
    }

    static void startLesson(final MainActivity a, final int lang, final int li, final String topic) {
        Les bl = bundledLesson(a, lang, li, topic);
        if (bl != null) {
            lessonExplain(a, lang, li, topic, bl);
            return;
        }
        if (a.key().isEmpty()) {
            a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
            return;
        }
        String user = "Teach a grammar lesson for a Turkish-speaking learner of " + EN[lang] + " at CEFR level " + LV[li]
                + ". Topic (in Turkish): \"" + topic + "\". If this topic does not exist in " + EN[lang]
                + ", teach the closest equivalent concept in that language. Return JSON (never use double-quote characters inside string values) with: "
                + "'explain' (TURKISH: a clear, friendly explanation with the rule and a small list of forms, max 220 words, plain text, no markdown symbols like ** or #); "
                + "'examples' (exactly 6 objects {t: example sentence in " + EN[lang] + ", tr: Turkish translation}); "
                + "'mistakes' (3 common mistakes Turkish speakers make on this topic, each in Turkish, showing the wrong sentence, the corrected sentence and a short reason); "
                + "'questions' (exactly 10 multiple-choice exercises in " + EN[lang] + " at " + LV[li] + " level: fill the blank ___, choose the correct form, or short translation choices; 4 options, 'answer' = 0-based index, 'explain' = one Turkish sentence); "
                + "'writing' (exactly 4 objects {tr: a Turkish sentence to translate, answer: the one expected " + EN[lang] + " translation}). JSON: "
                + "{\"explain\":\"..\",\"examples\":[{\"t\":\"..\",\"tr\":\"..\"}],\"mistakes\":[\"..\"],\"questions\":[{\"q\":\"..\",\"options\":[\"..\",\"..\",\"..\",\"..\"],\"answer\":0,\"explain\":\"..\"}],\"writing\":[{\"tr\":\"..\",\"answer\":\"..\"}]}";
        a.aiJson("You are an excellent language teacher. Output ONLY valid JSON, no markdown fences.", user, 7000,
                "Ders hazırlanıyor…", (o, err) -> {
                    if (o == null) return;
                    Les les = new Les();
                    les.explain = o.optString("explain");
                    les.qs = Mcq.parse(o.optJSONArray("questions"));
                    JSONArray ea = o.optJSONArray("examples");
                    for (int i = 0; ea != null && i < ea.length(); i++) {
                        JSONObject e = ea.optJSONObject(i);
                        if (e != null) les.ex.add(new String[]{e.optString("t"), e.optString("tr")});
                    }
                    JSONArray ma = o.optJSONArray("mistakes");
                    for (int i = 0; ma != null && i < ma.length(); i++) les.mistakes.add(ma.optString(i));
                    JSONArray wa = o.optJSONArray("writing");
                    for (int i = 0; wa != null && i < wa.length(); i++) {
                        JSONObject e = wa.optJSONObject(i);
                        if (e != null) les.writing.add(new String[]{e.optString("tr"), e.optString("answer")});
                    }
                    if (les.qs.size() < 4) {
                        a.toast("Ders hazırlanamadı, tekrar dene.");
                        return;
                    }
                    lessonExplain(a, lang, li, topic, les);
                });
    }

    static void lessonExplain(final MainActivity a, final int lang, final int li, final String topic, final Les les) {
        LinearLayout pg = a.pageCol(topic, () -> lessonList(a, li));
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "📖 Konu anlatımı · " + LV[li], 13, Ui.SUB, true));
        TextView t = Ui.tv(a, les.explain, 15, Ui.TXT, false);
        t.setTextIsSelectable(true);
        t.setPadding(0, Ui.dp(a, 8), 0, 0);
        c.addView(t);
        Ui.add(pg, c);

        if (!les.ex.isEmpty()) {
            LinearLayout ec = Ui.card(a);
            ec.addView(Ui.tv(a, "🔊 Örnek cümleler (dokun ve dinle)", 13, Ui.SUB, true));
            StringBuilder all = new StringBuilder();
            for (final String[] e : les.ex) {
                all.append(e[0]).append(". ");
                LinearLayout row = Ui.col(a);
                row.setPadding(0, Ui.dp(a, 8), 0, 0);
                row.addView(Ui.tv(a, "🔊 " + e[0], 15, Color.WHITE, true));
                row.addView(Ui.tv(a, e[1], 13, Ui.SUB, false));
                row.setOnClickListener(v -> a.speak(e[0], TAGS[lang]));
                ec.addView(row);
            }
            final String joined = all.toString();
            Ui.add(pg, ec);
            Ui.add(pg, Ui.btn(a, "▶ Tüm örnekleri sırayla dinle", Ui.CARD2, v -> a.speak(joined, TAGS[lang])));
        }
        if (!les.mistakes.isEmpty()) {
            LinearLayout mc = Ui.card(a);
            mc.addView(Ui.tv(a, "⚠ Sık yapılan hatalar", 15, Ui.WARN, true));
            for (String m : les.mistakes) {
                TextView mt = Ui.tv(a, "• " + m, 14, Ui.TXT, false);
                mt.setPadding(0, Ui.dp(a, 6), 0, 0);
                mc.addView(mt);
            }
            Ui.add(pg, mc);
        }
        Ui.add(pg, Ui.btn(a, "✏ Alıştırmaya başla (" + les.qs.size() + " soru)", Ui.ACC, v -> lessonRun(a, lang, li, topic, les)));
        if (!les.writing.isEmpty()) {
            Ui.add(pg, Ui.btn(a, "✍ Yazma alıştırması (" + les.writing.size() + " cümle)", 0xFF0E7490, v -> writeRun(a, lang, li, topic, les, 0, 0)));
        }
    }

    static void lessonRun(final MainActivity a, final int lang, final int li, final String topic, final Les les) {
        a.stopSpeak();
        for (Mcq.Q q : les.qs) {
            q.ok = false;
            q.answered = false;
        }
        LinearLayout pg = a.pageCol(topic + " · alıştırma", () -> lessonExplain(a, lang, li, topic, les));
        LinearLayout host = Ui.col(a);
        pg.addView(host);
        Mcq.run(a, host, les.qs, true, true, (all, correct, xp) -> {
            saveLesson(a, lang, LV[li], topic, correct, all.size(), xp);
            LinearLayout rp = a.pageCol("Ders bitti 🎉", () -> lessonList(a, li));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "⭐ +" + xp + " puan", 26, Ui.WARN, true));
            c.addView(Ui.tv(a, "İlk denemede doğru: " + correct + " / " + all.size(), 16, Color.WHITE, true));
            Ui.add(rp, c);
            boolean any = false;
            for (Mcq.Q q : all) {
                if (q.ok) continue;
                if (!any) {
                    rp.addView(Ui.label(a, "ÇALIŞILMASI GEREKENLER (düzeltmeleriyle)"));
                    any = true;
                }
                LinearLayout w = Ui.card(a);
                w.addView(Ui.tv(a, q.q, 14, Color.WHITE, true));
                w.addView(Ui.tv(a, "✔ Doğru: " + q.opts[q.ans], 14, Ui.OK, false));
                if (!q.explain.isEmpty()) w.addView(Ui.tv(a, q.explain, 13, Ui.SUB, false));
                Ui.add(rp, w);
            }
            if (!any) rp.addView(Ui.tv(a, "Hepsini ilk seferde bildin, harika!", 14, Ui.OK, false));
            Ui.add(rp, Ui.btn(a, "Tekrar çöz", Ui.ACC, v -> lessonRun(a, lang, li, topic, les)));
            Ui.add(rp, Ui.btn(a, "Konuya dön", Ui.CARD2, v -> lessonExplain(a, lang, li, topic, les)));
        });
    }

    /** Yazma alıştırması: Türkçe cümleyi hedef dilde yaz, doğru cevapla karşılaştır. */
    static void writeRun(final MainActivity a, final int lang, final int li, final String topic, final Les les, final int idx, final int ok) {
        if (idx >= les.writing.size()) {
            saveLesson(a, lang, LV[li], topic + " (yazma)", ok, les.writing.size(), ok * 10);
            LinearLayout rp = a.pageCol("Yazma bitti ✍", () -> lessonExplain(a, lang, li, topic, les));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "⭐ +" + (ok * 10) + " puan", 24, Ui.WARN, true));
            c.addView(Ui.tv(a, ok + " / " + les.writing.size() + " cümleyi birebir doğru yazdın.", 15, Color.WHITE, true));
            Ui.add(rp, c);
            Ui.add(rp, Ui.btn(a, "Konuya dön", Ui.CARD2, v -> lessonExplain(a, lang, li, topic, les)));
            return;
        }
        final String[] w = les.writing.get(idx);
        LinearLayout pg = a.pageCol(topic + " · yazma " + (idx + 1) + "/" + les.writing.size(), () -> lessonExplain(a, lang, li, topic, les));
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, NAMES[lang] + " yaz:", 12, Ui.SUB, true));
        c.addView(Ui.tv(a, w[0], 17, Color.WHITE, true));
        Ui.add(pg, c);
        final EditText et = Ui.et(a, "Cevabını yaz…", true);
        et.setMinLines(2);
        Ui.add(pg, et);
        final LinearLayout res = Ui.col(a);
        final boolean[] checked = {false};
        Ui.add(pg, Ui.btn(a, "Kontrol et", Ui.ACC, v -> {
            if (checked[0]) return;
            checked[0] = true;
            boolean good = norm(et.getText().toString()).equals(norm(w[1]));
            res.addView(Ui.tv(a, good ? "✅ Doğru!" : "❌ Birebir aynı değil", 16, good ? Ui.OK : Ui.BAD, true));
            res.addView(Ui.tv(a, "Beklenen cevap: " + w[1], 15, Ui.TXT, false));
            if (!good) res.addView(Ui.tv(a, "Anlamca doğruysa sorun değil; yazımı ve kalıbı karşılaştır.", 12, Ui.SUB, false));
            res.addView(Ui.btn(a, "🔊 Dinle", Ui.CARD2, x -> a.speak(w[1], TAGS[lang])));
            final int nok = ok + (good ? 1 : 0);
            res.addView(Ui.btn(a, "Sonraki →", Ui.ACC, x -> writeRun(a, lang, li, topic, les, idx + 1, nok)));
        }));
        pg.addView(res);
    }

    // ------------------------------------------------------------ istediğin seviyede sınav

    static void levelExam(final MainActivity a) {
        final int lang = sel(a);
        LinearLayout pg = a.pageCol(NAMES[lang] + " · seviye sınavı", () -> workspace(a));
        pg.addView(Ui.tv(a, "Hangi seviyede sınava girmek istersin? 15 soru (dilbilgisi + kelime) hazırlanır; sonunda yanlışların açıklamalarıyla gösterilir.", 13, Ui.SUB, false));
        for (int i = 0; i < 6; i++) {
            final int k = i;
            Ui.add(pg, Ui.btn(a, LV[i] + " sınavı" + (i == Math.min(5, lvIdx(level(a, lang))) ? "  ★ (senin seviyen)" : ""), Ui.CARD2, v -> startLevelExam(a, lang, k)));
        }
    }

    static void startLevelExam(final MainActivity a, final int lang, final int li) {
        List<Mcq.Q> pool = Lib.examPool(a, lang, LV[li], 15);
        if (pool.size() >= 10) {
            runLevelExam(a, lang, li, pool);
            return;
        }
        if (a.key().isEmpty()) {
            a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
            return;
        }
        String user = "Create a 15-question multiple-choice exam for learners of " + EN[lang] + " at CEFR level " + LV[li]
                + ", mixing grammar, vocabulary and usage, all in " + EN[lang] + ". Exactly 4 options, 'answer' = 0-based index, 'explain' = one Turkish sentence. JSON: "
                + "{\"questions\":[{\"q\":\"..\",\"options\":[\"..\",\"..\",\"..\",\"..\"],\"answer\":0,\"explain\":\"..\"}]}";
        a.aiJson(EXAMINER, user, 5000, "Sınav hazırlanıyor…", (o, err) -> {
            List<Mcq.Q> qs = o == null ? new ArrayList<>() : Mcq.parse(o.optJSONArray("questions"));
            if (qs.size() < 5) {
                if (err == null) a.toast("Sınav hazırlanamadı, tekrar dene.");
                return;
            }
            runLevelExam(a, lang, li, qs);
        });
    }

    static void runLevelExam(final MainActivity a, final int lang, final int li, List<Mcq.Q> qs) {
        {
            LinearLayout pg = a.pageCol(LV[li] + " sınavı", () -> workspace(a));
            LinearLayout host = Ui.col(a);
            pg.addView(host);
            Mcq.run(a, host, qs, false, false, (all, correct, xp) -> {
                int pct = 100 * correct / Math.max(1, all.size());
                saveLesson(a, lang, LV[li], "📝 " + LV[li] + " sınavı", correct, all.size(), correct * 5);
                LinearLayout rp = a.pageCol(LV[li] + " sınav sonucu", () -> workspace(a));
                LinearLayout c = Ui.card(a);
                c.addView(Ui.tv(a, "%" + pct, 34, pct >= 70 ? Ui.OK : pct >= 45 ? Ui.WARN : Ui.BAD, true));
                c.addView(Ui.tv(a, correct + " / " + all.size() + " doğru · ⭐ +" + (correct * 5) + " puan", 15, Color.WHITE, true));
                c.addView(Ui.tv(a, pct >= 70 ? "Bu seviyeyi iyi biliyorsun. Bir üst seviyeye geçebilirsin." : pct >= 45 ? "Orta: yanlış yaptığın konuları dersten çalış." : "Bu seviyenin temel konularını çalışmalısın.", 13, Ui.SUB, false));
                Ui.add(rp, c);
                boolean any = false;
                for (Mcq.Q q : all) {
                    if (q.ok) continue;
                    if (!any) {
                        rp.addView(Ui.label(a, "YANLIŞLARIN (düzeltmeleriyle)"));
                        any = true;
                    }
                    LinearLayout w = Ui.card(a);
                    w.addView(Ui.tv(a, q.q, 14, Color.WHITE, true));
                    w.addView(Ui.tv(a, "✔ Doğru: " + q.opts[q.ans], 14, Ui.OK, false));
                    if (!q.explain.isEmpty()) w.addView(Ui.tv(a, q.explain, 13, Ui.SUB, false));
                    Ui.add(rp, w);
                }
                Ui.add(rp, Ui.btn(a, "Dilbilgisi derslerine git", 0xFF047857, v -> lessonList(a, li)));
            });
        }
    }

    // ------------------------------------------------------------ en çok kullanılan kelimeler ve cümleler

    /** Gömülü liste + yapay zekâyla eklenenler (tekrarlar elenir). */
    static JSONArray vocabGet(MainActivity a, int lang, int li, String kind) {
        JSONArray base = "w".equals(kind) ? Lib.words(a, lang, LV[li]) : Lib.phrases(a, lang, LV[li]);
        JSONArray saved = vocabSaved(a, lang, li, kind);
        if (base.length() == 0) return saved;
        JSONArray out = new JSONArray();
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        try {
            for (int i = 0; i < base.length(); i++) {
                out.put(base.get(i));
                seen.add(norm(base.getJSONObject(i).optString("w")));
            }
            for (int i = 0; i < saved.length(); i++) {
                JSONObject o = saved.optJSONObject(i);
                if (o != null && seen.add(norm(o.optString("w")))) out.put(o);
            }
        } catch (Exception e) {
            return base;
        }
        return out;
    }

    static JSONArray vocabSaved(MainActivity a, int lang, int li, String kind) {
        JSONArray ar = Store.arr(a, VOCAB);
        for (int i = 0; i < ar.length(); i++) {
            JSONObject o = ar.optJSONObject(i);
            if (o != null && o.optInt("lang") == lang && LV[li].equals(o.optString("level")) && kind.equals(o.optString("kind"))) {
                JSONArray it = o.optJSONArray("items");
                if (it != null) return it;
            }
        }
        return new JSONArray();
    }

    static void vocabPut(MainActivity a, int lang, int li, String kind, JSONArray items) {
        try {
            JSONArray ar = Store.arr(a, VOCAB);
            boolean found = false;
            for (int i = 0; i < ar.length(); i++) {
                JSONObject o = ar.optJSONObject(i);
                if (o != null && o.optInt("lang") == lang && LV[li].equals(o.optString("level")) && kind.equals(o.optString("kind"))) {
                    o.put("items", items);
                    found = true;
                }
            }
            if (!found) {
                JSONObject o = new JSONObject();
                o.put("lang", lang);
                o.put("level", LV[li]);
                o.put("kind", kind);
                o.put("items", items);
                ar.put(o);
            }
            Store.putArr(a, VOCAB, ar);
        } catch (Exception e) {
            a.toast("Kaydedilemedi.");
        }
    }

    static void vocabHome(final MainActivity a, final int lvI) {
        final int lang = sel(a);
        final int li = Math.max(0, Math.min(5, lvI));
        LinearLayout pg = a.pageCol(NAMES[lang] + " · Kelime ve cümle", () -> workspace(a));
        pg.addView(Ui.tv(a, "Seçtiğin seviyede " + NAMES[lang] + " dilinde en çok kullanılan kelimeler ve kalıp cümleler. " + (Lib.has(a, lang) ? "Hazır liste uygulamanın içinde (internetsiz çalışır); istersen yapay zekâyla daha fazlasını eklersin. " : "Üretilenler kaydedilir, istediğinde daha fazlasını getirirsin. ") + "Sesli dinler ve kendini sınarsın.", 12, Ui.SUB, false));
        LinearLayout cr = Ui.row(a);
        cr.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        for (int i = 0; i < 6; i++) {
            final int k = i;
            TextView ch = Ui.chip(a, LV[i], i == li, v -> vocabHome(a, k));
            ch.setSingleLine(true);
            ch.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 5);
            cr.addView(ch, lp);
        }
        pg.addView(cr);
        int nw = vocabGet(a, lang, li, "w").length();
        int np = vocabGet(a, lang, li, "p").length();
        Ui.add(pg, Ui.btn(a, "🔤 En çok kullanılan kelimeler (" + nw + ")", 0xFF7C3AED, v -> vocabList(a, lang, li, "w")));
        Ui.add(pg, Ui.btn(a, "💬 En çok kurulan cümleler (" + np + ")", 0xFF0E7490, v -> vocabList(a, lang, li, "p")));
    }

    static void vocabList(final MainActivity a, final int lang, final int li, final String kind) {
        final JSONArray items = vocabGet(a, lang, li, kind);
        if (items.length() == 0) {
            vocabGenerate(a, lang, li, kind);
            return;
        }
        final boolean words = "w".equals(kind);
        LinearLayout pg = a.pageCol(LV[li] + (words ? " · Kelimeler" : " · Cümleler"), () -> vocabHome(a, li));
        pg.addView(Ui.tv(a, items.length() + " kayıt · dokununca sesli okur", 12, Ui.SUB, false));
        LinearLayout row = Ui.row(a);
        row.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
        Ui.addW(row, Ui.btn(a, "🧠 Kendini sına", 0xFF047857, v -> vocabQuiz(a, lang, li, kind)));
        Ui.addW(row, Ui.btn(a, "➕ Daha fazla getir", Ui.ACC, v -> vocabGenerate(a, lang, li, kind)));
        pg.addView(row);
        for (int i = 0; i < items.length(); i++) {
            final JSONObject o = items.optJSONObject(i);
            if (o == null) continue;
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "🔊 " + o.optString("w"), 17, Color.WHITE, true));
            if (!o.optString("rom").isEmpty()) c.addView(Ui.tv(a, o.optString("rom"), 13, Ui.WARN, false));
            c.addView(Ui.tv(a, o.optString("tr"), 14, Ui.OK, false));
            if (!o.optString("ex").isEmpty()) {
                c.addView(Ui.tv(a, o.optString("ex") + (o.optString("extr").isEmpty() ? "" : "\n" + o.optString("extr")), 12.5f, Ui.SUB, false));
            }
            c.setOnClickListener(v -> a.speak(o.optString("w"), TAGS[lang]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(a, 8);
            pg.addView(c, lp);
        }
    }

    static void vocabGenerate(final MainActivity a, final int lang, final int li, final String kind) {
        if (a.key().isEmpty()) {
            a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
            return;
        }
        final JSONArray have = vocabGet(a, lang, li, kind);
        final JSONArray savedOnly = vocabSaved(a, lang, li, kind);
        final boolean words = "w".equals(kind);
        StringBuilder skip = new StringBuilder();
        for (int i = Math.max(0, have.length() - 150); i < have.length(); i++) skip.append(have.optJSONObject(i) == null ? "" : have.optJSONObject(i).optString("w")).append("; ");
        String user = "List the 20 most frequently used " + (words ? EN[lang] + " words (a mix of nouns, verbs, adjectives, adverbs; no duplicates)"
                : EN[lang] + " sentences and fixed expressions people say most in daily life") + " that a learner at CEFR level " + LV[li] + " should know. "
                + (skip.length() > 0 ? "Do NOT repeat any of these: " + skip + ". " : "")
                + "For each item give: w = the " + (words ? "word (with article if the language uses one)" : "sentence/expression") + " in " + EN[lang]
                + ", tr = Turkish meaning, ex = a short example sentence in " + EN[lang] + (words ? "" : " (may be empty)") + ", extr = Turkish translation of the example. JSON: "
                + "{\"items\":[{\"w\":\"..\",\"tr\":\"..\",\"ex\":\"..\",\"extr\":\"..\"}]} "
                + "Never use double-quote characters inside the values (use single quotes if needed), so the JSON stays valid.";
        a.aiJson("You are a language teacher. Output ONLY valid JSON, no markdown.", user, 5000, "Liste hazırlanıyor…", (o, err) -> {
            JSONArray n = o == null ? null : o.optJSONArray("items");
            if (n == null && o != null) {
                java.util.Iterator<String> ks = o.keys();
                while (ks.hasNext() && n == null) n = o.optJSONArray(ks.next());
            }
            if (n == null || n.length() == 0) {
                new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                        .setTitle("Liste hazırlanamadı")
                        .setMessage(err != null ? err : "Yapay zekâ boş yanıt verdi.")
                        .setPositiveButton("Tekrar dene", (dg, w) -> vocabGenerate(a, lang, li, kind))
                        .setNegativeButton("Geri", (dg, w) -> {
                            if (have.length() > 0) vocabList(a, lang, li, kind);
                            else vocabHome(a, li);
                        }).show();
                return;
            }
            try {
                JSONArray merged = new JSONArray();
                java.util.HashSet<String> seen = new java.util.HashSet<>();
                for (int i = 0; i < have.length(); i++) seen.add(norm(have.getJSONObject(i).optString("w")));
                for (int i = 0; i < savedOnly.length(); i++) merged.put(savedOnly.get(i));
                for (int i = 0; i < n.length(); i++) {
                    JSONObject it = n.optJSONObject(i);
                    if (it == null || it.optString("w").isEmpty() || !seen.add(norm(it.optString("w")))) continue;
                    merged.put(it);
                }
                vocabPut(a, lang, li, kind, merged);
            } catch (Exception e) {
                a.toast("Kaydedilemedi.");
            }
            vocabList(a, lang, li, kind);
        });
    }

    static void vocabQuiz(final MainActivity a, final int lang, final int li, final String kind) {
        JSONArray items = vocabGet(a, lang, li, kind);
        List<String[]> all = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            if (o != null && !o.optString("w").isEmpty() && !o.optString("tr").isEmpty()) all.add(new String[]{o.optString("w"), o.optString("tr")});
        }
        if (all.size() < 5) {
            a.toast("Sınama için en az 5 kayıt gerekir.");
            return;
        }
        Collections.shuffle(all);
        List<Mcq.Q> qs = new ArrayList<>();
        int n = Math.min(10, all.size());
        for (int i = 0; i < n; i++) {
            String[] it = all.get(i);
            List<String> opts = new ArrayList<>();
            opts.add(it[1]);
            List<String[]> others = new ArrayList<>(all);
            Collections.shuffle(others);
            for (String[] o : others) {
                if (opts.size() >= 4) break;
                if (!o[1].equals(it[1]) && !opts.contains(o[1])) opts.add(o[1]);
            }
            if (opts.size() < 2) continue;
            Collections.shuffle(opts);
            Mcq.Q q = new Mcq.Q();
            q.q = "“" + it[0] + "” ne demek?";
            q.opts = opts.toArray(new String[0]);
            q.ans = opts.indexOf(it[1]);
            q.explain = it[0] + " = " + it[1];
            qs.add(q);
        }
        final boolean words = "w".equals(kind);
        LinearLayout pg = a.pageCol("Kendini sına", () -> vocabList(a, lang, li, kind));
        LinearLayout host = Ui.col(a);
        pg.addView(host);
        Mcq.run(a, host, qs, true, true, (done, correct, xp) -> {
            saveLesson(a, lang, LV[li], words ? "🔤 Kelime sınaması" : "💬 Cümle sınaması", correct, done.size(), xp);
            LinearLayout rp = a.pageCol("Bitti 🎉", () -> vocabList(a, lang, li, kind));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "⭐ +" + xp + " puan", 26, Ui.WARN, true));
            c.addView(Ui.tv(a, "İlk denemede doğru: " + correct + " / " + done.size(), 16, Color.WHITE, true));
            Ui.add(rp, c);
            Ui.add(rp, Ui.btn(a, "Tekrar sına", Ui.ACC, v -> vocabQuiz(a, lang, li, kind)));
            Ui.add(rp, Ui.btn(a, "Listeye dön", Ui.CARD2, v -> vocabList(a, lang, li, kind)));
        });
    }

    // ------------------------------------------------------------ hedef dilde sohbet

    static final String[] SCEN = {"Günlük sohbet", "Tanışma ve kendini anlatma", "Kafede / restoranda sipariş", "Alışveriş",
            "Seyahat ve otel", "İş / staj görüşmesi", "Doktorda", "Serbest konu"};
    static final String[] SCEN_EN = {"casual everyday chat", "meeting someone new and talking about yourself", "ordering at a cafe or restaurant",
            "shopping", "travel and hotel", "a job or internship interview", "at the doctor", "free conversation on any topic the learner likes"};

    static void scenarios(final MainActivity a) {
        final int lang = sel(a);
        LinearLayout pg = a.pageCol(NAMES[lang] + " sohbet", () -> workspace(a));
        String lv = level(a, lang);
        pg.addView(Ui.tv(a, "Yapay zekâ seninle SADECE " + NAMES[lang] + " konuşur ve " + lv
                + " seviyene uygun basit tutar. " + (latestTest(a, lang) == null
                ? "Seviyeni belirlemek için sınava girmeni öneririm."
                : "Seviyen sınavda belirlendi."), 13, Ui.SUB, false));
        pg.addView(Ui.label(a, "SENARYO SEÇ"));
        for (int i = 0; i < SCEN.length; i++) {
            final int k = i;
            Ui.add(pg, Ui.btn(a, SCEN[i], Ui.CARD2, v -> {
                if (a.key().isEmpty()) {
                    a.toast("Önce Ayarlar > Yapay zekâ bölümüne API anahtarını gir.");
                    return;
                }
                try {
                    JSONObject m = new JSONObject();
                    m.put("lang", lang);
                    m.put("level", level(a, lang));
                    m.put("scen", k);
                    JSONObject s = Sessions.create(a, CHATS, m);
                    openChat(a, s.optString("id"));
                } catch (Exception e) {
                    a.toast("Sohbet açılamadı.");
                }
            }));
        }
    }

    // sohbet ekranı yazıları: {yazı kutusu ipucu, gönder, yazıyor}
    static final String[][] CHAT_UI = {
            {"Write your message…", "Send", "…typing"},
            {"Schreibe deine Nachricht…", "Senden", "…schreibt"},
            {"Écris ton message…", "Envoyer", "…écrit"},
            {"Escribe tu mensaje…", "Enviar", "…escribiendo"},
            {"Scrivi il tuo messaggio…", "Invia", "…sta scrivendo"},
            {"Напиши сообщение…", "Отправить", "…печатает"},
            {"メッセージを入力…", "送信", "…入力中"},
            {"메시지를 입력하세요…", "보내기", "…입력 중"},
            {"اكتب رسالتك…", "إرسال", "…يكتب"}
    };

    static void openChat(final MainActivity a, String sid) {
        JSONObject s = Sessions.find(a, CHATS, sid);
        if (s == null) {
            workspace(a);
            return;
        }
        final int lang = s.optInt("lang");
        Store.put(a, "lang_sel", String.valueOf(lang));
        final String lv = s.optString("level", "A1");
        final int sc = Math.max(0, Math.min(SCEN.length - 1, s.optInt("scen")));
        LinearLayout page = a.fixedPage(NAMES[lang] + " · " + SCEN[sc] + " · " + lv, () -> workspace(a));
        page.addView(Ui.toggle(a, "🔊 Cevapları otomatik sesli oku", "1".equals(Store.get(a, "autospeak", "0")),
                b -> Store.put(a, "autospeak", b ? "1" : "0")));
        final String L = EN[lang];
        final String sys = "You are a friendly " + L + " conversation partner for a Turkish-speaking learner at CEFR level " + lv + ". "
                + "EVERY reply must be written ONLY in " + L + ", never in English (unless the target language is English) and never in Turkish - even if the learner writes Turkish or English, "
                + "answer in simple " + L + " and gently encourage them to continue in " + L + ". Use only vocabulary and grammar suitable for " + lv + ". "
                + "Scenario: " + SCEN_EN[sc] + ". Keep every reply to 1-3 short sentences and end with one simple question. "
                + "If the learner makes a mistake, continue naturally and add a new last line starting with '✏️' that gives the corrected version in very simple "
                + L + ". The learner's text may come from speech recognition, so ignore tiny recognition glitches.";
        ChatUi.build(a, page, CHATS, sid, () -> sys,
                "Start the conversation now. Write ONLY in " + L + ": greet me briefly and begin the scenario with your first question.", TAGS[lang], TAGS[lang],
                CHAT_UI[lang], lang == 0 ? "Reply only in English." : "Reply ONLY in " + L + " (not in English, not in Turkish).");
    }

    // ------------------------------------------------------------ telaffuz pratiği

    static List<String> tok(String s) {
        String n = norm(s);
        List<String> l = new ArrayList<>();
        if (n.contains(" ")) {
            for (String x : n.split(" ")) if (!x.isEmpty()) l.add(x);
        } else {
            for (char ch : n.toCharArray()) l.add(String.valueOf(ch));
        }
        return l;
    }

    /** Hedef kelimelerden kaçının söylenenle eşleştiğini (sıralı) bulur; eşleşen hedef indekslerini döndürür. */
    static boolean[] matched(List<String> target, List<String> said) {
        int n = target.size(), m = said.size();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                dp[i][j] = target.get(i).equals(said.get(j)) ? dp[i + 1][j + 1] + 1 : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        boolean[] ok = new boolean[n];
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (target.get(i).equals(said.get(j))) {
                ok[i] = true;
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
        return ok;
    }

    static void pronounce(final MainActivity a) {
        final int lang = sel(a);
        final int li = Math.max(0, Math.min(5, lvIdx(level(a, lang))));
        JSONArray items = vocabGet(a, lang, li, "p");
        if (items.length() < 3) {
            a.toast("Önce 'Kelime ve cümleler > cümleler' listesini aç; telaffuz pratiği o cümlelerle yapılır.");
            vocabList(a, lang, li, "p");
            return;
        }
        List<String[]> all = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            if (o != null && !o.optString("w").isEmpty()) all.add(new String[]{o.optString("w"), o.optString("tr")});
        }
        Collections.shuffle(all);
        pronRun(a, lang, li, new ArrayList<>(all.subList(0, Math.min(5, all.size()))), 0, 0);
    }

    static void pronRun(final MainActivity a, final int lang, final int li, final List<String[]> qs, final int idx, final int sum) {
        a.stopListen();
        if (idx >= qs.size()) {
            int avg = sum / Math.max(1, qs.size());
            saveLesson(a, lang, LV[li], "🎙 Telaffuz pratiği", avg >= 70 ? 1 : 0, 1, Math.max(5, sum / 10));
            LinearLayout rp = a.pageCol("Pratik bitti 🎉", () -> workspace(a));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "Ortalama: %" + avg, 30, avg >= 70 ? Ui.OK : Ui.WARN, true));
            c.addView(Ui.tv(a, "⭐ +" + Math.max(5, sum / 10) + " puan", 15, Color.WHITE, true));
            c.addView(Ui.tv(a, avg >= 85 ? "Telaffuzun çok iyi!" : avg >= 60 ? "İyi gidiyorsun; eksik kelimeleri yavaş ve net söylemeyi dene." : "Cümleyi önce dinle, sonra parça parça tekrar et.", 13, Ui.SUB, false));
            Ui.add(rp, c);
            Ui.add(rp, Ui.btn(a, "Yeni pratik", Ui.ACC, v -> pronounce(a)));
            Ui.add(rp, Ui.btn(a, "Dile dön", Ui.CARD2, v -> workspace(a)));
            return;
        }
        final String[] q = qs.get(idx);
        LinearLayout pg = a.pageCol("Telaffuz " + (idx + 1) + "/" + qs.size(), () -> workspace(a));
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, NAMES[lang] + " söyle:", 12, Ui.SUB, true));
        c.addView(Ui.tv(a, q[0], 20, Color.WHITE, true));
        c.addView(Ui.tv(a, q[1], 13, Ui.SUB, false));
        Ui.add(pg, c);
        Ui.add(pg, Ui.btn(a, "🔊 Önce dinle", Ui.CARD2, v -> a.speak(q[0], TAGS[lang])));
        final EditText et = Ui.et(a, "Söylediğin burada yazıya dökülür…", true);
        et.setMinLines(2);
        pg.addView(SpeechBox.build(a, et, TAGS[lang]));
        Ui.add(pg, et);
        final LinearLayout res = Ui.col(a);
        final boolean[] checked = {false};
        Ui.add(pg, Ui.btn(a, "Kontrol et", Ui.ACC, v -> {
            String said = et.getText().toString().trim();
            if (said.isEmpty()) {
                a.toast("Önce mikrofona dokunup söyle.");
                return;
            }
            if (checked[0]) return;
            checked[0] = true;
            a.stopListen();
            List<String> t = tok(q[0]);
            List<String> s = tok(said);
            boolean[] ok = matched(t, s);
            int good = 0;
            StringBuilder miss = new StringBuilder();
            for (int i = 0; i < ok.length; i++) {
                if (ok[i]) good++;
                else miss.append(t.get(i)).append(t.size() > 0 && q[0].contains(" ") ? " " : "");
            }
            final int score = t.isEmpty() ? 0 : 100 * good / t.size();
            res.addView(Ui.tv(a, "%" + score, 30, score >= 80 ? Ui.OK : score >= 50 ? Ui.WARN : Ui.BAD, true));
            res.addView(Ui.tv(a, miss.length() == 0 ? "Hepsini doğru söyledin ✅" : "Eksik / farklı duyulan: " + miss, 14, Ui.TXT, false));
            res.addView(Ui.tv(a, "Telefon sesi yazıya çevirdiği için küçük sapmalar normaldir.", 11.5f, Ui.SUB, false));
            res.addView(Ui.btn(a, idx + 1 < qs.size() ? "Sonraki →" : "Bitir", Ui.ACC, x -> pronRun(a, lang, li, qs, idx + 1, sum + score)));
        }));
        pg.addView(res);
    }

    // ------------------------------------------------------------ geçmiş

    static void history(final MainActivity a) {
        final int lang = sel(a);
        LinearLayout pg = a.pageCol("Geçmiş · " + NAMES[lang], () -> workspace(a));
        pg.addView(Ui.tv(a, "Kayıtlar silinemez ve düzeltilemez.", 12, Ui.SUB, false));

        pg.addView(Ui.label(a, "SEVİYE SINAVLARI"));
        List<JSONObject> tests = list(a, TESTS, lang);
        if (tests.isEmpty()) pg.addView(Ui.tv(a, "Henüz yok.", 13, Ui.SUB, false));
        for (int i = tests.size() - 1; i >= 0; i--) {
            final JSONObject t = tests.get(i);
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, t.optString("level") + " · " + Ui.fmt(t.optLong("ts")), 15, Color.WHITE, true));
            c.addView(Ui.tv(a, "Dilbilgisi: " + t.optString("gr"), 12, Ui.SUB, false));
            c.setOnClickListener(v -> report(a, t, () -> history(a)));
            Ui.add(pg, c);
        }

        pg.addView(Ui.label(a, "DERSLER VE SINAVLAR"));
        List<JSONObject> ls = list(a, LESSONS, lang);
        if (ls.isEmpty()) pg.addView(Ui.tv(a, "Henüz yok.", 13, Ui.SUB, false));
        for (int i = ls.size() - 1; i >= 0; i--) {
            JSONObject o = ls.get(i);
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, o.optString("level") + " · " + o.optString("topic"), 14, Color.WHITE, true));
            c.addView(Ui.tv(a, Ui.fmt(o.optLong("ts")) + " · " + o.optInt("correct") + "/" + o.optInt("total") + " ilk denemede · ⭐ " + o.optInt("xp"), 12, Ui.SUB, false));
            Ui.add(pg, c);
        }

        pg.addView(Ui.label(a, "SOHBETLER"));
        List<JSONObject> cs = list(a, CHATS, lang);
        if (cs.isEmpty()) pg.addView(Ui.tv(a, "Henüz yok.", 13, Ui.SUB, false));
        for (int i = cs.size() - 1; i >= 0; i--) {
            final JSONObject s = cs.get(i);
            LinearLayout c = Ui.card(a);
            int sc = Math.max(0, Math.min(SCEN.length - 1, s.optInt("scen")));
            c.addView(Ui.tv(a, SCEN[sc] + " · " + s.optString("level") + " · " + Ui.fmt(s.optLong("created")), 14, Color.WHITE, true));
            c.addView(Ui.tv(a, Sessions.preview(s), 12, Ui.SUB, false));
            c.setOnClickListener(v -> openChat(a, s.optString("id")));
            Ui.add(pg, c);
        }
    }
}
