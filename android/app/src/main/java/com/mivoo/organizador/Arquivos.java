package com.mivoo.organizador;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Navegar pelas pastas, criar pasta, mandar pasta para a lixeira e abrir zip. */
public class Arquivos {
  public static class Ent {
    public final String nome; public final boolean pasta; public final long tam, mod; public final int filhos;
    Ent(String n, boolean p, long t, long m, int f) { nome = n; pasta = p; tam = t; mod = m; filhos = f; }
  }

  /** Pasta dentro do armazenamento, visível e fora de "Android". Devolve null se não puder. rel vazio = raiz. */
  static File pasta(File raiz, String rel) {
    try {
      if (rel == null) return null;
      File d = rel.length() == 0 ? raiz : new File(raiz, rel);
      if (!d.isDirectory() || !d.getCanonicalPath().equals(d.getAbsolutePath())) return null;
      if (d.equals(raiz)) return d;
      if (!d.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      for (String s : d.getPath().substring(raiz.getPath().length() + 1).split(File.separator.equals("\\") ? "\\\\" : File.separator)) if (s.startsWith(".")) return null;
      String r = d.getPath().substring(raiz.getPath().length() + 1);
      if (r.equals("Android") || r.startsWith("Android" + File.separator)) return null;
      return d;
    } catch (IOException e) { return null; }
  }

  static String rel(File raiz, File f) { return f.equals(raiz) ? "" : f.getPath().substring(raiz.getPath().length() + 1); }

  private static boolean visivel(File raiz, File pai, String nome) { return !nome.startsWith(".") && !(pai.equals(raiz) && nome.equals("Android")); }

  public static List<Ent> listar(File raiz, String rel) {
    File d = pasta(raiz, rel);
    if (d == null) return null;
    List<Ent> l = new ArrayList<Ent>();
    File[] fs = d.listFiles();
    if (fs == null) return l;
    for (File f : fs) {
      if (!visivel(raiz, d, f.getName())) continue;
      if (f.isDirectory()) {
        if (Scanner.ehLink(f)) continue;
        String[] dentro = f.list();
        int q = 0;
        if (dentro != null) for (String n : dentro) if (!n.startsWith(".")) q++;
        l.add(new Ent(f.getName(), true, -1, f.lastModified(), q));
      } else l.add(new Ent(f.getName(), false, f.length(), f.lastModified(), 0));
    }
    return l;
  }

  /** Pastas que o celular e a câmera usam: não se renomeia nem se apaga. */
  public static boolean protegida(String rel) {
    return rel.length() == 0 || rel.equals("DCIM" + File.separator + "Camera") || (rel.indexOf(File.separatorChar) < 0 && (Scanner.PADRAO.contains(rel) || rel.equals("Android")));
  }

  public static String novaPasta(File raiz, String rel, String nome) {
    File d = pasta(raiz, rel);
    if (d == null || nome == null) return null;
    nome = nome.trim();
    if (!Galeria.nomeValido(nome)) return null;
    File n = new File(d, nome);
    return !n.exists() && n.mkdir() ? Arquivos.rel(raiz, n) : null;
  }

  /** Nomes das subpastas visíveis (para escolher o destino de um "mover para"). */
  public static List<String> subpastas(File raiz, String rel) {
    File d = pasta(raiz, rel);
    if (d == null) return null;
    List<String> l = new ArrayList<String>();
    File[] fs = d.listFiles();
    if (fs != null) for (File f : fs) if (f.isDirectory() && visivel(raiz, d, f.getName()) && !Scanner.ehLink(f)) l.add(f.getName());
    java.util.Collections.sort(l, String.CASE_INSENSITIVE_ORDER);
    return l;
  }

  /** Muda um arquivo ou uma pasta de lugar. Nunca sobrescreve. Devolve o novo caminho ou null. */
  public static String mover(File raiz, String relOrigem, String relDestino) {
    try {
      File o = new File(raiz, relOrigem);
      if (!o.exists() || !o.getCanonicalPath().equals(o.getAbsolutePath()) || !o.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = rel(raiz, o);
      if (r.startsWith(Lixeira.PASTA + File.separator) || r.equals("Android") || r.startsWith("Android" + File.separator) || o.getName().startsWith(".")) return null;
      if (pasta(raiz, rel(raiz, o.getParentFile())) == null) return null;
      if (o.isDirectory() && (protegida(r) || Scanner.ehLink(o))) return null;
      File d = pasta(raiz, relDestino);
      if (d == null) return null;
      if (d.equals(o.getParentFile())) return null;                                                         // já está lá
      if (o.isDirectory() && (d.equals(o) || d.getPath().startsWith(o.getPath() + File.separator))) return null;   // pasta dentro dela mesma
      File dest = new File(d, o.getName());
      if (dest.exists() || !o.renameTo(dest)) return null;
      return rel(raiz, dest);
    } catch (IOException e) { return null; }
  }

  private static final String[] ANEXOS = {".srt", ".pt.srt", ".traducao.json"};
  private static String semExt(String n) { int p = n.lastIndexOf('.'); return p > 0 ? n.substring(0, p) : n; }
  /**
   * Move o arquivo e leva junto a legenda e a tradução que o app guardou ao lado dele. Nada é sobrescrito.
   * Se outro arquivo da pasta tem o mesmo nome com outra extensão, os anexos ficam (não dá para saber de quem são).
   */
  public static String moverComAnexos(File raiz, String relOrigem, String relDestino) {
    File o = new File(raiz, relOrigem), pai = o.getParentFile();
    boolean arquivo = o.isFile();
    String base = semExt(o.getName());
    String v = mover(raiz, relOrigem, relDestino);
    if (v == null || !arquivo) return v;
    for (String a : ANEXOS) if (o.getName().endsWith(a)) return v;
    String[] nomes = pai.list();
    if (nomes != null) for (String n : nomes) {
      boolean anexo = false;
      for (String a : ANEXOS) if (n.equals(base + a)) anexo = true;
      if (!anexo && semExt(n).equals(base) && new File(pai, n).isFile()) return v;
    }
    File d = new File(raiz, v).getParentFile();
    for (String a : ANEXOS) {
      File x = new File(pai, base + a), y = new File(d, base + a);
      if (x.isFile() && !y.exists()) x.renameTo(y);
    }
    return v;
  }

  /** Copia um arquivo para outra pasta (ou para a mesma), com outro nome se quiser. Nunca sobrescreve: se o nome já existe, vira "nome (cópia)". Devolve o caminho da cópia ou null. */
  public static String copiar(File raiz, String relOrigem, String relDestino, String novoNome) {
    File tmp = null;
    try {
      File o = new File(raiz, relOrigem);
      if (!o.isFile() || !o.getCanonicalPath().equals(o.getAbsolutePath()) || !o.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = rel(raiz, o);
      if (r.startsWith(Lixeira.PASTA + File.separator) || r.equals("Android") || r.startsWith("Android" + File.separator) || o.getName().startsWith(".")) return null;
      if (pasta(raiz, rel(raiz, o.getParentFile())) == null) return null;
      File d = pasta(raiz, relDestino);
      if (d == null) return null;
      String nome = o.getName();
      if (novoNome != null && novoNome.trim().length() > 0) {
        int p = nome.lastIndexOf('.');
        nome = novoNome.trim() + (p > 0 ? nome.substring(p) : "");
        if (!Galeria.nomeValido(nome)) return null;
      }
      File dest = new File(d, nome);
      if (dest.exists()) dest = copiaLivre(dest, "cópia");
      if (dest == null || dest.exists()) return null;
      if (d.getUsableSpace() < o.length() + 50L * 1024 * 1024) return null;
      tmp = new File(d, ".organizador-" + System.nanoTime() + ".parte");
      java.io.FileInputStream in = new java.io.FileInputStream(o);
      try {
        java.io.FileOutputStream out = new java.io.FileOutputStream(tmp);
        try {
          byte[] b = new byte[1 << 16];
          int k;
          while ((k = in.read(b)) > 0) out.write(b, 0, k);
          out.getFD().sync();
        } finally { out.close(); }
      } finally { in.close(); }
      if (tmp.length() != o.length() || !tmp.renameTo(dest)) { tmp.delete(); return null; }
      dest.setLastModified(o.lastModified());
      return rel(raiz, dest);
    } catch (IOException e) { if (tmp != null) tmp.delete(); return null; }
  }

  /** Manda todos os arquivos da pasta para a lixeira e remove as pastas que ficarem vazias. Devolve os caminhos movidos. */
  public static List<String> pastaParaLixeira(File raiz, String rel) {
    List<String> movidos = new ArrayList<String>();
    File d = pasta(raiz, rel);
    if (d == null || protegida(rel)) return movidos;
    esvaziar(raiz, d, movidos, 0);
    return movidos;
  }

  private static void esvaziar(File raiz, File d, List<String> movidos, int nivel) {
    File[] fs = nivel > 40 ? null : d.listFiles();
    if (fs == null) return;
    for (File f : fs) {
      if (f.isDirectory()) { if (!Scanner.ehLink(f)) esvaziar(raiz, f, movidos, nivel + 1); }
      else { String r = rel(raiz, f); if (Lixeira.mover(raiz, r)) movidos.add(r); }
    }
    String[] resto = d.list();
    if (resto != null && resto.length == 0) d.delete();
  }

  /** {arquivos, pastas, bytes} de tudo que está dentro. */
  public static long[] resumo(File d) {
    long[] r = new long[3];
    somar(d, r, 0);
    return r;
  }

  private static void somar(File d, long[] r, int nivel) {
    File[] fs = nivel > 40 ? null : d.listFiles();
    if (fs == null) return;
    for (File f : fs) {
      if (f.isDirectory()) { if (!Scanner.ehLink(f)) { r[1]++; somar(f, r, nivel + 1); } }
      else { r[0]++; r[2] += f.length(); }
    }
  }

  private static File arquivoZip(File raiz, String rel) throws IOException {
    File z = new File(raiz, rel);
    if (!z.isFile() || !z.getCanonicalPath().equals(z.getAbsolutePath()) || !z.getPath().startsWith(raiz.getPath() + File.separator)) return null;
    return pasta(raiz, Arquivos.rel(raiz, z.getParentFile())) == null ? null : z;
  }

  /** Nomes e tamanhos do que há dentro (até max). O último item do resultado é {"", total em bytes, quantidade}. */
  public static List<String[]> zipListar(File raiz, String rel, int max) {
    try {
      File z = arquivoZip(raiz, rel);
      if (z == null) return null;
      ZipFile zf = new ZipFile(z);
      try {
        List<String[]> l = new ArrayList<String[]>();
        long total = 0; int n = 0;
        for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements(); ) {
          ZipEntry x = e.nextElement();
          if (x.isDirectory()) continue;
          long s = Math.max(0, x.getSize());
          total += s; n++;
          if (l.size() < max) l.add(new String[]{x.getName(), String.valueOf(s)});
        }
        l.add(new String[]{"", String.valueOf(total), String.valueOf(n)});
        return l;
      } finally { zf.close(); }
    } catch (Throwable t) { return null; }
  }

  /** Extrai para uma pasta nova ao lado do zip. Devolve o caminho da pasta, ou "!espaco" / "!invalido". Nunca sobrescreve. */
  public static String zipExtrair(File raiz, String rel) {
    File dest = null;
    try {
      File z = arquivoZip(raiz, rel);
      if (z == null) return "!invalido";
      ZipFile zf = new ZipFile(z);
      try {
        long total = 0; int n = 0;
        for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements(); ) { ZipEntry x = e.nextElement(); if (!x.isDirectory()) { total += Math.max(0, x.getSize()); n++; } }
        if (n == 0 || n > 50000) return "!invalido";
        File pai = z.getParentFile();
        long folga = 50L * 1024 * 1024;
        if (total + folga > pai.getUsableSpace()) return "!espaco";
        String base = z.getName();
        int p = base.lastIndexOf('.');
        if (p > 0) base = base.substring(0, p);
        if (!Galeria.nomeValido(base)) base = "Extraido";
        dest = new File(pai, base);
        for (int k = 2; dest.exists(); k++) dest = new File(pai, base + " (" + k + ")");
        if (!dest.mkdir()) { dest = null; return "!invalido"; }
        String dc = dest.getCanonicalPath() + File.separator;
        long limite = Math.max(total, 1) * 2 + 1024 * 1024, escrito = 0;
        byte[] buf = new byte[64 * 1024];
        for (Enumeration<? extends ZipEntry> e = zf.entries(); e.hasMoreElements(); ) {
          ZipEntry x = e.nextElement();
          if (x.isDirectory()) continue;
          File out = new File(dest, x.getName());
          if (!out.getCanonicalPath().startsWith(dc)) throw new IOException("caminho fora da pasta");
          File op = out.getParentFile();
          if (!op.isDirectory() && !op.mkdirs()) throw new IOException("pasta");
          InputStream in = zf.getInputStream(x);
          FileOutputStream o = new FileOutputStream(out);
          try {
            int k;
            while ((k = in.read(buf)) > 0) {
              escrito += k;
              if (escrito > limite || pai.getUsableSpace() < folga / 2) throw new IOException("grande demais");
              o.write(buf, 0, k);
            }
          } finally { o.close(); in.close(); }
        }
        return Arquivos.rel(raiz, dest);
      } finally { zf.close(); }
    } catch (Throwable t) {
      if (dest != null) apagarArvore(dest, 0);     // só a pasta que esta extração acabou de criar
      return "!invalido";
    }
  }

  private static void apagarArvore(File d, int nivel) {
    File[] fs = nivel > 60 ? null : d.listFiles();
    if (fs != null) for (File f : fs) { if (f.isDirectory() && !Scanner.ehLink(f)) apagarArvore(f, nivel + 1); else f.delete(); }
    d.delete();
  }
  /** Nome livre numa pasta: "base.ext", depois "base (2).ext"… Nunca aponta para algo que já existe. */
  public static File livre(File dir, String base, String ext) {
    if (dir == null || base == null) return null;
    base = base.trim();
    if (base.length() == 0 || base.startsWith(".")) return null;
    if (base.length() > 180) base = base.substring(0, 180);
    for (int i = 1; i < 1000; i++) {
      File f = new File(dir, base + (i == 1 ? "" : " (" + i + ")") + ext);
      if (!f.exists()) return f;
    }
    return null;
  }

  /** Nome livre para uma cópia ao lado do original: "nome (marca).ext", depois "nome (marca 2).ext"… Nunca aponta para algo que já existe. */
  public static File copiaLivre(File original, String marca) {
    String n = original.getName();
    int p = n.lastIndexOf('.');
    String base = p > 0 ? n.substring(0, p) : n, ext = p > 0 ? n.substring(p) : "";
    base = base.replaceFirst(" \\(" + java.util.regex.Pattern.quote(marca) + "( \\d+)?\\)$", "");   // não empilha "(editado) (editado)"
    if (base.length() > 180) base = base.substring(0, 180);
    File dir = original.getParentFile();
    for (int i = 1; i < 1000; i++) {
      File f = new File(dir, base + " (" + marca + (i == 1 ? "" : " " + i) + ")" + ext);
      if (!f.exists()) return f;
    }
    return null;
  }
}
