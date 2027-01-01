package cl.misdias.app;

import android.content.Context;
import android.util.Base64;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Fotos de las notas: un JPG por foto en la carpeta privada de la app, y la copia en zip que las incluye. */
final class Fotos {
  private static final int MAX = 20 * 1024 * 1024;

  private static File dir(Context c) { File d = new File(c.getNoBackupFilesDir(), "fotos"); d.mkdirs(); return d; }
  private static boolean vale(String id) { return id != null && id.matches("f[a-z0-9]{1,40}"); }
  private static File archivo(Context c, String id) { return new File(dir(c), id + ".jpg"); }

  private static void pasar(InputStream in, OutputStream out) throws IOException {
    byte[] b = new byte[16384];
    int n, t = 0;
    while ((n = in.read(b)) > 0) { t += n; if (t > MAX) throw new IOException("grande"); out.write(b, 0, n); }
  }

  /** Escribe primero en un archivo temporal, para no dejar fotos a medias. */
  private static void escribir(Context c, String id, InputStream in) throws IOException {
    File tmp = new File(dir(c), id + ".tmp");
    FileOutputStream o = new FileOutputStream(tmp);
    try { pasar(in, o); } finally { o.close(); }
    if (!tmp.renameTo(archivo(c, id))) { tmp.delete(); throw new IOException("mover"); }
  }

  static boolean guardar(Context c, String id, String b64) {
    if (!vale(id)) return false;
    try { escribir(c, id, new ByteArrayInputStream(Base64.decode(b64, Base64.DEFAULT))); return true; }
    catch (Exception e) { return false; }
  }

  static String leer(Context c, String id) {
    if (!vale(id) || !archivo(c, id).exists()) return "";
    try {
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      FileInputStream in = new FileInputStream(archivo(c, id));
      try { pasar(in, o); } finally { in.close(); }
      return Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
    } catch (IOException e) { return ""; }
  }

  /** Borra las fotos que ya no están en ninguna nota. */
  static void limpiar(Context c, Set<String> usadas) {
    File[] l = dir(c).listFiles();
    if (l != null) for (File f : l) if (!f.getName().endsWith(".jpg") || !usadas.contains(f.getName().replace(".jpg", ""))) f.delete();
  }

  static void exportar(Context c, String datos, OutputStream out) throws IOException {
    ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(out));
    try {
      z.putNextEntry(new ZipEntry("datos.json"));
      z.write(datos.getBytes("UTF-8"));
      z.closeEntry();
      File[] l = dir(c).listFiles();
      if (l != null) for (File f : l) {
        if (!f.getName().endsWith(".jpg")) continue;
        z.putNextEntry(new ZipEntry("fotos/" + f.getName()));
        FileInputStream in = new FileInputStream(f);
        try { pasar(in, z); } finally { in.close(); }
        z.closeEntry();
      }
    } finally { z.close(); }
  }

  /** Lee una copia: el zip con fotos o el archivo de texto de versiones anteriores. Devuelve los datos. */
  static String importar(Context c, InputStream crudo) throws IOException {
    BufferedInputStream in = new BufferedInputStream(crudo);
    in.mark(4);
    boolean zip = in.read() == 'P' && in.read() == 'K';
    in.reset();
    if (!zip) return Archivo.todo(in);
    String datos = null;
    ZipInputStream z = new ZipInputStream(in);
    try {
      ZipEntry e;
      int n = 0;
      while ((e = z.getNextEntry()) != null && n++ < 20000) {
        String s = e.getName();
        if (s.equals("datos.json")) {
          ByteArrayOutputStream o = new ByteArrayOutputStream();
          pasar(z, o);
          datos = o.toString("UTF-8");
        } else if (s.startsWith("fotos/") && s.endsWith(".jpg")) {
          String id = s.substring(6, s.length() - 4);
          if (vale(id) && !archivo(c, id).exists()) escribir(c, id, z);
        }
      }
    } finally { z.close(); }
    if (datos == null) throw new IOException("sin datos");
    return datos;
  }
}
