package com.mivoo.organizador;

import com.github.junrar.Archive;
import com.github.junrar.rarfile.FileHeader;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.exception.ZipException;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.AesKeyStrength;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import org.apache.commons.compress.PasswordRequiredException;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.sevenz.SevenZMethod;
import org.apache.commons.compress.archivers.sevenz.SevenZMethodConfiguration;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;
import org.tukaani.xz.LZMA2InputStream;
import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.LZMAInputStream;

/** zip por zip4j, rar por junrar e 7z por commons-compress. Pacote cortado vai para o Resgate. */
public class CaixaLibs implements Caixa {
  private static final int MEM_KB = 200 * 1024;

  private static boolean senhaErrada(Throwable t) {
    for (Throwable x = t; x != null; x = x.getCause()) {
      String n = x.getClass().getSimpleName(), m = String.valueOf(x.getMessage()).toLowerCase(Locale.US);
      if (x instanceof PasswordRequiredException || n.contains("Encrypted") || n.contains("Password") || m.contains("password") || m.equals("senha")) return true;
      if (x instanceof ZipException && ((ZipException) x).getType() == ZipException.Type.WRONG_PASSWORD) return true;
    }
    return false;
  }
  private static Exception traduz(Throwable t, boolean comSenha) {
    if ("cancelado".equals(t.getMessage())) return new Exception("cancelado");
    if ("cifrado".equals(t.getMessage())) return new Exception("cifrado");
    if (t instanceof Parou) return new Exception("saida", t);
    if (senhaErrada(t)) return new Exception("senha");
    return new Exception("quebrado", t);
  }
  /** Erro de quem está gravando (falta de espaço, por exemplo): não é defeito do pacote. */
  private static final class Parou extends RuntimeException { Parou(Throwable t) { super(t.getMessage(), t); } }

  public List<Item> listar(File f, String senha) throws Exception {
    List<Item> l = new ArrayList<Item>();
    String t = Resgate.tipo(f);
    try {
      if (t.equals("zip")) {
        ZipFile z = new ZipFile(f);
        try {
          if (z.isEncrypted() && senha == null) throw new Exception("senha");
          for (net.lingala.zip4j.model.FileHeader h : z.getFileHeaders()) if (!h.isDirectory()) l.add(new Item(h.getFileName(), h.getUncompressedSize()));
        } finally { z.close(); }
      } else if (t.equals("rar")) {
        Archive a = new Archive(f, senha);
        try {
          for (FileHeader h : a.getFileHeaders()) { if (h.isDirectory()) continue; if (h.isEncrypted() && senha == null) throw new Exception("senha"); l.add(new Item(h.getFileName().replace('\\', '/'), h.getFullUnpackSize())); }
        } finally { a.close(); }
      } else if (t.equals("7z")) {
        SevenZFile z = abre7z(f, senha);
        try {
          for (SevenZArchiveEntry e : z.getEntries()) if (!e.isDirectory()) { l.add(new Item(e.getName(), e.getSize())); }
          if (senha == null) { SevenZArchiveEntry e; while ((e = z.getNextEntry()) != null) if (e.hasStream()) { z.read(); break; } }     // o 7z pode ter só o conteúdo protegido
        } finally { z.close(); }
      } else throw new Exception("quebrado");
    } catch (Throwable x) { throw traduz(x, senha != null); }
    return l;
  }
  private static SevenZFile abre7z(File f, String senha) throws IOException {
    SevenZFile.Builder b = SevenZFile.builder().setFile(f).setMaxMemoryLimitKb(MEM_KB);
    if (senha != null) b.setPassword(senha.toCharArray());
    return b.get();
  }

  private static void copia(InputStream in, OutputStream o, long[] feito, double tudo, Passo p) throws Exception {
    byte[] b = new byte[1 << 16]; int k;
    while ((k = in.read(b)) > 0) { try { o.write(b, 0, k); } catch (IOException x) { throw new Parou(x); } feito[0] += k; if (!p.anda(Math.min(1, feito[0] / tudo))) throw new Exception("cancelado"); }
  }

  public void extrair(File f, String senha, Saida s, Passo passo) throws Exception {
    String t = Resgate.tipo(f);
    boolean cortado = Resgate.incompleto(f);
    long[] feito = {0};
    try {
      if (t.equals("zip")) {
        if (cortado) { Resgate.zip(f, s, passo); return; }
        ZipFile z = new ZipFile(f);
        boolean indice = true;
        try { z.getFileHeaders(); } catch (Throwable x) { indice = false; }
        if (!indice) { z.close(); Resgate.zip(f, s, passo); return; }      // o índice do fim está estragado: vai pelas etiquetas
        try {
          if (senha != null) z.setPassword(senha.toCharArray());
          double tudo = 1; for (net.lingala.zip4j.model.FileHeader h : z.getFileHeaders()) tudo += h.getUncompressedSize();
          for (net.lingala.zip4j.model.FileHeader h : z.getFileHeaders()) {
            if (h.isDirectory()) continue;
            InputStream in = z.getInputStream(h);
            boolean ok = false;
            OutputStream o = s.abre(h.getFileName(), h.getUncompressedSize());
            try { copia(in, o, feito, tudo, passo); ok = true; }
            catch (Exception x) { if (x instanceof Parou || senhaErrada(x) || "cancelado".equals(x.getMessage())) throw x; }   // um arquivo ruim não impede os outros
            finally { s.fecha(ok); try { in.close(); } catch (Throwable y) { } }
          }
        } finally { z.close(); }
      } else if (t.equals("rar")) {
        Archive a = new Archive(f, senha);
        try {
          List<FileHeader> hs = a.getFileHeaders();
          double tudo = 1; for (FileHeader h : hs) tudo += h.getFullUnpackSize();
          final double total = tudo; final Passo pp = passo;
          for (FileHeader h : hs) {
            if (h.isDirectory()) continue;
            final OutputStream o = s.abre(h.getFileName().replace('\\', '/'), h.getFullUnpackSize());
            final long[] fe = feito;
            OutputStream vigia = new OutputStream() {
              public void write(int b) throws IOException { write(new byte[] {(byte) b}, 0, 1); }
              public void write(byte[] b, int i, int n) throws IOException {
                try { o.write(b, i, n); } catch (IOException x) { throw new Parou(x); }
                fe[0] += n; if (!pp.anda(Math.min(1, fe[0] / total))) throw new Parou(new Exception("cancelado"));
              }
            };
            boolean ok = false;
            try { a.extractFile(h, vigia); ok = true; }
            catch (Throwable x) { for (Throwable y = x; y != null; y = y.getCause()) if (y instanceof Parou) throw y; if (!cortado && senhaErrada(x)) throw x; }
            finally { s.fecha(ok); }
          }
        } finally { a.close(); }
      } else if (t.equals("7z")) {
        if (cortado) { bolo7z(f, s, passo); return; }
        SevenZFile z = abre7z(f, senha);
        try {
          double tudo = 1; for (SevenZArchiveEntry e : z.getEntries()) tudo += e.getSize();
          SevenZArchiveEntry e;
          while ((e = z.getNextEntry()) != null) {
            if (e.isDirectory()) continue;
            boolean ok = false;
            OutputStream o = s.abre(e.getName(), e.getSize());
            final SevenZFile zz = z;
            InputStream in = new InputStream() { public int read() throws IOException { return zz.read(); } public int read(byte[] b, int i, int n) throws IOException { return zz.read(b, i, n); } };
            try { if (e.hasStream()) copia(in, o, feito, tudo, passo); ok = true; } finally { s.fecha(ok); }
          }
        } finally { z.close(); }
      } else throw new Exception("quebrado");
    } catch (Throwable x) {
      // conteúdo do 7z cifrado com a senha errada vira lixo na hora de abrir
      if (t.equals("7z") && senha != null && feito[0] == 0 && !(x instanceof Parou) && !"cancelado".equals(x.getMessage())) throw new Exception("senha");
      throw traduz(x, senha != null);
    }
  }

  /** 7z cortado: a lista de nomes ficava no fim. Descompacta o bolo de dados e garimpa o que dá para reconhecer. */
  private static void bolo7z(File f, Saida s, final Passo passo) throws Exception {
    File bolo = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
    Passo a = new Passo() { public boolean anda(double p) { return passo.anda(p * .6); } }, b = new Passo() { public boolean anda(double p) { return passo.anda(.6 + p * .4); } };
    try {
      long saiu = 0;
      for (int modo = 0; modo < 2 && saiu < 1024; modo++) {
        FileInputStream fi = new FileInputStream(f);
        OutputStream o = new java.io.BufferedOutputStream(new FileOutputStream(bolo), 1 << 16);
        saiu = 0;
        try {
          long k = 32; while (k > 0) { long q = fi.skip(k); if (q <= 0) break; k -= q; }
          final long[] lido = {0}; final InputStream dentro = new BufferedInputStream(fi, 1 << 16);
          InputStream conta = new InputStream() { public int read() throws IOException { int x = dentro.read(); if (x >= 0) lido[0]++; return x; } public int read(byte[] x, int i, int n) throws IOException { int q = dentro.read(x, i, n); if (q > 0) lido[0] += q; return q; } };
          byte[] m = new byte[1 << 16];
          boolean mais = true;
          while (mais) {
            long antes = saiu;
            try {
              InputStream x = modo == 0 ? new LZMA2InputStream(conta, 64 << 20) : new LZMAInputStream(conta, -1, (byte) 0x5D, 32 << 20);
              int q;
              while ((q = x.read(m)) > 0) {
                saiu += q; o.write(m, 0, q);
                if ((saiu & 0xFFFFF) < q) { if (!a.anda(Math.min(1, lido[0] / (double) f.length()))) throw new Exception("cancelado"); if (f.getParentFile().getUsableSpace() < 50L << 20) throw new Parou(new IOException("espaco")); }
              }
            } catch (IOException x) { mais = false; }
            if (saiu == antes) mais = false;
          }
        } finally { o.close(); fi.close(); }
      }
      if (saiu < 1024) throw new Exception("quebrado");
      Resgate.garimpar(bolo, s, b);
    } finally { bolo.delete(); }
  }

  // ---------- compactar ----------

  private static void junta(File f, String nome, List<Object[]> l, int nivel) {
    if (f.isDirectory()) {
      if (nivel > 60 || Scanner.ehLink(f)) return;
      File[] fs = f.listFiles();
      if (fs == null || fs.length == 0) { l.add(new Object[] {f, nome + "/"}); return; }
      Arrays.sort(fs);
      for (File x : fs) if (!x.getName().startsWith(".organizador-")) junta(x, nome + "/" + x.getName(), l, nivel + 1);
    } else l.add(new Object[] {f, nome});
  }
  private static boolean jaLeve(String n) {
    int p = n.lastIndexOf('.');
    return p > 0 && " jpg jpeg heic heif webp png mp4 mov m4v 3gp mkv webm mp3 m4a aac ogg opus zip rar 7z apk docx xlsx pptx ".contains(" " + n.substring(p + 1).toLowerCase(Locale.US) + " ");
  }

  public void compactar(List<File> itens, File destino, String formato, int nivel, String senha, Passo passo) throws Exception {
    List<Object[]> l = new ArrayList<Object[]>();
    for (File f : itens) junta(f, f.getName(), l, 0);
    if (l.isEmpty()) throw new Exception("nada");
    double tudo = 1; for (Object[] x : l) tudo += ((File) x[0]).length();
    long[] feito = {0};
    if (formato.equals("7z")) {
      SevenZOutputFile z = senha == null ? new SevenZOutputFile(destino) : new SevenZOutputFile(destino, senha.toCharArray());
      try {
        LZMA2Options op = new LZMA2Options(nivel == 0 ? 1 : nivel == 1 ? 4 : 6);
        if (nivel == 2) op.setNiceLen(273);
        for (Object[] x : l) {
          File f = (File) x[0]; String n = (String) x[1];
          SevenZArchiveEntry e = z.createArchiveEntry(f, n);
          if (!f.isDirectory()) e.setContentMethods(Collections.singletonList(jaLeve(n) && nivel < 2 ? new SevenZMethodConfiguration(SevenZMethod.COPY) : new SevenZMethodConfiguration(SevenZMethod.LZMA2, op)));
          z.putArchiveEntry(e);
          if (!f.isDirectory()) {
            InputStream in = new FileInputStream(f);
            try { byte[] b = new byte[1 << 16]; int k; while ((k = in.read(b)) > 0) { z.write(b, 0, k); feito[0] += k; if (!passo.anda(Math.min(1, feito[0] / tudo))) throw new Exception("cancelado"); } } finally { in.close(); }
          }
          z.closeArchiveEntry();
        }
        z.finish();
      } finally { z.close(); }
      return;
    }
    ZipOutputStream z = new ZipOutputStream(new java.io.BufferedOutputStream(new FileOutputStream(destino), 1 << 16), senha == null ? null : senha.toCharArray());
    try {
      for (Object[] x : l) {
        File f = (File) x[0]; String n = (String) x[1];
        ZipParameters p = new ZipParameters();
        p.setFileNameInZip(n); p.setLastModifiedFileTime(Math.max(315619200000L, f.lastModified()));
        if (!f.isDirectory()) {
          p.setCompressionMethod(CompressionMethod.DEFLATE);
          p.setCompressionLevel(jaLeve(n) && nivel < 2 || nivel == 0 ? CompressionLevel.FASTEST : nivel == 1 ? CompressionLevel.NORMAL : CompressionLevel.ULTRA);
          p.setEntrySize(f.length());
          if (senha != null) { p.setEncryptFiles(true); p.setEncryptionMethod(EncryptionMethod.AES); p.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256); }
        } else p.setCompressionMethod(CompressionMethod.STORE);
        z.putNextEntry(p);
        if (!f.isDirectory()) { InputStream in = new FileInputStream(f); try { copia(in, z, feito, tudo, passo); } finally { in.close(); } }
        z.closeEntry();
      }
    } finally { z.close(); }
  }
}
