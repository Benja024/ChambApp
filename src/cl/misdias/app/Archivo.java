package cl.misdias.app;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import org.json.JSONObject;

/** El archivo con los datos, compartido por la app y el widget. */
final class Archivo {
  static final Object LLAVE = new Object();
  private static final int MAX = 20 * 1024 * 1024;

  private static AtomicFile f(Context c, String n) { return new AtomicFile(new File(c.getFilesDir(), n)); }

  static String leer(Context c) throws IOException { return leer(c, "datos.json"); }
  /** Horas de los cambios, para sincronizar (ver Sincro.java). */
  static String sellos(Context c) throws IOException { return leer(c, "sellos.json"); }
  static boolean sellos(Context c, String t) {
    if (t != null) return escribir(c, "sellos.json", t);
    f(c, "sellos.json").delete();
    return true;
  }

  private static String leer(Context c, String n) throws IOException {
    synchronized (LLAVE) {
      InputStream in;
      try { in = f(c, n).openRead(); } catch (FileNotFoundException e) { return ""; }
      return todo(in);
    }
  }

  static boolean guardar(Context c, String t) {
    boolean ok = escribir(c, "datos.json", t);
    if (ok) Nube.cambio(c);
    return ok;
  }

  /** Cambia un solo dato (o lo borra, con null) sin tocar lo que otro celular o un widget haya cambiado entre medio. */
  static boolean cambiar(Context c, String clave, String valor) {
    synchronized (LLAVE) {
      try {
        String t = leer(c);
        JSONObject o = t.trim().isEmpty() ? new JSONObject() : new JSONObject(t);
        if (valor == null) o.remove(clave); else o.put(clave, new JSONObject(valor));
        return guardar(c, o.toString());
      } catch (Exception e) { return false; }
    }
  }

  static boolean escribir(Context c, String n, String t) {
    synchronized (LLAVE) {
      AtomicFile f = f(c, n);
      FileOutputStream o = null;
      try {
        o = f.startWrite();
        o.write(t.getBytes("UTF-8"));
        f.finishWrite(o);
        return true;
      } catch (IOException e) {
        if (o != null) f.failWrite(o);
        return false;
      }
    }
  }

  static String todo(InputStream in) throws IOException {
    try {
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > MAX) throw new IOException("grande"); }
      return o.toString("UTF-8");
    } finally { in.close(); }
  }
}
