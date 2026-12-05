package pe.otosan.yapeaviso;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Escucha las notificaciones de Yape y las envía al POS de Otosan Ichi (vía la función aviso-yape de Supabase). */
public class YapeListener extends NotificationListenerService {
    private static String ultimo = "";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String pkg = sbn.getPackageName();
            if (!Envio.esYape(this, pkg)) return;
            Bundle ex = sbn.getNotification().extras;
            if (ex == null) return;
            CharSequence t = ex.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence x = ex.getCharSequence(Notification.EXTRA_BIG_TEXT);
            if (x == null) x = ex.getCharSequence(Notification.EXTRA_TEXT);
            String titulo = t == null ? "" : t.toString();
            String texto = x == null ? "" : x.toString();
            if (texto.isEmpty() && titulo.isEmpty()) return;
            // solo pagos recibidos (las notificaciones de Yape traen "S/")
            if (!(titulo + " " + texto).contains("S/")) return;
            String clave = sbn.getKey() + "|" + texto;
            if (clave.equals(ultimo)) return;   // Android a veces repite la misma notificación
            ultimo = clave;
            Envio.enviar(this, pkg, titulo, texto);
        } catch (Exception e) {
            Envio.log(this, "Error: " + e.getMessage());
        }
    }
}
