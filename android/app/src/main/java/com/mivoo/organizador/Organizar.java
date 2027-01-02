package com.mivoo.organizador;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** O ambiente de organizar: acha o que está acumulado e separa uma pasta por tipo ou por mês. Nada é apagado nem sobrescrito aqui. */
public class Organizar {
  public static class Arq { public String c; public long t, m; }
  public static class Lista { public int q; public long t; public List<Arq> itens = new ArrayList<Arq>(); }
  public static class Passo { public String de, grupo; public long t; }
  public static final String[] LISTAS = {"capturas", "downloads", "grandes", "novos"};
  public static final long GRANDE = 100L * 1000 * 1000, DIA = 24L * 3600 * 1000;
  static final int TETO = 1000;

  static boolean anexo(String n) { String x = n.toLowerCase(Locale.ROOT); return x.endsWith(".traducao.json") || x.endsWith(".srt"); }
  static boolean deCaptura(String pasta) {
    String p = pasta.toLowerCase(Locale.ROOT);
    return p.equals("screenshots") || p.equals("screenshot") || p.equals("capturas de tela") || p.equals("screen recordings") || p.equals("gravações de tela");
  }

  /** capturas de tela; downloads parados há mais de 90 dias; arquivos acima de 100 MB; o que chegou em Download nos últimos 7 dias. */
  public static Map<String, Lista> revisar(File raiz, long agora) {
    Map<String, Lista> r = new LinkedHashMap<String, Lista>();
    for (String s : LISTAS) r.put(s, new Lista());
    ArrayDeque<File> pilha = new ArrayDeque<File>();
    pilha.push(raiz);
    while (!pilha.isEmpty()) {
      File d = pilha.pop();
      File[] fs = d.listFiles();
      if (fs == null) continue;
      String rel = d.equals(raiz) ? "" : Arquivos.rel(raiz, d);
      boolean down = rel.equals("Download") || rel.startsWith("Download/"), cap = deCaptura(d.getName());
      for (File f : fs) {
        String n = f.getName();
        if (n.startsWith(".") || (rel.isEmpty() && n.equals("Android"))) continue;
        if (f.isDirectory()) { if (!Scanner.ehLink(f)) pilha.push(f); continue; }
        if (anexo(n)) continue;
        Arq a = new Arq(); a.c = rel.isEmpty() ? n : rel + "/" + n; a.t = f.length(); a.m = f.lastModified();
        if (cap) por(r.get("capturas"), a);
        if (down && agora - a.m > 90 * DIA) por(r.get("downloads"), a);
        if (a.t >= GRANDE) por(r.get("grandes"), a);
        if (down && agora - a.m < 7 * DIA) por(r.get("novos"), a);
      }
    }
    ordenar(r.get("capturas"), false); ordenar(r.get("downloads"), true); ordenar(r.get("grandes"), true); ordenar(r.get("novos"), false);
    return r;
  }
  private static void por(Lista l, Arq a) { l.q++; l.t += a.t; l.itens.add(a); }
  private static void ordenar(Lista l, final boolean porTamanho) {
    Collections.sort(l.itens, new Comparator<Arq>() { public int compare(Arq a, Arq b) { return porTamanho ? Long.compare(b.t, a.t) : Long.compare(b.m, a.m); } });
    if (l.itens.size() > TETO) l.itens = new ArrayList<Arq>(l.itens.subList(0, TETO));
  }

  private static boolean um(String e, String lista) { return (" " + lista + " ").contains(" " + e + " "); }
  public static String tipo(String nome) {
    int p = nome.lastIndexOf('.');
    String e = p < 0 ? "" : nome.substring(p + 1).toLowerCase(Locale.ROOT);
    if (um(e, "jpg jpeg png webp gif heic heif bmp dng svg avif")) return "Fotos";
    if (um(e, "mp4 mov mkv webm 3gp avi m4v")) return "Vídeos";
    if (um(e, "pdf")) return "PDF";
    if (um(e, "mp3 m4a wav ogg opus flac aac amr")) return "Áudios";
    if (um(e, "doc docx xls xlsx ppt pptx txt csv md odt ods rtf epub")) return "Documentos";
    if (um(e, "zip rar 7z tar gz")) return "Compactados";
    if (um(e, "apk apks xapk")) return "Apps";
    return "Outros";
  }
  static String mes(long m) { Calendar c = Calendar.getInstance(); c.setTimeInMillis(m); return String.format(Locale.ROOT, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1); }

  /** O que vai para onde, sem mexer em nada. Só os arquivos soltos na pasta; as pastas que já existem lá dentro ficam como estão. */
  public static List<Passo> plano(File raiz, String rel, boolean porMes) {
    File d = Arquivos.pasta(raiz, rel);
    if (d == null || rel == null || rel.isEmpty() || rel.equals("Android") || rel.startsWith("Android/")) return null;
    List<Passo> l = new ArrayList<Passo>();
    File[] fs = d.listFiles();
    if (fs != null) for (File f : fs) {
      if (!f.isFile() || f.getName().startsWith(".") || anexo(f.getName())) continue;
      Passo p = new Passo(); p.de = rel + "/" + f.getName(); p.grupo = porMes ? mes(f.lastModified()) : tipo(f.getName()); p.t = f.length();
      l.add(p);
    }
    return l;
  }

  /** Faz o plano. Devolve os pares {de, para}; as pastas criadas entram em "criadas". Nome repetido no destino fica onde está. */
  public static List<String[]> aplicar(File raiz, String rel, List<Passo> plano, List<String> criadas) {
    List<String[]> feitos = new ArrayList<String[]>();
    for (Passo p : plano) {
      String dest = rel + "/" + p.grupo;
      File d = new File(raiz, dest);
      if (!d.exists()) { if (!d.mkdir()) continue; criadas.add(dest); }
      if (!d.isDirectory()) continue;
      String v = Arquivos.moverComAnexos(raiz, p.de, dest);
      if (v != null) feitos.add(new String[]{p.de, v});
    }
    return feitos;
  }

  /** Devolve cada arquivo para onde estava e tira as pastas criadas que ficaram vazias. Devolve quantos voltaram. */
  public static int desfazer(File raiz, List<String[]> pares, List<String> criadas) {
    int n = 0;
    for (String[] p : pares) { int k = p[0].lastIndexOf('/'); if (k > 0 && Arquivos.moverComAnexos(raiz, p[1], p[0].substring(0, k)) != null) n++; }
    for (String c : criadas) { File d = Arquivos.pasta(raiz, c); String[] l = d == null ? null : d.list(); if (l != null && l.length == 0) d.delete(); }
    return n;
  }
}
