package com.mivoo.organizador;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Lista fotos, vídeos, áudios e documentos e renomeia. Não apaga nada. */
public class Galeria {
  static final Set<String> FOTO = new HashSet<String>(Arrays.asList("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp"));
  static final Set<String> VIDEO = new HashSet<String>(Arrays.asList("mp4", "mkv", "mov", "3gp", "webm", "m4v"));
  static final Set<String> AUDIO = new HashSet<String>(Arrays.asList("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr", "wma"));
  static final Set<String> DOC = new HashSet<String>(Arrays.asList("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf", "txt", "csv", "md", "epub"));

  public static class Item {
    public String caminho; public final long tam, mod;
    /** 0 = foto, 1 = vídeo, 2 = áudio, 3 = documento, 4 = os outros arquivos. */
    public final int tipo;
    /** Vídeo ou áudio: os detalhes (duração etc.) são lidos do mesmo jeito. */
    public final boolean video;
    Item(String c, long t, long m, int tipo) { caminho = c; tam = t; mod = m; this.tipo = tipo; video = tipo == 1 || tipo == 2; }
  }

  static String ext(String nome) { int p = nome.lastIndexOf('.'); return p <= 0 ? "" : nome.substring(p + 1).toLowerCase(Locale.ROOT); }

  public static List<Item> listar(File raiz) throws IOException {
    raiz = raiz.getCanonicalFile();
    int corte = raiz.getPath().length() + 1;
    List<Item> l = new ArrayList<Item>();
    ArrayDeque<File> pilha = new ArrayDeque<File>();
    pilha.push(raiz);
    boolean topo = true;
    while (!pilha.isEmpty()) {
      File[] filhos = pilha.pop().listFiles();
      boolean naRaiz = topo; topo = false;
      if (filhos == null) continue;
      for (File f : filhos) {
        String n = f.getName();
        if (n.startsWith(".") || (naRaiz && n.equals("Android"))) continue;
        if (f.isDirectory()) { if (!Scanner.ehLink(f)) pilha.push(f); continue; }
        String e = ext(n);
        int tipo = FOTO.contains(e) ? 0 : VIDEO.contains(e) ? 1 : AUDIO.contains(e) ? 2 : DOC.contains(e) ? 3 : 4;
        if (tipo == 4 && (e.equals("srt") || n.endsWith(".traducao.json"))) continue;      // legendas e traduções do app não aparecem soltas
        l.add(new Item(f.getPath().substring(corte), f.length(), f.lastModified(), tipo));
      }
    }
    Collections.sort(l, new Comparator<Item>() { public int compare(Item a, Item b) {
      int c = Long.compare(b.mod, a.mod);
      return c != 0 ? c : a.caminho.compareTo(b.caminho);
    } });
    return l;
  }

  static boolean nomeValido(String n) {
    return n != null && n.length() > 0 && n.length() <= 120 && !n.startsWith(".") && !n.matches(".*[/\\\\:*?\"<>|\\p{Cntrl}].*");
  }

  /** Troca o nome de uma pasta (álbum). Pastas padrão do celular e a da câmera ficam de fora. Nunca sobrescreve. */
  public static String renomearPasta(File raiz, String rel, String novo) {
    try {
      File d = new File(raiz, rel);
      if (!d.isDirectory() || !d.getCanonicalPath().equals(d.getAbsolutePath())) return null;
      if (!d.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = d.getPath().substring(raiz.getPath().length() + 1);
      boolean topo = r.indexOf(File.separatorChar) < 0;
      if (topo && (Scanner.PADRAO.contains(r) || r.equals("Android"))) return null;
      if (r.equals("DCIM" + File.separator + "Camera") || r.startsWith("Android" + File.separator) || d.getName().startsWith(".")) return null;
      if (novo == null) return null;
      novo = novo.trim();
      if (!nomeValido(novo)) return null;
      File dest = new File(d.getParentFile(), novo);
      if (dest.exists() || !d.renameTo(dest)) return null;
      return dest.getPath().substring(raiz.getPath().length() + 1);
    } catch (IOException ex) { return null; }
  }

  /** Troca só o nome (a extensão continua a mesma). Devolve o novo caminho relativo ou null. Nunca sobrescreve. */
  public static String renomear(File raiz, String rel, String novo) {
    try {
      File f = new File(raiz, rel);
      if (!f.isFile() || !f.getCanonicalPath().equals(f.getAbsolutePath())) return null;
      if (!f.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = f.getPath().substring(raiz.getPath().length() + 1);
      if (r.startsWith(Lixeira.PASTA + File.separator) || r.startsWith("Android" + File.separator)) return null;
      if (novo == null) return null;
      novo = novo.trim();
      if (!nomeValido(novo)) return null;
      String n = f.getName();
      int p = n.lastIndexOf('.');
      String e = p > 0 ? n.substring(p) : "";
      if (e.length() > 0 && novo.toLowerCase(Locale.ROOT).endsWith(e.toLowerCase(Locale.ROOT))) novo = novo.substring(0, novo.length() - e.length()).trim();
      if (novo.length() == 0) return null;
      File dest = new File(f.getParentFile(), novo + e);
      if (dest.exists() || !f.renameTo(dest)) return null;
      return dest.getPath().substring(raiz.getPath().length() + 1);
    } catch (IOException ex) { return null; }
  }
}
