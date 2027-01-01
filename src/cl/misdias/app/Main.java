package cl.misdias.app;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import java.io.*;
import org.json.JSONObject;

public class Main extends Activity {
  private static final int GUARDAR = 1, ABRIR = 2;
  private WebView web;
  private String pendiente;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setAllowFileAccess(false);
    web.getSettings().setTextZoom(100);
    web.setBackgroundColor(0);
    SharedPreferences p = getSharedPreferences("Main", MODE_PRIVATE);
    if (p.contains("barra")) pintar(p.getInt("barra", 0), p.getInt("fondo", 0), p.getBoolean("clara", false));
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return true; }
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
  @Override protected void onResume() { super.onResume(); web.evaluateJavascript("window.recargar&&recargar()", null); }

  @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }

  private void pintar(int barra, int fondo, boolean clara) {
    getWindow().setStatusBarColor(barra);
    getWindow().getDecorView().setBackgroundColor(fondo);
    web.setSystemUiVisibility(clara ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);
  }

  private void js(String f, String t) { web.evaluateJavascript(f + "(" + JSONObject.quote(t) + ")", null); }

  @Override protected void onActivityResult(int q, int r, Intent i) {
    if (r != RESULT_OK || i == null || i.getData() == null) return;
    Uri u = i.getData();
    try {
      if (q == GUARDAR) {
        if (pendiente == null) throw new IOException("vacio");
        OutputStream o = getContentResolver().openOutputStream(u, "w");
        try { o.write(pendiente.getBytes("UTF-8")); } finally { o.close(); }
        js("aviso", "Copia guardada");
      } else if (q == ABRIR) {
        js("recibir", Archivo.todo(getContentResolver().openInputStream(u)));
      }
    } catch (Exception e) {
      js("aviso", q == GUARDAR ? "No se pudo guardar la copia" : "No se pudo abrir el archivo");
    }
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
      if (ok) Widget.refrescar(Main.this);
      return ok;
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
          ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("ChambApp", t));
        }
      });
    }

    @JavascriptInterface public void exportar(String nombre, String t) {
      pendiente = t;
      abrir(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, nombre), GUARDAR);
    }

    @JavascriptInterface public void importar() {
      abrir(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), ABRIR);
    }
  }
}
