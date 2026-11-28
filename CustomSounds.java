package com.koc.hatirlatici;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Kullanıcının kendi şarkısından bir bölüm kesip bildirim melodisi yapması.
 * Kesilen parça WAV olarak telefonun "Bildirimler" ses klasörüne yazılır (sistem bildirim sesi olarak çalabilsin diye).
 */
public class CustomSounds {
    static final String KEY = "csounds";

    public static List<JSONObject> list(Context c) {
        List<JSONObject> l = new ArrayList<>();
        JSONArray a = Store.arr(c, KEY);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) l.add(a.optJSONObject(i));
        return l;
    }

    public static String uriOf(Context c, String id) {
        for (JSONObject o : list(c)) if (id.equals(o.optString("id"))) return o.optString("uri");
        return null;
    }

    public static void remove(Context c, String id) {
        JSONArray a = Store.arr(c, KEY);
        JSONArray out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            if (id.equals(o.optString("id"))) {
                try {
                    c.getContentResolver().delete(Uri.parse(o.optString("uri")), null, null);
                } catch (Exception e) {
                    // dosya zaten yok olabilir
                }
            } else {
                out.put(o);
            }
        }
        Store.putArr(c, KEY, out);
    }

    // ------------------------------------------------------------ kesme penceresi

    static String displayName(Context c, Uri u) {
        try (Cursor cu = c.getContentResolver().query(u, null, null, null, null)) {
            if (cu != null && cu.moveToFirst()) {
                int i = cu.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) return cu.getString(i);
            }
        } catch (Exception e) {
            // yoksay
        }
        return "şarkı";
    }

    /** Şarkı seç + başlangıç/uzunluk gir + kes. Kaydedilince onSaved(yeniId) çağrılır. */
    public static void showCutter(final MainActivity a, final java.util.function.Consumer<String> onSaved) {
        LinearLayout box = Ui.col(a);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, p);
        box.setBackgroundColor(Ui.BG);
        box.addView(Ui.tv(a, "Telefonundaki bir şarkıdan (mp3, m4a, wav…) bir bölüm kesip uyarı melodisi yap. "
                + "Şarkı kendi telefonunda kalır, sadece kestiğin kısa parça kopyalanır.", 13, Ui.SUB, false));
        final Uri[] src = {null};
        final TextView fileTv = Ui.tv(a, "Henüz şarkı seçilmedi", 14, Ui.WARN, true);
        fileTv.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 6));
        final EditText name = Ui.et(a, "Melodi adı (örn. Favori şarkım)", false);
        final EditText start = Ui.et(a, "Başlangıç saniyesi (örn. 45)", false);
        start.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        start.setText("0");
        final EditText len = Ui.et(a, "Uzunluk saniye (en fazla 30)", false);
        len.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        len.setText("10");
        Ui.add(box, Ui.btn(a, "🎵 Şarkı seç", Ui.ACC, v -> a.pickAudio(u -> {
            src[0] = u;
            String n = displayName(a, u);
            fileTv.setText("Seçilen: " + n);
            fileTv.setTextColor(Ui.OK);
            if (name.getText().toString().trim().isEmpty()) {
                name.setText(n.replaceAll("\\.[A-Za-z0-9]+$", ""));
            }
        })));
        box.addView(fileTv);
        box.addView(Ui.label(a, "ADI"));
        Ui.add(box, name);
        box.addView(Ui.label(a, "ŞARKININ KAÇINCI SANİYESİNDEN BAŞLASIN"));
        Ui.add(box, start);
        box.addView(Ui.label(a, "KAÇ SANİYE SÜRSÜN (en fazla 30)"));
        Ui.add(box, len);
        final TextView msg = Ui.tv(a, "", 13, Ui.SUB, false);
        box.addView(msg);

        final AlertDialog dlg = new AlertDialog.Builder(a, AlertDialog.THEME_DEVICE_DEFAULT_DARK).setView(box).create();
        LinearLayout row = Ui.row(a);
        Ui.addW(row, Ui.btn(a, "Kapat", Ui.CARD2, v -> dlg.dismiss()));
        Ui.addW(row, Ui.btn(a, "✂ Kes ve kaydet", 0xFF047857, v -> {
            if (src[0] == null) {
                msg.setText("Önce bir şarkı seç.");
                return;
            }
            final String nm = name.getText().toString().trim().isEmpty() ? "Melodim" : name.getText().toString().trim();
            long st = 0;
            long ln = 10;
            try {
                st = Long.parseLong(start.getText().toString().trim());
                ln = Long.parseLong(len.getText().toString().trim());
            } catch (Exception e) {
                msg.setText("Saniyeleri sayı olarak yaz.");
                return;
            }
            ln = Math.max(1, Math.min(30, ln));
            msg.setText("Kesiliyor… biraz sürebilir.");
            final long fs = st;
            final long fl = ln;
            new Thread(() -> {
                String err = null;
                String id = null;
                try {
                    id = cut(a, src[0], fs * 1000, fl * 1000, nm);
                } catch (Exception e) {
                    err = e.getMessage() == null ? "Kesilemedi" : e.getMessage();
                }
                final String fid = id;
                final String fe = err;
                a.runOnUiThread(() -> {
                    if (fid != null) {
                        a.toast("Melodi eklendi: " + nm);
                        dlg.dismiss();
                        onSaved.accept(fid);
                    } else {
                        msg.setText("Hata: " + fe + "\nBaşka bir şarkı veya biçim dene.");
                    }
                });
            }).start();
        }));
        Ui.add(box, row);
        dlg.show();
    }

    // ------------------------------------------------------------ kesme (çöz → kes → WAV → MediaStore)

    static String cut(Context c, Uri src, long startMs, long lenMs, String name) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        int sr = 44100;
        int ch = 2;
        try {
            ex.setDataSource(c, src, null);
            int tr = -1;
            MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String m = f.getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("audio/")) {
                    tr = i;
                    fmt = f;
                    break;
                }
            }
            if (tr < 0) throw new Exception("Bu dosyada ses bulunamadı");
            ex.selectTrack(tr);
            ex.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC);
            sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            codec.configure(fmt, null, null, 0);
            codec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inDone = false;
            boolean outDone = false;
            long guard = System.currentTimeMillis();
            while (!outDone) {
                if (System.currentTimeMillis() - guard > 60000) throw new Exception("Zaman aşımı");
                if (!inDone) {
                    int ii = codec.dequeueInputBuffer(10000);
                    if (ii >= 0) {
                        ByteBuffer ib = codec.getInputBuffer(ii);
                        int n = ex.readSampleData(ib, 0);
                        if (n < 0) {
                            codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inDone = true;
                        } else {
                            codec.queueInputBuffer(ii, 0, n, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int oi = codec.dequeueOutputBuffer(info, 10000);
                if (oi >= 0) {
                    ByteBuffer ob = codec.getOutputBuffer(oi);
                    if (ob != null && info.size > 0) {
                        byte[] b = new byte[info.size];
                        ob.position(info.offset);
                        ob.get(b);
                        pcm.write(b);
                    }
                    codec.releaseOutputBuffer(oi, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
                    long need = (long) sr * ch * 2 * lenMs / 1000L;
                    if (pcm.size() >= need) outDone = true;
                } else if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = codec.getOutputFormat();
                    sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                }
            }
        } finally {
            try {
                if (codec != null) {
                    codec.stop();
                    codec.release();
                }
            } catch (Exception e) {
                // yoksay
            }
            ex.release();
        }
        byte[] data = pcm.toByteArray();
        int need = (int) ((long) sr * ch * 2 * lenMs / 1000L);
        need -= need % (ch * 2);
        if (data.length < ch * 2 * sr / 4) throw new Exception("Seçilen yerde ses yok (başlangıç şarkıdan uzun olabilir)");
        if (data.length > need) {
            byte[] d2 = new byte[need];
            System.arraycopy(data, 0, d2, 0, need);
            data = d2;
        }
        // sona yumuşak ses kısma
        int fade = Math.min(data.length / 2, sr * ch * 2 / 5);
        fade -= fade % 2;
        for (int i = 0; i < fade; i += 2) {
            int idx = data.length - fade + i;
            short s = (short) ((data[idx] & 0xff) | (data[idx + 1] << 8));
            s = (short) (s * ((float) (fade - i) / fade));
            data[idx] = (byte) (s & 0xff);
            data[idx + 1] = (byte) ((s >> 8) & 0xff);
        }
        byte[] wav = wav(data, sr, ch);

        String id = UUID.randomUUID().toString().substring(0, 8);
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, "koc_" + id + ".wav");
        v.put(MediaStore.MediaColumns.MIME_TYPE, "audio/x-wav");
        v.put(MediaStore.Audio.Media.TITLE, name);
        v.put(MediaStore.Audio.Media.IS_NOTIFICATION, 1);
        if (Build.VERSION.SDK_INT >= 29) {
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_NOTIFICATIONS);
        } else {
            throw new Exception("Bu özellik Android 10 ve üzerini gerektirir");
        }
        Uri u = c.getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
        if (u == null) throw new Exception("Telefon dosyayı kaydetmedi");
        OutputStream os = c.getContentResolver().openOutputStream(u);
        if (os == null) throw new Exception("Dosya açılamadı");
        os.write(wav);
        os.close();

        JSONArray a = Store.arr(c, KEY);
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("uri", u.toString());
        a.put(o);
        Store.putArr(c, KEY, a);
        return id;
    }

    static byte[] wav(byte[] pcm, int sr, int ch) {
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes());
        b.putInt(36 + pcm.length);
        b.put("WAVEfmt ".getBytes());
        b.putInt(16);
        b.putShort((short) 1);
        b.putShort((short) ch);
        b.putInt(sr);
        b.putInt(sr * ch * 2);
        b.putShort((short) (ch * 2));
        b.putShort((short) 16);
        b.put("data".getBytes());
        b.putInt(pcm.length);
        b.put(pcm);
        return b.array();
    }
}
