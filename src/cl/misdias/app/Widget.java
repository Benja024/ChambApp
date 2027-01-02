package cl.misdias.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.os.Bundle;
import android.text.*;
import android.text.style.*;
import android.view.View;
import android.widget.*;
import java.util.Calendar;
import org.json.JSONObject;

/** Widget del mes y base de los demás. Cada clase de abajo es un widget distinto en la lista del celular. */
public class Widget extends AppWidgetProvider {
  public static class Semana extends Widget {}
  public static class Boton extends Widget {}
  public static class Extra extends Widget {}
  public static class Resumen extends Widget {}
  public static class Calendario extends Widget {}
  private static final Class<?>[] TIPOS = {Widget.class, Semana.class, Boton.class, Extra.class, Resumen.class, Calendario.class};

  private static final String P = "cl.misdias.app.", OK = P + "OK", SALIDA = P + "SALIDA", DIA = P + "DIA", MAS = P + "MAS", MENOS = P + "MENOS";
  private static final int OSCURO = 0xff10131a, BLANCO = 0xffffffff, VERDE = 0xff37c871;

  @Override public void onReceive(Context c, Intent i) {
    String a = i.getAction();
    if (a == null || !a.startsWith(P)) { super.onReceive(c, i); return; }
    Calendar ya = Calendar.getInstance();
    String hoy = Datos.fecha(ya);
    // Si el widget mostraba otro día, solo se refresca: nunca anota en un día que no se veía.
    if (!DIA.equals(a) && hoy.equals(i.getStringExtra("dia"))) {
      try {
        synchronized (Archivo.LLAVE) {
          Datos d = new Datos(Archivo.leer(c));
          boolean hecho = OK.equals(a) ? d.confirmar(hoy) : SALIDA.equals(a) ? d.salida(hoy, Datos.hora(ya)) : d.paso(hoy, MAS.equals(a) ? 1 : -1);
          if (hecho) { Archivo.guardar(c, d.o.toString()); Main.recargar(); }
          else if (SALIDA.equals(a)) Toast.makeText(c, d.t(10), Toast.LENGTH_LONG).show();
        }
      } catch (Exception e) { /* datos ilegibles: no se toca el archivo */ }
    }
    refrescar(c);
  }

  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refrescar(c); }
  @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle b) { refrescar(c); }
  @Override public void onDisabled(Context c) { refrescar(c); }

  private static PendingIntent accion(Context c, String a, int n, String dia) {
    return PendingIntent.getBroadcast(c, n, new Intent(c, Widget.class).setAction(a).putExtra("dia", dia), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void refrescar(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    if (m == null) return;
    Vista v = null;
    for (int t = 0; t < TIPOS.length; t++)
      for (int id : m.getAppWidgetIds(new ComponentName(c, TIPOS[t]))) {
        if (v == null) v = new Vista(c);
        m.updateAppWidget(id, v.hacer(t, m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200)));
      }
    AlarmManager al = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent pi = accion(c, DIA, 3, "");
    if (v == null) { al.cancel(pi); return; }
    Calendar n = Calendar.getInstance();
    n.add(Calendar.DAY_OF_MONTH, 1);
    n.set(Calendar.HOUR_OF_DAY, 0); n.set(Calendar.MINUTE, 0); n.set(Calendar.SECOND, 5);
    al.set(AlarmManager.RTC, n.getTimeInMillis(), pi);
  }

  private static final class Vista {
    final Context c;
    final String hoy = Datos.fecha(Calendar.getInstance());
    final int fondo, claro, contra, acento;
    final PendingIntent abrir;
    Datos d;
    RemoteViews v;

    Vista(Context c) {
      this.c = c;
      SharedPreferences p = c.getSharedPreferences("Main", Context.MODE_PRIVATE);
      fondo = p.getInt("barra", 0xff0a5cff);
      claro = p.getBoolean("clara", false) ? OSCURO : BLANCO;
      contra = claro == BLANCO ? OSCURO : BLANCO;
      acento = p.getInt("acento", 0xffffb400);
      abrir = PendingIntent.getActivity(c, 0, new Intent(c, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      try { d = new Datos(Archivo.leer(c)); } catch (Exception e) { d = null; }
    }

    RemoteViews hacer(int tipo, int alto) {
      try {
        if (d != null && d.lista()) {
          switch (tipo) {
            case 1: return semana();
            case 2: return boton();
            case 3: return extra();
            case 4: return resumen();
            case 5: return calendario();
            default: return mes(alto < 116);
          }
        }
      } catch (Exception e) { return aviso("No se pudieron leer los datos"); }
      return aviso(d == null ? "No se pudieron leer los datos" : d.t(8));
    }

    void base(int l) {
      v = new RemoteViews(c.getPackageName(), l);
      v.setInt(R.id.fondo, "setColorFilter", fondo);
      v.setOnClickPendingIntent(R.id.todo, abrir);
    }
    void txt(int id, CharSequence t) { v.setTextViewText(id, t); v.setTextColor(id, claro); }
    void relleno(int ib, int it, CharSequence t) {
      v.setInt(ib, "setColorFilter", claro);
      v.setTextViewText(it, t);
      v.setTextColor(it, contra);
    }

    RemoteViews aviso(String t) { base(R.layout.w_aviso); txt(R.id.estado, t); return v; }

    String estado() throws Exception {
      JSONObject h = d.dia(hoy);
      if (h == null) return d.t(1);
      if (!"t".equals(h.optString("st"))) return d.t(5) + d.t("f".equals(h.optString("st")) ? 6 : 7);
      return h.optString("out").isEmpty() ? d.t(4) + h.optString("in") : d.t(5) + h.optString("in") + " – " + h.optString("out") + " · " + d.plata(Datos.total(h));
    }
    /** 1 falta confirmar, 2 falta la salida, 0 nada pendiente. */
    int falta() { JSONObject h = d.dia(hoy); return h == null ? 1 : "t".equals(h.optString("st")) && h.optString("out").isEmpty() ? 2 : 0; }
    PendingIntent toque(int f) { return f == 1 ? accion(c, OK, 1, hoy) : f == 2 ? accion(c, SALIDA, 2, hoy) : abrir; }

    RemoteViews mes(boolean bajo) throws Exception {
      base(bajo ? R.layout.widget_bajo : R.layout.widget);
      int f = falta();
      String k = d.mesDe(hoy);
      txt(R.id.titulo, d.t(d.tituloMes(k))); txt(R.id.monto, d.plata(d.mes(k))); txt(R.id.estado, estado());
      relleno(R.id.boton_fondo, R.id.boton_texto, f == 0 ? "" : d.t(f == 1 ? (bajo ? 11 : 2) : bajo ? 12 : 3));
      v.setViewVisibility(R.id.boton, f == 0 ? View.GONE : View.VISIBLE);
      v.setOnClickPendingIntent(R.id.boton, toque(f));
      return v;
    }

    RemoteViews boton() throws Exception {
      base(R.layout.w_boton);
      int f = falta();
      txt(R.id.estado, estado());
      relleno(R.id.boton_fondo, R.id.boton_texto, d.t(f == 1 ? 11 : f == 2 ? 3 : 22));
      v.setInt(R.id.boton_fondo, "setImageAlpha", f == 0 ? 50 : 255);
      if (f == 0) v.setTextColor(R.id.boton_texto, claro);
      v.setOnClickPendingIntent(R.id.boton, toque(f));
      return v;
    }

    RemoteViews extra() throws Exception {
      base(R.layout.w_extra);
      JSONObject h = d.dia(hoy);
      boolean t = h != null && "t".equals(h.optString("st"));
      txt(R.id.monto, t ? Datos.hm(Datos.extra(h)) : h == null ? d.t(2) : d.t("f".equals(h.optString("st")) ? 6 : 7));
      txt(R.id.estado, d.t(16));
      v.setViewVisibility(R.id.estado, t ? View.VISIBLE : View.GONE);
      relleno(R.id.menos_fondo, R.id.menos_texto, "−"); relleno(R.id.mas_fondo, R.id.mas_texto, "+");
      v.setViewVisibility(R.id.menos, t ? View.VISIBLE : View.GONE); v.setViewVisibility(R.id.mas, t ? View.VISIBLE : View.GONE);
      v.setOnClickPendingIntent(R.id.menos, accion(c, MENOS, 4, hoy)); v.setOnClickPendingIntent(R.id.mas, accion(c, MAS, 5, hoy));
      v.setOnClickPendingIntent(R.id.centro, h == null ? toque(1) : abrir);
      return v;
    }

    RemoteViews resumen() throws Exception {
      base(R.layout.w_resumen);
      int[] r = {R.id.r0, R.id.r1, R.id.r2, R.id.r3}, n = {R.id.n0, R.id.n1, R.id.n2, R.id.n3};
      double[] m = {Datos.total(d.dia(hoy)), d.semana(d.inicio(hoy)), d.mes(d.mesDe(hoy)), d.anio(d.mesDe(hoy).substring(0, 4))};
      for (int i = 0; i < 4; i++) { txt(r[i], d.t(17 + i)); txt(n[i], d.plata(m[i])); }
      return v;
    }

    RemoteViews semana() throws Exception {
      base(R.layout.w_semana);
      String s = d.inicio(hoy);
      txt(R.id.titulo, d.t(d.pagada(s) ? 15 : d.pendiente(s) ? 23 : 14)); txt(R.id.monto, d.plata(d.semana(s))); txt(R.id.estado, d.corta(s) + " – " + d.corta(Datos.mas(s, 6)));
      v.removeAllViews(R.id.dias);
      for (int i = 0; i < 7; i++) v.addView(R.id.dias, celda(Datos.mas(s, i), true));
      return v;
    }

    RemoteViews calendario() throws Exception {
      base(R.layout.w_mes);
      String m = d.mesDe(hoy), g[] = d.rango(m), s = d.inicio(g[0]);
      txt(R.id.titulo, d.nombreMes(m + "-01")); txt(R.id.monto, d.plata(d.mes(m)));
      int[] f = {R.id.f0, R.id.f1, R.id.f2, R.id.f3, R.id.f4, R.id.f5};
      v.removeAllViews(R.id.letras);
      for (int i = 0; i < 7; i++) {
        RemoteViews l = new RemoteViews(c.getPackageName(), R.layout.w_letra);
        l.setTextViewText(R.id.letra, d.letra(Datos.mas(s, i))); l.setTextColor(R.id.letra, claro);
        v.addView(R.id.letras, l);
      }
      for (int k = 0; k < 6; k++) {
        v.removeAllViews(f[k]);
        boolean hay = Datos.mas(s, k * 7).compareTo(g[1]) <= 0;
        v.setViewVisibility(f[k], hay ? View.VISIBLE : View.GONE);
        for (int i = 0; hay && i < 7; i++) { String x = Datos.mas(s, k * 7 + i); v.addView(f[k], celda(x.compareTo(g[0]) >= 0 && x.compareTo(g[1]) <= 0 ? x : null, false)); }
      }
      return v;
    }

    /** Un día: relleno si se trabajó, verde si se pagó aparte, color destacado si hubo horas extra, tachado si se faltó, con borde si es hoy. */
    RemoteViews celda(String x, boolean letra) throws Exception {
      RemoteViews e = new RemoteViews(c.getPackageName(), letra ? R.layout.w_dia : R.layout.w_celda);
      if (x == null) { e.setViewVisibility(R.id.punto, View.INVISIBLE); return e; }
      JSONObject h = d.dia(x);
      boolean t = h != null && "t".equals(h.optString("st")), ex = Datos.extra(h) > 0;
      SpannableString n = new SpannableString(String.valueOf(Integer.parseInt(x.substring(8))));
      if (h != null && "f".equals(h.optString("st"))) n.setSpan(new StrikethroughSpan(), 0, n.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      int col = t && h.optBoolean("pa") ? VERDE : ex ? acento : claro;
      double luz = .299 * Color.red(col) + .587 * Color.green(col) + .114 * Color.blue(col);
      e.setInt(R.id.celda_fondo, "setColorFilter", col);
      e.setInt(R.id.celda_fondo, "setImageAlpha", t ? 255 : 45);
      e.setTextViewText(R.id.celda_texto, n);
      e.setTextColor(R.id.celda_texto, !t ? claro : luz > 140 ? OSCURO : BLANCO);
      e.setInt(R.id.celda_borde, "setColorFilter", claro);
      e.setViewVisibility(R.id.celda_borde, x.equals(hoy) && !t ? View.VISIBLE : View.GONE);
      if (letra) {
        SpannableString l = new SpannableString(d.letra(x));
        if (x.equals(hoy)) { l.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, 1, 0); l.setSpan(new UnderlineSpan(), 0, 1, 0); }
        e.setTextViewText(R.id.letra, l); e.setTextColor(R.id.letra, claro);
      }
      return e;
    }
  }
}
