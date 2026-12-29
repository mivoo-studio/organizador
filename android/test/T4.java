import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
public class T4 {
  static File r;
  static void f(String p, int n) throws Exception { File x = new File(r, p); x.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(x); o.write(new byte[n]); o.close(); }
  static boolean tem(String p) { return new File(r, p).exists(); }
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  static void zip(String p, String[] nomes, int tam) throws Exception {
    File x = new File(r, p); x.getParentFile().mkdirs();
    ZipOutputStream z = new ZipOutputStream(new FileOutputStream(x));
    for (String n : nomes) { z.putNextEntry(new ZipEntry(n)); z.write(new byte[tam]); z.closeEntry(); }
    z.close();
  }
  public static void main(String[] a) throws Exception {
    r = new File(a[0]).getCanonicalFile();
    f("Download/a.pdf", 10); f("Download/Loja/b.jpg", 20); f("Download/Loja/sub/c.txt", 5); f("Download/Loja/.oculto", 1); new File(r, "Download/vazia").mkdirs();
    f(".escondida/x", 1); f("Android/data/y", 1); f("solto.txt", 3); new File(r, "DCIM/Camera").mkdirs();
    List<Arquivos.Ent> l = Arquivos.listar(r, "");
    java.util.Set<String> n = new java.util.TreeSet<String>(); for (Arquivos.Ent e : l) n.add(e.nome + (e.pasta ? "/" : ""));
    ok(n.toString().equals("[DCIM/, Download/, solto.txt]"), "raiz sem ocultos e sem Android: " + n);
    l = Arquivos.listar(r, "Download"); n.clear(); int filhosLoja = -1; for (Arquivos.Ent e : l) { n.add(e.nome); if (e.nome.equals("Loja")) filhosLoja = e.filhos; }
    ok(n.toString().equals("[Loja, a.pdf, vazia]") && filhosLoja == 2, "lista pasta e conta itens visiveis");
    ok(Arquivos.listar(r, "../x") == null && Arquivos.listar(r, "Android") == null && Arquivos.listar(r, "Android/data") == null && Arquivos.listar(r, ".escondida") == null && Arquivos.listar(r, "Download/a.pdf") == null && Arquivos.listar(r, "Download/../Download") == null, "recusa .., Android, oculta e arquivo");
    ok("Download/Nova".equals(Arquivos.novaPasta(r, "Download", " Nova ")) && tem("Download/Nova") && Arquivos.novaPasta(r, "Download", "Nova") == null && Arquivos.novaPasta(r, "Download", "a/b") == null && Arquivos.novaPasta(r, "Android", "x") == null, "nova pasta");
    long[] s = Arquivos.resumo(new File(r, "Download/Loja"));
    ok(s[0] == 3 && s[1] == 1 && s[2] == 26, "resumo da pasta");
    ok(Arquivos.pastaParaLixeira(r, "DCIM").isEmpty() && Arquivos.pastaParaLixeira(r, "Download").isEmpty() && Arquivos.pastaParaLixeira(r, "DCIM/Camera").isEmpty() && Arquivos.pastaParaLixeira(r, "").isEmpty() && tem("Download/a.pdf"), "pastas protegidas nao vao para a lixeira");
    List<String> mv = Arquivos.pastaParaLixeira(r, "Download/Loja");
    ok(mv.size() == 3 && !tem("Download/Loja") && Lixeira.listar(r).size() == 3, "pasta inteira foi para a lixeira e sumiu");
    for (Lixeira.Item i : Lixeira.listar(r)) Lixeira.restaurar(r, i.id);
    ok(tem("Download/Loja/b.jpg") && tem("Download/Loja/sub/c.txt") && tem("Download/Loja/.oculto"), "restaurar recria a pasta e devolve tudo");
    zip("Download/fotos.zip", new String[]{"praia.jpg", "sub/jantar.jpg", "lista.txt"}, 1000);
    List<String[]> zl = Arquivos.zipListar(r, "Download/fotos.zip", 2);
    ok(zl.size() == 3 && zl.get(0)[0].equals("praia.jpg") && zl.get(2)[1].equals("3000") && zl.get(2)[2].equals("3"), "lista o zip com total");
    ok("Download/fotos".equals(Arquivos.zipExtrair(r, "Download/fotos.zip")) && new File(r, "Download/fotos/sub/jantar.jpg").length() == 1000 && tem("Download/fotos.zip"), "extrai para pasta nova e mantem o zip");
    ok("Download/fotos (2)".equals(Arquivos.zipExtrair(r, "Download/fotos.zip")), "segunda extracao nao sobrescreve");
    zip("Download/mau.zip", new String[]{"ok.txt", "../../fora.txt"}, 10);
    ok("!invalido".equals(Arquivos.zipExtrair(r, "Download/mau.zip")) && !tem("fora.txt") && !new File(r.getParentFile(), "fora.txt").exists() && !tem("Download/mau"), "zip malicioso e recusado e a sobra e limpa");
    f("Download/falso.zip", 50);
    ok("!invalido".equals(Arquivos.zipExtrair(r, "Download/falso.zip")) && Arquivos.zipListar(r, "Download/falso.zip", 5) == null && "!invalido".equals(Arquivos.zipExtrair(r, "../x.zip")) && "!invalido".equals(Arquivos.zipExtrair(r, "Android/data/y")), "arquivo que nao e zip, .. e Android");
    ok(tem("Download/a.pdf") && tem("solto.txt") && tem("Android/data/y") && tem(".escondida/x"), "resto intacto");
    ok(Arquivos.subpastas(r, "Download").toString().equals("[fotos, fotos (2), Loja, Nova, vazia]") && Arquivos.subpastas(r, "Android") == null && Arquivos.subpastas(r, "").toString().equals("[DCIM, Download]"), "subpastas para o seletor: " + Arquivos.subpastas(r, "Download"));
    ok("Download/Nova/a.pdf".equals(Arquivos.mover(r, "Download/a.pdf", "Download/Nova")) && tem("Download/Nova/a.pdf") && !tem("Download/a.pdf"), "move arquivo");
    f("Download/a.pdf", 3);
    ok(Arquivos.mover(r, "Download/a.pdf", "Download/Nova") == null && new File(r, "Download/a.pdf").length() == 3 && new File(r, "Download/Nova/a.pdf").length() == 10, "mover nao sobrescreve");
    ok("Download/Nova/Loja".equals(Arquivos.mover(r, "Download/Loja", "Download/Nova")) && tem("Download/Nova/Loja/sub/c.txt"), "move pasta com tudo dentro");
    ok(Arquivos.mover(r, "Download/Nova", "Download/Nova/Loja") == null && Arquivos.mover(r, "Download/Nova", "Download/Nova") == null && Arquivos.mover(r, "Download/Nova", "Download") == null && tem("Download/Nova/Loja"), "nao move pasta para dentro dela nem para onde ja esta");
    ok(Arquivos.mover(r, "DCIM", "Download") == null && Arquivos.mover(r, "DCIM/Camera", "Download") == null && Arquivos.mover(r, "Download", "DCIM") == null && Arquivos.mover(r, "Android/data/y", "Download") == null && Arquivos.mover(r, ".escondida/x", "Download") == null && Arquivos.mover(r, "solto.txt", "Android") == null && Arquivos.mover(r, "solto.txt", ".escondida") == null && Arquivos.mover(r, "solto.txt", "../fora") == null && Arquivos.mover(r, "../x", "Download") == null, "mover recusa padrao, Android, ocultos e ..");
    ok("solto.txt".equals(Arquivos.mover(r, "Download/Nova/a.pdf", "") == null ? "" : "solto.txt") && tem("a.pdf") && "DCIM/Camera/solto.txt".equals(Arquivos.mover(r, "solto.txt", "DCIM/Camera")), "move para a raiz e para dentro da Camera");
  }
}
