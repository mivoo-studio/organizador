package com.mivoo.organizador;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/**
 * Cofre: os arquivos saem do armazenamento comum e ficam na área privada do app, que outros apps não enxergam.
 * Guardar e tirar é sempre: copiar, conferir que a cópia ficou igual e só então apagar a origem.
 */
public class Cofre {
  private static long seq;

  public static class Item { public String id, nome, origem; public long tam, mod; public File arquivo; }

  private static boolean idValido(String id) { return id != null && id.matches("[0-9]{1,20}-[0-9]{1,10}"); }

  /** Copia e devolve o SHA-256 do que foi lido. */
  private static byte[] copiar(File de, File para) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    FileInputStream in = new FileInputStream(de);
    try {
      FileOutputStream o = new FileOutputStream(para);
      try {
        byte[] buf = new byte[128 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) { md.update(buf, 0, n); o.write(buf, 0, n); }
        o.getFD().sync();
      } finally { o.close(); }
    } finally { in.close(); }
    return md.digest();
  }

  private static byte[] sha(File f) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    FileInputStream in = new FileInputStream(f);
    try { byte[] buf = new byte[128 * 1024]; int n; while ((n = in.read(buf)) > 0) md.update(buf, 0, n); } finally { in.close(); }
    return md.digest();
  }

  /** Tira o arquivo do armazenamento comum e guarda no cofre. Devolve o id ou null (e nesse caso nada muda). */
  public static synchronized String guardar(File raiz, String rel, File base) {
    File d = null;
    try {
      File f = new File(raiz, rel);
      if (!f.isFile() || !f.getCanonicalPath().equals(f.getAbsolutePath())) return null;
      if (!f.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = f.getPath().substring(raiz.getPath().length() + 1);
      if (r.startsWith(Lixeira.PASTA + File.separator) || r.startsWith("Android" + File.separator)) return null;
      if (!base.isDirectory() && !base.mkdirs()) return null;
      long tam = f.length(), mod = f.lastModified();
      if (tam + 20L * 1024 * 1024 > base.getUsableSpace()) return null;
      do { d = new File(base, System.currentTimeMillis() + "-" + (seq++)); } while (d.exists());
      if (!d.mkdir()) { d = null; return null; }
      String e = Galeria.ext(f.getName());
      File dados = new File(d, e.matches("[a-z0-9]{1,5}") ? "dados." + e : "dados");
      byte[] lido = copiar(f, dados);
      if (dados.length() != tam || f.length() != tam || !Arrays.equals(lido, sha(dados))) throw new IOException("a cópia não ficou igual");
      Properties p = new Properties();
      p.setProperty("nome", f.getName()); p.setProperty("origem", r); p.setProperty("tam", String.valueOf(tam)); p.setProperty("mod", String.valueOf(mod));
      FileOutputStream o = new FileOutputStream(new File(d, "meta"));
      try { p.store(o, null); o.getFD().sync(); } finally { o.close(); }
      if (!f.delete()) throw new IOException("não deu para tirar o original");
      return d.getName();
    } catch (Throwable t) {
      if (d != null) limpar(d);
      return null;
    }
  }

  private static void limpar(File d) {
    File[] fs = d.listFiles();
    if (fs != null) for (File x : fs) x.delete();
    d.delete();
  }

  private static Item ler(File d) {
    try {
      if (!d.isDirectory() || !idValido(d.getName())) return null;
      File dados = null, meta = new File(d, "meta");
      File[] fs = d.listFiles();
      if (fs != null) for (File x : fs) if (x.isFile() && (x.getName().equals("dados") || x.getName().startsWith("dados."))) dados = x;
      if (dados == null || !meta.isFile()) return null;
      Properties p = new Properties();
      FileInputStream in = new FileInputStream(meta);
      try { p.load(in); } finally { in.close(); }
      Item i = new Item();
      i.id = d.getName(); i.nome = p.getProperty("nome", "arquivo"); i.origem = p.getProperty("origem", i.nome);
      i.tam = dados.length(); i.mod = Long.parseLong(p.getProperty("mod", "0")); i.arquivo = dados;
      return i;
    } catch (Throwable t) { return null; }
  }

  public static List<Item> listar(File base) {
    List<Item> l = new ArrayList<Item>();
    File[] ds = base.listFiles();
    if (ds == null) return l;
    for (File d : ds) { Item i = ler(d); if (i != null) l.add(i); }
    Collections.sort(l, new Comparator<Item>() { public int compare(Item a, Item b) { return b.id.compareTo(a.id); } });
    return l;
  }

  public static Item item(File base, String id) { return idValido(id) ? ler(new File(base, id)) : null; }

  /** Devolve o arquivo ao armazenamento comum (no lugar de onde saiu, sem sobrescrever). Devolve o caminho ou null. */
  public static synchronized String tirar(File raiz, File base, String id) {
    File dest = null;
    try {
      Item i = item(base, id);
      if (i == null) return null;
      dest = new File(raiz, i.origem);
      String c = dest.getCanonicalPath();
      boolean ok = c.equals(dest.getAbsolutePath()) && c.startsWith(raiz.getPath() + File.separator) && Galeria.nomeValido(dest.getName());
      if (!ok || c.substring(raiz.getPath().length() + 1).startsWith("Android" + File.separator)) dest = new File(new File(raiz, "Download"), Galeria.nomeValido(i.nome) ? i.nome : "arquivo-do-cofre");
      File pai = dest.getParentFile();
      if (!pai.isDirectory() && !pai.mkdirs()) { dest = null; return null; }
      if (i.tam + 20L * 1024 * 1024 > pai.getUsableSpace()) { dest = null; return null; }
      String n = dest.getName();
      int p = n.lastIndexOf('.');
      String antes = p > 0 ? n.substring(0, p) : n, ext = p > 0 ? n.substring(p) : "";
      for (int k = 1; dest.exists(); k++) dest = new File(pai, antes + " (do cofre" + (k > 1 ? " " + k : "") + ")" + ext);
      byte[] lido = copiar(i.arquivo, dest);
      if (dest.length() != i.tam || !Arrays.equals(lido, sha(dest))) throw new IOException("a cópia não ficou igual");
      if (i.mod > 0) dest.setLastModified(i.mod);
      limpar(i.arquivo.getParentFile());
      return dest.getPath().substring(raiz.getPath().length() + 1);
    } catch (Throwable t) {
      if (dest != null) dest.delete();          // só o arquivo novo que esta operação criou
      return null;
    }
  }

  /** Apaga para sempre um item do cofre. */
  public static synchronized boolean apagar(File base, String id) {
    Item i = item(base, id);
    if (i == null) return false;
    limpar(i.arquivo.getParentFile());
    return !i.arquivo.getParentFile().exists();
  }
}
