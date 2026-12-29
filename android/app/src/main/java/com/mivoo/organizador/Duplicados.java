package com.mivoo.organizador;

import java.io.File;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Acha arquivos com o mesmo conteúdo (não só mesmo nome ou tamanho). Só lê. */
public class Duplicados {
  private static final int PONTA = 64 * 1024;

  public static class Grupo { public long tam; public final List<String> arqs = new ArrayList<String>(); }

  private static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }

  /** inteiro=false: lê só começo e fim (filtro rápido). inteiro=true: lê tudo. */
  static String resumo(File f, boolean inteiro) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      RandomAccessFile r = new RandomAccessFile(f, "r");
      try {
        byte[] buf = new byte[PONTA];
        long tam = r.length();
        if (inteiro) { int n; while ((n = r.read(buf)) > 0) md.update(buf, 0, n); }
        else {
          int n = r.read(buf); if (n > 0) md.update(buf, 0, n);
          if (tam > PONTA) { r.seek(Math.max(PONTA, tam - PONTA)); n = r.read(buf); if (n > 0) md.update(buf, 0, n); }
        }
      } finally { r.close(); }
      return hex(md.digest());
    } catch (Exception e) { return null; }
  }

  private static List<List<File>> separar(List<File> l, boolean inteiro) {
    Map<String, List<File>> m = new HashMap<String, List<File>>();
    for (File f : l) {
      String h = resumo(f, inteiro);
      if (h == null) continue;
      List<File> g = m.get(h);
      if (g == null) m.put(h, g = new ArrayList<File>());
      g.add(f);
    }
    List<List<File>> r = new ArrayList<List<File>>();
    for (List<File> g : m.values()) if (g.size() > 1) r.add(g);
    return r;
  }

  public static List<Grupo> procurar(File raiz, int maxGrupos) throws Exception {
    raiz = raiz.getCanonicalFile();
    int corte = raiz.getPath().length() + 1;
    Map<Long, List<File>> porTam = new HashMap<Long, List<File>>();
    ArrayDeque<File> pilha = new ArrayDeque<File>();
    pilha.push(raiz);
    boolean topo = true;
    while (!pilha.isEmpty()) {
      File[] filhos = pilha.pop().listFiles();
      boolean naRaiz = topo; topo = false;
      if (filhos == null) continue;
      for (File f : filhos) {
        String n = f.getName();
        if (n.startsWith(".") || (naRaiz && n.equals("Android"))) continue;      // ocultos e pastas de apps ficam de fora
        if (f.isDirectory()) { if (!Scanner.ehLink(f)) pilha.push(f); continue; }
        long t = f.length();
        if (t <= 0) continue;
        List<File> l = porTam.get(t);
        if (l == null) porTam.put(t, l = new ArrayList<File>());
        l.add(f);
      }
    }
    List<Grupo> grupos = new ArrayList<Grupo>();
    for (Map.Entry<Long, List<File>> e : porTam.entrySet()) {
      if (e.getValue().size() < 2) continue;
      long tam = e.getKey();
      for (List<File> g1 : separar(e.getValue(), false)) {
        List<List<File>> finais = new ArrayList<List<File>>();
        if (tam <= 2L * PONTA) finais.add(g1); else finais.addAll(separar(g1, true));   // até 128 KB o filtro já leu tudo
        for (List<File> g : finais) {
          Collections.sort(g, new Comparator<File>() { public int compare(File a, File b) {
            int c = Long.compare(a.lastModified(), b.lastModified());
            return c != 0 ? c : a.getPath().compareTo(b.getPath());
          } });
          Grupo gr = new Grupo();
          gr.tam = tam;
          for (File f : g) gr.arqs.add(f.getPath().substring(corte));
          grupos.add(gr);
        }
      }
    }
    Collections.sort(grupos, new Comparator<Grupo>() { public int compare(Grupo a, Grupo b) {
      int c = Long.compare(b.tam * (b.arqs.size() - 1), a.tam * (a.arqs.size() - 1));
      return c != 0 ? c : a.arqs.get(0).compareTo(b.arqs.get(0));
    } });
    return grupos.size() > maxGrupos ? new ArrayList<Grupo>(grupos.subList(0, maxGrupos)) : grupos;
  }
}
