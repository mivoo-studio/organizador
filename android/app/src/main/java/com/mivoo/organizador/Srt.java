package com.mivoo.organizador;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Monta um arquivo de legenda .srt: número, tempo de início e fim, e o texto em até duas linhas. */
public final class Srt {
  private final List<String> blocos = new ArrayList<String>();
  private double ultimoFim = 0;

  /** "01:02:03,450" */
  public static String tempo(double seg) {
    if (seg < 0 || Double.isNaN(seg)) seg = 0;
    long ms = Math.round(seg * 1000);
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", ms / 3600000, (ms / 60000) % 60, (ms / 1000) % 60, ms % 1000);
  }

  /** Quebra o texto em duas linhas parecidas quando passa de 42 letras (o costume das legendas). */
  public static String quebrar(String t) {
    t = t.trim().replaceAll("\\s+", " ");
    if (t.length() <= 42) return t;
    int meio = t.length() / 2, melhor = -1;
    for (int i = 0; i < t.length(); i++) if (t.charAt(i) == ' ' && (melhor < 0 || Math.abs(i - meio) < Math.abs(melhor - meio))) melhor = i;
    return melhor < 0 ? t : t.substring(0, melhor) + "\n" + t.substring(melhor + 1);
  }

  /** Acrescenta uma fala. Texto vazio é ignorado; o tempo nunca volta para trás nem se sobrepõe à fala anterior. */
  public void juntar(double inicio, double fim, String texto) {
    if (texto == null) return;
    texto = texto.trim();
    if (texto.length() == 0) return;
    if (inicio < ultimoFim) inicio = ultimoFim;
    if (fim < inicio + 0.3) fim = inicio + 0.3;
    blocos.add((blocos.size() + 1) + "\n" + tempo(inicio) + " --> " + tempo(fim) + "\n" + quebrar(texto) + "\n");
    ultimoFim = fim;
  }

  /** A legenda mais nova ao lado do arquivo: "nome.srt" ou "nome (2).srt". Null se não houver. */
  public static java.io.File aoLado(java.io.File midia) {
    java.io.File d = midia.getParentFile();
    String n = midia.getName(), base = n.lastIndexOf('.') > 0 ? n.substring(0, n.lastIndexOf('.')) : n;
    String[] l = d == null ? null : d.list();
    java.io.File melhor = null;
    if (l != null) for (String x : l) {
      if (!x.toLowerCase(Locale.ROOT).endsWith(".srt") || !x.startsWith(base)) continue;
      String meio = x.substring(base.length(), x.length() - 4);
      if (!meio.isEmpty() && !meio.matches(" \\(\\d+\\)")) continue;
      java.io.File f = new java.io.File(d, x);
      if (f.isFile() && (melhor == null || f.lastModified() > melhor.lastModified())) melhor = f;
    }
    return melhor;
  }

  /** Onde fica a legenda traduzida para português de um vídeo ou áudio: "nome.pt.srt", ao lado dele. */
  public static java.io.File traduzida(java.io.File midia) {
    String n = midia.getName();
    return new java.io.File(midia.getParentFile(), (n.lastIndexOf('.') > 0 ? n.substring(0, n.lastIndexOf('.')) : n) + ".pt.srt");
  }

  public static final class Fala { public double a, z; public String texto; }

  private static double seg(String t) {
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+):(\\d+):(\\d+)[,.](\\d+)").matcher(t);
    if (!m.find()) return Double.NaN;
    return Integer.parseInt(m.group(1)) * 3600 + Integer.parseInt(m.group(2)) * 60 + Integer.parseInt(m.group(3)) + Double.parseDouble("0." + m.group(4));
  }

  /** Lê um arquivo .srt: cada fala com começo, fim e texto. Blocos sem tempo são ignorados. */
  public static List<Fala> ler(String s) {
    List<Fala> o = new ArrayList<Fala>();
    if (s == null) return o;
    for (String bloco : s.replace("\r", "").split("\n[ \t]*\n")) {
      String[] l = bloco.split("\n");
      int k = -1;
      for (int i = 0; i < l.length && k < 0; i++) if (l[i].contains("-->")) k = i;
      if (k < 0) continue;
      String[] p = l[k].split("-->");
      if (p.length < 2) continue;
      double a = seg(p[0]), z = seg(p[1]);
      if (Double.isNaN(a) || Double.isNaN(z)) continue;
      StringBuilder t = new StringBuilder();
      for (int i = k + 1; i < l.length; i++) if (!l[i].trim().isEmpty()) { if (t.length() > 0) t.append('\n'); t.append(l[i].trim()); }
      if (t.length() == 0) continue;
      Fala f = new Fala();
      f.a = a; f.z = z; f.texto = t.toString();
      o.add(f);
    }
    return o;
  }

  public int falas() { return blocos.size(); }

  @Override public String toString() {
    StringBuilder s = new StringBuilder();
    for (String b : blocos) s.append(b).append('\n');
    return s.toString();
  }
}
