import com.mivoo.organizador.*;
import java.io.*; import java.util.*;
public class T11 {
  static int ok, er; static void ck(String n, boolean c, Object x) { if (c) ok++; else { er++; System.out.println("  ERRO " + n + " " + x); } }
  static void w(File f, int t, long m) throws Exception { f.getParentFile().mkdirs(); RandomAccessFile r = new RandomAccessFile(f, "rw"); r.setLength(t); r.close(); f.setLastModified(m); }
  static String foto(File d) { List<String> l = new ArrayList<String>(); anda(d, d, l); Collections.sort(l); return l.toString(); }
  static void anda(File r, File d, List<String> l) { for (File f : d.listFiles()) { l.add(f.getPath().substring(r.getPath().length()) + (f.isDirectory() ? "/" : ":" + f.length())); if (f.isDirectory()) anda(r, f, l); } }
  public static void main(String[] a) throws Exception {
    File r = new File(a[0]).getCanonicalFile(); r.mkdirs(); long ag = System.currentTimeMillis(), d = 24L * 3600 * 1000;
    w(new File(r, "DCIM/Screenshots/s1.png"), 10, ag); w(new File(r, "DCIM/Screenshots/s2.png"), 20, ag - d);
    w(new File(r, "Download/velho.pdf"), 30, ag - 200 * d); w(new File(r, "Download/sub/velho2.zip"), 300, ag - 100 * d); w(new File(r, "Download/novo.jpg"), 5, ag - d);
    w(new File(r, "Movies/g.mp4"), 120000000, ag - 40 * d); w(new File(r, "Android/data/x/g.bin"), 130000000, ag); w(new File(r, "Download/.oculto"), 9, ag); w(new File(r, "Download/novo.srt"), 9, ag);
    w(new File(r, "Download/v.mp4"), 7, ag - 30 * d); w(new File(r, "Download/v.srt"), 8, ag); w(new File(r, "Download/Fotos/novo.jpg"), 99, ag - 30 * d); w(new File(r, "Download/foto2.JPG"), 6, ag - 30 * d); w(new File(r, "Download/semext"), 4, ag - 30 * d);
    Map<String, Organizar.Lista> m = Organizar.revisar(r, ag);
    ck("capturas", m.get("capturas").q == 2 && m.get("capturas").t == 30 && m.get("capturas").itens.get(0).c.endsWith("s1.png"), m.get("capturas").q);
    ck("downloads antigos, maior primeiro", m.get("downloads").q == 2 && m.get("downloads").itens.get(0).c.equals("Download/sub/velho2.zip"), m.get("downloads").q);
    ck("grandes, sem a pasta Android", m.get("grandes").q == 1, m.get("grandes").q);
    ck("novos sem ocultos nem legenda", m.get("novos").q == 1 && m.get("novos").itens.get(0).c.equals("Download/novo.jpg"), m.get("novos").q);
    String antes = foto(r);
    List<Organizar.Passo> p = Organizar.plano(r, "Download", false); ck("prévia conta só os soltos e não mexe", p.size() == 5 && foto(r).equals(antes), p.size());
    List<String> cr = new ArrayList<String>(); List<String[]> f = Organizar.aplicar(r, "Download", p, cr);
    ck("separa; nome repetido fica onde está, sem sobrescrever", f.size() == 4 && new File(r, "Download/novo.jpg").length() == 5 && new File(r, "Download/Fotos/novo.jpg").length() == 99, f.size());
    ck("vídeo leva a legenda junto", new File(r, "Download/Vídeos/v.mp4").isFile() && new File(r, "Download/Vídeos/v.srt").length() == 8, "");
    ck("JPG maiúsculo e sem extensão vão para o lugar certo", new File(r, "Download/Fotos/foto2.JPG").isFile() && new File(r, "Download/Outros/semext").isFile() && new File(r, "Download/PDF/velho.pdf").isFile(), "");
    ck("a pasta que já existia não conta como criada", !cr.contains("Download/Fotos") && cr.size() == 3, cr);
    int n = Organizar.desfazer(r, f, cr); ck("desfazer deixa tudo exatamente como antes", n == 4 && foto(r).equals(antes), foto(r));
    p = Organizar.plano(r, "Download", true); cr.clear(); f = Organizar.aplicar(r, "Download", p, cr); ck("por mês usa ano-mês", cr.size() >= 2 && cr.get(0).matches("Download/\\d{4}-\\d{2}") && f.size() == 5, cr);
    Organizar.desfazer(r, f, cr); ck("desfazer por mês também volta igual", foto(r).equals(antes), "");
    ck("raiz, pasta protegida e fora do armazenamento são recusadas", Organizar.plano(r, "", false) == null && Organizar.plano(r, "../x", false) == null && Organizar.plano(r, "Android", false) == null, "");
    System.out.println("TOTAL ok " + ok + " erros " + er);
  }
}
