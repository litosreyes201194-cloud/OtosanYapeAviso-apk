package pe.otosan.yapeaviso;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Envía el aviso por internet (HTTPS) a la función aviso-yape. Si falla, lo guarda y lo reintenta. */
public class Envio {
    static final String PREF = "otosan";
    static final String PKGS_DEF = "com.bcp.innovacxion.yapeapp,com.bcp.bankyape";

    static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    static boolean esYape(Context c, String pkg) {
        for (String s : p(c).getString("pkgs", PKGS_DEF).split(","))
            if (s.trim().equalsIgnoreCase(pkg)) return true;
        return false;
    }

    /** ID único de este celular (Android ID). La función solo acepta los celulares registrados en YAPE_EQUIPOS. */
    static String equipo(Context c) {
        String id = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
        return id == null ? "" : id;
    }

    static void log(Context c, String msg) {
        String h = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date());
        String prev = p(c).getString("log", "");
        String nuevo = h + "  " + msg + "\n" + prev;
        if (nuevo.length() > 6000) nuevo = nuevo.substring(0, 6000);
        p(c).edit().putString("log", nuevo).apply();
    }

    static void enviar(final Context c, String pkg, String titulo, String texto) {
        try {
            JSONObject o = new JSONObject();
            o.put("paquete", pkg); o.put("titulo", titulo); o.put("texto", texto);
            o.put("dispositivo", Build.MODEL); o.put("equipo", equipo(c)); o.put("ts", System.currentTimeMillis());
            encolar(c, o);
        } catch (Exception e) { log(c, "Error: " + e.getMessage()); }
        vaciarCola(c);
    }

    static synchronized void encolar(Context c, JSONObject o) throws Exception {
        JSONArray a = new JSONArray(p(c).getString("cola", "[]"));
        a.put(o);
        p(c).edit().putString("cola", a.toString()).apply();
    }

    static void vaciarCola(final Context c) {
        new Thread(new Runnable() { public void run() {
            synchronized (Envio.class) {
                try {
                    JSONArray a = new JSONArray(p(c).getString("cola", "[]"));
                    JSONArray quedan = new JSONArray();
                    for (int i = 0; i < a.length(); i++) {
                        JSONObject o = a.getJSONObject(i);
                        int code = post(c, o);
                        if (code >= 200 && code < 300) log(c, "✓ Enviado: " + o.optString("texto"));
                        else if (code == 403) log(c, "⛔ RECHAZADO: este celular no está autorizado (ID " + equipo(c) + "). No se envió: " + o.optString("texto"));
                        else if (code == 401) log(c, "⛔ RECHAZADO: token incorrecto. No se envió: " + o.optString("texto"));
                        else { quedan.put(o); log(c, "✗ HTTP " + code + " (se reintentará): " + o.optString("texto")); }
                    }
                    p(c).edit().putString("cola", quedan.toString()).apply();
                } catch (Exception e) { log(c, "✗ Sin conexión (se reintentará): " + e.getMessage()); }
            }
        }}).start();
    }

    static int post(Context c, JSONObject o) throws Exception {
        String url = p(c).getString("url", "");
        String key = p(c).getString("apikey", "");
        o.put("token", p(c).getString("token", ""));
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(8000); h.setReadTimeout(10000);
        h.setRequestMethod("POST"); h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (!key.isEmpty()) { h.setRequestProperty("apikey", key); h.setRequestProperty("Authorization", "Bearer " + key); }
        OutputStream os = h.getOutputStream(); os.write(o.toString().getBytes("UTF-8")); os.close();
        int code = h.getResponseCode();
        try { InputStream is = code < 400 ? h.getInputStream() : h.getErrorStream(); if (is != null) is.close(); } catch (Exception ignore) {}
        h.disconnect();
        return code;
    }
}
