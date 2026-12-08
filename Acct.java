package com.koc.hatirlatici;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;

/**
 * Hesap sistemi: Firebase Authentication (REST) + Firestore. Her hesabın verisi telefonda ayrı bir
 * SharedPreferences dosyasında ("koc_<uid>") durur, buluta da yalnızca kendi belgesine (users/<uid>) yedeklenir.
 * Hesapsız ("misafir") kullanım eski "koc" dosyasını kullanır.
 */
public class Acct {
    static class Sess {
        String uid = "", email = "", id = "", refresh = "";
        long exp;
    }

    static class HttpEx extends Exception {
        final int code;

        HttpEx(int code, String m) {
            super(m);
            this.code = code;
        }
    }

    private static String cached;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Runnable pending;

    static SharedPreferences g(Context c) {
        return c.getApplicationContext().getSharedPreferences("acct", Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------ durum

    static String prefName(Context c) {
        if (cached == null) {
            SharedPreferences s = g(c);
            String uid = s.getString("uid", "");
            cached = "acct".equals(s.getString("mode", "")) && !uid.isEmpty() ? "koc_" + uid.replaceAll("[^A-Za-z0-9]", "") : "koc";
        }
        return cached;
    }

    static void invalidate() {
        cached = null;
    }

    /** Uygulama açılışında giriş / hesap oluştur ekranı gösterilmeli mi? */
    static boolean gateNeeded(Context c) {
        return !g(c).getBoolean("passed", false);
    }

    static boolean loggedIn(Context c) {
        return "acct".equals(g(c).getString("mode", "")) && !g(c).getString("uid", "").isEmpty();
    }

    static String email(Context c) {
        return g(c).getString("email", "");
    }

    static String uid(Context c) {
        return g(c).getString("uid", "");
    }

    static String apiKey(Context c) {
        return g(c).getString("fb_key", "").trim();
    }

    static String proj(Context c) {
        return g(c).getString("fb_proj", "").trim();
    }

    static boolean configured(Context c) {
        return !apiKey(c).isEmpty() && !proj(c).isEmpty();
    }

    static void saveConfig(Context c, String key, String proj) {
        g(c).edit().putString("fb_key", key.trim()).putString("fb_proj", proj.trim()).commit();
    }

    // ------------------------------------------------------------ HTTP

    static String http(String method, String url, String body, String ctype, String bearer) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        boolean override = "PATCH".equals(method) || "DELETE".equals(method);
        h.setRequestMethod(override || body != null ? "POST" : "GET");
        if (override) h.setRequestProperty("X-HTTP-Method-Override", method);
        h.setConnectTimeout(20000);
        h.setReadTimeout(40000);
        if (bearer != null) h.setRequestProperty("Authorization", "Bearer " + bearer);
        if (body != null || override) {
            h.setRequestProperty("Content-Type", ctype == null ? "application/json" : ctype);
            h.setDoOutput(true);
            OutputStream os = h.getOutputStream();
            os.write((body == null ? "" : body).getBytes("UTF-8"));
            os.close();
        }
        int code = h.getResponseCode();
        InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
        String text = "";
        if (in != null) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            text = bo.toString("UTF-8");
        }
        if (code >= 400) throw new HttpEx(code, friendly(code, text));
        return text;
    }

    static String friendly(int code, String text) {
        String m = text;
        try {
            m = new JSONObject(text).getJSONObject("error").getString("message");
        } catch (Exception e) {
            // ham metin
        }
        String u = m.toUpperCase();
        if (u.contains("EMAIL_EXISTS")) return "Bu e-posta ile zaten bir hesap var. Giriş yapmayı dene.";
        if (u.contains("INVALID_LOGIN_CREDENTIALS") || u.contains("INVALID_PASSWORD") || u.contains("EMAIL_NOT_FOUND"))
            return "E-posta veya şifre hatalı.";
        if (u.contains("WEAK_PASSWORD")) return "Şifre çok kısa: en az 6 karakter olmalı.";
        if (u.contains("INVALID_EMAIL")) return "E-posta adresi geçersiz.";
        if (u.contains("TOO_MANY_ATTEMPTS")) return "Çok fazla deneme yapıldı, biraz bekleyip tekrar dene.";
        if (u.contains("OPERATION_NOT_ALLOWED"))
            return "Firebase'de bu giriş yöntemi kapalı. Firebase > Authentication > Sign-in method bölümünden E-posta/Şifre'yi (ve çift doğrulama için 'E-posta bağlantısı'nı) aç.";
        if (u.contains("INVALID_OOB_CODE") || u.contains("EXPIRED_OOB_CODE")) return "Bağlantı geçersiz ya da süresi dolmuş. Yeni bir tane iste.";
        if (u.contains("API KEY NOT VALID") || u.contains("API_KEY_INVALID")) return "Firebase API anahtarı geçersiz.";
        if (u.contains("USER_DISABLED")) return "Bu hesap devre dışı bırakılmış.";
        if (u.contains("CREDENTIAL_TOO_OLD") || u.contains("TOKEN_EXPIRED") || u.contains("INVALID_ID_TOKEN"))
            return "Oturum süresi doldu, çıkış yapıp tekrar giriş yap.";
        if (code == 403 || u.contains("PERMISSION_DENIED"))
            return "Firebase izin vermedi. Firestore kurallarını kurulum rehberindeki gibi ayarla.";
        return "Hata " + code + ": " + m;
    }

    static String idt(Context c, String path) {
        return "https://identitytoolkit.googleapis.com/v1/" + path + "?key=" + apiKey(c);
    }

    static Sess sessFrom(JSONObject o, String email) {
        Sess s = new Sess();
        s.uid = o.optString("localId", o.optString("user_id"));
        s.email = o.optString("email", email);
        s.id = o.optString("idToken", o.optString("id_token"));
        s.refresh = o.optString("refreshToken", o.optString("refresh_token"));
        long sec = 3600;
        try {
            sec = Long.parseLong(o.optString("expiresIn", o.optString("expires_in", "3600")));
        } catch (Exception e) {
            // varsayılan
        }
        s.exp = System.currentTimeMillis() + sec * 1000L;
        return s;
    }

    // ------------------------------------------------------------ Firebase Auth

    static Sess signUp(Context c, String email, String pw) throws Exception {
        JSONObject b = new JSONObject().put("email", email).put("password", pw).put("returnSecureToken", true);
        return sessFrom(new JSONObject(http("POST", idt(c, "accounts:signUp"), b.toString(), null, null)), email);
    }

    static Sess signIn(Context c, String email, String pw) throws Exception {
        JSONObject b = new JSONObject().put("email", email).put("password", pw).put("returnSecureToken", true);
        return sessFrom(new JSONObject(http("POST", idt(c, "accounts:signInWithPassword"), b.toString(), null, null)), email);
    }

    static void sendVerify(Context c, Sess s) throws Exception {
        JSONObject b = new JSONObject().put("requestType", "VERIFY_EMAIL").put("idToken", s.id);
        http("POST", idt(c, "accounts:sendOobCode"), b.toString(), null, null);
    }

    static void sendReset(Context c, String email) throws Exception {
        JSONObject b = new JSONObject().put("requestType", "PASSWORD_RESET").put("email", email);
        http("POST", idt(c, "accounts:sendOobCode"), b.toString(), null, null);
    }

    /** İkinci adım: e-postaya tek kullanımlık giriş bağlantısı gönderir. */
    static void sendSignInLink(Context c, String email) throws Exception {
        JSONObject b = new JSONObject().put("requestType", "EMAIL_SIGNIN").put("email", email)
                .put("continueUrl", "https://" + proj(c) + ".firebaseapp.com").put("canHandleCodeInApp", true);
        http("POST", idt(c, "accounts:sendOobCode"), b.toString(), null, null);
    }

    /** Yapıştırılan bağlantıdan (veya tek başına kodtan) oobCode çıkarır. */
    static String extractCode(String in) {
        String s = in == null ? "" : in.trim();
        int i = s.indexOf("oobCode=");
        if (i >= 0) {
            s = s.substring(i + 8);
            int e = s.indexOf('&');
            if (e >= 0) s = s.substring(0, e);
        }
        try {
            s = URLDecoder.decode(s, "UTF-8");
        } catch (Exception e) {
            // olduğu gibi
        }
        return s.trim();
    }

    static Sess signInWithLink(Context c, String email, String code) throws Exception {
        JSONObject b = new JSONObject().put("email", email).put("oobCode", code);
        return sessFrom(new JSONObject(http("POST", idt(c, "accounts:signInWithEmailLink"), b.toString(), null, null)), email);
    }

    static void deleteAccount(Context c, Sess s) throws Exception {
        try {
            http("DELETE", docUrl(c, s.uid), null, null, s.id);
        } catch (Exception e) {
            // belge yoksa devam
        }
        http("POST", idt(c, "accounts:delete"), new JSONObject().put("idToken", s.id).toString(), null, null);
    }

    /** Kayıtlı oturumun geçerli jetonu (arka plan iş parçacığında çağır). */
    static synchronized String token(Context c) throws Exception {
        SharedPreferences s = g(c);
        long exp = s.getLong("exp", 0);
        if (System.currentTimeMillis() < exp - 120000L && !s.getString("id", "").isEmpty()) return s.getString("id", "");
        String body = "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(s.getString("refresh", ""), "UTF-8");
        String r = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + apiKey(c), body, "application/x-www-form-urlencoded", null);
        Sess n = sessFrom(new JSONObject(r), email(c));
        s.edit().putString("id", n.id).putString("refresh", n.refresh.isEmpty() ? s.getString("refresh", "") : n.refresh).putLong("exp", n.exp).commit();
        return n.id;
    }

    // ------------------------------------------------------------ Firestore

    static String docUrl(Context c, String uid) {
        return "https://firestore.googleapis.com/v1/projects/" + proj(c) + "/databases/(default)/documents/users/" + uid;
    }

    /** Hesabın bulut belgesi; yoksa null. */
    static JSONObject getDoc(Context c, String uid, String idToken) throws Exception {
        try {
            return new JSONObject(http("GET", docUrl(c, uid), null, null, idToken)).optJSONObject("fields");
        } catch (HttpEx e) {
            if (e.code == 404) return null;
            throw e;
        }
    }

    static String field(JSONObject f, String k) {
        if (f == null) return "";
        JSONObject o = f.optJSONObject(k);
        return o == null ? "" : o.optString("stringValue");
    }

    static void putDoc(Context c, String uid, String idToken, String data, String ts, String twofa) throws Exception {
        JSONObject f = new JSONObject();
        f.put("data", new JSONObject().put("stringValue", data));
        f.put("ts", new JSONObject().put("stringValue", ts));
        f.put("twofa", new JSONObject().put("stringValue", twofa));
        String url = docUrl(c, uid) + "?updateMask.fieldPaths=data&updateMask.fieldPaths=ts&updateMask.fieldPaths=twofa";
        http("PATCH", url, new JSONObject().put("fields", f).toString(), null, idToken);
    }

    /** Şimdi buluta yedekle (arka plan iş parçacığında). */
    static void pushNow(Context c) throws Exception {
        if (!loggedIn(c) || !configured(c)) return;
        String data = Backup.export(c);
        if (data.length() > 950000) {
            g(c).edit().putString("sync_err", "Veri 1 MB sınırını aştı, buluta yazılamıyor.").commit();
            return;
        }
        String ts = String.valueOf(System.currentTimeMillis());
        putDoc(c, uid(c), token(c), data, ts, Store.get(c, "twofa", "0"));
        Store.p(c).edit().putString("cloud_ts", ts).commit();
        g(c).edit().remove("sync_err").commit();
    }

    /** Her değişiklikten birkaç saniye sonra tek seferde buluta yazar. */
    static void pushSoon(final Context c0) {
        final Context c = c0.getApplicationContext();
        if (!loggedIn(c) || !configured(c)) return;
        if (pending != null) H.removeCallbacks(pending);
        pending = () -> new Thread(() -> {
            try {
                pushNow(c);
            } catch (Exception e) {
                g(c).edit().putString("sync_err", e.getMessage() == null ? "Bağlantı hatası" : e.getMessage()).commit();
            }
        }).start();
        H.postDelayed(pending, 5000);
    }

    /** Girişten sonra: bulutta daha yeni veri varsa telefona al, yoksa mevcut veriyi yükle. */
    static void syncAfterLogin(Context c, Sess s) throws Exception {
        JSONObject f = getDoc(c, s.uid, s.id);
        SharedPreferences local = Store.p(c);
        String data = field(f, "data");
        long cts = 0, lts = 0;
        try {
            cts = Long.parseLong(field(f, "ts"));
        } catch (Exception e) {
            // yok
        }
        try {
            lts = Long.parseLong(local.getString("cloud_ts", "0"));
        } catch (Exception e) {
            // yok
        }
        boolean empty = "[]".equals(local.getString("tasks", "[]")) && local.getAll().size() < 3;
        if (!data.isEmpty() && (empty || cts > lts)) {
            Backup.restore(c, data);
            local.edit().putString("cloud_ts", String.valueOf(cts)).commit();
            if ("1".equals(field(f, "twofa"))) local.edit().putString("twofa", "1").commit();
        } else {
            pushNow(c);
        }
    }

    // ------------------------------------------------------------ oturum değiştirme

    /** Eski hesabın alarmlarını iptal eder (başka hesabın görevleri çalmasın). */
    static void cancelAlarms(Context c) {
        try {
            List<Task> ts = Store.tasks(c);
            for (Task t : ts) Scheduler.cancel(c, t);
            Focus.cancel(c);
        } catch (Exception e) {
            // yoksay
        }
    }

    static void startSession(Context c, Sess s, boolean copyGuest) {
        cancelAlarms(c);
        SharedPreferences gp = g(c);
        gp.edit().putString("mode", "acct").putString("uid", s.uid).putString("email", s.email).putString("id", s.id)
                .putString("refresh", s.refresh).putLong("exp", s.exp).putBoolean("passed", true).commit();
        invalidate();
        if (copyGuest) {
            SharedPreferences acc = Store.p(c);
            if (acc.getAll().isEmpty()) {
                SharedPreferences guest = c.getApplicationContext().getSharedPreferences("koc", Context.MODE_PRIVATE);
                SharedPreferences.Editor ed = acc.edit();
                for (Map.Entry<String, ?> e : guest.getAll().entrySet()) {
                    if (e.getValue() instanceof String) ed.putString(e.getKey(), (String) e.getValue());
                }
                ed.remove("backup_uri").remove("backup_time").remove("cloud_ts");
                ed.commit();
            }
        }
    }

    static void startGuest(Context c) {
        cancelAlarms(c);
        g(c).edit().putString("mode", "guest").putString("uid", "").putString("email", "").putString("id", "")
                .putString("refresh", "").putBoolean("passed", true).commit();
        invalidate();
    }

    /** Çıkış: oturum silinir, giriş ekranı yeniden gelir. */
    static void signOut(Context c) {
        cancelAlarms(c);
        g(c).edit().putString("mode", "").putString("uid", "").putString("email", "").putString("id", "")
                .putString("refresh", "").putLong("exp", 0).putBoolean("passed", false).commit();
        invalidate();
    }
}
