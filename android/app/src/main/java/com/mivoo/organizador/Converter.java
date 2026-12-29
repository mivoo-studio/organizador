package com.mivoo.organizador;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.media.ExifInterface;
import android.os.ParcelFileDescriptor;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;

/**
 * Conversões feitas só com o que o Android já traz (nada de internet, nada de programa de fora).
 * Regra de sempre: o original nunca é mexido; o resultado ganha um nome livre ao lado dele, sem sobrescrever nada.
 */
final class Converter {
  private Converter() { }

  /** Arquivo do armazenamento que pode ser lido para converter (mesmas travas das outras telas). */
  static File origem(File raiz, String rel) {
    try {
      if (rel == null) return null;
      File f = new File(raiz, rel);
      if (!f.isFile() || !f.getCanonicalPath().equals(f.getAbsolutePath()) || !f.getPath().startsWith(raiz.getPath() + File.separator)) return null;
      String r = f.getPath().substring(raiz.getPath().length() + 1);
      if (r.startsWith(Lixeira.PASTA + File.separator) || r.equals("Android") || r.startsWith("Android" + File.separator) || f.getName().startsWith(".")) return null;
      return f;
    } catch (java.io.IOException e) { return null; }
  }

  /** Nome de saída (sem extensão): o que a pessoa escolheu, se for válido; senão o do original. */
  static String base(File f, String nome) {
    String n = nome == null ? "" : nome.trim();
    return n.length() > 0 && Galeria.nomeValido(n + ".x") ? n : semExt(f.getName());
  }

  /** Já existe, ao lado do original, um arquivo com o nome que a conversão usaria? */
  static boolean conflito(File raiz, String rel, String ext, boolean paginas) {
    File f = origem(raiz, rel);
    if (f == null) return false;
    String b = semExt(f.getName());
    if (new File(f.getParentFile(), b + "." + ext).exists()) return true;
    if (!paginas) return false;
    String[] l = f.getParentFile().list();
    if (l != null) for (String x : l) if (x.startsWith(b + " - pág ") && x.endsWith("." + ext)) return true;
    return false;
  }

  static String semExt(String n) { int p = n.lastIndexOf('.'); return p > 0 ? n.substring(0, p) : n; }

  private static int giroDe(File f) {
    try {
      int o = new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
      return o == 6 ? 90 : o == 3 ? 180 : o == 8 ? 270 : 0;
    } catch (Throwable t) { return 0; }
  }

  /** Abre a imagem já em pé e com o lado maior perto de "lado" pixels (para ler texto não precisa da foto inteira). */
  static Bitmap abrirReduzida(File f, int lado) {
    try {
      BitmapFactory.Options op = new BitmapFactory.Options();
      op.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(f.getPath(), op);
      int maior = Math.max(op.outWidth, op.outHeight), amostra = 1;
      while (maior / (amostra * 2) >= lado) amostra *= 2;
      op = new BitmapFactory.Options();
      op.inSampleSize = amostra;
      Bitmap b = BitmapFactory.decodeFile(f.getPath(), op);
      if (b == null) return null;
      int g = giroDe(f);
      if (g != 0) {
        Matrix m = new Matrix();
        m.postRotate(g);
        Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        if (r != b) b.recycle();
        b = r;
      }
      return b;
    } catch (Throwable t) { return null; }
  }

  /** Abre a imagem inteira; se não couber na memória, abre pela metade (e avisa em reduziu[0]). */
  private static Bitmap abrir(File f, boolean[] reduziu) {
    for (int amostra = 1; amostra <= 8; amostra *= 2) {
      try {
        BitmapFactory.Options op = new BitmapFactory.Options();
        op.inSampleSize = amostra;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), op);
        if (b == null) return null;
        int g = giroDe(f);
        if (g != 0) {
          Matrix m = new Matrix();
          m.postRotate(g);
          Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
          if (r != b) b.recycle();
          b = r;
        }
        if (amostra > 1 && reduziu != null) reduziu[0] = true;
        return b;
      } catch (OutOfMemoryError e) { System.gc(); }
    }
    return null;
  }

  private static boolean gravar(Bitmap b, String fmt, int q, File saida) throws java.io.IOException {
    Bitmap.CompressFormat cf = fmt.equals("png") ? Bitmap.CompressFormat.PNG : fmt.equals("webp") ? Bitmap.CompressFormat.WEBP : Bitmap.CompressFormat.JPEG;
    Bitmap fonte = b;
    if (cf == Bitmap.CompressFormat.JPEG && b.hasAlpha()) {          // JPG não tem transparência: fundo branco
      fonte = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(fonte);
      c.drawColor(Color.WHITE);
      c.drawBitmap(b, 0, 0, null);
    }
    FileOutputStream o = new FileOutputStream(saida);
    boolean ok;
    try { ok = fonte.compress(cf, Math.max(40, Math.min(100, q)), o); o.getFD().sync(); } finally { o.close(); if (fonte != b) fonte.recycle(); }
    return ok && saida.length() > 0;
  }

  /** Imagem para JPG, PNG ou WEBP. Devolve o arquivo novo, ou null. */
  static File imagem(File raiz, String rel, String fmt, int q, boolean[] reduziu, String nome) {
    File f = origem(raiz, rel), tmp = null;
    if (f == null) return null;
    Bitmap b = null;
    try {
      b = abrir(f, reduziu);
      if (b == null) return null;
      File dir = f.getParentFile();
      tmp = new File(dir, ".organizador-" + System.nanoTime() + ".parte");
      if (!gravar(b, fmt, q, tmp)) { tmp.delete(); return null; }
      File fim = Arquivos.livre(dir, base(f, nome), "." + (fmt.equals("jpeg") ? "jpg" : fmt));
      if (fim == null || !tmp.renameTo(fim)) { tmp.delete(); return null; }
      fim.setLastModified(f.lastModified());
      return fim;
    } catch (Throwable t) { if (tmp != null) tmp.delete(); return null; }
    finally { if (b != null) b.recycle(); }
  }

  /** Várias fotos num PDF só, uma por página, na ordem recebida. JPG entra sem recomprimir. */
  static File fotosParaPdf(File raiz, List<String> rels, String nome, File cache, int[] falhou) {
    List<PdfFotos.Pagina> pags = PdfFotos.lista();
    List<File> provisorios = new java.util.ArrayList<File>();
    File dir = null, tmp = null;
    try {
      for (String rel : rels) {
        File f = origem(raiz, rel);
        if (f == null) { falhou[0]++; continue; }
        if (dir == null) dir = f.getParentFile();
        String n = f.getName().toLowerCase(java.util.Locale.ROOT);
        PdfFotos.Pagina p = n.endsWith(".jpg") || n.endsWith(".jpeg") ? PdfFotos.ler(f, giroDe(f)) : null;
        if (p == null) {                                       // PNG, HEIC, WEBP… viram JPG de passagem
          Bitmap b = abrir(f, null);
          if (b == null) { falhou[0]++; continue; }
          File j = new File(cache, "conv-" + System.nanoTime() + ".jpg");
          try { if (gravar(b, "jpg", 92, j)) p = PdfFotos.ler(j, 0); } finally { b.recycle(); }
          provisorios.add(j);
          if (p == null) { falhou[0]++; continue; }
        }
        pags.add(p);
      }
      if (pags.isEmpty() || dir == null) return null;
      tmp = new File(dir, ".organizador-" + System.nanoTime() + ".parte");
      if (!PdfFotos.escrever(pags, tmp)) return null;
      File fim = Arquivos.livre(dir, nome, ".pdf");
      if (fim == null || !tmp.renameTo(fim)) { tmp.delete(); return null; }
      return fim;
    } catch (Throwable t) { if (tmp != null) tmp.delete(); return null; }
    finally { for (File j : provisorios) j.delete(); }
  }

  /** Cada página do PDF vira uma imagem ao lado dele (uma página: "nome.jpg"; várias: "nome - pág 01.jpg"…). Devolve as imagens criadas. */
  static List<File> pdfParaImagens(File raiz, String rel, String fmt, String nome) {
    List<File> feitas = new java.util.ArrayList<File>();
    File f = origem(raiz, rel);
    if (f == null) return feitas;
    PdfRenderer r = null;
    try {
      r = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
      int n = r.getPageCount();
      if (n < 1 || n > 500) return feitas;
      String b0 = base(f, nome);
      File dir = f.getParentFile();
      int casas = Math.max(2, String.valueOf(n).length());
      for (int i = 0; i < n; i++) {
        PdfRenderer.Page p = r.openPage(i);
        Bitmap b = null;
        File tmp = new File(dir, ".organizador-" + System.nanoTime() + ".parte");
        try {
          double e = Math.min(2000.0 / Math.max(1, p.getWidth()), 2800.0 / Math.max(1, p.getHeight()));
          int w = Math.max(1, (int) Math.round(p.getWidth() * e)), h = Math.max(1, (int) Math.round(p.getHeight() * e));
          b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
          b.eraseColor(Color.WHITE);
          p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
          File s = Arquivos.livre(dir, n == 1 ? b0 : b0 + String.format(java.util.Locale.US, " - pág %0" + casas + "d", i + 1), "." + fmt);
          if (s != null && gravar(b, fmt, 92, tmp) && tmp.renameTo(s)) feitas.add(s); else tmp.delete();
        } catch (Throwable t) { tmp.delete(); }
        finally { p.close(); if (b != null) b.recycle(); }
      }
    } catch (Throwable t) { }
    finally { try { if (r != null) r.close(); } catch (Throwable t) { } }
    return feitas;
  }

  /** Arquivo de texto para PDF em folhas A4, com texto de verdade (dá para selecionar e copiar). */
  static File textoParaPdf(File raiz, String rel, String nome) {
    File f = origem(raiz, rel), tmp = null;
    if (f == null || f.length() > 2 * 1024 * 1024) return null;
    PdfDocument doc = null;
    try {
      byte[] bytes = new byte[(int) f.length()];
      FileInputStream in = new FileInputStream(f);
      try { int n = 0; while (n < bytes.length) { int k = in.read(bytes, n, bytes.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
      String texto = new String(bytes, "UTF-8");
      if (texto.length() > 0 && texto.charAt(0) == '\uFEFF') texto = texto.substring(1);
      if (texto.trim().length() == 0) return null;
      final int larg = 595, alt = 842, margem = 50, util = alt - 2 * margem;
      TextPaint tp = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
      tp.setColor(Color.BLACK);
      tp.setTextSize(11f);
      StaticLayout sl = new StaticLayout(texto, tp, larg - 2 * margem, Layout.Alignment.ALIGN_NORMAL, 1.25f, 0f, false);
      doc = new PdfDocument();
      int linha = 0, total = sl.getLineCount(), num = 0;
      while (linha < total && num < 2000) {
        int topo = sl.getLineTop(linha), fim = linha;
        while (fim < total && sl.getLineBottom(fim) - topo <= util) fim++;
        if (fim == linha) fim = linha + 1;
        PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(larg, alt, ++num).create());
        Canvas c = pg.getCanvas();
        c.save();
        c.translate(margem, margem - topo);
        c.clipRect(0, topo, larg - 2 * margem, sl.getLineBottom(fim - 1));
        sl.draw(c);
        c.restore();
        doc.finishPage(pg);
        linha = fim;
      }
      File dir = f.getParentFile();
      tmp = new File(dir, ".organizador-" + System.nanoTime() + ".parte");
      FileOutputStream o = new FileOutputStream(tmp);
      try { doc.writeTo(o); o.getFD().sync(); } finally { o.close(); }
      File fim = Arquivos.livre(dir, base(f, nome), ".pdf");
      if (fim == null || !tmp.renameTo(fim)) { tmp.delete(); return null; }
      return fim;
    } catch (Throwable t) { if (tmp != null) tmp.delete(); return null; }
    finally { if (doc != null) doc.close(); }
  }
}
