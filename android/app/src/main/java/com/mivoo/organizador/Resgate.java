package com.mivoo.organizador;

import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Pacotes que chegaram pela metade: descobre se falta pedaço e tira o que já chegou. Só lê; nunca altera o pacote. */
public final class Resgate {
  private Resgate() {}
  private static final int TEMPO = 1 << 16;

  static String tipo(File f) {
    byte[] b = new byte[8];
    try { RandomAccessFile r = new RandomAccessFile(f, "r"); try { if (r.length() < 8) return ""; r.readFully(b); } finally { r.close(); } } catch (IOException e) { return ""; }
    if (b[0] == 'P' && b[1] == 'K' && (b[2] == 3 && b[3] == 4 || b[2] == 5 && b[3] == 6 || b[2] == 7 && b[3] == 8)) return "zip";
    if (b[0] == 'R' && b[1] == 'a' && b[2] == 'r' && b[3] == '!' && b[4] == 0x1A && b[5] == 7) return "rar";
    if (b[0] == '7' && b[1] == 'z' && (b[2] & 255) == 0xBC && (b[3] & 255) == 0xAF) return "7z";
    return "";
  }

  private static long u16(byte[] b, int p) { return (b[p] & 255) | (b[p + 1] & 255) << 8; }
  private static long u32(byte[] b, int p) { return u16(b, p) | u16(b, p + 2) << 16; }
  private static long u64(byte[] b, int p) { return u32(b, p) | u32(b, p + 4) << 32; }

  /** Falta um pedaço do fim? Olha só o começo e o fim do pacote, por isso é rápido. Na dúvida, diz que não. */
  static boolean incompleto(File f) {
    try {
      RandomAccessFile r = new RandomAccessFile(f, "r");
      try {
        String t = tipo(f);
        if (t.equals("zip")) return !fimDoZip(r);
        if (t.equals("7z")) {
          byte[] b = new byte[32];
          if (r.length() < 32) return true;
          r.readFully(b);
          long desl = u64(b, 12), tam = u64(b, 20);
          return desl < 0 || tam < 0 || (desl == 0 && tam == 0 && r.length() > 32) || 32 + desl + tam > r.length();
        }
        if (t.equals("rar")) return rarCortado(r);
        return false;
      } finally { r.close(); }
    } catch (IOException e) { return false; }
  }

  private static boolean fimDoZip(RandomAccessFile r) throws IOException {
    int n = (int) Math.min(r.length(), 65557);
    byte[] b = new byte[n];
    r.seek(r.length() - n); r.readFully(b);
    for (int i = n - 22; i >= 0; i--) if (b[i] == 'P' && b[i + 1] == 'K' && b[i + 2] == 5 && b[i + 3] == 6 && i + 22 + u16(b, i + 20) <= n) return true;
    return false;
  }

  /** Anda de etiqueta em etiqueta até o fim; se alguma promete mais do que existe no arquivo, está cortado. */
  private static boolean rarCortado(RandomAccessFile r) throws IOException {
    long fim = r.length();
    byte[] b = new byte[64];
    r.seek(0); r.readFully(b, 0, 8);
    boolean cinco = b[6] == 1;
    long p = cinco ? 8 : 7;
    for (int k = 0; k < 5000; k++) {
      if (p >= fim) return k > 0 && p > fim;
      int n = (int) Math.min(64, fim - p);
      r.seek(p); r.readFully(b, 0, n);
      if (cinco) {
        int[] q = {4};
        long tam = vint(b, q, n); if (tam < 0) return true;
        long ini = q[0];
        long tp = vint(b, q, n), fl = vint(b, q, n);
        if (tp < 0 || fl < 0) return true;
        if (tp == 5) return false;                 // fim do pacote
        if (tp == 4) return false;                 // etiquetas cifradas: não dá para conferir sem a senha
        long ex = 0, dados = 0;
        if ((fl & 1) != 0) ex = vint(b, q, n);
        if ((fl & 2) != 0) dados = vint(b, q, n);
        if (ex < 0 || dados < 0) return true;
        p += ini + tam + dados;
      } else {
        if (n < 7) return true;
        int tp = b[2] & 255; long fl = u16(b, 3), tam = u16(b, 5);
        if (tp == 0x7B) return false;
        if (tp < 0x72 || tp > 0x7B || tam < 7) return false;
        if (tp == 0x73 && (fl & 0x80) != 0) return false;
        long dados = 0;
        if ((fl & 0x8000) != 0 || tp == 0x74 || tp == 0x7A) { if (n < 11) return true; dados = u32(b, 7); if ((tp == 0x74 || tp == 0x7A) && (fl & 0x100) != 0) { if (n < 36) return true; dados |= u32(b, 32) << 32; } }
        p += tam + dados;
      }
      if (p > fim) return true;
    }
    return false;
  }
  private static long vint(byte[] b, int[] q, int n) {
    long v = 0;
    for (int s = 0; s < 63; s += 7) { if (q[0] >= n) return -1; int x = b[q[0]++] & 255; v |= (long) (x & 127) << s; if ((x & 128) == 0) return v; }
    return -1;
  }

  // ---------- zip: cada arquivo de dentro tem a própria etiqueta ----------

  /** Entrada com contagem e devolução, para achar onde termina cada arquivo de dentro. */
  private static final class Fonte {
    final InputStream in; final byte[] b = new byte[TEMPO]; int p, n; long lidos;
    Fonte(InputStream in) { this.in = in; }
    boolean enche() throws IOException { if (p < n) return true; n = in.read(b); p = 0; if (n <= 0) { n = 0; return false; } return true; }
    int um() throws IOException { if (!enche()) return -1; lidos++; return b[p++] & 255; }
    void tudo(byte[] d, int o, int q) throws IOException { while (q > 0) { if (!enche()) throw new EOFException(); int k = Math.min(q, n - p); System.arraycopy(b, p, d, o, k); p += k; o += k; q -= k; lidos += k; } }
  }

  static void zip(File f, Caixa.Saida s, Caixa.Passo passo) throws Exception {
    long tudo = Math.max(1, f.length());
    Fonte e = new Fonte(new BufferedInputStream(new FileInputStream(f), TEMPO));
    try {
      byte[] h = new byte[30], sai = new byte[TEMPO];
      int janela = 0, achou = 0;
      while (true) {
        // procura a próxima etiqueta "PK 3 4"; normalmente ela está logo aqui
        int c = e.um();
        if (c < 0) break;
        janela = janela << 8 | c;
        if (janela != 0x504B0304) { if (janela == 0x504B0102 && achou > 0) break; continue; }
        janela = 0;
        String nome; long tam, comp, crc; int metodo, sinais;
        try {
          e.tudo(h, 4, 26);
          sinais = (int) u16(h, 6); metodo = (int) u16(h, 8); crc = u32(h, 14); comp = u32(h, 18); tam = u32(h, 22);
          byte[] nb = new byte[(int) u16(h, 26)], xb = new byte[(int) u16(h, 28)];
          e.tudo(nb, 0, nb.length); e.tudo(xb, 0, xb.length);
          nome = texto(nb, (sinais & 0x800) != 0);
          for (int i = 0; i + 4 <= xb.length; ) {      // arquivos acima de 4 GB guardam o tamanho aqui
            int id = (int) u16(xb, i), q = (int) u16(xb, i + 2), w = i + 4;
            if (id == 1 && w + q <= xb.length) { if (tam == 0xFFFFFFFFL && q >= 8) { tam = u64(xb, w); w += 8; q -= 8; } if (comp == 0xFFFFFFFFL && q >= 8) comp = u64(xb, w); }
            i += 4 + (int) u16(xb, i + 2);
          }
        } catch (EOFException x) { break; }
        if ((sinais & 1) != 0) throw new Exception("cifrado");      // cortado e com senha: não dá para recuperar
        boolean depois = (sinais & 8) != 0;
        if (nome.endsWith("/") || nome.length() == 0) continue;
        achou++;
        if (metodo != 8 && metodo != 0) continue;      // formato raro: segue para o próximo
        CRC32 k = new CRC32();
        OutputStream o = s.abre(nome, depois && tam == 0 ? -1 : tam);
        boolean inteiro = false;
        long n = 0;
        try {
          if (metodo == 8) {
            Inflater inf = new Inflater(true);
            try {
              while (!inf.finished()) {
                if (inf.needsInput()) { if (!e.enche()) break; inf.setInput(e.b, e.p, e.n - e.p); int q = e.n - e.p; e.p = e.n; e.lidos += q; }
                int q = inf.inflate(sai);
                if (q > 0) { k.update(sai, 0, q); o.write(sai, 0, q); n += q; }
                else if (inf.needsDictionary()) break;
                if (!passo.anda(Math.min(1, (double) e.lidos / tudo))) throw new Exception("cancelado");
              }
              inteiro = inf.finished();
              int sobra = inf.getRemaining(); e.p -= sobra; e.lidos -= sobra;
            } catch (DataFormatException x) { inteiro = false; }
            finally { inf.end(); }
          } else if (!depois || comp > 0) {
            long falta = comp;
            while (falta > 0 && e.enche()) { int q = (int) Math.min(falta, e.n - e.p); k.update(e.b, e.p, q); o.write(e.b, e.p, q); e.p += q; e.lidos += q; falta -= q; n += q; if (!passo.anda(Math.min(1, (double) e.lidos / tudo))) throw new Exception("cancelado"); }
            inteiro = falta == 0;
          } else {
            // sem compressão e sem tamanho na frente: vai até a etiqueta do fim bater com o que já saiu
            int j = 0, x; byte[] g = new byte[4]; java.util.ArrayDeque<Integer> fila = new java.util.ArrayDeque<Integer>();
            byte[] lote = new byte[TEMPO]; int nl = 0;
            while ((x = e.um()) >= 0) {
              j = j << 8 | x; fila.add(x);
              if (fila.size() > 4) { lote[nl++] = (byte) (int) fila.poll(); if (nl == lote.length) { k.update(lote, 0, nl); o.write(lote, 0, nl); n += nl; nl = 0; if (!passo.anda(Math.min(1, (double) e.lidos / tudo))) throw new Exception("cancelado"); } }
              if (j == 0x504B0708) {
                CRC32 k2 = k; k2.update(lote, 0, nl); o.write(lote, 0, nl); n += nl; nl = 0;
                byte[] r = new byte[12];
                try { e.tudo(r, 0, 12); } catch (EOFException y) { fila.clear(); break; }
                if (u32(r, 0) == k.getValue() && u32(r, 4) == (n & 0xFFFFFFFFL)) { inteiro = true; fila.clear(); break; }
                for (int q2 : fila) lote[nl++] = (byte) q2; fila.clear();
                for (byte y : r) { lote[nl++] = y; }
                j = 0;
              }
            }
            for (int q2 : fila) lote[nl++] = (byte) q2;
            if (nl > 0) { k.update(lote, 0, nl); o.write(lote, 0, nl); n += nl; }
            depois = false; crc = k.getValue();
          }
          if (inteiro && depois) {
            byte[] r = new byte[4];
            try { e.tudo(r, 0, 4); if (u32(r, 0) == 0x08074B50L) e.tudo(r, 0, 4); crc = u32(r, 0); } catch (EOFException x) { crc = k.getValue(); }   // só faltou a conferência
          }
          if (inteiro && crc != k.getValue()) inteiro = false;
        } finally { s.fecha(inteiro); }
      }
      if (achou == 0) throw new Exception("quebrado");
    } finally { e.in.close(); }
  }
  private static String texto(byte[] b, boolean utf) throws IOException {
    String u = new String(b, "UTF-8");
    return utf || u.indexOf('\uFFFD') < 0 ? u : new String(b, "ISO-8859-1");
  }

  // ---------- garimpo: achar fotos, vídeos e documentos num bolo de dados sem nomes ----------

  /** Procura no arquivo "bolo" e entrega cada achado com um nome genérico. */
  static void garimpar(File bolo, Caixa.Saida s, Caixa.Passo passo) throws Exception {
    Janela j = new Janela(bolo);
    try {
      int[] conta = new int[5];
      long p = 0, fim = j.tam;
      while (p < fim - 8) {
        String[] t = {""};
        long ate = medir(j, p, t);
        if (ate > p + 100) {
          int g = t[0].equals("jpg") || t[0].equals("png") || t[0].equals("gif") || t[0].equals("webp") ? 0 : t[0].equals("mp4") || t[0].equals("mov") ? 1 : t[0].equals("pdf") ? 2 : t[0].equals("wav") ? 3 : 4;
          String[] nm = {"foto", "video", "pdf", "audio", "documento"};
          OutputStream o = s.abre(nm[g] + " " + (++conta[g]) + "." + t[0], ate - p);
          try { j.copiar(p, ate, o, passo); } finally { s.fecha(true); }
          p = ate;
        } else p++;
        if ((p & 0xFFFF) == 0 && !passo.anda((double) p / fim)) throw new Exception("cancelado");
      }
    } finally { j.fechar(); }
  }

  private static final class Janela {
    final RandomAccessFile r; final long tam; final byte[] b = new byte[1 << 18]; long ini = -1; int n;
    Janela(File f) throws IOException { r = new RandomAccessFile(f, "r"); tam = r.length(); }
    int em(long p) throws IOException {
      if (p < 0 || p >= tam) return -1;
      if (ini < 0 || p < ini || p >= ini + n) { ini = Math.max(0, p - 64); r.seek(ini); n = 0; int q = (int) Math.min(b.length, tam - ini); r.readFully(b, 0, q); n = q; }
      return b[(int) (p - ini)] & 255;
    }
    boolean eh(long p, String s) throws IOException { for (int i = 0; i < s.length(); i++) if (em(p + i) != s.charAt(i)) return false; return true; }
    long be32(long p) throws IOException { return (long) em(p) << 24 | em(p + 1) << 16 | em(p + 2) << 8 | em(p + 3); }
    long le32(long p) throws IOException { return em(p) | em(p + 1) << 8 | em(p + 2) << 16 | (long) em(p + 3) << 24; }
    void copiar(long a, long z, OutputStream o, Caixa.Passo passo) throws Exception {
      byte[] c = new byte[TEMPO]; r.seek(a);
      while (a < z) { int q = (int) Math.min(c.length, z - a); r.readFully(c, 0, q); o.write(c, 0, q); a += q; if (!passo.anda((double) a / tam)) throw new Exception("cancelado"); }
      ini = -1;
    }
    void fechar() throws IOException { r.close(); }
  }

  /** Se um arquivo conhecido começa em p e está inteiro, devolve onde ele termina; senão, -1. */
  private static long medir(Janela j, long p, String[] t) throws IOException {
    int a = j.em(p);
    if (a == 0xFF && j.em(p + 1) == 0xD8 && j.em(p + 2) == 0xFF) { t[0] = "jpg"; return jpg(j, p + 2); }
    if (a == 0x89 && j.eh(p + 1, "PNG\r\n")) {
      t[0] = "png";
      for (long q = p + 8; q + 12 <= j.tam; ) { long n = j.be32(q); if (n < 0 || n > j.tam) return -1; boolean f = j.eh(q + 4, "IEND"); q += 12 + n; if (f) return q <= j.tam ? q : -1; }
      return -1;
    }
    if (a == 'R' && j.eh(p, "RIFF")) { t[0] = j.eh(p + 8, "WEBP") ? "webp" : j.eh(p + 8, "WAVE") ? "wav" : ""; long q = p + 8 + j.le32(p + 4); q += q - p & 1; return t[0].length() > 0 && q <= j.tam ? q : -1; }
    if (a == '%' && j.eh(p, "%PDF-")) { t[0] = "pdf"; return pdf(j, p); }
    if (a == 'P' && j.eh(p, "PK\3\4")) return zipDentro(j, p, t);
    if (a == 0 && j.eh(p + 4, "ftyp")) { t[0] = j.eh(p + 8, "qt  ") ? "mov" : "mp4"; return mp4(j, p); }
    return -1;
  }
  private static long jpg(Janela j, long q) throws IOException {
    boolean viuQuadro = false;
    while (q + 4 <= j.tam) {
      if (j.em(q) != 0xFF) return -1;
      int m = j.em(q + 1);
      if (m == 0xFF) { q++; continue; }
      if (m == 0xD9) return viuQuadro ? q + 2 : -1;
      if (m >= 0xD0 && m <= 0xD7 || m == 1) { q += 2; continue; }
      if (m < 0xC0) return -1;
      int n = j.em(q + 2) << 8 | j.em(q + 3);
      if (n < 2) return -1;
      if (m >= 0xC0 && m <= 0xCF && m != 0xC4 && m != 0xC8 && m != 0xCC) viuQuadro = true;
      q += 2 + n;
      if (m == 0xDA) {        // imagem em si: vai até a próxima marca de verdade
        while (true) { int x = j.em(q); if (x < 0) return -1; if (x == 0xFF) { int y = j.em(q + 1); if (y < 0) return -1; if (y != 0 && !(y >= 0xD0 && y <= 0xD7) && y != 0xFF) break; } q++; }
      }
    }
    return q + 2 == j.tam && j.em(q) == 0xFF && j.em(q + 1) == 0xD9 && viuQuadro ? q + 2 : -1;
  }
  private static long pdf(Janela j, long p) throws IOException {
    long bom = -1;
    for (long q = p + 5; q < j.tam; q++) {
      if (j.em(q) != '%' || !j.eh(q, "%%EOF")) continue;
      bom = q + 5;
      long w = bom;
      while (j.em(w) == '\r' || j.em(w) == '\n' || j.em(w) == ' ') w++;
      // PDF salvo por cima continua depois desta marca: "12 0 obj" ou "xref"
      long d = w; while (j.em(d) >= '0' && j.em(d) <= '9') d++;
      boolean segue = j.eh(w, "xref") || d > w && j.em(d) == ' ' && j.em(d + 1) >= '0' && j.em(d + 1) <= '9';
      if (!segue) { if (j.em(bom) == '\r') bom++; if (j.em(bom) == '\n') bom++; return bom; }
      q = bom;
    }
    return -1;      // começou a parte nova e ela não chegou inteira
  }
  private static long zipDentro(Janela j, long p, String[] t) throws IOException {
    t[0] = "zip";
    for (long q = p + 30; q + 22 <= j.tam; q++) {
      if (j.em(q) != 'P' || j.em(q + 1) != 'K') continue;
      if (j.eh(q, "PK\3\4") || j.eh(q, "PK\1\2")) { long w = q + (j.em(q + 2) == 1 ? 46 : 30); if (j.eh(w, "word/")) t[0] = "docx"; else if (j.eh(w, "xl/")) t[0] = "xlsx"; else if (j.eh(w, "ppt/")) t[0] = "pptx"; }
      // o índice do fim precisa apontar para dentro deste mesmo pacote
      if (j.eh(q, "PK\5\6") && p + j.le32(q + 16) + j.le32(q + 12) == q) { long f = q + 22 + (j.em(q + 20) | j.em(q + 21) << 8); return f <= j.tam ? f : -1; }
    }
    return -1;
  }
  private static long mp4(Janela j, long p) throws IOException {
    boolean moov = false; long q = p;
    while (q + 8 <= j.tam) {
      StringBuilder b = new StringBuilder(); for (int i = 4; i < 8; i++) b.append((char) j.em(q + i));
      if (" ftyp moov mdat free skip wide uuid meta moof mfra sidx styp ".indexOf(" " + b + " ") < 0 || q > p && b.toString().equals("ftyp")) break;
      long n = j.be32(q);
      if (n == 1) n = j.be32(q + 8) << 32 | j.be32(q + 12);
      if (n < 8 || q + n > j.tam) return -1;
      if (b.toString().equals("moov")) moov = true;
      q += n;
    }
    return moov ? q : -1;
  }
}
