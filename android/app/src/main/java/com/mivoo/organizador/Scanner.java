package com.mivoo.organizador;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Lê o armazenamento. A única coisa que apaga é pasta sem nenhum arquivo. */
public class Scanner {
  static final Set<String> PADRAO = new HashSet<String>(Arrays.asList("Alarms", "Audiobooks", "DCIM", "Documents", "Download",
      "Movies", "Music", "Notifications", "Pictures", "Podcasts", "Recordings", "Ringtones"));

  public static class Vazia { public final File dir; public final int dentro; Vazia(File d, int n) { dir = d; dentro = n; } }
  public static class Resultado { public final List<Vazia> vazias = new ArrayList<Vazia>(); public int ocultas; }
  private static class Info { boolean temArquivo, temVisivel; int pastas, ocultas; List<Vazia> vazias = new ArrayList<Vazia>(); }

  static boolean ehLink(File f) {
    try { return !f.getCanonicalPath().equals(f.getAbsolutePath()); } catch (IOException e) { return true; }
  }

  public static Resultado procurar(File raiz) throws IOException {
    raiz = raiz.getCanonicalFile();
    Resultado r = new Resultado();
    File[] filhos = raiz.listFiles();
    if (filhos == null) return r;
    for (File f : filhos) {
      String n = f.getName();
      if (n.startsWith(".") || n.equals("Android") || !f.isDirectory() || ehLink(f)) continue;
      Info i = olhar(f, 0);
      if (!i.temArquivo && !PADRAO.contains(n)) { r.vazias.add(new Vazia(f, i.pastas)); continue; }
      r.vazias.addAll(i.vazias);
      if (i.temArquivo && !i.temVisivel) r.ocultas++; else r.ocultas += i.ocultas;
    }
    return r;
  }

  private static Info olhar(File dir, int nivel) {
    Info eu = new Info();
    File[] filhos = nivel > 40 ? null : dir.listFiles();
    if (filhos == null) { eu.temArquivo = eu.temVisivel = true; return eu; } // não deu para ler: não mexe
    for (File f : filhos) {
      if (f.getName().startsWith(".")) { eu.temArquivo = true; continue; }     // oculto conta como conteúdo
      if (!f.isDirectory()) { eu.temArquivo = eu.temVisivel = true; continue; }
      if (ehLink(f)) { eu.temArquivo = eu.temVisivel = true; continue; }
      Info i = olhar(f, nivel + 1);
      eu.pastas += 1 + i.pastas;
      if (!i.temArquivo) { eu.vazias.add(new Vazia(f, i.pastas)); continue; }
      eu.temArquivo = true;
      eu.vazias.addAll(i.vazias);
      if (i.temVisivel) { eu.temVisivel = true; eu.ocultas += i.ocultas; } else eu.ocultas++;
    }
    return eu;
  }

  /** Apaga de baixo para cima. File.delete() só remove pasta vazia. Devolve quantas pastas saíram. */
  public static int apagar(File dir) {
    if (!dir.isDirectory() || ehLink(dir)) return 0;
    File[] filhos = dir.listFiles();
    if (filhos == null) return 0;
    int n = 0;
    for (File f : filhos) if (!f.getName().startsWith(".") && f.isDirectory()) n += apagar(f);
    String[] resto = dir.list();
    if (resto != null && resto.length == 0 && dir.delete()) n++;
    return n;
  }

  // ---- tamanho por tipo de arquivo ----
  public static final String[] CATS = {"videos", "zip", "imagens", "docs", "audio", "apk", "outros"};
  private static final String[][] EXT = {
      {"mp4", "mkv", "mov", "3gp", "webm", "avi", "m4v", "ts"},
      {"zip", "rar", "7z", "tar", "gz", "tgz"},
      {"jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "dng", "svg"},
      {"pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "ods", "csv", "rtf"},
      {"mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr", "wma"},
      {"apk", "xapk", "apks", "apkm"}};
  private static final Map<String, Integer> TIPO = new HashMap<String, Integer>();
  static { for (int i = 0; i < EXT.length; i++) for (String e : EXT[i]) TIPO.put(e, i); }

  public static class Arq { public final String caminho; public final long tam; Arq(String c, long t) { caminho = c; tam = t; } }
  public static class Mapa {
    public final long[] total = new long[CATS.length];
    public final int[] qtd = new int[CATS.length];
    public final List<List<Arq>> maiores = new ArrayList<List<Arq>>();
  }

  public static Mapa mapear(File raiz, int limite) throws IOException {
    raiz = raiz.getCanonicalFile();
    int corte = raiz.getPath().length() + 1;
    Mapa m = new Mapa();
    Comparator<Arq> menor = new Comparator<Arq>() { public int compare(Arq a, Arq b) { return Long.compare(a.tam, b.tam); } };
    List<PriorityQueue<Arq>> filas = new ArrayList<PriorityQueue<Arq>>();
    for (int i = 0; i < CATS.length; i++) filas.add(new PriorityQueue<Arq>(16, menor));
    ArrayDeque<File> pilha = new ArrayDeque<File>();
    pilha.push(raiz);
    File lixo = Lixeira.base(raiz);
    while (!pilha.isEmpty()) {
      File[] filhos = pilha.pop().listFiles();
      if (filhos == null) continue;
      for (File f : filhos) {
        if (f.isDirectory()) { if (!ehLink(f) && !f.equals(lixo)) pilha.push(f); continue; }
        String n = f.getName();
        int p = n.lastIndexOf('.');
        Integer t = p < 0 ? null : TIPO.get(n.substring(p + 1).toLowerCase(Locale.ROOT));
        int c = t == null ? CATS.length - 1 : t;
        long tam = f.length();
        m.total[c] += tam;
        m.qtd[c]++;
        PriorityQueue<Arq> q = filas.get(c);
        if (q.size() < limite) q.add(new Arq(f.getPath().substring(corte), tam));
        else if (q.peek().tam < tam) { q.poll(); q.add(new Arq(f.getPath().substring(corte), tam)); }
      }
    }
    for (PriorityQueue<Arq> q : filas) {
      List<Arq> l = new ArrayList<Arq>(q);
      Collections.sort(l, Collections.reverseOrder(menor));
      m.maiores.add(l);
    }
    return m;
  }
}
