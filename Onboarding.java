package com.koc.hatirlatici;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.EditText;
import android.widget.LinearLayout;

/** İlk açılış karşılaması: isim, izinler, yedek ve yapay zekâ anahtarı. */
public class Onboarding {

    static void finish(MainActivity a) {
        Store.put(a, "onboarded", "1");
        a.noNav = false;
        a.nav.setVisibility(android.view.View.VISIBLE);
        a.showTab(0);
    }

    public static void show(final MainActivity a, final int step) {
        a.noNav = true;
        a.nav.setVisibility(android.view.View.GONE);
        if (step == 0) {
            LinearLayout pg = a.pageCol("Hoş geldin 👋", null);
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "Hatırlatıcı Koç", 22, Color.WHITE, true));
            c.addView(Ui.tv(a, "Hedeflerini unutturmayan, seni her gün bir adım ileri taşıyan kişisel koçun:\n\n"
                    + "• Görevler: süreli hatırlatmalar, motivasyon sözü ve duvar kağıdıyla\n"
                    + "• Koç: kariyer hedefin için ilerleme kaydı ve haftalık değerlendirme\n"
                    + "• Dil: seviye sınavı, ders, kelime ve hedef dilde sohbet\n"
                    + "• Her gün bir şey yaptıkça 🔥 serin büyür, rozet kazanırsın", 14, Ui.TXT, false));
            Ui.add(pg, c);
            pg.addView(Ui.label(a, "SANA NASIL SESLENEYİM?"));
            final EditText et = Ui.et(a, "Adın", false);
            et.setText(Store.get(a, "uname", ""));
            Ui.add(pg, et);
            Ui.add(pg, Ui.btn(a, "Devam →", Ui.ACC, v -> {
                Store.put(a, "uname", et.getText().toString().trim());
                show(a, 1);
            }));
            Ui.add(pg, Ui.btn(a, "Şimdilik atla", Ui.CARD2, v -> finish(a)));
        } else if (step == 1) {
            LinearLayout pg = a.pageCol("İzinler", () -> show(a, 0));
            pg.addView(Ui.tv(a, "Hatırlatmaların zamanında çalması için iki izin gerekir. İstersen sonra Ayarlar > Bildirim bölümünden de açabilirsin.", 13, Ui.SUB, false));
            Ui.add(pg, Ui.btn(a, "🔔 Bildirim iznini ver", Ui.CARD2, v -> {
                if (Build.VERSION.SDK_INT >= 33 && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 20);
                } else {
                    a.toast("Bildirim izni zaten açık ✅");
                }
            }));
            Ui.add(pg, Ui.btn(a, "⏰ Tam zamanlı alarm iznini kontrol et", Ui.CARD2, v -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    AlarmManager am = (AlarmManager) a.getSystemService(Context.ALARM_SERVICE);
                    if (am.canScheduleExactAlarms()) {
                        a.toast("Tam zamanlı alarm izni zaten açık ✅");
                    } else {
                        try {
                            a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + a.getPackageName())));
                        } catch (Exception e) {
                            a.toast("Ayarlar > Uygulamalar > Hatırlatıcı Koç > Alarmlar ve hatırlatıcılar");
                        }
                    }
                } else {
                    a.toast("Bu Android sürümünde ek izin gerekmiyor ✅");
                }
            }));
            Ui.add(pg, Ui.btn(a, "🖼 Uyarı tüm ekranı kaplasın: izni ver", Ui.CARD2, v -> {
                try {
                    a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName())));
                } catch (Exception e) {
                    a.toast("Ayarlar > Uygulamalar > Hatırlatıcı Koç > Diğer uygulamaların üzerinde göster");
                }
            }));
            Ui.add(pg, Ui.btn(a, "Devam →", Ui.ACC, v -> show(a, 2)));
        } else {
            LinearLayout pg = a.pageCol("Son adım", () -> show(a, 1));
            LinearLayout c = Ui.card(a);
            c.addView(Ui.tv(a, "💾 Verilerini koru", 16, Color.WHITE, true));
            c.addView(Ui.tv(a, "Uygulamayı silersen görevlerin ve kayıtların gider. Bir yedek dosyası seçersen uygulama onu kendiliğinden günceller; yeniden kurunca geri yüklersin.", 13, Ui.SUB, false));
            Ui.add(pg, c);
            Ui.add(pg, Ui.btn(a, "Yedek dosyası oluştur", Ui.CARD2, v -> a.createBackup(() -> a.toast("Yedek hazır ✅"))));
            LinearLayout k = Ui.card(a);
            k.addView(Ui.tv(a, "✨ Yapay zekâ", 16, Color.WHITE, true));
            k.addView(Ui.tv(a, "Koç, dil sınavları ve sohbetler için Claude API anahtarı gerekir. Ayarlar > Yapay zekâ bölümünden sonra da girebilirsin.", 13, Ui.SUB, false));
            Ui.add(pg, k);
            Ui.add(pg, Ui.btn(a, "Başlayalım 🚀", 0xFF047857, v -> finish(a)));
        }
    }
}
