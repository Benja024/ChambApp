package cl.misdias.app;

import java.io.IOException;
import java.util.*;
import org.json.*;

/**
 * Une los datos de varios celulares. No depende de Android, para poder probarlo aparte.
 * Cada dato (un día, una nota, una persona…) lleva la hora de su último cambio y gana el más nuevo. Lo borrado deja su hora sin valor.
 * En la nube cada subida es un archivo nuevo y después se borran los que ya se unieron: si dos celulares suben a la vez, no se pierde nada.
 */
final class Sincro {
  /** Lo que hay en este celular. meta: {s: horas, u: lo último visto, sucio: falta subir}. */
  interface Aqui { Object llave(); String datos() throws IOException; void datos(String t) throws IOException; String meta() throws IOException; void meta(String t) throws IOException; }
  interface Alla { List<String> lista() throws Exception; /** null si ya no existe */ String bajar(String id) throws Exception; String subir(String t) throws Exception; void borrar(String id) throws Exception; }

  static final class Falta extends Exception { final int n; Falta(int n) { this.n = n; } }
  static final class Nueva extends Exception { }

  /** Cada celular tiene los suyos. */
  private static boolean propio(String k) { return k.equals("avisos") || k.equals("tema") || k.equals("idioma"); }
  private static boolean lista(String k) { return k.equals("people") || k.equals("lugares"); }

  private static List<String> claves(JSONObject... os) {
    TreeSet<String> r = new TreeSet<String>();
    for (JSONObject o : os) for (Iterator<?> i = o.keys(); i.hasNext();) r.add((String) i.next());
    return new ArrayList<String>(r);
  }

  /** Separa las listas de personas y lugares en un dato por cada una. */
  static JSONObject aplanar(JSONObject d) throws JSONException {
    JSONObject r = new JSONObject();
    for (String k : claves(d)) {
      if (propio(k)) continue;
      JSONArray l = lista(k) && d.optJSONObject(k) != null ? d.getJSONObject(k).optJSONArray("list") : null;
      if (l == null) { r.put(k, d.get(k)); continue; }
      JSONArray ids = new JSONArray();
      for (int i = 0; i < l.length(); i++) { String id = l.getJSONObject(i).getString("id"); ids.put(id); r.put(k + "#" + id, l.getJSONObject(i)); }
      r.put(k + "#", ids);
    }
    return r;
  }

  /** Lo contrario de aplanar; lo propio del celular sale de "antes". */
  static JSONObject armar(JSONObject p, JSONObject antes) throws JSONException {
    JSONObject r = new JSONObject();
    for (String k : claves(antes)) if (propio(k)) r.put(k, antes.get(k));
    for (String k : claves(p)) if (k.indexOf('#') < 0) r.put(k, p.get(k));
    for (String k : new String[] {"people", "lugares"}) {
      JSONArray ids = p.optJSONArray(k + "#"), l = new JSONArray();
      Set<String> ya = new LinkedHashSet<String>();
      for (int i = 0; ids != null && i < ids.length(); i++) ya.add(ids.getString(i));
      for (String x : claves(p)) if (x.startsWith(k + "#") && x.length() > k.length() + 1) ya.add(x.substring(k.length() + 1));
      for (String id : ya) if (p.has(k + "#" + id)) l.put(p.get(k + "#" + id));
      if (ids != null || l.length() > 0) r.put(k, new JSONObject().put("list", l));
    }
    return r;
  }

  /** Texto igual para valores iguales, sin importar el orden de los campos. */
  static String texto(Object o) throws JSONException {
    if (o == null) return "";
    StringBuilder b = new StringBuilder();
    if (o instanceof JSONObject) {
      for (String k : claves((JSONObject) o)) b.append(JSONObject.quote(k)).append(':').append(texto(((JSONObject) o).get(k))).append(',');
      return "{" + b + "}";
    }
    if (o instanceof JSONArray) {
      for (int i = 0; i < ((JSONArray) o).length(); i++) b.append(texto(((JSONArray) o).get(i))).append(',');
      return "[" + b + "]";
    }
    if (o instanceof Number) return JSONObject.numberToString((Number) o);
    return o instanceof String ? JSONObject.quote((String) o) : o.toString();
  }
  private static boolean igual(JSONObject a, JSONObject b, String k) throws JSONException { return texto(a.opt(k)).equals(texto(b.opt(k))); }

  static JSONObject paquete(JSONObject datos, JSONObject horas) throws JSONException { return new JSONObject().put("v", 1).put("datos", datos).put("horas", horas); }

  static JSONObject unir(JSONObject a, JSONObject b) throws JSONException {
    JSONObject da = a.getJSONObject("datos"), db = b.getJSONObject("datos"), ha = a.getJSONObject("horas"), hb = b.getJSONObject("horas"), d = new JSONObject(), h = new JSONObject();
    for (String k : claves(da, db, ha, hb)) {
      long x = ha.optLong(k, da.has(k) ? 0 : -1), y = hb.optLong(k, db.has(k) ? 0 : -1);
      // En un empate todos los celulares tienen que elegir lo mismo
      boolean deA = x != y ? x > y : texto(da.opt(k)).compareTo(texto(db.opt(k))) >= 0;
      JSONObject g = deA ? da : db;
      if (g.has(k)) d.put(k, g.get(k));
      h.put(k, Math.max(x, y));
    }
    return paquete(d, h);
  }

  private static JSONObject leer(String t) throws JSONException { return t == null || t.trim().isEmpty() ? new JSONObject() : new JSONObject(t); }
  private static JSONObject sub(JSONObject o, String k) { JSONObject r = o.optJSONObject(k); return r == null ? new JSONObject() : r; }

  /** Pone la hora a lo que cambió desde la última vez. Devuelve la meta al día. */
  static JSONObject sellar(Aqui q, long ahora) throws IOException, JSONException {
    synchronized (q.llave()) {
      JSONObject p = aplanar(leer(q.datos())), m = leer(q.meta()), u = sub(m, "u"), s = sub(m, "s");
      boolean cambio = false;
      for (String k : claves(p, u)) if (!igual(p, u, k)) { s.put(k, Math.max(ahora, s.optLong(k, 0) + 1)); cambio = true; }
      if (cambio) { m.put("s", s).put("u", p).put("sucio", true); q.meta(m.toString()); }
      return m;
    }
  }

  /**
   * Una vuelta completa. elige: null, "cuenta" o "celular", y solo se usa la primera vez, cuando los dos lados tienen datos distintos.
   * Devuelve si cambió algo en este celular.
   */
  static boolean vuelta(Aqui q, Alla r, String elige, long ahora) throws Exception {
    List<String> ids = r.lista();
    JSONObject m = leer(q.meta());
    boolean primera = !m.optBoolean("unida");
    if (!primera) {
      m = sellar(q, ahora);
      if (!m.optBoolean("sucio") && ids.size() == 1 && ids.get(0).equals(m.optString("visto"))) return false;
    }
    JSONObject nube = null;
    List<String> leidos = new ArrayList<String>();
    for (String id : ids) {
      String t = r.bajar(id);
      if (t == null) continue;
      JSONObject o = new JSONObject(t);
      if (o.getInt("v") != 1) throw new Nueva();
      nube = nube == null ? unir(o, paquete(new JSONObject(), new JSONObject())) : unir(nube, o);
      leidos.add(id);
    }
    boolean distinto;
    JSONObject todo;
    synchronized (q.llave()) {
      JSONObject antes = leer(q.datos()), p = aplanar(antes), horas;
      if (primera) {
        horas = new JSONObject();
        int n = 0;
        for (String k : claves(p)) {
          boolean choca = nube != null && nube.getJSONObject("horas").has(k) && !igual(p, nube.getJSONObject("datos"), k);
          boolean orden = k.endsWith("#");
          if (choca && !orden) n++;
          horas.put(k, nube != null && nube.getJSONObject("horas").has(k) && !(choca && "celular".equals(elige)) ? 0 : ahora);
          if (choca && "celular".equals(elige)) horas.put(k, Math.max(ahora, nube.getJSONObject("horas").getLong(k) + 1));
        }
        if (n > 0 && elige == null) throw new Falta(n);
      } else horas = sub(sellar(q, ahora), "s");
      JSONObject mio = paquete(p, horas);
      todo = nube == null ? mio : unir(mio, nube);
      distinto = !texto(todo.get("datos")).equals(texto(p));
      if (distinto) q.datos(armar(todo.getJSONObject("datos"), antes).toString());
      // Lo guardado puede ordenar las listas distinto: "u" tiene que ser lo que de verdad quedó
      JSONObject u = aplanar(leer(q.datos()));
      q.meta(new JSONObject().put("s", todo.getJSONObject("horas")).put("u", u).put("sucio", true).put("unida", true).toString());
    }
    String visto;
    if (nube != null && leidos.size() == 1 && texto(nube).equals(texto(todo))) visto = leidos.get(0);
    else {
      visto = r.subir(todo.toString());
      for (String id : leidos) r.borrar(id);
    }
    synchronized (q.llave()) {
      m = sellar(q, ahora);
      m.put("visto", visto).put("sucio", !texto(m.get("s")).equals(texto(todo.get("horas"))));
      q.meta(m.toString());
    }
    return distinto;
  }

  private Sincro() { }
}
