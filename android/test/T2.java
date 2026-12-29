import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
public class T2 {
  static File r;
  static void f(String p, byte[] b) throws Exception { File x = new File(r, p); x.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(x); o.write(b); o.close(); }
  static boolean tem(String p) { return new File(r, p).exists(); }
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    r = new File(a[0]).getCanonicalFile();
    byte[] g = new byte[200000]; for (int i = 0; i < g.length; i++) g[i] = (byte) (i * 7);
    byte[] g2 = g.clone(); g2[100000] ^= 1;                      // mesmo tamanho, começo e fim iguais, meio diferente
    f("A/x.bin", g); f("B/y.bin", g); f("C/z.bin", g2); f(".h/x.bin", g); f("Android/data/x.bin", g);
    f("p.txt", "igualzinho".getBytes()); f("q/p2.txt", "igualzinho".getBytes()); f("q/p3.txt", "diferente!".getBytes()); f("vazio1", new byte[0]); f("vazio2", new byte[0]);
    new File(r, "A/x.bin").setLastModified(1000000000000L);
    List<Duplicados.Grupo> d = Duplicados.procurar(r, 50);
    ok(d.size() == 2, "2 grupos de duplicados (achou " + d.size() + ")");
    ok(d.get(0).tam == 200000 && d.get(0).arqs.toString().equals("[A/x.bin, B/y.bin]"), "grupo grande certo, mais antigo primeiro: " + d.get(0).arqs);
    ok(d.get(1).arqs.size() == 2 && d.get(1).arqs.contains("p.txt") && d.get(1).arqs.contains("q/p2.txt"), "grupo pequeno certo");
    // lixeira
    ok(Lixeira.mover(r, "B/y.bin") && !tem("B/y.bin"), "moveu para a lixeira");
    ok(!Lixeira.mover(r, "A") && !Lixeira.mover(r, "../fora") && !Lixeira.mover(r, "A/../A/x.bin") && !Lixeira.mover(r, "Android/data/x.bin") && !Lixeira.mover(r, "naoexiste"), "recusa pasta, .., Android e inexistente");
    java.nio.file.Files.createSymbolicLink(new File(r, "atalho.bin").toPath(), new File(r, "A/x.bin").toPath());
    ok(!Lixeira.mover(r, "atalho.bin") && tem("A/x.bin"), "recusa atalho");
    List<Lixeira.Item> l = Lixeira.listar(r);
    ok(l.size() == 1 && l.get(0).origem.equals("B/y.bin") && l.get(0).tam == 200000 && Lixeira.total(r) == 200000, "lista a lixeira");
    ok(!Lixeira.mover(r, Lixeira.PASTA + "/" + l.get(0).id + "/y.bin"), "nao move o que ja esta na lixeira");
    new File(r, "atalho.bin").delete();   // o armazenamento do celular não tem atalhos
    Scanner.Mapa m = Scanner.mapear(r, 10);
    long soma = 0; for (long t : m.total) soma += t;
    ok(soma == 200000L * 4 + 30, "mapa nao conta a lixeira (soma " + soma + ")");
    f("B/y.bin", "outro".getBytes());
    String volta = Lixeira.restaurar(r, l.get(0).id);
    ok("B/y (restaurado).bin".equals(volta) && tem("B/y (restaurado).bin") && new File(r, "B/y.bin").length() == 5, "restaura sem sobrescrever: " + volta);
    ok(Lixeira.listar(r).isEmpty(), "lixeira vazia depois de restaurar");
    ok(Lixeira.mover(r, "q/p3.txt"), "move outro");
    String id = Lixeira.listar(r).get(0).id;
    ok(!Lixeira.apagarDeVez(r, "../A") && !Lixeira.apagarDeVez(r, "x") && tem("A/x.bin"), "apagar de vez recusa id invalido");
    ok(Lixeira.apagarDeVez(r, id) && Lixeira.listar(r).isEmpty() && !tem("q/p3.txt"), "apaga de vez so o item");
    ok(tem("A/x.bin") && tem("C/z.bin") && tem("p.txt") && tem("q/p2.txt"), "resto intacto");
    ok(Scanner.procurar(r).vazias.size() == 0, "lixeira nao aparece como pasta vazia");
  }
}
