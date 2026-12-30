package com.mivoo.organizador;

import com.tom_roush.pdfbox.cos.COSArray;
import com.tom_roush.pdfbox.cos.COSBase;
import com.tom_roush.pdfbox.cos.COSStream;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.cos.COSDictionary;
import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import java.io.File;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Regrava o PDF pela biblioteca PDFBox, com o rascunho em disco: o tamanho do arquivo não esbarra na memória do celular. */
public class EditorPdfBox implements EditorPdf {
  public void salvar(File origem, File destino, int n, int[] ordem, int[] giro, File tmp) throws Exception {
    PDDocument doc;
    try { doc = PDDocument.load(origem, MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp)); }
    catch (com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException e) { throw new Exception("senha"); }
    try {
      if (doc.isEncrypted()) throw new Exception("senha");
      List<PDPage> pags = new ArrayList<PDPage>();
      for (PDPage p : doc.getPages()) pags.add(p);
      if (pags.size() != n) throw new Exception("paginas");
      boolean[] visto = new boolean[n];
      if (ordem == null || ordem.length < 1) throw new Exception("ordem");
      for (int o : ordem) { if (o < 0 || o >= n || visto[o]) throw new Exception("ordem"); visto[o] = true; }
      // cada página leva junto o que herdava da "pasta" de páginas, para poder mudar de lugar sem perder nada
      for (int i = 0; i < n; i++) {
        PDPage p = pags.get(i);
        int g = giro != null && i < giro.length ? ((giro[i] % 360) + 360) % 360 : 0;
        p.setResources(p.getResources());
        p.setMediaBox(p.getMediaBox());
        p.setCropBox(p.getCropBox());
        p.setRotation((p.getRotation() + g) % 360);
      }
      // a lista de páginas é refeita do zero, só com as que ficam, na ordem pedida
      COSDictionary raiz = doc.getPages().getCOSObject();
      raiz.setItem(COSName.KIDS, new COSArray());
      raiz.setInt(COSName.COUNT, 0);
      for (int o : ordem) doc.addPage(pags.get(o));
      if (doc.getNumberOfPages() != ordem.length) throw new Exception("paginas");
      doc.save(destino);
    } finally { try { doc.close(); } catch (Throwable t) { } }
  }

  public long[] aliviar(File origem, File destino, File tmp, Foto foto, Passo passo) throws Exception {
    PDDocument doc;
    try { doc = PDDocument.load(origem, MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp)); }
    catch (com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException e) { throw new Exception("senha"); }
    try {
      if (doc.isEncrypted()) throw new Exception("senha");
      Map<COSStream, COSStream> feito = new IdentityHashMap<COSStream, COSStream>();
      Map<COSStream, Boolean> pulado = new IdentityHashMap<COSStream, Boolean>();
      int total = doc.getNumberOfPages(), i = 0;
      long trocadas = 0, antes = 0, depois = 0;
      for (PDPage p : doc.getPages()) {
        PDResources r = p.getResources();
        COSBase x = r == null ? null : r.getCOSObject().getDictionaryObject(COSName.XOBJECT);
        if (x instanceof COSDictionary) {
          COSDictionary xo = (COSDictionary) x;
          for (COSName k : new ArrayList<COSName>(xo.keySet())) {
            COSBase b = xo.getDictionaryObject(k);
            if (!(b instanceof COSStream)) continue;
            COSStream st = (COSStream) b;
            if (pulado.containsKey(st)) continue;
            COSStream novo = feito.get(st);
            if (novo == null) {
              novo = trocar(doc, st, foto);
              if (novo == null) { pulado.put(st, Boolean.TRUE); continue; }
              feito.put(st, novo); trocadas++; antes += st.getLength(); depois += novo.getLength();
            }
            xo.setItem(k, novo);
          }
        }
        if (passo != null && !passo.pagina(++i, total)) throw new Exception("cancelado");
      }
      if (trocadas == 0) throw new Exception("nada");
      doc.save(destino);
      return new long[]{trocadas, antes, depois};
    } finally { try { doc.close(); } catch (Throwable t) { } }
  }

  /** Só mexe em foto JPEG simples (sem transparência, sem máscara, cores comuns) e só troca se ficar bem menor. */
  private static COSStream trocar(PDDocument doc, COSStream st, Foto foto) throws Exception {
    if (!COSName.IMAGE.equals(st.getCOSName(COSName.SUBTYPE))) return null;
    COSBase f = st.getDictionaryObject(COSName.FILTER);
    if (f instanceof COSArray) { if (((COSArray) f).size() != 1) return null; f = ((COSArray) f).getObject(0); }
    if (!COSName.DCT_DECODE.equals(f)) return null;
    if (st.containsKey(COSName.SMASK) || st.containsKey(COSName.MASK) || st.containsKey(COSName.DECODE) || st.getBoolean(COSName.IMAGE_MASK, false)) return null;
    if (st.getInt(COSName.BITS_PER_COMPONENT, 8) != 8) return null;
    COSBase cs = st.getDictionaryObject(COSName.COLORSPACE);
    boolean simples = COSName.DEVICERGB.equals(cs) || COSName.DEVICEGRAY.equals(cs), perfil = false;
    if (cs instanceof COSArray && ((COSArray) cs).size() == 2 && COSName.ICCBASED.equals(((COSArray) cs).getObject(0))) {
      COSBase pf = ((COSArray) cs).getObject(1);
      perfil = pf instanceof COSStream && ((COSStream) pf).getInt(COSName.N, 0) == 3;
    }
    if (!simples && !perfil) return null;
    long tam = st.getLength();
    int w = st.getInt(COSName.WIDTH, 0), h = st.getInt(COSName.HEIGHT, 0);
    if (tam < 200 * 1024 || tam > 64L * 1024 * 1024 || w < 1 || h < 1) return null;
    java.io.ByteArrayOutputStream bruto = new java.io.ByteArrayOutputStream((int) tam);
    java.io.InputStream in = st.createRawInputStream();
    try { byte[] t = new byte[65536]; int n; while ((n = in.read(t)) > 0) bruto.write(t, 0, n); } finally { in.close(); }
    byte[] velho = bruto.toByteArray(), nv = foto.refazer(velho, w, h);
    if (nv == null || nv.length < 100 || nv.length > velho.length * 0.85) return null;
    COSStream n = doc.getDocument().createCOSStream();
    java.io.OutputStream o = n.createRawOutputStream();
    try { o.write(nv); } finally { o.close(); }
    n.setItem(COSName.TYPE, COSName.XOBJECT); n.setItem(COSName.SUBTYPE, COSName.IMAGE);
    n.setInt(COSName.WIDTH, w); n.setInt(COSName.HEIGHT, h); n.setInt(COSName.BITS_PER_COMPONENT, 8);
    n.setItem(COSName.COLORSPACE, perfil ? st.getItem(COSName.COLORSPACE) : COSName.DEVICERGB);   // a foto regravada sai sempre em 3 cores
    n.setItem(COSName.FILTER, COSName.DCT_DECODE);
    return n;
  }

  public void juntar(File[] origens, File destino, File tmp) throws Exception {
    com.tom_roush.pdfbox.multipdf.PDFMergerUtility m = new com.tom_roush.pdfbox.multipdf.PDFMergerUtility();
    for (File f : origens) m.addSource(f);
    m.setDestinationFileName(destino.getPath());
    try { m.mergeDocuments(MemoryUsageSetting.setupTempFileOnly().setTempDir(tmp)); }
    catch (com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException e) { throw new Exception("senha"); }
    catch (java.io.IOException e) { if (String.valueOf(e.getMessage()).toLowerCase().contains("ncrypt")) throw new Exception("senha"); throw e; }
  }
}
