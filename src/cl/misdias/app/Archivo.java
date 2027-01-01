package cl.misdias.app;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;

/** El archivo con los datos, compartido por la app y el widget. */
final class Archivo {
  static final Object LLAVE = new Object();
  private static final int MAX = 20 * 1024 * 1024;

  private static AtomicFile f(Context c) { return new AtomicFile(new File(c.getFilesDir(), "datos.json")); }

  static String leer(Context c) throws IOException {
    synchronized (LLAVE) {
      InputStream in;
      try { in = f(c).openRead(); } catch (FileNotFoundException e) { return ""; }
      return todo(in);
    }
  }

  static boolean guardar(Context c, String t) {
    synchronized (LLAVE) {
      AtomicFile f = f(c);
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
