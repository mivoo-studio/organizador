import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
public class T3 {
  static File r;
  static void f(String p, int n, long mod) throws Exception { File x = new File(r, p); x.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(x); o.write(new byte[n]); o.close(); x.setLastModified(mod); }
  static boolean tem(String p) { return new File(r, p).exists(); }
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    r = new File(a[0]).getCanonicalFile();
    f("DCIM/Camera/a.jpg", 10, 3000000L); f("DCIM/Camera/b.MP4", 20, 5000000L); f("Pictures/c.heic", 5, 1000000L); f("Docs/x.pdf", 9, 9000000L);
    f(".oculta/h.jpg", 1, 9000000L); f("Android/media/z.jpg", 1, 9000000L); f("Pictures/.thumbs/t.jpg", 1, 9000000L);
    f("Docs/x.zip", 7, 8000000L); f("DCIM/Camera/b.srt", 7, 8000000L); f("DCIM/Camera/b.traducao.json", 7, 8000000L);
    List<Galeria.Item> l = Galeria.listar(r);
    ok(l.size() == 5 && l.get(0).tipo == 3 && l.get(1).caminho.equals("Docs/x.zip") && l.get(1).tipo == 4 && l.get(2).caminho.equals("DCIM/Camera/b.MP4") && l.get(2).video && l.get(4).caminho.equals("Pictures/c.heic") && !l.get(4).video, "lista tudo que e visivel, mais novo primeiro, sem legendas do app");
    ok("DCIM/Camera/praia.jpg".equals(Galeria.renomear(r, "DCIM/Camera/a.jpg", "praia")) && tem("DCIM/Camera/praia.jpg") && !tem("DCIM/Camera/a.jpg"), "renomeia mantendo a extensao");
    ok("DCIM/Camera/sol.jpg".equals(Galeria.renomear(r, "DCIM/Camera/praia.jpg", " sol.JPG ")), "nao duplica a extensao");
    f("DCIM/Camera/outro.jpg", 3, 1L);
    ok(Galeria.renomear(r, "DCIM/Camera/sol.jpg", "outro") == null && new File(r, "DCIM/Camera/outro.jpg").length() == 3, "nao sobrescreve");
    String[] ruins = {"", "  ", "../fora", "a/b", "a\\b", ".oculto", "x:y", "a\nb", "a?"};
    for (String x : ruins) ok(Galeria.renomear(r, "DCIM/Camera/sol.jpg", x) == null, "recusa nome ruim: [" + x.replace("\n", "\\n") + "]");
    ok(Galeria.renomear(r, "../x", "y") == null && Galeria.renomear(r, "DCIM/Camera", "y") == null && Galeria.renomear(r, "Android/media/z.jpg", "y") == null, "recusa .., pasta e Android");
    ok(tem("DCIM/Camera/sol.jpg") && tem("Docs/x.pdf") && tem("Android/media/z.jpg"), "resto intacto");
    f("Viagens/2025/p.jpg", 4, 1L); f("Viagens/outra/q.jpg", 4, 1L);
    ok("Viagens/Praia".equals(Galeria.renomearPasta(r, "Viagens/2025", "Praia")) && tem("Viagens/Praia/p.jpg") && !tem("Viagens/2025"), "renomeia pasta");
    ok(Galeria.renomearPasta(r, "Viagens/Praia", "outra") == null && tem("Viagens/Praia/p.jpg"), "pasta: nao sobrescreve");
    ok(Galeria.renomearPasta(r, "DCIM", "x") == null && Galeria.renomearPasta(r, "DCIM/Camera", "x") == null && Galeria.renomearPasta(r, "Pictures", "x") == null && Galeria.renomearPasta(r, "Android/media", "x") == null && Galeria.renomearPasta(r, "Pictures/.thumbs", "x") == null, "pasta: recusa padrao, camera, Android e oculta");
    ok(Galeria.renomearPasta(r, "Viagens/Praia", "a/b") == null && Galeria.renomearPasta(r, "Viagens/Praia", "..") == null && Galeria.renomearPasta(r, "../x", "y") == null && Galeria.renomearPasta(r, "Docs/x.pdf", "y") == null, "pasta: recusa nome ruim, .. e arquivo");
    ok("Ferias".equals(Galeria.renomearPasta(r, "Viagens", "Ferias")) && tem("Ferias/Praia/p.jpg"), "renomeia pasta do topo que nao e padrao");
  }
}
