package cl.misdias.app;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.webkit.*;
import org.json.*;

/** Pantalla completa de la alarma (assets/alarma.html). El sonido lo pone la notificación. */
public class Alarma extends Activity {
  private static Alarma viva;
  private WebView web;
  private boolean lista;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    viva = this;
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    // Desde Android 8.1 la forma recomendada es esta
    for (String m : new String[] {"setShowWhenLocked", "setTurnScreenOn"}) try { Activity.class.getMethod(m, boolean.class).invoke(this, true); } catch (Exception e) { /* antes de 8.1 */ }
    web = new WebView(this);
    web.setBackgroundColor(Color.BLACK);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setAllowFileAccess(false);
    web.getSettings().setBlockNetworkLoads(true);
    web.getSettings().setTextZoom(100);
    web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    web.addJavascriptInterface(new Puente(), "Alarma");
    setContentView(web);
    web.loadUrl("file:///android_asset/alarma.html");
    // La notificación deja de sonar a los 5 minutos
    new Handler().postDelayed(new Runnable() { @Override public void run() { finish(); } }, 300000);
  }

  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); lista = false; web.reload(); }
  @Override protected void onDestroy() { if (viva == this) viva = null; web.destroy(); super.onDestroy(); }
  @Override public void onBackPressed() { /* se apaga deslizando, para no cerrarla sin querer */ }

  /** La notificación se cerró por otro lado: ya no hace falta la pantalla. */
  static void cerrar(final int n) {
    final Alarma a = viva;
    if (a != null) a.runOnUiThread(new Runnable() { @Override public void run() { if (!a.lista && a.getIntent().getIntExtra("n", 0) == n) a.finish(); } });
  }

  class Puente {
    @JavascriptInterface public String info() {
      Intent i = getIntent();
      SharedPreferences p = getSharedPreferences("Main", MODE_PRIVATE);
      try {
        Datos d;
        try { d = new Datos(Archivo.leer(Alarma.this)); } catch (Exception e) { d = new Datos(""); }
        JSONObject l = d.o.optJSONObject("idioma"), g = d.o.optJSONObject(d.pre + "config");
        return new JSONObject().put("titulo", i.getStringExtra("titulo")).put("texto", i.getStringExtra("texto")).put("boton", i.getStringExtra("boton")).put("posponer", d.t(32)).put("desliza", d.t(40)).put("listo", d.t(41)).put("apagar", d.t(42))
          .put("lang", l == null ? "es" : l.optString("l", "es")).put("hora", Avisos.B_ENTRADA.equals(i.getStringExtra("accion")) && g != null ? g.optString("in") : "").put("h24", android.text.format.DateFormat.is24HourFormat(Alarma.this)).put("color", String.format("#%06x", p.getInt("barra", 0xff0a5cff) & 0xffffff)).toString();
      } catch (JSONException e) { return "{}"; }
    }
    @JavascriptInterface public void accion(final String a) {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          if (lista) return;
          lista = true;
          Intent i = getIntent();
          String m = i.getStringExtra("accion");
          Avisos.accionar(Alarma.this, a.equals("marcar") && m != null && !m.isEmpty() ? m : a.equals("posponer") ? Avisos.B_POSPONER : Avisos.B_CERRAR, i);
          // Al marcar se alcanza a ver la confirmación
          new Handler().postDelayed(new Runnable() { @Override public void run() { finish(); } }, a.equals("marcar") ? 1300 : 250);
        }
      });
    }
  }
}
