package com.mivoo.organizador;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Monta um PDF com uma foto por página. As fotos JPEG entram como estão (sem perder qualidade nem recomprimir);
 * o arquivo é escrito aos poucos, sem carregar as fotos na memória.
 */
public final class PdfFotos {
  private PdfFotos() { }

  /** Uma página: o arquivo JPEG, as medidas lidas dele e o giro (0, 90, 180 ou 270) para ficar em pé. */
  public static final class Pagina {
    public final File jpeg; public final int larg, alt, cores, giro;
    Pagina(File f, int l, int a, int c, int g) { jpeg = f; larg = l; alt = a; cores = c; giro = g; }
  }

  /** Lê largura, altura e número de cores direto do cabeçalho do JPEG. Devolve null se não for um JPEG que o PDF aceite. */
  public static Pagina ler(File f, int giro) {
    InputStream in = null;
    try {
      in = new java.io.BufferedInputStream(new FileInputStream(f));
      if (in.read() != 0xFF || in.read() != 0xD8) return null;
      while (true) {
        int b = in.read();
        if (b < 0) return null;
        if (b != 0xFF) continue;
        int m = in.read();
        while (m == 0xFF) m = in.read();
        if (m < 0) return null;
        if (m == 0xD8 || m == 0x01 || (m >= 0xD0 && m <= 0xD7)) continue;
        if (m == 0xD9 || m == 0xDA) return null;
        int tam = (in.read() << 8) | in.read();
        if (tam < 2) return null;
        boolean sof = m >= 0xC0 && m <= 0xCF && m != 0xC4 && m != 0xC8 && m != 0xCC;
        if (sof) {
          in.read();
          int alt = (in.read() << 8) | in.read(), larg = (in.read() << 8) | in.read(), cores = in.read();
          if (larg <= 0 || alt <= 0 || (cores != 1 && cores != 3 && cores != 4)) return null;
          int g = ((giro % 360) + 360) % 360;
          return new Pagina(f, larg, alt, cores, g % 90 == 0 ? g : 0);
        }
        long falta = tam - 2;
        while (falta > 0) { long k = in.skip(falta); if (k <= 0) { if (in.read() < 0) return null; k = 1; } falta -= k; }
      }
    } catch (IOException e) { return null; }
    finally { try { if (in != null) in.close(); } catch (IOException e) { } }
  }

  /** Escreve o PDF em "saida" (que não pode existir). Cada página tem a largura de uma folha A4 e a altura da foto. */
  public static boolean escrever(List<Pagina> pags, File saida) {
    if (pags == null || pags.isEmpty() || saida.exists()) return false;
    Contador o = null;
    try {
      o = new Contador(new BufferedOutputStream(new FileOutputStream(saida), 1 << 16));
      int n = pags.size(), total = 2 + n * 3;
      long[] pos = new long[total + 1];
      o.txt("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n");
      pos[1] = o.n; o.txt("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
      StringBuilder kids = new StringBuilder();
      for (int i = 0; i < n; i++) kids.append(3 + i * 3).append(" 0 R ");
      pos[2] = o.n; o.txt("2 0 obj\n<< /Type /Pages /Count " + n + " /Kids [ " + kids + "] >>\nendobj\n");
      for (int i = 0; i < n; i++) {
        Pagina p = pags.get(i);
        int pg = 3 + i * 3, ct = pg + 1, im = pg + 2;
        // a folha é desenhada no sentido do arquivo; o /Rotate deixa em pé na tela
        boolean deitada = p.giro == 90 || p.giro == 270;
        double vl = deitada ? p.alt : p.larg, va = deitada ? p.larg : p.alt;     // como a pessoa vê
        double escala = (vl >= va ? 842.0 : 595.0) / vl;
        double w = p.larg * escala, h = p.alt * escala;
        String conteudo = "q " + num(w) + " 0 0 " + num(h) + " 0 0 cm /Im0 Do Q\n";
        pos[pg] = o.n;
        o.txt(pg + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + num(w) + " " + num(h) + "] /Rotate " + p.giro
            + " /Resources << /XObject << /Im0 " + im + " 0 R >> >> /Contents " + ct + " 0 R >>\nendobj\n");
        pos[ct] = o.n; o.txt(ct + " 0 obj\n<< /Length " + conteudo.length() + " >>\nstream\n" + conteudo + "endstream\nendobj\n");
        pos[im] = o.n;
        String cs = p.cores == 1 ? "/DeviceGray" : p.cores == 4 ? "/DeviceCMYK /Decode [1 0 1 0 1 0 1 0]" : "/DeviceRGB";
        o.txt(im + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + p.larg + " /Height " + p.alt + " /ColorSpace " + cs
            + " /BitsPerComponent 8 /Filter /DCTDecode /Length " + p.jpeg.length() + " >>\nstream\n");
        FileInputStream in = new FileInputStream(p.jpeg);
        try { byte[] b = new byte[1 << 16]; int k; while ((k = in.read(b)) > 0) o.write(b, 0, k); } finally { in.close(); }
        o.txt("\nendstream\nendobj\n");
      }
      long xref = o.n;
      StringBuilder x = new StringBuilder("xref\n0 " + (total + 1) + "\n0000000000 65535 f \n");
      for (int i = 1; i <= total; i++) x.append(String.format(java.util.Locale.US, "%010d 00000 n \n", pos[i]));
      x.append("trailer\n<< /Size ").append(total + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
      o.txt(x.toString());
      o.flush();
      o.close(); o = null;
      return true;
    } catch (IOException e) {
      try { if (o != null) o.close(); } catch (IOException e2) { }
      saida.delete();
      return false;
    }
  }

  private static String num(double v) { return String.format(java.util.Locale.US, "%.2f", v); }

  /** Lista de páginas vazia, pronta para encher. */
  public static List<Pagina> lista() { return new ArrayList<Pagina>(); }

  private static final class Contador extends java.io.FilterOutputStream {
    long n;
    Contador(OutputStream o) { super(o); }
    @Override public void write(int b) throws IOException { out.write(b); n++; }
    @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); n += len; }
    void txt(String s) throws IOException { byte[] b = s.getBytes("ISO-8859-1"); write(b, 0, b.length); }
  }
}
