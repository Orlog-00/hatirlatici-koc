package com.koc.hatirlatici;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Giriş / hesap oluştur ekranı ve Ayarlar > Hesap bölümü. */
public class AccountUi {
    interface Work<T> {
        T run() throws Exception;
    }

    interface Cb<T> {
        void on(T r, String err);
    }

    static <T> void bg(final MainActivity a, final Work<T> w, final Cb<T> cb) {
        new Thread(() -> {
            T r = null;
            String e = null;
            try {
                r = w.run();
            } catch (Exception x) {
                e = x.getMessage() == null ? "Bağlantı hatası" : x.getMessage();
            }
            final T fr = r;
            final String fe = e;
            a.runOnUiThread(() -> {
                if (a.isDestroyed()) return;
                cb.on(fr, fe);
            });
        }).start();
    }

    static EditText mail(MainActivity a) {
        EditText e = Ui.et(a, "E-posta (Gmail)", false);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        return e;
    }

    static EditText pass(MainActivity a, String hint) {
        EditText e = Ui.et(a, hint, false);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    static void gap(MainActivity a, LinearLayout p) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(a, 8));
        p.addView(new android.view.View(a), lp);
    }

    // ------------------------------------------------------------ açılış ekranı

    static void gate(final MainActivity a) {
        gate(a, false);
    }

    static void gate(final MainActivity a, final boolean signup) {
        a.noNav = true;
        a.nav.setVisibility(android.view.View.GONE);
        LinearLayout pg = a.pageCol(signup ? "Hesap oluştur" : "Giriş yap", null);
        pg.addView(Ui.tv(a, signup
                ? "Hesabını oluştur: görevlerin, notların ve ilerlemen sadece sana ait olur. Başka kullanıcılar hiçbir şeyini göremez."
                : "Hesabınla gir. Verilerin hesabına bağlıdır; başka kullanıcının hesabıyla karışmaz.", 13, Ui.SUB, false));

        LinearLayout tabs = Ui.row(a);
        tabs.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 6));
        Ui.addW(tabs, Ui.chip(a, "Giriş yap", !signup, v -> gate(a, false)));
        Ui.addW(tabs, Ui.chip(a, "Hesap oluştur", signup, v -> gate(a, true)));
        pg.addView(tabs);

        final EditText em = mail(a);
        final EditText pw = pass(a, signup ? "Şifre (en az 6 karakter)" : "Şifre");
        final EditText pw2 = pass(a, "Şifre (tekrar)");
        Ui.add(pg, em);
        Ui.add(pg, pw);
        if (signup) Ui.add(pg, pw2);
        final boolean[] mig = {true};
        if (signup) {
            pg.addView(Ui.toggle(a, "Bu telefondaki mevcut verilerimi bu hesaba aktar", true, on -> mig[0] = on));
        }
        Ui.add(pg, Ui.btn(a, signup ? "Hesap oluştur" : "Giriş yap", Ui.ACC, v -> {
            if (!Acct.configured(a)) {
                a.toast("Önce aşağıdaki 'Sunucu ayarı (Firebase)' bölümünü doldur.");
                return;
            }
            final String email = em.getText().toString().trim();
            final String pass = pw.getText().toString();
            if (email.isEmpty() || pass.isEmpty()) {
                a.toast("E-posta ve şifreyi yaz.");
                return;
            }
            if (signup && !pass.equals(pw2.getText().toString())) {
                a.toast("Şifreler aynı değil.");
                return;
            }
            a.toast(signup ? "Hesap oluşturuluyor…" : "Giriş yapılıyor…");
            if (signup) doSignUp(a, email, pass, mig[0]);
            else doSignIn(a, email, pass);
        }));
        if (!signup) {
            Ui.add(pg, Ui.btn(a, "Şifremi unuttum", Ui.CARD2, v -> {
                final String email = em.getText().toString().trim();
                if (email.isEmpty() || !Acct.configured(a)) {
                    a.toast("E-postanı yaz (ve Firebase ayarını doldur).");
                    return;
                }
                bg(a, () -> {
                    Acct.sendReset(a, email);
                    return "ok";
                }, (r, err) -> a.toast(err != null ? err : "Şifre sıfırlama bağlantısı e-postana gönderildi. Spam klasörüne de bak."));
            }));
        }
        Ui.add(pg, Ui.btn(a, "Hesapsız devam et (veriler sadece bu telefonda)", Ui.CARD2, v -> {
            Acct.startGuest(a);
            a.recreate();
        }));
        pg.addView(Ui.tv(a, "Hesapsız kullanımda veriler bu telefondaki ortak alanda durur; bulut yedeği ve çift doğrulama olmaz.", 11.5f, Ui.SUB, false));
        config(a, pg);
    }

    static void config(final MainActivity a, LinearLayout pg) {
        LinearLayout c = Ui.card(a);
        c.addView(Ui.tv(a, "⚙ Sunucu ayarı (Firebase)" + (Acct.configured(a) ? "  ✅" : "  ⚠ gerekli"), 15, Color.WHITE, true));
        c.addView(Ui.tv(a, "Hesaplar Google Firebase üzerinde tutulur (ücretsiz). Kendi Firebase projenin Web API anahtarını ve Proje kimliğini bir kez gir. "
                + "Kurulum adımları için bana yazdığın yanıttaki rehbere bak.", 12, Ui.SUB, false));
        final EditText k = Ui.et(a, "Web API anahtarı (AIza… ile başlar)", false);
        k.setText(Acct.apiKey(a));
        final EditText pj = Ui.et(a, "Proje kimliği (Project ID)", false);
        pj.setText(Acct.proj(a));
        Ui.add(c, k);
        Ui.add(c, pj);
        Ui.add(c, Ui.btn(a, "Kaydet", Ui.ACC, v -> {
            Acct.saveConfig(a, k.getText().toString(), pj.getText().toString());
            a.toast(Acct.configured(a) ? "Kaydedildi ✅" : "İki alanı da doldur.");
        }));
        Ui.add(pg, c);
    }

    static void doSignUp(final MainActivity a, final String email, final String pass, final boolean migrate) {
        bg(a, () -> {
            Acct.Sess s = Acct.signUp(a, email, pass);
            try {
                Acct.sendVerify(a, s);
            } catch (Exception e) {
                // doğrulama e-postası gitmese de hesap açıldı
            }
            Acct.startSession(a, s, migrate);
            try {
                Acct.syncAfterLogin(a, s);
            } catch (Exception e) {
                Acct.g(a).edit().putString("sync_err", e.getMessage() == null ? "Bağlantı hatası" : e.getMessage()).commit();
            }
            return s;
        }, (s, err) -> {
            if (err != null) {
                a.toast(err);
                return;
            }
            a.toast("Hesap oluşturuldu. E-postana doğrulama bağlantısı gönderdik.");
            a.recreate();
        });
    }

    static void doSignIn(final MainActivity a, final String email, final String pass) {
        bg(a, () -> {
            Acct.Sess s = Acct.signIn(a, email, pass);
            boolean two = "1".equals(Acct.g(a).getString("twofa_" + s.uid, "0"));
            if (!two) two = "1".equals(Acct.field(Acct.getDoc(a, s.uid, s.id), "twofa"));
            if (two) Acct.sendSignInLink(a, email);
            return new Object[]{s, two};
        }, (r, err) -> {
            if (err != null) {
                a.toast(err);
                return;
            }
            final Acct.Sess s = (Acct.Sess) r[0];
            if ((Boolean) r[1]) {
                second(a, s);
            } else {
                finishLogin(a, s);
            }
        });
    }

    static void finishLogin(final MainActivity a, final Acct.Sess s) {
        bg(a, () -> {
            Acct.startSession(a, s, false);
            try {
                Acct.syncAfterLogin(a, s);
            } catch (Exception e) {
                Acct.g(a).edit().putString("sync_err", e.getMessage() == null ? "Bağlantı hatası" : e.getMessage()).commit();
            }
            return "ok";
        }, (r, err) -> {
            if (err != null) a.toast(err);
            a.recreate();
        });
    }

    /** Çift doğrulama: e-postaya gelen bağlantıyı (ya da içindeki kodu) yapıştır. */
    static void second(final MainActivity a, final Acct.Sess s) {
        a.noNav = true;
        LinearLayout pg = a.pageCol("Çift doğrulama", () -> gate(a, false));
        pg.addView(Ui.tv(a, "Şifren doğru. Güvenlik için " + s.email + " adresine tek kullanımlık bir giriş bağlantısı gönderdik (Spam klasörüne de bak).\n\n"
                + "Gmail'de bağlantıya dokunma: üstüne uzun bas, 'Bağlantı adresini kopyala' de ve aşağıya yapıştır. Bağlantı yerine içindeki oobCode değerini de yapıştırabilirsin.", 13, Ui.TXT, false));
        final EditText code = Ui.et(a, "Bağlantıyı buraya yapıştır", true);
        code.setMinLines(3);
        Ui.add(pg, code);
        Ui.add(pg, Ui.btn(a, "Doğrula ve gir", Ui.ACC, v -> {
            final String c = Acct.extractCode(code.getText().toString());
            if (c.length() < 8) {
                a.toast("Bağlantıyı yapıştır.");
                return;
            }
            bg(a, () -> {
                Acct.Sess s2 = Acct.signInWithLink(a, s.email, c);
                if (!s2.uid.equals(s.uid)) throw new Exception("Bu bağlantı bu hesaba ait değil.");
                return s2;
            }, (s2, err) -> {
                if (err != null) {
                    a.toast(err);
                    return;
                }
                finishLogin(a, s2);
            });
        }));
        Ui.add(pg, Ui.btn(a, "Bağlantıyı yeniden gönder", Ui.CARD2, v -> bg(a, () -> {
            Acct.sendSignInLink(a, s.email);
            return "ok";
        }, (r, err) -> a.toast(err != null ? err : "Yeni bağlantı gönderildi."))));
        Ui.add(pg, Ui.btn(a, "Vazgeç", Ui.CARD2, v -> gate(a, false)));
    }

    // ------------------------------------------------------------ Ayarlar > Hesap

    static String sub(MainActivity a) {
        return Acct.loggedIn(a) ? Acct.email(a) : "Hesapsız kullanım";
    }

    static void settings(final MainActivity a, LinearLayout b) {
        if (!Acct.loggedIn(a)) {
            b.addView(SettingsUi.note(a, "Şu an hesapsız kullanıyorsun: veriler bu telefondaki ortak alanda durur. Hesap açarsan verilerin sana özel olur, "
                    + "buluta yedeklenir ve istersen çift doğrulama açabilirsin."));
            Ui.add(b, Ui.btn(a, "Giriş yap / hesap oluştur", Ui.ACC, v -> {
                Acct.signOut(a);
                a.recreate();
            }));
            return;
        }
        b.addView(Ui.tv(a, "👤 " + Acct.email(a), 15, Color.WHITE, true));
        long ts = 0;
        try {
            ts = Long.parseLong(Store.p(a).getString("cloud_ts", "0"));
        } catch (Exception e) {
            // yok
        }
        String err = Acct.g(a).getString("sync_err", "");
        b.addView(SettingsUi.note(a, !err.isEmpty() ? "⚠ Bulut yedeği: " + err
                : ts > 0 ? "☁ Son bulut yedeği: " + new java.text.SimpleDateFormat("d MMM HH:mm", new java.util.Locale("tr")).format(new java.util.Date(ts))
                        + " (değişiklikler kendiliğinden yedeklenir)" : "☁ Henüz bulut yedeği yok."));
        Ui.add(b, Ui.btn(a, "☁ Şimdi buluta yedekle", Ui.CARD2, v -> bg(a, () -> {
            Acct.pushNow(a);
            return "ok";
        }, (r, e) -> a.toast(e != null ? e : "Yedeklendi ✅"))));

        boolean two = "1".equals(Store.get(a, "twofa", "0"));
        b.addView(SettingsUi.note(a, two ? "🔐 Çift doğrulama AÇIK: her girişte e-postana gelen tek kullanımlık bağlantı da istenir."
                : "🔐 Çift doğrulama kapalı. Açarsan şifreyi bilen biri bile e-postana erişemezse hesaba giremez."));
        Ui.add(b, Ui.btn(a, two ? "Çift doğrulamayı kapat" : "Çift doğrulamayı aç", two ? Ui.CARD2 : Ui.ACC, v -> {
            if (two) disable2fa(a);
            else enable2fa(a);
        }));
        Ui.add(b, Ui.btn(a, "Şifre sıfırlama e-postası gönder", Ui.CARD2, v -> bg(a, () -> {
            Acct.sendReset(a, Acct.email(a));
            return "ok";
        }, (r, e) -> a.toast(e != null ? e : "Bağlantı e-postana gönderildi."))));
        Ui.add(b, Ui.btn(a, "Çıkış yap", Ui.CARD2, v -> bg(a, () -> {
            try {
                Acct.pushNow(a);
            } catch (Exception e) {
                // çıkışı engelleme
            }
            return "ok";
        }, (r, e) -> {
            Acct.signOut(a);
            a.recreate();
        })));
        Ui.add(b, Ui.btn(a, "Hesabı sil", 0xFFB91C1C, v -> deleteAccount(a)));
        config(a, b);
    }

    static void enable2fa(final MainActivity a) {
        if (!Acct.configured(a)) return;
        bg(a, () -> {
            Acct.sendSignInLink(a, Acct.email(a));
            return "ok";
        }, (r, err) -> {
            if (err != null) {
                a.toast(err);
                return;
            }
            final EditText code = Ui.et(a, "Bağlantıyı yapıştır", true);
            new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                    .setTitle("E-postanı doğrula")
                    .setMessage("E-postana bir bağlantı gönderdik. Dokunmadan kopyala (üstüne uzun bas > Bağlantı adresini kopyala) ve yapıştır. Çalışırsa çift doğrulama açılır.")
                    .setView(code)
                    .setPositiveButton("Doğrula", (d, w) -> {
                        final String c = Acct.extractCode(code.getText().toString());
                        bg(a, () -> {
                            Acct.Sess s = Acct.signInWithLink(a, Acct.email(a), c);
                            if (!s.uid.equals(Acct.uid(a))) throw new Exception("Bu bağlantı bu hesaba ait değil.");
                            return "ok";
                        }, (r2, e2) -> {
                            if (e2 != null) {
                                a.toast(e2);
                                return;
                            }
                            Acct.g(a).edit().putString("twofa_" + Acct.uid(a), "1").commit();
                            Store.put(a, "twofa", "1");
                            a.toast("Çift doğrulama açıldı ✅");
                            a.showTab(4);
                        });
                    })
                    .setNegativeButton("Vazgeç", null).show();
        });
    }

    static void disable2fa(final MainActivity a) {
        final EditText pw = pass(a, "Şifren");
        new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle("Çift doğrulamayı kapat")
                .setMessage("Güvenlik için şifreni yaz.")
                .setView(pw)
                .setPositiveButton("Kapat", (d, w) -> {
                    final String p = pw.getText().toString();
                    bg(a, () -> {
                        Acct.signIn(a, Acct.email(a), p);
                        return "ok";
                    }, (r, e) -> {
                        if (e != null) {
                            a.toast(e);
                            return;
                        }
                        Acct.g(a).edit().putString("twofa_" + Acct.uid(a), "0").commit();
                        Store.put(a, "twofa", "0");
                        a.toast("Çift doğrulama kapatıldı.");
                        a.showTab(4);
                    });
                })
                .setNegativeButton("Vazgeç", null).show();
    }

    static void deleteAccount(final MainActivity a) {
        final EditText pw = pass(a, "Şifren");
        new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle("Hesabı sil")
                .setMessage("Hesabın, buluttaki yedeğin ve bu telefondaki bu hesaba ait tüm veriler kalıcı olarak silinir. Geri alınamaz. Onaylamak için şifreni yaz.")
                .setView(pw)
                .setPositiveButton("Sil", (d, w) -> {
                    final String p = pw.getText().toString();
                    final String name = Acct.prefName(a);
                    bg(a, () -> {
                        Acct.Sess s = Acct.signIn(a, Acct.email(a), p);
                        Acct.deleteAccount(a, s);
                        return "ok";
                    }, (r, e) -> {
                        if (e != null) {
                            a.toast(e);
                            return;
                        }
                        Acct.cancelAlarms(a);
                        Store.p(a).edit().clear().commit();
                        Acct.signOut(a);
                        a.toast("Hesap silindi.");
                        a.recreate();
                    });
                })
                .setNegativeButton("Vazgeç", null).show();
    }
}
