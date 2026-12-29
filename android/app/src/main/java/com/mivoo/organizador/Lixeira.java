package com.mivoo.organizador;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Lixeira própria: mover para cá é reversível. Só "apagarDeVez" remove de verdade, e só daqui de dentro. */
public class Lixeira {
  public static final String PASTA = ".Organizador-lixeira";
  private static final String ORIGEM = ".origem";
  private static long seq;

  public static class Item { public String id, nome, origem; public long tam; }

  static File base(File raiz) { return new File(raiz, PASTA); }
  private static boolean idValido(String id) { return id != null && id.matches("[0-9]{1,20}-[0-9]{1,10}"); }

  /** raiz precisa ser caminho canônico. rel é relativo à raiz. */
  public static synchronized boolean mover(File raiz, String rel) {
    try {
      File f = new File(raiz, rel);
      if (!f.isFile() || !f.getCanonicalPath().equals(f.getAbsolutePath())) return false;   // pasta, atalho ou ".."
      if (!f.getPath().startsWith(raiz.getPath() + File.separator)) return false;
      String r = f.getPath().substring(raiz.getPath().length() + 1);
      if (r.startsWith(PASTA + File.separator) || r.startsWith("Android" + File.separator)) return false;
      File b = base(raiz);
      if (!b.isDirectory()) { if (!b.mkdirs()) return false; new File(b, ".nomedia").createNewFile(); }
      File d;
      do { d = new File(b, System.currentTimeMillis() + "-" + (seq++)); } while (d.exists());
      if (!d.mkdir()) return false;
      File o = new File(d, ORIGEM);
      FileOutputStream w = new FileOutputStream(o);
      try { w.write(r.getBytes("UTF-8")); } finally { w.close(); }
      if (f.renameTo(new File(d, f.getName()))) return true;
      o.delete(); d.delete();
      return false;
    } catch (IOException e) { return false; }
  }

  private static File conteudo(File d) {
    File[] fs = d.listFiles();
    if (fs == null) return null;
    for (File f : fs) if (!f.getName().equals(ORIGEM) && f.isFile()) return f;
    return null;
  }

  private static String lerOrigem(File d) {
    File o = new File(d, ORIGEM);
    if (!o.isFile() || o.length() > 8192) return null;
    try {
      byte[] buf = new byte[(int) o.length()];
      FileInputStream in = new FileInputStream(o);
      try { int n = 0; while (n < buf.length) { int k = in.read(buf, n, buf.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
      return new String(buf, "UTF-8");
    } catch (IOException e) { return null; }
  }

  public static List<Item> listar(File raiz) {
    List<Item> l = new ArrayList<Item>();
    File[] ds = base(raiz).listFiles();
    if (ds == null) return l;
    for (File d : ds) {
      if (!d.isDirectory() || !idValido(d.getName())) continue;
      File c = conteudo(d);
      if (c == null) continue;
      Item i = new Item();
      i.id = d.getName(); i.nome = c.getName(); i.tam = c.length();
      String o = lerOrigem(d);
      i.origem = o == null ? c.getName() : o;
      l.add(i);
    }
    Collections.sort(l, new Comparator<Item>() { public int compare(Item a, Item b) {
      int c = Long.compare(Long.parseLong(b.id.split("-")[0]), Long.parseLong(a.id.split("-")[0]));
      return c != 0 ? c : Long.compare(Long.parseLong(b.id.split("-")[1]), Long.parseLong(a.id.split("-")[1]));
    } });
    return l;
  }

  public static long total(File raiz) {
    long t = 0;
    for (Item i : listar(raiz)) t += i.tam;
    return t;
  }

  /** Devolve o caminho (relativo) onde o arquivo voltou, ou null. Nunca sobrescreve. */
  public static synchronized String restaurar(File raiz, String id) {
    try {
      if (!idValido(id)) return null;
      File d = new File(base(raiz), id);
      File c = conteudo(d);
      if (c == null) return null;
      String o = lerOrigem(d);
      if (o == null || o.length() == 0) o = c.getName();
      File dest = new File(raiz, o);
      if (!dest.getCanonicalPath().startsWith(raiz.getPath() + File.separator)) dest = new File(raiz, c.getName());
      File pai = dest.getParentFile();
      if (!pai.isDirectory() && !pai.mkdirs()) return null;
      String n = dest.getName();
      int p = n.lastIndexOf('.');
      String antes = p > 0 ? n.substring(0, p) : n, ext = p > 0 ? n.substring(p) : "";
      for (int k = 1; dest.exists(); k++) dest = new File(pai, antes + " (restaurado" + (k > 1 ? " " + k : "") + ")" + ext);
      if (!c.renameTo(dest)) return null;
      new File(d, ORIGEM).delete(); d.delete();
      return dest.getPath().substring(raiz.getPath().length() + 1);
    } catch (IOException e) { return null; }
  }

  /** Apaga para sempre um item que já está na lixeira. */
  public static synchronized boolean apagarDeVez(File raiz, String id) {
    if (!idValido(id)) return false;
    File d = new File(base(raiz), id);
    if (!d.isDirectory() || Scanner.ehLink(d)) return false;
    File[] fs = d.listFiles();
    if (fs != null) for (File f : fs) if (f.isFile()) f.delete();
    return d.delete();
  }
}
