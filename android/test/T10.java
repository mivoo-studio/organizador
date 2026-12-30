import com.mivoo.organizador.*;
import java.io.*;
public class T10 {
  static int ok, er; static void ck(String n, boolean c) { if (c) ok++; else { er++; System.out.println("  ERRO " + n); } }
  static void w(File f, String t) throws Exception { f.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(f); o.write(t.getBytes("UTF-8")); o.close(); }
  static boolean e(File r, String c) { return new File(r, c).isFile(); }
  public static void main(String[] a) throws Exception {
    File r = new File(a[0]).getCanonicalFile(); r.mkdirs();
    for (String x : new String[]{"v.mp4", "v.srt", "v.pt.srt", "v.traducao.json", "i.jpg", "i.png", "i.traducao.json", "d.pdf", "z.mp4", "z.srt"}) w(new File(r, "DCIM/A/" + x), x);
    w(new File(r, "DCIM/B/d.pdf"), "outro"); w(new File(r, "DCIM/B/z.srt"), "de outro");
    ck("move", "DCIM/B/v.mp4".equals(Arquivos.moverComAnexos(r, "DCIM/A/v.mp4", "DCIM/B")));
    ck("legenda e tradução vão junto", e(r, "DCIM/B/v.srt") && e(r, "DCIM/B/v.pt.srt") && e(r, "DCIM/B/v.traducao.json") && !e(r, "DCIM/A/v.srt"));
    ck("anexo de nome repartido fica", Arquivos.moverComAnexos(r, "DCIM/A/i.jpg", "DCIM/B") != null && e(r, "DCIM/A/i.traducao.json"));
    ck("nome repetido não sobrescreve", Arquivos.moverComAnexos(r, "DCIM/A/d.pdf", "DCIM/B") == null && e(r, "DCIM/A/d.pdf") && new File(r, "DCIM/B/d.pdf").length() == 5);
    ck("legenda repetida no destino não é sobrescrita", Arquivos.moverComAnexos(r, "DCIM/A/z.mp4", "DCIM/B") != null && new File(r, "DCIM/B/z.srt").length() == 8 && e(r, "DCIM/A/z.srt"));
    ck("destino fora do armazenamento é recusado", Arquivos.moverComAnexos(r, "DCIM/A/i.png", "../fora") == null && e(r, "DCIM/A/i.png"));
    System.out.println("TOTAL ok " + ok + " erros " + er);
  }
}
