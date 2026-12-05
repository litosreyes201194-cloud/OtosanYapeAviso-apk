package pe.otosan.yapeaviso;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Pantalla de configuración: URL de la función, claves, permiso de notificaciones y registro. */
public class MainActivity extends Activity {
    EditText url, apikey, token, pkgs; TextView estado, log;
    Handler h = new Handler();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(36, 36, 36, 36);
        sv.addView(l);
        TextView t = new TextView(this); t.setText("OTOSAN ICHI · Aviso de Yape"); t.setTextSize(22); t.setTextColor(Color.rgb(116, 34, 132)); l.addView(t);
        estado = new TextView(this); estado.setTextSize(16); estado.setPadding(0, 16, 0, 16); l.addView(estado);
        TextView idt = new TextView(this); idt.setText("ID de este celular (regístralo en YAPE_EQUIPOS):\n" + Envio.equipo(this));
        idt.setTextSize(17); idt.setTextColor(Color.BLACK); idt.setTextIsSelectable(true); idt.setPadding(0, 0, 0, 12); l.addView(idt);
        url = campo(l, "URL de la función (Supabase)", "url", "https://robaqcezjbshqszxxqws.supabase.co/functions/v1/aviso-yape");
        apikey = campo(l, "Clave pública de Supabase (sb_publishable_…)", "apikey", "");
        token = campo(l, "Token secreto (el mismo que YAPE_TOKEN)", "token", "");
        pkgs = campo(l, "Paquetes de Yape a escuchar", "pkgs", Envio.PKGS_DEF);
        boton(l, "1) GUARDAR", new View.OnClickListener() { public void onClick(View v) { guardar(); } });
        boton(l, "2) DAR PERMISO DE NOTIFICACIONES", new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } });
        boton(l, "3) NO CERRAR POR BATERÍA", new View.OnClickListener() { public void onClick(View v) {
            try { if (Build.VERSION.SDK_INT >= 23) startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); } } });
        boton(l, "4) ENVIAR PRUEBA (S/ 0.10)", new View.OnClickListener() { public void onClick(View v) {
            guardar(); Envio.enviar(MainActivity.this, "prueba", "Yape", "PRUEBA Otosan te envió un pago por S/ 0.10");
            Toast.makeText(MainActivity.this, "Enviando prueba…", Toast.LENGTH_SHORT).show(); } });
        TextView lt = new TextView(this); lt.setText("\nRegistro:"); l.addView(lt);
        log = new TextView(this); log.setTextSize(12); log.setTextIsSelectable(true); l.addView(log);
        setContentView(sv);
        refrescar();
    }

    EditText campo(LinearLayout l, String et, String k, String def) {
        TextView tv = new TextView(this); tv.setText(et); tv.setPadding(0, 18, 0, 4); l.addView(tv);
        EditText e = new EditText(this); e.setText(Envio.p(this).getString(k, def));
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); l.addView(e); return e;
    }
    void boton(LinearLayout l, String txt, View.OnClickListener f) { Button b = new Button(this); b.setText(txt); b.setOnClickListener(f); l.addView(b); }
    void guardar() {
        Envio.p(this).edit().putString("url", url.getText().toString().trim()).putString("apikey", apikey.getText().toString().trim())
            .putString("token", token.getText().toString().trim()).putString("pkgs", pkgs.getText().toString().trim()).apply();
        Toast.makeText(this, "Guardado", Toast.LENGTH_SHORT).show(); refrescar();
    }
    boolean permiso() {
        String s = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(new ComponentName(this, YapeListener.class).flattenToString());
    }
    void refrescar() {
        boolean ok = permiso();
        estado.setText(ok ? "🟢 ACTIVO: escuchando notificaciones de Yape" : "🔴 FALTA PERMISO: pulsa el botón 2 y activa \"Otosan Yape Aviso\"");
        estado.setTextColor(ok ? Color.rgb(22, 163, 74) : Color.rgb(220, 38, 38));
        log.setText(Envio.p(this).getString("log", "(sin registros todavía)"));
        h.removeCallbacksAndMessages(null);
        h.postDelayed(new Runnable() { public void run() { refrescar(); } }, 3000);
    }
    @Override protected void onResume() { super.onResume(); Envio.vaciarCola(this); refrescar(); }
    @Override protected void onPause() { super.onPause(); h.removeCallbacksAndMessages(null); }
}
