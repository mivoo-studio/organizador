package com.mivoo.organizador;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Extrai um pacote para uma pasta nova ao lado dele, sem sobrescrever nada e sem deixar nenhum nome sair da pasta. */
public final class Desempacota {
  private Desempacota() {}
  private static final long FOLGA = 50L << 20;

  public static final class Achado { public String nome; public long tam; public boolean inteiro; }
  public static final class Fim { public File pasta; public int inteiros, pedacos, ruins; }

  /** Passa pelo pacote inteiro sem gravar nada, só para dizer o que dá para tirar. */
  public static List<Achado> conferir(Caixa c, File pacote, String senha, Caixa.Passo passo) throws Exception {
    final List<Achado> l = new ArrayList<Achado>();
    c.extrair(pacote, senha, new Caixa.Saida() {
      Achado a;
      public OutputStream abre(String nome, long tam) { a = new Achado(); a.nome = nome; final Achado x = a; return new OutputStream() { public void write(int b) { x.tam++; } public void write(byte[] b, int i, int n) { x.tam += n; } }; }
      public void fecha(boolean inteiro) { a.inteiro = inteiro; if (inteiro || a.tam > 0) l.add(a); }
    }, passo);
    return l;
  }

  /** Nome seguro dentro da pasta: sem "..", sem raiz, sem os sinais que o Android recusa. */
  static String limpo(String nome) {
    StringBuilder r = new StringBuilder();
    for (String s : nome.replace('\\', '/').split("/")) {
      s = s.replaceAll("[\\x00-\\x1f:*?\"<>|]", "_").trim();
      if (s.length() == 0 || s.equals(".") || s.equals("..")) continue;
      byte[] b; try { b = s.getBytes("UTF-8"); } catch (IOException e) { continue; }
      if (b.length > 230) { int p = s.lastIndexOf('.'); String ex = p > 0 && s.length() - p < 12 ? s.substring(p) : ""; s = s.substring(0, Math.min(s.length(), 60)) + ex; }
      if (r.length() > 0) r.append('/');
      r.append(s);
    }
    return r.length() == 0 ? "sem nome" : r.toString();
  }

  /** Erros na mensagem: "senha", "quebrado", "cancelado", "espaco". Se falhar, apaga só a pasta que ele mesmo criou. */
  public static Fim extrair(Caixa c, File pacote, String senha, final boolean pedacos, Caixa.Passo passo) throws Exception {
    final File pai = pacote.getParentFile();
    String base = pacote.getName();
    int p = base.lastIndexOf('.');
    if (p > 0) base = base.substring(0, p);
    base = base.replaceFirst("(?i)\\.part0*1$", "");
    if (!Galeria.nomeValido(base)) base = "Extraido";
    File d = new File(pai, base);
    for (int k = 2; d.exists(); k++) d = new File(pai, base + " (" + k + ")");
    if (!d.mkdir()) throw new Exception("quebrado");
    final File dest = d;
    final String dc = dest.getCanonicalPath() + File.separator;
    final Fim fim = new Fim(); fim.pasta = dest;
    boolean deu = false;
    try {
      c.extrair(pacote, senha, new Caixa.Saida() {
        File f; OutputStream o; long n, conta;
        public OutputStream abre(String nome, long tam) throws IOException {
          if (fim.inteiros + fim.pedacos > 100000) throw new IOException("espaco");
          if (tam > 0 && tam + FOLGA > pai.getUsableSpace()) throw new IOException("espaco");
          String l = limpo(nome);
          f = new File(dest, l);
          File op = f.getParentFile();
          while (op != null && !op.equals(dest) && op.exists() && !op.isDirectory()) op = op.getParentFile();
          if (op != f.getParentFile()) { f = new File(dest, f.getName()); op = dest; }
          if (!f.getCanonicalPath().startsWith(dc)) throw new IOException("caminho");
          if (!f.getParentFile().isDirectory() && !f.getParentFile().mkdirs()) throw new IOException("pasta");
          if (f.exists()) f = outro(f, "");
          n = 0;
          o = new BufferedOutputStream(new FileOutputStream(f), 1 << 16);
          return new OutputStream() {
            public void write(int b) throws IOException { o.write(b); n++; }
            public void write(byte[] b, int i, int q) throws IOException {
              conta += q;
              if (conta > 8L << 20) { conta = 0; if (pai.getUsableSpace() < FOLGA) throw new IOException("espaco"); }
              o.write(b, i, q); n += q;
            }
          };
        }
        public void fecha(boolean inteiro) throws IOException {
          o.close();
          if (inteiro) { fim.inteiros++; return; }
          if (n == 0 || !pedacos) { f.delete(); fim.ruins++; return; }
          fim.pedacos++;
          f.renameTo(outro(f, " (incompleto)"));
        }
      }, passo);
      if (fim.inteiros + fim.pedacos == 0) throw new Exception("quebrado");
      deu = true;
      vazias(dest, dest, 0);
      return fim;
    } catch (Exception e) {
      for (Throwable t = e; t != null; t = t.getCause()) if ("espaco".equals(t.getMessage())) throw new Exception("espaco");
      throw e;
    } finally { if (!deu) apagar(dest, 0); }
  }
  private static File outro(File f, String marca) {
    String n = f.getName(); int p = n.lastIndexOf('.');
    String b = p > 0 ? n.substring(0, p) : n, e = p > 0 ? n.substring(p) : "";
    File r = new File(f.getParentFile(), b + marca + e);
    for (int k = 2; r.exists(); k++) r = new File(f.getParentFile(), b + marca + " (" + k + ")" + e);
    return r;
  }
  private static void vazias(File raiz, File d, int nivel) { File[] fs = nivel > 60 ? null : d.listFiles(); if (fs == null) return; for (File f : fs) if (f.isDirectory()) vazias(raiz, f, nivel + 1); if (!d.equals(raiz)) { fs = d.listFiles(); if (fs != null && fs.length == 0) d.delete(); } }
  private static void apagar(File d, int nivel) { File[] fs = nivel > 60 ? null : d.listFiles(); if (fs != null) for (File f : fs) { if (f.isDirectory() && !Scanner.ehLink(f)) apagar(f, nivel + 1); else f.delete(); } d.delete(); }
}
