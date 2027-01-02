package cl.misdias.app;

import java.text.NumberFormat;
import java.util.*;
import org.json.*;

/** Mismos cálculos que assets/index.html, para los widgets. Usa los días de "Yo" en el primer lugar donde exista. */
final class Datos {
  private static final String[][] T = {
    {"Debes recibir este mes", "You should receive this month", "Você deve receber este mês", "À recevoir ce mois-ci"},
    {"Hoy: asistencia sin confirmar", "Today: not confirmed", "Hoje: presença não confirmada", "Aujourd'hui : non confirmé"},
    {"Confirmar asistencia", "Confirm attendance", "Confirmar presença", "Confirmer la présence"},
    {"Marcar salida", "Clock out", "Marcar saída", "Noter le départ"},
    {"Hoy: entrada ", "Today: started ", "Hoje: entrada ", "Aujourd'hui : arrivée "},
    {"Hoy: ", "Today: ", "Hoje: ", "Aujourd'hui : "},
    {"falté", "absent", "faltei", "absent"},
    {"día libre", "day off", "folga", "repos"},
    {"Abre Jornal para configurar tu pago", "Open Jornal to set up your pay", "Abra o Jornal para configurar seu pagamento", "Ouvrez Jornal pour configurer votre paie"},
    {"Abrir Jornal", "Open Jornal", "Abrir Jornal", "Ouvrir Jornal"},
    {"Abre Jornal para anotar la salida", "Open Jornal to log your end time", "Abra o Jornal para anotar a saída", "Ouvrez Jornal pour noter le départ"},
    {"Confirmar", "Confirm", "Confirmar", "Confirmer"},
    {"Salida", "Clock out", "Saída", "Départ"},
    {"Abrir", "Open", "Abrir", "Ouvrir"},
    {"Debes recibir esta semana", "You should receive this week", "Você deve receber esta semana", "À recevoir cette semaine"},
    {"Semana pagada", "Week paid", "Semana paga", "Semaine payée"},
    {"horas extra hoy", "overtime today", "horas extras hoje", "heures sup. aujourd'hui"},
    {"Hoy", "Today", "Hoje", "Aujourd'hui"},
    {"Semana", "Week", "Semana", "Semaine"},
    {"Mes", "Month", "Mês", "Mois"},
    {"Año", "Year", "Ano", "Année"},
    {"LMMJVSD", "MTWTFSS", "STQQSSD", "LMMJVSD"},
    {"Asistencia lista", "Attendance done", "Presença anotada", "Présence notée"},
    {"Semana pendiente de pago", "Week awaiting payment", "Semana com pagamento pendente", "Semaine en attente de paiement"},
    {"Mes pagado", "Month paid", "Mês pago", "Mois payé"},
    {"Mes pendiente de pago", "Month awaiting payment", "Mês com pagamento pendente", "Mois en attente de paiement"},
    // 26 en adelante: recordatorios
    {"¿Ya llegaste?", "Have you arrived?", "Já chegou?", "Déjà arrivé ?"},
    {"Marca tu entrada de hoy.", "Log your start for today.", "Marque sua entrada de hoje.", "Notez votre arrivée d'aujourd'hui."},
    {"¿Ya saliste?", "Have you finished?", "Já saiu?", "Déjà parti ?"},
    {"Marca tu hora de salida.", "Log your end time.", "Marque sua hora de saída.", "Notez votre heure de départ."},
    {"Todavía no anotas tu día.", "You haven't logged your day yet.", "Você ainda não anotou seu dia.", "Vous n'avez pas encore noté votre journée."},
    {"Marcar entrada", "Log start", "Marcar entrada", "Noter l'arrivée"},
    {"Posponer 10 min", "Snooze 10 min", "Adiar 10 min", "Répéter dans 10 min"},
    {"¿Te pagaron la semana?", "Did you get paid for the week?", "Pagaram sua semana?", "La semaine a-t-elle été payée ?"},
    {"¿Te pagaron el mes?", "Did you get paid for the month?", "Pagaram seu mês?", "Le mois a-t-il été payé ?"},
    {"Sí, pagado", "Yes, paid", "Sim, pago", "Oui, payé"},
    {"Pendiente", "Pending", "Pendente", "En attente"},
    {"Recordatorios", "Reminders", "Lembretes", "Rappels"},
    {"Alarmas", "Alarms", "Alarmes", "Alarmes"},
    {"Así se verá tu recordatorio.", "This is how your reminder will look.", "Seu lembrete será assim.", "Votre rappel ressemblera à ceci."},
    {"Desliza para apagar", "Swipe to turn off", "Deslize para desligar", "Glissez pour arrêter"},
    {"Anotado", "Logged", "Anotado", "Noté"},
    {"Apagar", "Turn off", "Desligar", "Arrêter"}};
  private static final Locale[] LOC = {new Locale("es", "CL"), Locale.US, new Locale("pt", "BR"), Locale.FRANCE};

  final JSONObject o;
  private final int l;
  /** Comienzo de las claves de la persona que muestran los widgets ("" o "pabc_"). */
  final String pre;

  Datos(String s) throws JSONException {
    o = new JSONObject(s.isEmpty() ? "{}" : s);
    JSONObject i = o.optJSONObject("idioma");
    pre = prefijo(o);
    l = Math.max(0, Arrays.asList("es", "en", "pt", "fr").indexOf(i == null ? "es" : i.optString("l")));
  }

  private static String prefijo(JSONObject o) {
    JSONObject yo = o.optJSONObject("yo"), g = o.optJSONObject("people");
    JSONArray p = g == null ? null : g.optJSONArray("list");
    if (yo == null || !yo.optBoolean("off") || p == null || p.length() == 0) return "";
    for (int i = 0; i < p.length(); i++) if (p.optJSONObject(i) != null && p.optJSONObject(i).optBoolean("me")) return p.optJSONObject(i).optString("id") + "_";
    return p.optJSONObject(0) == null ? "" : p.optJSONObject(0).optString("id") + "_";
  }

  String t(int i) { return T[i][l]; }
  String plata(double n) { return "$" + NumberFormat.getIntegerInstance(LOC[l]).format(Math.round(n)); }
  JSONObject dia(String d) { return o.optJSONObject(pre + d); }
  boolean lista() { return o.optJSONObject(pre + "config") != null; }

  static String fecha(Calendar c) { return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)); }
  static String hora(Calendar c) { return String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)); }
  static int min(String h) { return Integer.parseInt(h.substring(0, 2)) * 60 + Integer.parseInt(h.substring(3, 5)); }
  static int tramo(String a, String b) { int m = min(b) - min(a); return m <= 0 ? m + 1440 : m; }

  static double total(JSONObject d) throws JSONException {
    if (d == null || !"t".equals(d.optString("st"))) return 0;
    String s = d.optString("out");
    double jor = d.getDouble("jor"), w = s.isEmpty() ? 0 : Math.max(0, tramo(d.getString("in"), s) - d.getDouble("br")), x = Math.max(0, w - jor);
    double base = "dia".equals(d.getString("mode")) ? d.getDouble("pay") : (w - x) / 60 * d.getDouble("pay");
    return base + x / 60 * d.getDouble("xr");
  }

  /** Lo que ese día suma a lo que debes recibir: nada si te lo pagaron aparte. */
  static double porRecibir(JSONObject d) throws JSONException { return d != null && d.optBoolean("pa") ? 0 : total(d); }

  double suma(String a, String b) throws JSONException {
    double t = 0;
    for (Iterator<String> i = o.keys(); i.hasNext();) {
      String k = i.next();
      if (!k.startsWith(pre)) continue;
      String d = k.substring(pre.length());
      if (d.matches("\\d{4}-\\d\\d-\\d\\d") && d.compareTo(a) >= 0 && d.compareTo(b) <= 0) t += porRecibir(o.optJSONObject(k));
    }
    return t;
  }

  // Mes de pago, igual que per() y rango() en index.html
  private int ms() { JSONObject c = o.optJSONObject(pre + "config"); return c == null ? 1 : Math.max(1, Math.min(28, c.optInt("ms", 1))); }
  static String mesMas(String k, int n) { Calendar c = cal(k + "-01"); c.add(Calendar.MONTH, n); return fecha(c).substring(0, 7); }
  String mesDe(String d) {
    String k = d.substring(0, 7);
    int i = ms(), x = Integer.parseInt(d.substring(8));
    return i > 15 ? (x >= i ? mesMas(k, 1) : k) : x >= i ? k : mesMas(k, -1);
  }
  String[] rango(String k) {
    int i = ms();
    String a = i > 15 ? mesMas(k, -1) : k, dd = String.format(Locale.US, "-%02d", i);
    return new String[] {a + dd, mas(mesMas(a, 1) + dd, -1)};
  }
  double mes(String k) throws JSONException { String[] r = rango(k); return suma(r[0], r[1]); }
  double anio(String y) throws JSONException { return suma(rango(y + "-01")[0], rango(y + "-12")[1]); }
  /** Título del mes: por recibir, pagado o pendiente. */
  int tituloMes(String k) throws JSONException {
    JSONObject g = o.optJSONObject(pre + "gm-" + k);
    return g == null ? 0 : g.optBoolean("p") ? 25 : g.has("m") && mes(k) <= g.optDouble("m", 0) ? 24 : 0;
  }

  static Calendar cal(String d) { return new GregorianCalendar(Integer.parseInt(d.substring(0, 4)), Integer.parseInt(d.substring(5, 7)) - 1, Integer.parseInt(d.substring(8))); }
  static String mas(String d, int n) { Calendar c = cal(d); c.add(Calendar.DAY_OF_MONTH, n); return fecha(c); }
  /** 0 domingo ... 6 sábado, como en JavaScript. */
  static int sem(String d) { return cal(d).get(Calendar.DAY_OF_WEEK) - 1; }

  /** Primer día de la semana de pago que contiene a d. */
  String inicio(String d) {
    JSONObject c = o.optJSONObject(pre + "config");
    return mas(d, -((sem(d) - (c == null ? 1 : c.optInt("ws", 1)) + 7) % 7));
  }
  double semana(String s0) throws JSONException { double t = 0; for (int i = 0; i < 7; i++) t += porRecibir(dia(mas(s0, i))); return t; }
  boolean pagada(String s0) throws JSONException { JSONObject g = o.optJSONObject(pre + "g-" + s0); return g != null && g.has("m") && semana(s0) <= g.optDouble("m", 0); }
  boolean pendiente(String s0) { JSONObject g = o.optJSONObject(pre + "g-" + s0); return g != null && g.optBoolean("p"); }
  String letra(String d) { int i = (sem(d) + 6) % 7; return t(21).substring(i, i + 1); }
  String corta(String d) { return new java.text.SimpleDateFormat("d MMM", LOC[l]).format(cal(d).getTime()); }
  String nombreMes(String d) { String m = new java.text.SimpleDateFormat("LLLL", LOC[l]).format(cal(d).getTime()); return m.substring(0, 1).toUpperCase(LOC[l]) + m.substring(1); }

  // ---- Recordatorios (documento "avisos", ver index.html) ----
  // en/ea: notificación y alarma al entrar; sn/sa: al salir. Cada una con su hora (enh, eah, snh, sah)
  JSONObject avisos() throws JSONException {
    JSONObject a = o.optJSONObject("avisos");
    if (a == null) return new JSONObject();
    a = new JSONObject(a.toString());
    // La versión 2.5 guardaba una sola opción por momento: "noti" o "alarma"
    for (String k : new String[] {"e", "s"}) if (a.has(k) && !a.has(k + "n")) {
      a.put(k + "n", "noti".equals(a.optString(k))).put(k + "a", "alarma".equals(a.optString(k))).put(k + "nh", a.optString(k + "h")).put(k + "ah", a.optString(k + "h"));
    }
    return a;
  }

  /** Próxima vez que toca la hora h, en alguno de los días (0 domingo ... 6 sábado; null: todos). 0 si nunca. */
  static long proxima(Calendar ya, String h, JSONArray dias) {
    if (h == null || !h.matches("([01]\\d|2[0-3]):[0-5]\\d")) return 0;
    for (int i = 0; i < 8; i++) {
      Calendar c = (Calendar) ya.clone();
      c.add(Calendar.DAY_OF_MONTH, i);
      c.set(Calendar.HOUR_OF_DAY, min(h) / 60); c.set(Calendar.MINUTE, min(h) % 60); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
      boolean toca = dias == null;
      for (int k = 0; dias != null && k < dias.length(); k++) toca |= dias.optInt(k, -1) == c.get(Calendar.DAY_OF_WEEK) - 1;
      if (toca && c.getTimeInMillis() > ya.getTimeInMillis()) return c.getTimeInMillis();
    }
    return 0;
  }

  /** Día al que corresponde la salida: ayer si el turno termina pasada la medianoche. */
  String diaSalida(String hoy) throws JSONException {
    JSONObject c = o.optJSONObject(pre + "config");
    return c != null && c.getString("out").compareTo(c.getString("in")) <= 0 ? mas(hoy, -1) : hoy;
  }
  /** Con la opción activa, una semana ya pagada no avisa más entradas ni salidas. */
  boolean callada(String d) {
    try { JSONObject g = o.optJSONObject(pre + "g-" + inicio(d)); return g != null && !g.optBoolean("p") && avisos().optBoolean("pp"); } catch (Exception e) { return false; }
  }
  boolean faltaEntrada(String d) { return !callada(d) && lista() && dia(d) == null; }
  boolean faltaSalida(String d) { JSONObject v = dia(d); return !callada(d) && lista() && (v == null || "t".equals(v.optString("st")) && v.optString("out").isEmpty()); }

  /** Clave del pago que falta marcar: el último periodo cerrado sin marca o, si no, el pendiente más antiguo. null si no hay. */
  String semanaPorMarcar(String hoy) throws JSONException {
    String s = mas(inicio(hoy), -7);
    return !o.has(pre + "g-" + s) && semana(s) > 0 ? "g-" + s : pendienteDesde("g-", inicio(hoy));
  }
  String mesPorMarcar(String hoy) throws JSONException {
    String k = mesMas(mesDe(hoy), -1);
    return !o.has(pre + "gm-" + k) && mes(k) > 0 ? "gm-" + k : pendienteDesde("gm-", mesDe(hoy));
  }
  private String pendienteDesde(String tipo, String antesDe) {
    String r = null;
    for (Iterator<String> i = o.keys(); i.hasNext();) {
      String k = i.next();
      if (!k.startsWith(pre + tipo) || o.optJSONObject(k) == null || !o.optJSONObject(k).optBoolean("p")) continue;
      String s = k.substring(pre.length() + tipo.length());
      if (s.compareTo(antesDe) < 0 && (r == null || s.compareTo(r) < 0)) r = s;
    }
    return r == null ? null : tipo + r;
  }
  double totalPago(String k) throws JSONException { return k.startsWith("gm-") ? mes(k.substring(3)) : semana(k.substring(2)); }
  String nombrePago(String k) {
    if (k.startsWith("gm-")) return nombreMes(k.substring(3) + "-01");
    return corta(k.substring(2)) + " – " + corta(mas(k.substring(2), 6));
  }
  void marcarPago(String k, boolean pagado, String hoy) throws JSONException {
    o.put(pre + k, pagado ? new JSONObject().put("m", totalPago(k)).put("d", hoy) : new JSONObject().put("p", true).put("d", hoy));
  }

  static long extra(JSONObject d) throws JSONException {
    if (d == null || !"t".equals(d.optString("st")) || d.optString("out").isEmpty()) return 0;
    return Math.round(Math.max(0, Math.max(0, tramo(d.getString("in"), d.getString("out")) - d.getDouble("br")) - d.getDouble("jor")));
  }
  static String hm(long m) { long h = m / 60, r = m % 60; return h > 0 && r > 0 ? h + " h " + r + " min" : h > 0 || m == 0 ? h + " h" : r + " min"; }

  /** Suma o quita media hora extra moviendo la hora de salida. */
  boolean paso(String f, int n) throws JSONException {
    JSONObject d = dia(f);
    if (d == null || !"t".equals(d.optString("st"))) return false;
    long x = extra(d), v = n > 0 ? (x / 30 + 1) * 30 : Math.max(0, ((x + 29) / 30 - 1) * 30), jor = Math.round(d.getDouble("jor")), br = Math.round(d.getDouble("br"));
    if (n < 0 && x == 0 || jor + br + v >= 1440) return false;
    long m = (min(d.getString("in")) + jor + br + v) % 1440;
    d.put("out", String.format(Locale.US, "%02d:%02d", m / 60, m % 60));
    return true;
  }

  boolean confirmar(String d) throws JSONException {
    JSONObject c = o.optJSONObject(pre + "config");
    if (c == null || o.has(pre + d)) return false;
    double jor = Math.max(0, tramo(c.getString("in"), c.getString("out")) - c.getDouble("br")), pay = c.getDouble("pay"), x = c.getDouble("x");
    double xr = "fix".equals(c.getString("xm")) ? x : ("hora".equals(c.getString("mode")) ? pay : jor > 0 ? pay / (jor / 60) : 0) * (1 + x / 100);
    o.put(pre + d, new JSONObject().put("st", "t").put("in", c.getString("in")).put("out", "").put("br", c.get("br")).put("mode", c.getString("mode"))
      .put("pay", c.get("pay")).put("xr", Math.round(xr)).put("jor", Math.round(jor)).put("note", ""));
    return true;
  }

  /** false si la hora no es posterior a la entrada: eso se anota en la app. */
  boolean salida(String d, String h) throws JSONException {
    JSONObject v = dia(d);
    if (v == null || !"t".equals(v.optString("st")) || !v.optString("out").isEmpty() || h.compareTo(v.getString("in")) <= 0) return false;
    v.put("out", h);
    return true;
  }
}
