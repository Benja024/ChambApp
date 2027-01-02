package cl.misdias.app;

import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import java.util.Calendar;
import org.json.*;

/** Recordatorios: programa los avisos, los muestra y atiende sus botones. Usa los mismos días que los widgets. */
public class Avisos extends BroadcastReceiver {
  private static final String P = "cl.misdias.app.aviso.", ENTRADA = P + "ENTRADA", SALIDA = P + "SALIDA", ENTRADA_A = P + "ENTRADA_A", SALIDA_A = P + "SALIDA_A", PAGO = P + "PAGO", POSPUESTO = P + "POSPUESTO";
  static final String B_CERRAR = P + "B_CERRAR", B_ENTRADA = P + "B_ENTRADA", B_SALIDA = P + "B_SALIDA", B_POSPONER = P + "B_POSPONER", B_PAGADO = P + "B_PAGADO", B_PENDIENTE = P + "B_PENDIENTE";
  // Números de cada aviso: 1 y 2 notificaciones de entrada y salida, 3 y 4 pagos, 5 y 6 alarmas, 9 prueba

  @Override public void onReceive(Context c, Intent i) {
    String a = i.getAction();
    if (a == null) return;
    // Al encender el celular, actualizar la app o cambiar la hora, Android borra las alarmas: se programan de nuevo
    if (!a.startsWith(P)) { programar(c); return; }
    Calendar ya = Calendar.getInstance();
    String hoy = Datos.fecha(ya), dia = i.getStringExtra("dia"), clave = i.getStringExtra("clave");
    try {
      if (a.equals(ENTRADA) || a.equals(SALIDA) || a.equals(ENTRADA_A) || a.equals(SALIDA_A)) { mostrar(c, new Datos(Archivo.leer(c)), a, hoy); programar(c); }
      else if (a.equals(POSPUESTO)) mostrar(c, new Datos(Archivo.leer(c)), i.getStringExtra("tipo"), dia);
      else if (a.equals(PAGO)) { pagos(c, new Datos(Archivo.leer(c)), hoy); programar(c); }
      else if (a.equals(B_CERRAR)) quitar(c, i.getIntExtra("n", 0));
      else if (a.equals(B_POSPONER)) {
        int n = i.getIntExtra("n", 0);
        quitar(c, n);
        if (n != 9) poner(c, ya.getTimeInMillis() + 600000, pi(c, POSPUESTO, 40 + n, dia, null, i.getStringExtra("tipo"), 0), true);
      } else {
        quitar(c, i.getIntExtra("n", 0));
        boolean hecho = false;
        synchronized (Archivo.LLAVE) {
          Datos d = new Datos(Archivo.leer(c));
          if (a.equals(B_ENTRADA)) hecho = d.confirmar(dia);
          // La hora actual solo sirve si el aviso es de hoy
          else if (a.equals(B_SALIDA)) hecho = hoy.equals(dia) && d.salida(dia, Datos.hora(ya));
          else { d.marcarPago(clave, a.equals(B_PAGADO), hoy); hecho = true; }
          if (hecho) Archivo.guardar(c, d.o.toString());
        }
        if (hecho) { programar(c); Widget.refrescar(c); Main.recargar(); }
      }
    } catch (Exception e) { /* datos ilegibles: no se toca el archivo */ }
  }

  // ---- Programar ----

  static void programar(Context c) {
    PendingIntent e = pi(c, ENTRADA, 10, null, null, null, 0), s = pi(c, SALIDA, 11, null, null, null, 0), p = pi(c, PAGO, 12, null, null, null, 0),
      ea = pi(c, ENTRADA_A, 15, null, null, null, 0), sa = pi(c, SALIDA_A, 16, null, null, null, 0);
    AlarmManager al = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    for (PendingIntent x : new PendingIntent[] {e, s, p, ea, sa}) al.cancel(x);
    try {
      Datos d = new Datos(Archivo.leer(c));
      JSONObject v = d.avisos();
      Calendar ya = Calendar.getInstance();
      // Si se anotó desde la app o un widget, el aviso que esté a la vista (o sonando) ya no hace falta
      String hoy = Datos.fecha(ya);
      if (!d.faltaEntrada(hoy)) { quitar(c, 1); quitar(c, 5); }
      if (!d.faltaSalida(d.diaSalida(hoy))) { quitar(c, 2); quitar(c, 6); }
      JSONArray dias = v.optJSONArray("d");
      if (v.optBoolean("en")) poner(c, Datos.proxima(ya, v.optString("enh"), dias), e, false);
      if (v.optBoolean("sn")) poner(c, Datos.proxima(ya, v.optString("snh"), dias), s, false);
      if (v.optBoolean("ea")) poner(c, Datos.proxima(ya, v.optString("eah"), dias), ea, true);
      if (v.optBoolean("sa")) poner(c, Datos.proxima(ya, v.optString("sah"), dias), sa, true);
      if (v.optBoolean("ps") || v.optBoolean("pm")) poner(c, Datos.proxima(ya, v.optString("ph"), null), p, false);
    } catch (Exception x) { /* sin datos no hay nada que programar */ }
  }

  private static void poner(Context c, long t, PendingIntent pi, boolean alarma) {
    if (t == 0) return;
    AlarmManager al = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    try {
      if (alarma) al.setAlarmClock(new AlarmManager.AlarmClockInfo(t, abrir(c)), pi);
      else al.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
    } catch (SecurityException x) { al.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi); }
  }

  private static PendingIntent abrir(Context c) {
    return PendingIntent.getActivity(c, 0, new Intent(c, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  private static PendingIntent pi(Context c, String a, int cod, String dia, String clave, String tipo, int n) {
    Intent i = new Intent(c, Avisos.class).setAction(a).putExtra("dia", dia).putExtra("clave", clave).putExtra("tipo", tipo).putExtra("n", n);
    return PendingIntent.getBroadcast(c, cod, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  // ---- Mostrar ----

  private static void mostrar(Context c, Datos d, String tipo, String dia) throws JSONException {
    boolean ent = ENTRADA.equals(tipo) || ENTRADA_A.equals(tipo), alarma = ENTRADA_A.equals(tipo) || SALIDA_A.equals(tipo);
    if (!d.avisos().optBoolean((ent ? "e" : "s") + (alarma ? "a" : "n"))) return;
    String f = ent ? dia : d.diaSalida(dia);
    // Si ya lo anotaste, no molesta
    if (ent ? !d.faltaEntrada(f) : !d.faltaSalida(f)) return;
    boolean nada = d.dia(f) == null;
    int n = (ent ? 1 : 2) + (alarma ? 4 : 0);
    Notification.Builder b = armar(c, d, alarma, d.t(ent ? 26 : 28), d.t(ent ? 27 : nada ? 30 : 29));
    if (nada) b.addAction(0, d.t(31), pi(c, B_ENTRADA, 20 + n, f, null, null, n));
    else if (f.equals(dia)) b.addAction(0, d.t(3), pi(c, B_SALIDA, 20 + n, f, null, null, n));
    b.addAction(0, d.t(32), pi(c, B_POSPONER, 30 + n, dia, null, tipo, n));
    if (alarma) pantalla(c, b, new Intent(c, Alarma.class).putExtra("n", n).putExtra("tipo", tipo).putExtra("dia", dia).putExtra("f", f)
      .putExtra("accion", nada ? B_ENTRADA : f.equals(dia) ? B_SALIDA : "").putExtra("titulo", d.t(ent ? 26 : 28)).putExtra("texto", d.t(ent ? 27 : nada ? 30 : 29)).putExtra("boton", nada ? d.t(31) : f.equals(dia) ? d.t(3) : ""), n);
    lanzar(c, n, b, alarma);
  }

  private static void pagos(Context c, Datos d, String hoy) throws JSONException {
    JSONObject v = d.avisos();
    if (!d.lista()) return;
    if (v.optBoolean("ps") && Datos.sem(hoy) == v.optInt("pd", 6)) pago(c, d, d.semanaPorMarcar(hoy), 3, 33);
    if (v.optBoolean("pm") && hoy.equals(d.rango(d.mesDe(hoy))[0])) pago(c, d, d.mesPorMarcar(hoy), 4, 34);
  }
  private static void pago(Context c, Datos d, String k, int n, int titulo) throws JSONException {
    if (k == null) return;
    Notification.Builder b = armar(c, d, false, d.t(titulo), d.nombrePago(k) + " · " + d.plata(d.totalPago(k)));
    b.addAction(0, d.t(35), pi(c, B_PAGADO, 20 + n, null, k, null, n));
    b.addAction(0, d.t(36), pi(c, B_PENDIENTE, 30 + n, null, k, null, n));
    lanzar(c, n, b, false);
  }

  /** La alarma se abre sobre la pantalla de bloqueo. Con el celular en uso, Android la muestra como ventana arriba. */
  private static void pantalla(Context c, Notification.Builder b, Intent i, int n) {
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent p = PendingIntent.getActivity(c, 50 + n, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    b.setFullScreenIntent(p, true).setContentIntent(p).setAutoCancel(false).setOngoing(true).setDeleteIntent(pi(c, B_CERRAR, 60 + n, null, null, null, n));
  }

  static void probar(Context c, boolean alarma) {
    try {
      Datos d = new Datos(Archivo.leer(c));
      Notification.Builder b = armar(c, d, alarma, "Jornal", d.t(39));
      if (alarma) {
        Intent i = new Intent(c, Alarma.class).putExtra("n", 9).putExtra("titulo", d.t(26)).putExtra("texto", d.t(39)).putExtra("accion", B_CERRAR).putExtra("boton", d.t(31));
        pantalla(c, b, i, 9);
        b.addAction(0, d.t(42), pi(c, B_CERRAR, 69, null, null, null, 9));
        c.startActivity(i);
      }
      lanzar(c, 9, b, alarma);
    } catch (Exception e) { /* nada */ }
  }

  private static void quitar(Context c, int n) { ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(n); Alarma.cerrar(n); }

  /** Desde la pantalla de la alarma: hace lo mismo que los botones de la notificación. */
  static void accionar(Context c, String a, Intent de) {
    c.sendBroadcast(new Intent(c, Avisos.class).setAction(a).putExtra("n", de.getIntExtra("n", 0)).putExtra("tipo", de.getStringExtra("tipo")).putExtra("dia", de.getStringExtra(a.equals(B_POSPONER) ? "dia" : "f")));
  }

  static boolean pantallaCompleta(Context c) {
    try { return (Boolean) NotificationManager.class.getMethod("canUseFullScreenIntent").invoke(c.getSystemService(Context.NOTIFICATION_SERVICE)); } catch (Exception e) { return true; }
  }

  private static Notification.Builder armar(Context c, Datos d, boolean alarma, String titulo, String texto) {
    String canal = alarma ? "alarmas" : "recordatorios";
    canal(c, canal, d.t(alarma ? 38 : 37), alarma);
    Notification.Builder b;
    // Los canales existen desde Android 8 y este proyecto se compila con una versión anterior: por eso van por reflexión
    try { b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(c, canal); } catch (Exception e) { b = new Notification.Builder(c); }
    b.setSmallIcon(R.drawable.ic_aviso).setColor(0xff0a5cff).setContentTitle(titulo).setContentText(texto).setContentIntent(abrir(c)).setAutoCancel(true)
      .setCategory(alarma ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_PUBLIC);
    if (alarma) try { Notification.Builder.class.getMethod("setTimeoutAfter", long.class).invoke(b, 300000L); } catch (Exception e) { /* sin límite */ }
    return b;
  }

  private static void lanzar(Context c, int n, Notification.Builder b, boolean alarma) {
    Notification x = b.build();
    // La alarma suena sin parar hasta que la atiendes, o por 5 minutos
    if (alarma) x.flags |= Notification.FLAG_INSISTENT;
    ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(n, x);
  }

  private static void canal(Context c, String id, String nombre, boolean alarma) {
    try {
      Class<?> k = Class.forName("android.app.NotificationChannel");
      Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(id, nombre, 4);
      if (alarma) {
        Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        k.getMethod("setSound", Uri.class, AudioAttributes.class).invoke(ch, u, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        k.getMethod("setVibrationPattern", long[].class).invoke(ch, new long[] {0, 700, 500, 700, 500});
      }
      k.getMethod("enableVibration", boolean.class).invoke(ch, true);
      NotificationManager.class.getMethod("createNotificationChannel", k).invoke(c.getSystemService(Context.NOTIFICATION_SERVICE), ch);
    } catch (Exception e) { /* se usa el canal por defecto */ }
  }

  static boolean permitidos(Context c) {
    try { return (Boolean) NotificationManager.class.getMethod("areNotificationsEnabled").invoke(c.getSystemService(Context.NOTIFICATION_SERVICE)); } catch (Exception e) { return true; }
  }
}
