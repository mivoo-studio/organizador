package com.mivoo.organizador;

import com.tom_roush.pdfbox.cos.COSArray;
import com.tom_roush.pdfbox.cos.COSDictionary;
import com.tom_roush.pdfbox.cos.COSName;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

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
}
