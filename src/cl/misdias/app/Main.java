package cl.misdias.app;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import java.io.*;
import java.util.*;
import org.json.*;

public class Main extends Activity {
  private static final int GUARDAR = 1, ABRIR = 2, FOTOS = 3, TONO = 4, TONO_ALARMA = 5, CUENTA = 6;
  private WebView web;
  /** La pantalla abierta, para avisarle cuando un widget o recordatorio cambia los datos. */
  private static Main viva;
  private String pendiente;
  private ValueCallback<Uri[]> elegidas;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    viva = this;
    Avisos.programar(this);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setAllowFileAccess(false);
    web.getSettings().setTextZoom(100);
    // La página vive en el celular y nunca carga nada de internet; solo Nube.java se conecta
    web.getSettings().setBlockNetworkLoads(true);
    web.setBackgroundColor(0);
    SharedPreferences p = getSharedPreferences("Main", MODE_PRIVATE);
    if (p.contains("barra")) pintar(p.getInt("barra", 0), p.getInt("fondo", 0), p.getBoolean("clara", false));
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return true; }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (elegidas != null) elegidas.onReceiveValue(null);
        elegidas = cb;
        try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), FOTOS); }
        catch (ActivityNotFoundException e) { entregar(null); js("aviso", "Tu celular no tiene una app de archivos"); }
        return true;
      }
    });
    web.addJavascriptInterface(new Disco(), "Disco");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("!!(window.atras&&atras())", new ValueCallback<String>() {
      @Override public void onReceiveValue(String v) { if (!"true".equals(v)) finish(); }
    });
  }

  // El widget pudo anotar algo mientras la app estaba en segundo plano
  @Override protected void onResume() { super.onResume(); web.evaluateJavascript("window.recargar&&recargar()", null); reloj.removeCallbacks(mirar); mirar.run(); }
  @Override protected void onPause() { super.onPause(); reloj.removeCallbacks(mirar); }

  // Con la app abierta se revisa la cuenta cada minuto, por si otro celular anotó algo
  private final android.os.Handler reloj = new android.os.Handler();
  private final Runnable mirar = new Runnable() {
    @Override public void run() {
      if (!Nube.cuenta(Main.this).isEmpty()) Nube.sincronizar(Main.this, null, null);
      reloj.postDelayed(this, 60000);
    }
  };

  @Override protected void onDestroy() { if (viva == this) viva = null; web.destroy(); super.onDestroy(); }

  private void pintar(int barra, int fondo, boolean clara) {
    getWindow().setStatusBarColor(barra);
    getWindow().getDecorView().setBackgroundColor(fondo);
    web.setSystemUiVisibility(clara ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);
  }

  static void recargar() {
    final Main m = viva;
    if (m != null) m.runOnUiThread(new Runnable() { @Override public void run() { if (!m.isDestroyed()) m.web.evaluateJavascript("window.recargar&&recargar()", null); } });
  }

  @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { js("permisoAvisos", Avisos.permitidos(this) ? "si" : "no"); }

  private void js(String f, String t) { web.evaluateJavascript(f + "(" + JSONObject.quote(t) + ")", null); }

  @Override protected void onActivityResult(final int q, int r, Intent i) {
    if (q == FOTOS) { entregar(r == RESULT_OK ? i : null); return; }
    if (q == CUENTA) {
      String n = r == RESULT_OK && i != null ? i.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME) : null;
      if (n != null) Nube.entrar(this, n);
      nube();
      return;
    }
    if (q == TONO || q == TONO_ALARMA) {
      if (r != RESULT_OK || i == null) return;
      Uri t = i.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
      String v = t == null ? "no" : t.equals(Avisos.porDefecto(q == TONO_ALARMA)) ? "" : t.toString();
      if (Avisos.sirve(this, v)) Avisos.cambiar(this, q == TONO_ALARMA, "tono", v);
      else js("aviso", "Ese tono no se puede usar. Elige otro.");
      web.evaluateJavascript("window.tonos&&tonos()", null);
      return;
    }
    if (r != RESULT_OK || i == null || i.getData() == null) return;
    final Uri u = i.getData();
    final String datos = pendiente;
    // Con muchas fotos puede tardar: se hace fuera del hilo de la pantalla
    new Thread() {
      @Override public void run() {
        String f = "aviso", t;
        try {
          if (q == GUARDAR) {
            if (datos == null) throw new IOException("vacio");
            Fotos.exportar(Main.this, datos, getContentResolver().openOutputStream(u, "w"));
            t = "Copia guardada";
          } else { t = Fotos.importar(Main.this, getContentResolver().openInputStream(u)); f = "recibir"; }
        } catch (Exception e) { f = "aviso"; t = q == GUARDAR ? "No se pudo guardar la copia" : "No se pudo abrir el archivo"; }
        final String ff = f, tt = t;
        runOnUiThread(new Runnable() { @Override public void run() { if (!isDestroyed()) js(ff, tt); } });
      }
    }.start();
  }

  /** Le dice a la página que cambió el estado de la sincronización. */
  static void nube() {
    final Main m = viva;
    if (m != null) m.runOnUiThread(new Runnable() { @Override public void run() { if (!m.isDestroyed()) m.web.evaluateJavascript("window.nube&&nube()", null); } });
  }

  /** Devuelve a la página las fotos elegidas (o nada, si se canceló). */
  private void entregar(Intent i) {
    if (elegidas == null) return;
    Uri[] l = null;
    if (i != null && i.getClipData() != null) {
      l = new Uri[i.getClipData().getItemCount()];
      for (int k = 0; k < l.length; k++) l[k] = i.getClipData().getItemAt(k).getUri();
    } else if (i != null && i.getData() != null) l = new Uri[] {i.getData()};
    elegidas.onReceiveValue(l);
    elegidas = null;
  }

  private void abrir(final Intent i, final int q) {
    runOnUiThread(new Runnable() {
      @Override public void run() {
        try { startActivityForResult(i, q); }
        catch (ActivityNotFoundException e) { js("aviso", "Tu celular no tiene una app de archivos"); }
      }
    });
  }

  class Disco {
    @JavascriptInterface public String leer() throws IOException { return Archivo.leer(Main.this); }

    @JavascriptInterface public boolean guardar(String t) {
      boolean ok = Archivo.guardar(Main.this, t);
      if (ok) { Widget.refrescar(Main.this); Avisos.programar(Main.this); }
      return ok;
    }

    /** Cambia un solo dato; valor null lo borra. */
    @JavascriptInterface public boolean cambiar(String clave, String valor) {
      boolean ok = Archivo.cambiar(Main.this, clave, valor);
      if (ok) { Widget.refrescar(Main.this); Avisos.programar(Main.this); }
      return ok;
    }

    @JavascriptInterface public boolean puedeAvisar() { return Avisos.permitidos(Main.this); }
    @JavascriptInterface public void probarAviso(final boolean alarma) { runOnUiThread(new Runnable() { @Override public void run() { Avisos.probar(Main.this, alarma); } }); }
    @JavascriptInterface public String estadoGoogle() { return Nube.estado(Main.this); }
    @JavascriptInterface public void salirGoogle() { Nube.salir(Main.this); }
    @JavascriptInterface public void elegirNube(String cual) { Nube.sincronizar(Main.this, cual.equals("celular") ? "celular" : "cuenta", null); }
    @JavascriptInterface public void entrarGoogle() {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          String c = Nube.cuenta(Main.this);
          if (!c.isEmpty()) { Nube.entrar(Main.this, c); return; }
          try { startActivityForResult(Nube.elegir(), CUENTA); }
          catch (ActivityNotFoundException e) { js("aviso", "Este celular no tiene cuentas de Google"); nube(); }
        }
      });
    }
    /** nt y at: nombre del tono ("" normal, "no" sin sonido); nv y av: vibración. */
    @JavascriptInterface public String sonidos() {
      JSONObject o = new JSONObject();
      try {
        for (String k : new String[] {"n", "a"}) {
          Avisos.sincronizar(Main.this, k.equals("a"));
          String t = Avisos.sonidos(Main.this).getString(k + "tono", "");
          if (!t.isEmpty() && !t.equals("no")) try { t = "=" + RingtoneManager.getRingtone(Main.this, Uri.parse(t)).getTitle(Main.this); } catch (Exception e) { t = "="; }
          o.put(k + "t", t).put(k + "v", Avisos.sonidos(Main.this).getString(k + "vib", ""));
        }
      } catch (JSONException e) { /* vacío */ }
      return o.toString();
    }
    @JavascriptInterface public void elegirTono(final boolean alarma, final String titulo) {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          String t = Avisos.sonidos(Main.this).getString(alarma ? "atono" : "ntono", "");
          Uri def = Avisos.porDefecto(alarma);
          Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, alarma ? RingtoneManager.TYPE_ALARM : RingtoneManager.TYPE_NOTIFICATION).putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, titulo)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true).putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, def)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, t.isEmpty() ? def : t.equals("no") ? null : Uri.parse(t));
          try { startActivityForResult(i, alarma ? TONO_ALARMA : TONO); }
          catch (ActivityNotFoundException e) { js("aviso", "Tu celular no tiene un selector de tonos"); }
        }
      });
    }
    /** Guarda la vibración y la hace sentir una vez. */
    @JavascriptInterface public void vibracion(boolean alarma, String v) {
      Avisos.cambiar(Main.this, alarma, "vib", v);
      android.os.Vibrator m = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
      m.cancel();
      if (!v.equals("no")) m.vibrate(Avisos.patron(v, alarma), -1);
    }
    @JavascriptInterface public boolean pantallaCompleta() { return Avisos.pantallaCompleta(Main.this); }
    @JavascriptInterface public void ajustesPantalla() {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          try { startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:" + getPackageName()))); }
          catch (ActivityNotFoundException e) { /* sin esa pantalla */ }
        }
      });
    }
    @JavascriptInterface public void pedirAvisos() {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          // Android 13 o superior pregunta; antes vienen permitidas
          if (Build.VERSION.SDK_INT >= 33 && !Avisos.permitidos(Main.this)) requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 7);
          else js("permisoAvisos", Avisos.permitidos(Main.this) ? "si" : "no");
        }
      });
    }
    @JavascriptInterface public void ajustesAvisos() {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          try { startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", getPackageName())); }
          catch (ActivityNotFoundException e) { /* sin esa pantalla */ }
        }
      });
    }

    @JavascriptInterface public boolean foto(String id, String b64) { return Fotos.guardar(Main.this, id, b64); }
    @JavascriptInterface public String leerFoto(String id) { return Fotos.leer(Main.this, id); }
    @JavascriptInterface public void limpiarFotos(String usadas) {
      try {
        JSONArray l = new JSONArray(usadas);
        Set<String> s = new HashSet<String>();
        for (int i = 0; i < l.length(); i++) s.add(l.getString(i));
        Fotos.limpiar(Main.this, s);
      } catch (JSONException e) { /* no se borra nada */ }
    }

    @JavascriptInterface public void barra(final String barra, final String fondo, final boolean clara, final String acento) {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          int b = Color.parseColor(barra), f = Color.parseColor(fondo);
          pintar(b, f, clara);
          getSharedPreferences("Main", MODE_PRIVATE).edit().putInt("barra", b).putInt("fondo", f).putBoolean("clara", clara).putInt("acento", Color.parseColor(acento)).apply();
          Widget.refrescar(Main.this);
        }
      });
    }

    @JavascriptInterface public void copiar(final String t) {
      runOnUiThread(new Runnable() {
        @Override public void run() {
          ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Jornal", t));
        }
      });
    }

    @JavascriptInterface public void exportar(String nombre, String t) {
      pendiente = t;
      abrir(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE, nombre), GUARDAR);
    }

    @JavascriptInterface public void importar() {
      abrir(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), ABRIR);
    }
  }
}
