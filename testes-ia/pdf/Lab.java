import com.mivoo.organizador.EditorPdf;
import com.mivoo.organizador.EditorPdfBox;
import java.io.*;
import java.util.*;
import org.apache.pdfbox.cos.*;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.common.PDStream;

/** Confere a peça que regrava PDF grande (a mesma do app, só com o nome da biblioteca trocado para a versão de computador). */
public class Lab {
  static StringBuilder rel = new StringBuilder("# Regravar PDF grande\n\n");
  static int ok, erros;
  static void ck(String nome, boolean c, String extra) { if (c) ok++; else erros++; rel.append(c ? "- ok: " : "- ERRO: ").append(nome).append(extra.isEmpty() ? "" : " — " + extra).append("\n"); }
  static String texto(PDPage p) throws IOException { InputStream in = p.getContents(); ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[4096]; int n; while ((n = in.read(t)) > 0) b.write(t, 0, n); in.close(); return b.toString("ISO-8859-1"); }
  static boolean contem(File f, String s) throws IOException {
    byte[] alvo = s.getBytes("ISO-8859-1"), b = java.nio.file.Files.readAllBytes(f.toPath());
    fora: for (int i = 0; i + alvo.length <= b.length; i++) { for (int j = 0; j < alvo.length; j++) if (b[i + j] != alvo[j]) continue fora; return true; }
    return false;
  }
  static String falha(EditorPdf ed, File a, File b, int n, int[] ordem, File tmp) { try { ed.salvar(a, b, n, ordem, null, tmp); return "passou"; } catch (Exception e) { return String.valueOf(e.getMessage()); } }

  public static void main(String[] x) throws Exception {
    File dir = new File(x[0]), tmp = new File(dir, "tmp"); tmp.mkdirs();
    EditorPdf ed = new EditorPdfBox();
    try {
      // 1) PDF pequeno, com duas páginas dentro de uma "pasta" que empresta tamanho e giro
      File a = new File(dir, "a.pdf"), b = new File(dir, "b.pdf");
      PDDocument d = new PDDocument();
      PDPage[] p = new PDPage[6];
      for (int i = 0; i < 6; i++) {
        p[i] = new PDPage(new PDRectangle(100 + 10 * i, 200));
        p[i].setContents(new PDStream(d, new ByteArrayInputStream(("% pagina-" + i + "-fim\n").getBytes("ISO-8859-1"))));
        d.addPage(p[i]);
      }
      COSDictionary raiz = d.getPages().getCOSObject(), no = new COSDictionary();
      no.setItem(COSName.TYPE, COSName.PAGES); no.setItem(COSName.PARENT, raiz); no.setInt(COSName.COUNT, 2);
      no.setItem(COSName.MEDIA_BOX, new PDRectangle(333, 444)); no.setInt(COSName.ROTATE, 90);
      COSArray kn = new COSArray(); kn.add(p[2]); kn.add(p[3]); no.setItem(COSName.KIDS, kn);
      for (int i = 2; i < 4; i++) { p[i].getCOSObject().setItem(COSName.PARENT, no); p[i].getCOSObject().removeItem(COSName.MEDIA_BOX); }
      COSArray kr = new COSArray(); kr.add(p[0]); kr.add(p[1]); kr.add(no); kr.add(p[4]); kr.add(p[5]); raiz.setItem(COSName.KIDS, kr);
      d.save(a); d.close();
      d = PDDocument.load(a); ck("o PDF de teste tem 6 páginas e a 3ª herda o tamanho da pasta", d.getNumberOfPages() == 6 && Math.round(d.getPage(2).getMediaBox().getWidth()) == 333 && d.getPage(3).getRotation() == 90, ""); d.close();
      long tamA = a.length(); byte[] antes = java.nio.file.Files.readAllBytes(a.toPath());
      int[] giro = new int[6]; giro[0] = 90; giro[3] = 180;
      ed.salvar(a, b, 6, new int[]{5, 0, 3, 2}, giro, tmp);
      ck("o original não mudou em nada", Arrays.equals(antes, java.nio.file.Files.readAllBytes(a.toPath())), "");
      d = PDDocument.load(b);
      String r = "";
      for (int i = 0; i < d.getNumberOfPages(); i++) r += texto(d.getPage(i)).trim() + " larg " + Math.round(d.getPage(i).getMediaBox().getWidth()) + " giro " + d.getPage(i).getRotation() + "; ";
      ck("ordem nova, giro somado e tamanho herdado preservado", r.equals("% pagina-5-fim larg 150 giro 0; % pagina-0-fim larg 100 giro 90; % pagina-3-fim larg 333 giro 270; % pagina-2-fim larg 333 giro 90; "), r);
      d.close();
      ck("as páginas apagadas saíram mesmo do arquivo (não ficam escondidas)", !contem(b, "pagina-1-fim") && !contem(b, "pagina-4-fim") && contem(b, "pagina-5-fim"), "");
      File c = new File(dir, "c.pdf");
      ed.salvar(a, c, 6, new int[]{0, 1, 2, 3, 4, 5}, giro, tmp);
      d = PDDocument.load(c); ck("só girar, sem mudar a ordem", d.getNumberOfPages() == 6 && d.getPage(0).getRotation() == 90 && d.getPage(3).getRotation() == 270 && d.getPage(1).getRotation() == 0 && Math.round(d.getPage(2).getMediaBox().getWidth()) == 333, ""); d.close();
      ck("contagem errada é recusada", "paginas".equals(falha(ed, a, new File(dir, "e1.pdf"), 5, new int[]{0}, tmp)), "");
      ck("página repetida é recusada", "ordem".equals(falha(ed, a, new File(dir, "e2.pdf"), 6, new int[]{1, 1}, tmp)), "");
      ck("página que não existe é recusada", "ordem".equals(falha(ed, a, new File(dir, "e3.pdf"), 6, new int[]{6}, tmp)), "");

      // 2) PDF grande, com pouca memória liberada para o programa
      int paginas = 60, mb = 6;
      File g = new File(dir, "grande.pdf"), h = new File(dir, "grande-novo.pdf");
      d = new PDDocument(MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp));
      final Random rnd = new Random(7);
      for (int i = 0; i < paginas; i++) {
        PDPage q = new PDPage(new PDRectangle(300 + i, 400));
        final long total = mb * 1024L * 1024; final byte[] cab = ("% grande-" + i + "-fim\n").getBytes("ISO-8859-1");
        InputStream in = new InputStream() { long k = 0; public int read() { if (k >= total) return -1; long j = k++; return j < cab.length ? cab[(int) j] : (rnd.nextInt(26) + 'a'); }
          public int read(byte[] bb, int o, int l) { if (k >= total) return -1; int n = (int) Math.min(l, total - k); for (int j = 0; j < n; j++) bb[o + j] = (byte) read(); return n; } };
        q.setContents(new PDStream(d, in));
        d.addPage(q);
      }
      d.save(g); d.close();
      int[] ordem = new int[50]; for (int i = 0; i < 50; i++) ordem[i] = 59 - i;      // de trás para a frente, sem as 10 primeiras
      long t0 = System.currentTimeMillis();
      ed.salvar(g, h, paginas, ordem, null, tmp);
      long seg = (System.currentTimeMillis() - t0) / 1000;
      d = PDDocument.load(h, MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp));
      boolean certo = d.getNumberOfPages() == 50;
      for (int i = 0; i < 50 && certo; i++) certo = Math.round(d.getPage(i).getMediaBox().getWidth()) == 300 + 59 - i;
      byte[] ini = new byte[14]; InputStream in = d.getPage(0).getContents(); in.read(ini); in.close();
      d.close();
      ck("PDF de " + g.length() / 1048576 + " MB regravado com " + Runtime.getRuntime().maxMemory() / 1048576 + " MB de memória liberada: 50 páginas na ordem certa", certo && new String(ini, "ISO-8859-1").startsWith("% grande-59-"), "levou " + seg + " s; saiu com " + h.length() / 1048576 + " MB");
      ck("o tamanho caiu na proporção das páginas apagadas", h.length() < g.length() * 0.86 && h.length() > g.length() * 0.80, "");
      String[] sobra = tmp.list(); ck("o rascunho em disco é apagado no fim", sobra == null || sobra.length == 0, sobra == null ? "" : Arrays.toString(sobra));

      // 3) deixar mais leve: fotos regravadas, o resto igual
      File l = new File(dir, "fotos.pdf"), m = new File(dir, "fotos-leve.pdf");
      d = new PDDocument();
      java.awt.image.BufferedImage[] im = new java.awt.image.BufferedImage[3];
      Random rd = new Random(3);
      for (int k = 0; k < 3; k++) {       // "folhas" com papel manchado e linhas escuras, cada uma de uma cor
        im[k] = new java.awt.image.BufferedImage(1200, 1700, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int yy = 0; yy < 1700; yy++) for (int xx = 0; xx < 1200; xx++) {
          int base = 200 + rd.nextInt(30), r0 = base - (k == 0 ? 60 : 0), g0 = base - (k == 1 ? 60 : 0), b0 = base - (k == 2 ? 60 : 0);
          if (yy % 40 < 6 && xx > 100 && xx < 1100 && (xx / 30) % 3 != 0) { r0 = g0 = b0 = 30; }
          im[k].setRGB(xx, yy, (r0 << 16) | (g0 << 8) | b0);
        }
      }
      org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject[] xo = new org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject[3];
      for (int k = 0; k < 3; k++) xo[k] = org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory.createFromImage(d, im[k], 1.0f);
      java.awt.image.BufferedImage peq = new java.awt.image.BufferedImage(60, 60, java.awt.image.BufferedImage.TYPE_INT_RGB);
      org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject xp = org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory.createFromImage(d, peq, 0.9f);
      int[] qual = {0, 1, 2, 0};          // a 4ª página repete a foto da 1ª
      for (int k = 0; k < 4; k++) {
        PDPage q = new PDPage(new PDRectangle(600, 850)); d.addPage(q);
        PDPageContentStream cs = new PDPageContentStream(d, q);
        cs.drawImage(xo[qual[k]], 0, 0, 600, 850);
        if (k == 0) cs.drawImage(xp, 10, 10, 30, 30);
        cs.close();
      }
      d.save(l); d.close();
      final int[] chamadas = {0}; final List<String> passos = new ArrayList<String>();
      EditorPdf.Foto foto = new EditorPdf.Foto() { public byte[] refazer(byte[] jpeg, int larg, int alt) {
        try {
          chamadas[0]++;
          java.awt.image.BufferedImage bi = javax.imageio.ImageIO.read(new ByteArrayInputStream(jpeg));
          if (bi == null || bi.getWidth() != larg || bi.getHeight() != alt) return null;
          javax.imageio.ImageWriter wr = javax.imageio.ImageIO.getImageWritersByFormatName("jpeg").next();
          javax.imageio.ImageWriteParam pr = wr.getDefaultWriteParam(); pr.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT); pr.setCompressionQuality(0.85f);
          ByteArrayOutputStream bo = new ByteArrayOutputStream();
          wr.setOutput(javax.imageio.ImageIO.createImageOutputStream(bo)); wr.write(null, new javax.imageio.IIOImage(bi, null, null), pr); wr.dispose();
          return bo.toByteArray();
        } catch (Exception e) { return null; }
      } };
      byte[] antesL = java.nio.file.Files.readAllBytes(l.toPath());
      long[] q = ed.aliviar(l, m, tmp, foto, new EditorPdf.Passo() { public boolean pagina(int f, int t) { passos.add(f + "/" + t); return true; } });
      ck("o original não mudou em nada", Arrays.equals(antesL, java.nio.file.Files.readAllBytes(l.toPath())), "");
      ck("3 fotos regravadas (a repetida uma vez só; a pequena fica como está)", q[0] == 3 && chamadas[0] == 3 && q[2] < q[1], "trocadas " + q[0] + ", chamadas " + chamadas[0] + ", fotos " + q[1] / 1024 + " KB -> " + q[2] / 1024 + " KB");
      ck("avisa o andamento página a página", passos.toString().equals("[1/4, 2/4, 3/4, 4/4]"), passos.toString());
      ck("o arquivo ficou bem menor", m.length() < l.length() * 0.7, l.length() / 1024 + " KB -> " + m.length() / 1024 + " KB");
      PDDocument d1 = PDDocument.load(l), d2 = PDDocument.load(m);
      double pior = 0; boolean mesmas = d2.getNumberOfPages() == 4;
      for (int k = 0; k < 4 && mesmas; k++) {
        java.awt.image.BufferedImage r1 = new org.apache.pdfbox.rendering.PDFRenderer(d1).renderImageWithDPI(k, 72), r2 = new org.apache.pdfbox.rendering.PDFRenderer(d2).renderImageWithDPI(k, 72);
        mesmas = r1.getWidth() == r2.getWidth() && r1.getHeight() == r2.getHeight();
        long soma = 0; int cont = 0;
        for (int yy = 0; yy < r1.getHeight() && mesmas; yy += 2) for (int xx = 0; xx < r1.getWidth(); xx += 2) {
          int c1 = r1.getRGB(xx, yy), c2 = r2.getRGB(xx, yy);
          soma += Math.abs(((c1 >> 16) & 255) - ((c2 >> 16) & 255)) + Math.abs(((c1 >> 8) & 255) - ((c2 >> 8) & 255)) + Math.abs((c1 & 255) - (c2 & 255)); cont += 3;
        }
        pior = Math.max(pior, soma / (double) Math.max(1, cont));
      }
      int ladoFoto = 0; for (COSName nm : d2.getPage(1).getResources().getXObjectNames()) ladoFoto = ((org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject) d2.getPage(1).getResources().getXObject(nm)).getWidth();
      d1.close(); d2.close();
      ck("a cópia abre, tem as 4 páginas e desenha igual à original (diferença média por cor, de 0 a 255)", mesmas && pior < 4, String.format("%.2f", pior));
      ck("as fotos continuam com os mesmos pontos (1200 de largura)", ladoFoto == 1200, "" + ladoFoto);
      String semFoto; try { ed.aliviar(a, new File(dir, "n.pdf"), tmp, foto, null); semFoto = "passou"; } catch (Exception e) { semFoto = String.valueOf(e.getMessage()); }
      ck("PDF sem fotos: recusa com o motivo e não grava nada", "nada".equals(semFoto) && !new File(dir, "n.pdf").exists(), semFoto);
      String parou; try { ed.aliviar(l, new File(dir, "p.pdf"), tmp, foto, new EditorPdf.Passo() { public boolean pagina(int f, int t) { return f < 2; } }); parou = "passou"; } catch (Exception e) { parou = String.valueOf(e.getMessage()); }
      ck("parar no meio não deixa arquivo", "cancelado".equals(parou) && !new File(dir, "p.pdf").exists(), parou);

      // 4) juntar: cada PDF entra inteiro, na ordem pedida
      File j1 = new File(dir, "junto1.pdf"), j2 = new File(dir, "junto2.pdf"), j3 = new File(dir, "junto3.pdf");
      byte[] aAntes = java.nio.file.Files.readAllBytes(a.toPath());
      ed.juntar(new File[]{a, l}, j1, tmp);
      ed.juntar(new File[]{l, a}, j2, tmp);
      String s1 = "", s2 = "";
      d = PDDocument.load(j1); for (int k = 0; k < d.getNumberOfPages(); k++) s1 += Math.round(d.getPage(k).getMediaBox().getWidth()) + (d.getPage(k).getRotation() != 0 ? "g" : "") + " "; d.close();
      d = PDDocument.load(j2); for (int k = 0; k < d.getNumberOfPages(); k++) s2 += Math.round(d.getPage(k).getMediaBox().getWidth()) + (d.getPage(k).getRotation() != 0 ? "g" : "") + " "; d.close();
      ck("A depois B: as 6 páginas de A na ordem delas e só então as 4 de B", s1.equals("100 110 333g 333g 140 150 600 600 600 600 "), s1);
      ck("B depois A: o grupo de B inteiro primeiro, sem misturar", s2.equals("600 600 600 600 100 110 333g 333g 140 150 "), s2);
      ck("os originais não mudaram em nada", Arrays.equals(aAntes, java.nio.file.Files.readAllBytes(a.toPath())) && Arrays.equals(antesL, java.nio.file.Files.readAllBytes(l.toPath())), "");
      d1 = PDDocument.load(l); d2 = PDDocument.load(j2);
      java.awt.image.BufferedImage q1 = new org.apache.pdfbox.rendering.PDFRenderer(d1).renderImageWithDPI(2, 36), q2 = new org.apache.pdfbox.rendering.PDFRenderer(d2).renderImageWithDPI(2, 36);
      boolean igual = q1.getWidth() == q2.getWidth() && q1.getHeight() == q2.getHeight();
      for (int yy = 0; yy < q1.getHeight() && igual; yy += 3) for (int xx = 0; xx < q1.getWidth(); xx += 3) if (q1.getRGB(xx, yy) != q2.getRGB(xx, yy)) { igual = false; break; }
      d1.close(); d2.close();
      ck("a página junta desenha idêntica à do original", igual, "");
      t0 = System.currentTimeMillis();
      ed.juntar(new File[]{g, a, g}, j3, tmp);
      d = PDDocument.load(j3, MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp)); int nj = d.getNumberOfPages();
      boolean ordemG = Math.round(d.getPage(0).getMediaBox().getWidth()) == 300 && Math.round(d.getPage(59).getMediaBox().getWidth()) == 359 && Math.round(d.getPage(60).getMediaBox().getWidth()) == 100 && Math.round(d.getPage(66).getMediaBox().getWidth()) == 300 && Math.round(d.getPage(125).getMediaBox().getWidth()) == 359;
      d.close();
      ck("juntar grande (" + j3.length() / 1048576 + " MB) com pouca memória: 126 páginas, grupos na ordem", nj == 126 && ordemG, "levou " + (System.currentTimeMillis() - t0) / 1000 + " s");
      sobra = tmp.list(); ck("o rascunho em disco é apagado no fim", sobra == null || sobra.length == 0, sobra == null ? "" : Arrays.toString(sobra));
    } catch (Throwable t) { erros++; StringWriter w = new StringWriter(); t.printStackTrace(new PrintWriter(w)); rel.append("\nERRO no meio: \n```\n").append(w).append("\n```\n"); }
    rel.append("\nTOTAL ok ").append(ok).append(" erros ").append(erros).append("\n");
    try (Writer w = new OutputStreamWriter(new FileOutputStream(x[1]), "UTF-8")) { w.write(rel.toString()); }
    System.out.print(rel);
    if (erros > 0) System.exit(1);
  }
}
