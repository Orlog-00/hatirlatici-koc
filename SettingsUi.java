package com.koc.hatirlatici;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Random;

/** Ayarlar sekmesi: dokununca açılan bölümler. */
public class SettingsUi {

    public static void show(final MainActivity a) {
        LinearLayout pg = a.pageCol("Ayarlar", null);

        AccountUi.settings(a, Ui.section(a, pg, "set_acct", "👤 Hesap", AccountUi.sub(a)));
        notif(a, Ui.section(a, pg, "set_notif", "🔔 Bildirim ve alarm", "İzinler, tam ekran uyarı, test"));
        wallpaper(a, Ui.section(a, pg, "set_wp", "🖼 Arka plan / duvar kağıdı", "Hareketli temalar, kendi dosyaların, internetten indir"));
        look(a, Ui.section(a, pg, "set_look", "🎨 Görünüm ve günlük hedefler", "Vurgu rengi, dil hedefi, widget"));
        lock(a, Ui.section(a, pg, "set_lock", "🔒 Kilit ekranı", "Söz kartı ve görev kartı"));
        sounds(a, Ui.section(a, pg, "set_snd", "🎵 Sesler ve titreşimler", Sounds.NAMES.length + " melodi, " + Sounds.VIB_NAMES.length + " titreşim, kendi şarkından melodi"));
        ai(a, Ui.section(a, pg, "set_ai", "✨ Yapay zekâ", a.key().isEmpty() ? "API anahtarı girilmemiş" : "Model: " + a.modelLabel()));
        backup(a, Ui.section(a, pg, "set_bak", "💾 Yedekleme ve geri yükleme", "Uygulama silinse bile verilerin kurtarılsın"));
        about(a, Ui.section(a, pg, "set_about", "Hakkında", "Sürüm ve notlar"));
    }

    static TextView note(MainActivity a, String s) {
        TextView t = Ui.tv(a, s, 12.5f, Ui.SUB, false);
        t.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        return t;
    }

    // ------------------------------------------------------------ bildirim

    static void notif(final MainActivity a, LinearLayout b) {
        b.addView(note(a, "Uyarıların uygulama kapalıyken ve telefon uykudayken de çalması için aşağıdaki izinlerin açık olması gerekir."));
        Ui.add(b, Ui.btn(a, "Bildirim ayarlarını aç", Ui.CARD2, v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            a.startActivity(i);
        }));
        if (Build.VERSION.SDK_INT >= 31) {
            Ui.add(b, Ui.btn(a, "Tam zamanlı alarm iznini kontrol et", Ui.CARD2, v -> {
                AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
                if (am.canScheduleExactAlarms()) {
                    a.toast("Tam zamanlı alarm izni zaten açık ✅");
                } else {
                    try {
                        a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + a.getPackageName())));
                    } catch (Exception e) {
                        a.toast("Telefon ayarlarından 'Alarmlar ve hatırlatıcılar' iznini aç.");
                    }
                }
            }));
        }
        Ui.add(b, Ui.btn(a, "Pil kısıtlamasını kaldır (önerilir)", Ui.CARD2, v -> {
            try {
                a.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                a.toast("Listeden Hatırlatıcı Koç'u bulup 'Kısıtlama yok' seç.");
            } catch (Exception e) {
                a.toast("Telefon ayarlarından pil kısıtlamasını kapat.");
            }
        }));
        b.addView(Ui.toggle(a, "Uyarı gelince duvar kağıdı + söz tüm ekranı kaplasın", "1".equals(Store.get(a, "fullscreen", "1")),
                on -> Store.put(a, "fullscreen", on ? "1" : "0")));
        b.addView(note(a, "Telefon kilitliyken ya da ekran kapalıyken uyarı otomatik tam ekran açılır. Telefonu kullanırken de direkt açılması için aşağıdaki izin gerekir. "
                + "Ekran sen 'Kapat'a basana kadar açık kalır."));
        Ui.add(b, Ui.btn(a, Notifier.canOverlay(a) ? "✅ Diğer uygulamaların üstünde gösterme: açık" : "Diğer uygulamaların üstünde göster iznini ver", Ui.ACC, v -> {
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName())));
            } catch (Exception e) {
                a.toast("Ayarlar > Uygulamalar > Hatırlatıcı Koç > Diğer uygulamaların üzerinde göster");
            }
        }));
        if (Build.VERSION.SDK_INT >= 34) {
            Ui.add(b, Ui.btn(a, "Tam ekran bildirim iznini kontrol et", Ui.CARD2, v -> {
                android.app.NotificationManager nmg = (android.app.NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nmg.canUseFullScreenIntent()) {
                    a.toast("Tam ekran bildirim izni açık ✅");
                } else {
                    try {
                        a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + a.getPackageName())));
                    } catch (Exception e) {
                        a.toast("Ayarlar > Uygulamalar > Hatırlatıcı Koç > Tam ekran bildirimler");
                    }
                }
            }));
        }
        Ui.add(b, Ui.btn(a, "🔔 Test bildirimi gönder", Ui.ACC, v -> {
            Task t = new Task();
            t.id = "test";
            t.title = "Test görevi";
            t.deadline = System.currentTimeMillis() + 3600000L;
            Notifier.show(a, t, false);
            a.toast("Bildirim gönderildi. Gelmediyse bildirim iznini kontrol et.");
        }));
    }

    // ------------------------------------------------------------ duvar kağıdı

    static void wallpaper(final MainActivity a, LinearLayout b) {
        b.addView(note(a, "Uyarılarda gösterilecek arka planlar: hazır temalar kendiliğinden hareketlidir (bildirim önizlemesi sabit görünür, bildirime dokununca tam ekran hareketli açılır). "
                + "Kendi resim/videolarını ve internetten indirdiklerini de ekleyebilirsin; video dosyaları zaten hareketlidir."));
        b.addView(Ui.toggle(a, "Kendi dosyalarımı da karıştır", "1".equals(Store.get(a, "usemedia", "1")),
                on -> Store.put(a, "usemedia", on ? "1" : "0")));

        b.addView(Ui.label(a, "KENDİ DOSYALARIM"));
        final LinearLayout own = Ui.col(a);
        final int[] filter = {0};
        renderOwn(a, own, filter);
        LinearLayout r = Ui.row(a);
        Ui.addW(r, Ui.btn(a, "📁 Resim/video ekle", Ui.ACC, v -> a.pickMedia(() -> renderOwn(a, own, filter))));
        Ui.addW(r, Ui.btn(a, "🌐 İnternetten indir", 0xFF0E7490, v -> download(a, () -> renderOwn(a, own, filter))));
        Ui.add(b, r);
        b.addView(own);

        b.addView(Ui.label(a, "TEMA GALERİSİ (" + Scenes.COUNT + " hareketli tema) — dokununca önizle"));
        for (int i = 0; i < Scenes.COUNT; i += 2) {
            LinearLayout row = Ui.row(a);
            for (int k = i; k < Math.min(i + 2, Scenes.COUNT); k++) Ui.addW(row, themeCell(a, k));
            Ui.add(b, row);
        }
    }

    static void renderOwn(final MainActivity a, final LinearLayout own, final int[] filter) {
        own.removeAllViews();
        java.util.List<String> all = UserMedia.list(a);
        java.util.List<String> shown = new java.util.ArrayList<>();
        for (String u : all) {
            boolean vid = UserMedia.isVideo(a, u);
            if (filter[0] == 0 || (filter[0] == 1 && !vid) || (filter[0] == 2 && vid)) shown.add(u);
        }
        LinearLayout fr = Ui.row(a);
        String[] fn = {"Hepsi (" + all.size() + ")", "Resimler", "Videolar"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            TextView ch = Ui.chip(a, fn[i], filter[0] == i, v -> {
                filter[0] = k;
                renderOwn(a, own, filter);
            });
            ch.setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 6);
            fr.addView(ch, lp);
        }
        Ui.add(own, fr);
        if (shown.isEmpty()) {
            own.addView(note(a, all.isEmpty() ? "Henüz kendi dosyan yok." : "Bu filtrede dosya yok."));
        }
        for (int i = 0; i < shown.size(); i += 3) {
            LinearLayout row = Ui.row(a);
            for (int k = i; k < Math.min(i + 3, shown.size()); k++) {
                final String u = shown.get(k);
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                android.graphics.Bitmap bm = UserMedia.bitmap(a, u, 200, 200);
                if (bm != null) iv.setImageBitmap(bm);
                else iv.setBackgroundColor(Ui.CARD2);
                iv.setOnClickListener(v -> new android.app.AlertDialog.Builder(a, android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                        .setTitle("Listeden kaldırılsın mı?")
                        .setMessage("Bu dosya uygulamanın arka plan listesinden çıkar. Telefondaki asıl dosya silinmez.")
                        .setPositiveButton("Kaldır", (d, w) -> {
                            UserMedia.remove(a, u);
                            renderOwn(a, own, filter);
                        })
                        .setNegativeButton("Vazgeç", null).show());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(a, 100), 1f);
                lp.rightMargin = Ui.dp(a, 6);
                row.addView(iv, lp);
            }
            for (int k = shown.size(); k < i + 3; k++) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
            Ui.add(own, row);
        }
        if (!all.isEmpty()) {
            own.addView(note(a, "Bir küçük resme dokunursan o dosya listeden çıkar."));
            Ui.add(own, Ui.btn(a, "Hepsini listeden kaldır", Ui.CARD2, v -> new android.app.AlertDialog.Builder(a, android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                    .setTitle("Tüm liste temizlensin mi?")
                    .setMessage("Eklediğin tüm resim/videolar uygulamanın arka plan listesinden çıkar; uygulama bunları artık göstermez. "
                            + "Telefonundaki (Galeri, İndirilenler vb.) dosyalar silinmez.")
                    .setPositiveButton("Temizle", (d, w) -> {
                        UserMedia.clear(a);
                        renderOwn(a, own, filter);
                    })
                    .setNegativeButton("Vazgeç", null).show()));
        }
    }

    static final String[] DL_NAMES = {"Doğa", "Dağ", "Okyanus", "Şehir gecesi", "Gökyüzü", "Orman", "Spor ve disiplin", "Mimari", "Uzay", "Karışık"};
    static final String[] DL_KEYS = {"nature", "mountain", "ocean", "city,night", "sky,clouds", "forest", "fitness,running", "architecture", "galaxy,stars", ""};

    static void download(final MainActivity a, final Runnable done) {
        final int[] cat = {0};
        LinearLayout box = Ui.col(a);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, p);
        box.addView(note(a, "Seçtiğin kategoriden 6 telifsiz fotoğraf internetten indirilip listene eklenir (flickr/picsum gibi ücretsiz kaynaklar). "
                + "Kalite ve içerik rastgeledir; beğenmediğini küçük resme dokunup kaldırabilirsin. İnternet gerekir."));
        box.addView(Ui.spin(a, DL_NAMES, 0, i -> cat[0] = i));
        new android.app.AlertDialog.Builder(a, android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle("İnternetten arka plan indir")
                .setView(box)
                .setPositiveButton("İndir", (d, w) -> doDownload(a, DL_KEYS[cat[0]], done))
                .setNegativeButton("Vazgeç", null).show();
    }

    static void doDownload(final MainActivity a, final String kw, final Runnable done) {
        a.toast("İndiriliyor… birkaç saniye sürebilir.");
        new Thread(() -> {
            int ok = 0;
            long seed = System.currentTimeMillis();
            for (int i = 0; i < 6; i++) {
                String[] urls = {
                        kw.isEmpty() ? null : "https://loremflickr.com/1080/1920/" + kw + "?lock=" + (seed + i),
                        "https://picsum.photos/1080/1920?random=" + (seed + i)};
                for (String u : urls) {
                    if (u == null) continue;
                    java.io.File f = new java.io.File(a.getFilesDir(), "wp_" + (seed + i) + ".jpg");
                    if (fetch(u, f)) {
                        UserMedia.add(a, "file://" + f.getAbsolutePath());
                        ok++;
                        break;
                    }
                }
            }
            final int n = ok;
            a.runOnUiThread(() -> {
                a.toast(n > 0 ? n + " resim eklendi." : "İndirilemedi. İnterneti kontrol et ya da biraz sonra tekrar dene.");
                done.run();
            });
        }).start();
    }

    static boolean fetch(String u, java.io.File f) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            if (c.getResponseCode() != 200) return false;
            java.io.InputStream in = c.getInputStream();
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            byte[] buf = new byte[16384];
            int n;
            long tot = 0;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                tot += n;
            }
            out.close();
            in.close();
            if (tot < 5000) {
                f.delete();
                return false;
            }
            return android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath()) != null;
        } catch (Exception e) {
            f.delete();
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    static View themeCell(final MainActivity a, final int th) {
        LinearLayout c = Ui.col(a);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageBitmap(Notifier.thumb(a, th, 220));
        c.addView(iv, new LinearLayout.LayoutParams(-1, Ui.dp(a, 110)));
        TextView t = Ui.tv(a, "▶ " + Scenes.NAMES[th], 13, Color.WHITE, true);
        t.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        c.addView(t);
        c.setOnClickListener(v -> {
            Quotes.Q q = Quotes.next(a);
            a.showQuote(q.cat, q.text, q.author, new Random().nextLong(), true, null, th);
        });
        return c;
    }

    // ------------------------------------------------------------ görünüm ve hedefler

    static void look(final MainActivity a, LinearLayout b) {
        b.addView(Ui.label(a, "VURGU RENGİ"));
        int cur = 0;
        try {
            cur = Integer.parseInt(Store.get(a, "accent", "0"));
        } catch (Exception e) {
            // 0
        }
        LinearLayout row = Ui.row(a);
        for (int i = 0; i < Ui.ACC_NAMES.length; i++) {
            final int k = i;
            TextView ch = Ui.tv(a, Ui.ACC_NAMES[i], 12, Color.WHITE, true);
            ch.setGravity(android.view.Gravity.CENTER);
            ch.setSingleLine(true);
            ch.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));
            ch.setBackground(Ui.round(a, Ui.ACC_COLS[i], 12));
            ch.setAlpha(i == cur ? 1f : 0.45f);
            ch.setOnClickListener(v -> {
                Store.put(a, "accent", String.valueOf(k));
                Ui.loadAccent(a);
                a.toast("Renk değişti.");
                Ui.OPEN.add("set_look");
                a.showTab(4);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.rightMargin = Ui.dp(a, 5);
            row.addView(ch, lp);
        }
        Ui.add(b, row);

        b.addView(Ui.label(a, "GÜNLÜK DİL HEDEFİ"));
        String[] gl = {"Günde 1 ders/alıştırma", "Günde 2", "Günde 3", "Günde 4", "Günde 5"};
        Ui.add(b, Ui.spin(a, gl, Progress.langGoal(a) - 1, i -> Store.put(a, "lang_goal", String.valueOf(i + 1))));
        b.addView(Ui.toggle(a, "Hedef bitmediyse akşam hatırlat", "1".equals(Store.get(a, "lang_remind", "1")), on -> {
            Store.put(a, "lang_remind", on ? "1" : "0");
            DailyReceiver.schedule(a);
        }));
        String[] hs = new String[17];
        for (int i = 0; i < 17; i++) hs[i] = String.format("Saat %02d:00", i + 7);
        Ui.add(b, Ui.spin(a, hs, DailyReceiver.hour(a) - 7, i -> {
            Store.put(a, "lang_hour", String.valueOf(i + 7));
            DailyReceiver.schedule(a);
        }));
        b.addView(note(a, "Hatırlatma sadece en az bir dil öğrenmeye başladıysan gelir."));

        b.addView(Ui.label(a, "ANA EKRAN WİDGET'I"));
        b.addView(note(a, "Telefonun ana ekranında boş bir yere uzun bas > Widget'lar > Hatırlatıcı Koç. Seri, günün sözü ve en yakın 3 görevi gösterir."));
        b.addView(Ui.label(a, "KARŞILAMAYI TEKRAR GÖR"));
        Ui.add(b, Ui.btn(a, "İlk açılış ekranını göster", Ui.CARD2, v -> Onboarding.show(a, 0)));
    }

    // ------------------------------------------------------------ kilit ekranı

    static void lock(final MainActivity a, LinearLayout b) {
        b.addView(note(a, "Kilit ekranında bildirim içeriğinin görünmesi için telefonun Ayarlar > Kilit ekranı > Bildirimler bölümünde 'Tüm içeriği göster' seçili olmalı."));
        b.addView(Ui.toggle(a, "Günün sözü kartı (küçük duvar kağıdı + söz)", "1".equals(Store.get(a, "lockcard", "0")), on -> {
            Store.put(a, "lockcard", on ? "1" : "0");
            if (on) Notifier.lockCard(a, Quotes.next(a), System.nanoTime());
            else Notifier.removeLockCard(a);
        }));
        b.addView(Ui.toggle(a, "Görevlerim kartı (aktif görevler + kalan süre)", "1".equals(Store.get(a, "taskcard", "1")), on -> {
            Store.put(a, "taskcard", on ? "1" : "0");
            Notifier.updateTaskCard(a);
        }));
        Ui.add(b, Ui.btn(a, "Söz kartını şimdi yenile", Ui.CARD2, v -> {
            if ("1".equals(Store.get(a, "lockcard", "0"))) Notifier.lockCard(a, Quotes.next(a), System.nanoTime());
            else a.toast("Önce söz kartını aç.");
        }));
        Ui.add(b, Ui.btn(a, "Bildirim ayarlarını aç", Ui.CARD2, v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            a.startActivity(i);
        }));
    }

    // ------------------------------------------------------------ sesler

    static void sounds(final MainActivity a, LinearLayout b) {
        b.addView(Ui.label(a, "MELODİLER"));
        for (int i = 0; i < Sounds.NAMES.length; i += 2) {
            LinearLayout r = Ui.row(a);
            for (int k = i; k < Math.min(i + 2, Sounds.NAMES.length); k++) {
                final int s = k;
                Ui.addW(r, Ui.btn(a, "▶ " + Sounds.NAMES[k], Ui.CARD2, v -> Sounds.preview(a, s, -1)));
            }
            Ui.add(b, r);
        }
        b.addView(Ui.label(a, "KENDİ ŞARKIMDAN MELODİ"));
        final LinearLayout cl = Ui.col(a);
        renderCustom(a, cl);
        b.addView(cl);
        Ui.add(b, Ui.btn(a, "➕ Kendi şarkımdan bir bölüm kes", Ui.ACC, v -> CustomSounds.showCutter(a, id -> renderCustom(a, cl))));
        b.addView(note(a, "Telefondan bir şarkı seçip istediğin bölümü (en fazla 30 sn) melodi yaparsın; görev eklerken melodi listesinde çıkar. Android 10 ve üstü gerekir."));
        b.addView(Ui.label(a, "TİTREŞİMLER"));
        for (int i = 0; i < Sounds.VIB_NAMES.length; i += 2) {
            LinearLayout r = Ui.row(a);
            for (int k = i; k < Math.min(i + 2, Sounds.VIB_NAMES.length); k++) {
                final int s = k;
                Ui.addW(r, Ui.btn(a, "📳 " + Sounds.VIB_NAMES[k], Ui.CARD2, v -> Sounds.preview(a, -1, s)));
            }
            Ui.add(b, r);
        }
        b.addView(note(a, "Her görev için ses ve titreşimi görev eklerken seçersin."));
    }

    static void renderCustom(final MainActivity a, final LinearLayout cl) {
        cl.removeAllViews();
        java.util.List<org.json.JSONObject> l = CustomSounds.list(a);
        if (l.isEmpty()) cl.addView(note(a, "Henüz kendi melodin yok."));
        for (final org.json.JSONObject o : l) {
            LinearLayout r = Ui.row(a);
            Ui.addW(r, Ui.btn(a, "▶ " + o.optString("name"), Ui.CARD2, v -> Sounds.playUri(a, o.optString("uri"))));
            r.addView(Ui.btn(a, "🗑", 0xFF7F1D1D, v -> {
                CustomSounds.remove(a, o.optString("id"));
                renderCustom(a, cl);
            }), new LinearLayout.LayoutParams(Ui.dp(a, 56), -2));
            Ui.add(cl, r);
        }
    }

    // ------------------------------------------------------------ yapay zekâ

    static void ai(final MainActivity a, LinearLayout b) {
        b.addView(note(a, "Koç, yabancı dil sınavı/dersleri ve sohbetler için Claude API anahtarı gerekir (console.anthropic.com). "
                + "Kullandıkça API hesabından küçük bir ücret çekilir. Anahtar sadece bu telefonda saklanır, yedeğe yazılmaz."));
        final EditText k = Ui.et(a, "sk-ant-… API anahtarı", false);
        k.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        k.setText(Store.get(a, "apikey", ""));
        Ui.add(b, k);
        b.addView(Ui.label(a, "MODEL"));
        int mi = 0;
        for (int i = 0; i < Claude.MODELS.length; i++) if (Claude.MODELS[i].equals(Claude.model(a))) mi = i;
        Ui.add(b, Ui.spin(a, Claude.MODEL_NAMES, mi, i -> {
            Store.put(a, "model", Claude.MODELS[i]);
            a.toast("Model: " + Claude.MODEL_NAMES[i]);
        }));
        Ui.add(b, Ui.btn(a, "Kaydet", Ui.ACC, v -> {
            Store.put(a, "apikey", k.getText().toString().trim());
            a.toast("Anahtar kaydedildi.");
            show(a);
        }));
        Ui.add(b, Ui.btn(a, "Anahtarı test et", Ui.CARD2, v -> {
            Store.put(a, "apikey", k.getText().toString().trim());
            JSONArray m = new JSONArray();
            try {
                JSONObject o = new JSONObject();
                o.put("role", "user");
                o.put("content", "Reply with the single word: OK");
                m.put(o);
            } catch (Exception e) {
                return;
            }
            a.aiChat("Reply briefly.", m, 20, "Test ediliyor…", (txt, err) -> {
                if (txt != null) a.toast("✅ Çalışıyor. Kullanılan model: " + a.modelLabel());
            });
        }));
    }

    // ------------------------------------------------------------ yedekleme

    static void backup(final MainActivity a, final LinearLayout b) {
        b.addView(note(a, "Önemli: Android, uygulamayı kaldırdığında uygulamanın iç verilerini siler. Görev, koç kayıtları, dil sonuçları ve "
                + "sohbetlerin kaybolmaması için bir yedek dosyası seç: uygulama her değişiklikte bu dosyayı kendiliğinden günceller. "
                + "Dosya telefonunun belleğinde (örn. İndirilenler) kalır; uygulamayı silsen bile durur. Yeniden kurunca 'Yedekten geri yükle' ile hepsi gelir."));
        String uri = Store.get(a, "backup_uri", "");
        String tm = Store.get(a, "backup_time", "");
        String status;
        if (uri.isEmpty()) status = "⚠ Yedek dosyası seçilmedi.";
        else {
            long t = 0;
            try {
                t = Long.parseLong(tm);
            } catch (Exception e) {
                // yok
            }
            status = "✅ Yedek aktif" + (t > 0 ? " · son yazılma: " + Ui.fmt(t) : "");
        }
        TextView st = Ui.tv(a, status, 14, uri.isEmpty() ? Ui.WARN : Ui.OK, true);
        st.setPadding(0, 0, 0, Ui.dp(a, 8));
        b.addView(st);
        final Runnable refresh = () -> show(a);
        Ui.add(b, Ui.btn(a, uri.isEmpty() ? "Yedek dosyası oluştur" : "Yedek dosyasını değiştir", Ui.ACC, v -> a.createBackup(refresh)));
        Ui.add(b, Ui.btn(a, "Şimdi yedekle", Ui.CARD2, v -> {
            if (Store.get(a, "backup_uri", "").isEmpty()) {
                a.toast("Önce bir yedek dosyası oluştur.");
                return;
            }
            Backup.auto(a);
            a.toast("Yedeklendi.");
            show(a);
        }));
        Ui.add(b, Ui.btn(a, "Yedekten geri yükle", 0xFF047857, v -> a.restoreBackup(refresh)));
        b.addView(note(a, "API anahtarı güvenlik için yedeğe yazılmaz; geri yükledikten sonra yeniden girmen gerekir."));
    }

    // ------------------------------------------------------------ hakkında

    static void about(MainActivity a, LinearLayout b) {
        b.addView(Ui.tv(a, "Hatırlatıcı Koç v3.1\n\n• Görevler: tarihe göre sıralı liste, + ile ekleme, kilit ekranı kartı\n"
                + "• Koç: çoklu kariyer, kalıcı ilerleme kayıtları, sohbet geçmişi\n"
                + "• Dil: öğrendiğim diller, 30 soruluk seviye sınavı, yol haritası, dilbilgisi, kelime/cümle listeleri, hedef dilde sohbet\n\n"
                + "Bu uygulama kişisel kullanım içindir.", 13.5f, Ui.TXT, false));
    }
}
