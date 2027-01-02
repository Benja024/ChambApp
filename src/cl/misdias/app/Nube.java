package cl.misdias.app;

import android.accounts.*;
import android.app.Activity;
import android.app.job.*;
import android.content.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/**
 * Sincroniza los datos con la carpeta oculta de Jornal en el Drive de la persona (ver Sincro.java).
 * La cuenta la maneja Android: aquí no se ve ni se guarda la contraseña. El permiso (token) nunca se guarda ni se muestra.
 */
final class Nube {
  private static final String PERMISO = "oauth2:https://www.googleapis.com/auth/drive.appdata", NOMBRE = "jornal.json";
  static String API = "https://www.googleapis.com/"; // no es final para poder probarla con un servidor local
  private static final ExecutorService FILA = Executors.newSingleThreadExecutor();
  private static Handler reloj;
  private static Runnable espera;
  private static volatile boolean andando;

  static class Error extends IOException {
    final int codigo;
    Error(int c, String m) { super(m); codigo = c; }
  }

  private static SharedPreferences datos(Context c) { return c.getSharedPreferences("Sincro", Context.MODE_PRIVATE); }
  static String cuenta(Context c) { return datos(c).getString("cuenta", ""); }

  static Intent elegir() { return AccountManager.newChooseAccountIntent(null, null, new String[] {"com.google"}, null, null, null, null); }

  /** Lo que muestra Ajustes. error: "", "permiso", "red", "version", "choque" (hay que elegir) u "otro". */
  static String estado(Context c) {
    SharedPreferences p = datos(c);
    try { return new JSONObject().put("cuenta", p.getString("cuenta", "")).put("hora", p.getLong("hora", 0)).put("error", p.getString("error", "")).put("detalle", p.getString("detalle", "")).put("n", p.getInt("n", 0)).put("andando", andando).toString(); }
    catch (JSONException e) { return "{}"; }
  }

  /** Pide el permiso con la pantalla de Google, si hace falta, y sincroniza. */
  static void entrar(final Activity a, final String correo) {
    andando = true;
    AccountManager.get(a).getAuthToken(new Account(correo, "com.google"), PERMISO, null, a, new AccountManagerCallback<Bundle>() {
      @Override public void run(AccountManagerFuture<Bundle> f) {
        final Context c = a.getApplicationContext();
        try {
          if (f.getResult().getString(AccountManager.KEY_AUTHTOKEN) == null) throw new IOException("sin permiso");
          if (!correo.equals(cuenta(c))) { olvidar(c); datos(c).edit().putString("cuenta", correo).commit(); }
          periodica(c);
          sincronizar(c, null, null);
        } catch (OperationCanceledException e) { andando = false; Main.nube(); }
        catch (Exception e) { andando = false; falla(c, "permiso", String.valueOf(e.getMessage())); Main.nube(); }
      }
    }, null);
  }

  /** Deja de sincronizar este celular. Los datos quedan aquí y también en la cuenta. */
  static void salir(final Context c) {
    FILA.execute(new Runnable() { @Override public void run() { olvidar(c); Main.nube(); } });
  }
  private static void olvidar(Context c) {
    synchronized (Archivo.LLAVE) {
      datos(c).edit().clear().commit();
      Archivo.sellos(c, null);
    }
    ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).cancelAll();
  }

  /** Archivo avisa aquí cada vez que se anota algo, desde la app, un widget o un recordatorio. */
  static void cambio(final Context x) {
    final Context c = x.getApplicationContext();
    if (cuenta(c).isEmpty()) return;
    try { if (unida(c)) Sincro.sellar(aqui(c), System.currentTimeMillis()); } catch (Exception e) { /* se sella en la próxima vuelta */ }
    // Pronto, si la app sigue viva; si no, o sin internet, lo hace Android cuando se pueda
    tarea(c, 1, new JobInfo.Builder(1, new ComponentName(c, Tarea.class)).setMinimumLatency(20000));
    synchronized (Nube.class) { if (reloj == null) reloj = new Handler(Looper.getMainLooper()); }
    reloj.post(new Runnable() {
      @Override public void run() {
        if (espera != null) reloj.removeCallbacks(espera);
        espera = new Runnable() { @Override public void run() { sincronizar(c, null, null); } };
        reloj.postDelayed(espera, 2500);
      }
    });
  }
  private static boolean unida(Context c) throws IOException, JSONException { String m = Archivo.sellos(c); return !m.isEmpty() && new JSONObject(m).optBoolean("unida"); }

  private static void periodica(Context c) { tarea(c, 2, new JobInfo.Builder(2, new ComponentName(c, Tarea.class)).setPeriodic(30 * 60000L)); }
  private static void tarea(Context c, int id, JobInfo.Builder b) {
    try { ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).schedule(b.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build()); } catch (Exception e) { /* queda al abrir la app */ }
  }

  /** elige: ver Sincro.vuelta. fin se llama siempre al terminar. */
  static void sincronizar(Context x, final String elige, final Runnable fin) {
    final Context c = x.getApplicationContext();
    FILA.execute(new Runnable() {
      @Override public void run() {
        try { if (!cuenta(c).isEmpty()) vuelta(c, elige); }
        finally { andando = false; Main.nube(); if (fin != null) fin.run(); }
      }
    });
  }

  private static void vuelta(Context c, String elige) {
    String correo = cuenta(c);
    andando = true;
    Main.nube();
    try {
      AccountManager m = AccountManager.get(c);
      for (int i = 0; ; i++) {
        String token = m.blockingGetAuthToken(new Account(correo, "com.google"), PERMISO, false);
        if (token == null) { falla(c, "permiso", ""); return; }
        try {
          if (Sincro.vuelta(aqui(c), new Drive(token), elige, System.currentTimeMillis())) { Widget.refrescar(c); Avisos.programar(c); Main.recargar(); }
          datos(c).edit().putLong("hora", System.currentTimeMillis()).putString("error", "").putString("detalle", "").apply();
          return;
        } catch (Error e) {
          // Un permiso vencido se descarta y se pide otro, una sola vez
          if (e.codigo != 401 || i > 0) throw e;
          m.invalidateAuthToken("com.google", token);
        }
      }
    } catch (Sincro.Falta e) { datos(c).edit().putInt("n", e.n).apply(); falla(c, "choque", "");
    } catch (Sincro.Nueva e) { falla(c, "version", "");
    } catch (Error e) { falla(c, e.codigo == 401 ? "permiso" : "otro", e.getMessage());
    } catch (AuthenticatorException e) { String d = String.valueOf(e.getMessage()); falla(c, d.contains("NetworkError") ? "red" : "permiso", d);
    } catch (OperationCanceledException e) { falla(c, "permiso", "");
    } catch (IOException e) { falla(c, "red", "");
    } catch (Exception e) { falla(c, "otro", e.getClass().getSimpleName() + ": " + e.getMessage()); }
  }
  private static void falla(Context c, String e, String d) { datos(c).edit().putString("error", e).putString("detalle", d).apply(); }

  private static Sincro.Aqui aqui(final Context c) {
    return new Sincro.Aqui() {
      @Override public Object llave() { return Archivo.LLAVE; }
      @Override public String datos() throws IOException { return Archivo.leer(c); }
      @Override public void datos(String t) throws IOException { if (!Archivo.escribir(c, "datos.json", t)) throw new IOException("disco"); }
      @Override public String meta() throws IOException { return Archivo.sellos(c); }
      @Override public void meta(String t) throws IOException { if (!Archivo.sellos(c, t)) throw new IOException("disco"); }
    };
  }

  /** La carpeta oculta de Jornal. */
  static final class Drive implements Sincro.Alla {
    private final String token;
    Drive(String t) { token = t; }
    @Override public List<String> lista() throws Exception {
      List<String> r = new ArrayList<String>();
      String pag = "";
      do {
        JSONObject o = new JSONObject(pedir(token, "GET", API + "drive/v3/files?spaces=appDataFolder&orderBy=createdTime&pageSize=100&fields=nextPageToken,files(id)&q=" + URLEncoder.encode("name='" + NOMBRE + "' and trashed=false", "UTF-8") + (pag.isEmpty() ? "" : "&pageToken=" + URLEncoder.encode(pag, "UTF-8")), null, null));
        JSONArray l = o.getJSONArray("files");
        for (int i = 0; i < l.length(); i++) r.add(l.getJSONObject(i).getString("id"));
        pag = o.optString("nextPageToken");
      } while (!pag.isEmpty());
      return r;
    }
    @Override public String bajar(String id) throws Exception {
      try { return pedir(token, "GET", API + "drive/v3/files/" + id + "?alt=media", null, null); } catch (Error e) { if (e.codigo == 404) return null; throw e; }
    }
    @Override public String subir(String t) throws Exception { return new JSONObject(Nube.subir(token, NOMBRE, t)).getString("id"); }
    @Override public void borrar(String id) throws Exception {
      try { pedir(token, "DELETE", API + "drive/v3/files/" + id, null, null); } catch (Error e) { if (e.codigo != 404) throw e; }
    }
  }

  static String subir(String token, String nombre, String texto) throws IOException, JSONException {
    String s = "jornal" + Long.toHexString(System.nanoTime());
    String cuerpo = "--" + s + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + new JSONObject().put("name", nombre).put("parents", new JSONArray().put("appDataFolder"))
      + "\r\n--" + s + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" + texto + "\r\n--" + s + "--";
    return pedir(token, "POST", API + "upload/drive/v3/files?uploadType=multipart&fields=id", "multipart/related; boundary=" + s, cuerpo);
  }

  static String pedir(String token, String metodo, String url, String tipo, String cuerpo) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    try {
      c.setRequestMethod(metodo);
      c.setConnectTimeout(15000);
      c.setReadTimeout(20000);
      c.setRequestProperty("Authorization", "Bearer " + token);
      if (cuerpo != null) {
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", tipo);
        OutputStream o = c.getOutputStream();
        o.write(cuerpo.getBytes("UTF-8"));
        o.close();
      }
      int n = c.getResponseCode();
      String r = leer(n < 400 ? c.getInputStream() : c.getErrorStream());
      if (n >= 400) {
        String d = r;
        try { d = new JSONObject(r).getJSONObject("error").getString("message"); } catch (JSONException e) { /* no es JSON */ }
        throw new Error(n, n + " " + (d.length() > 400 ? d.substring(0, 400) : d));
      }
      return r;
    } finally { c.disconnect(); }
  }

  private static String leer(InputStream i) throws IOException {
    if (i == null) return "";
    return Archivo.todo(i);
  }
}
