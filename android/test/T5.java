import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
public class T5 {
  static File r, b;
  static void f(String p, byte[] c) throws Exception { File x = new File(r, p); x.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(x); o.write(c); o.close(); }
  static boolean tem(String p) { return new File(r, p).exists(); }
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    r = new File(a[0], "raiz").getCanonicalFile(); r.mkdirs(); File priv = new File(a[0], "privado").getCanonicalFile(); priv.mkdirs(); b = new File(priv, "cofre");
    byte[] g = new byte[300000]; for (int i = 0; i < g.length; i++) g[i] = (byte) (i * 13);
    f("DCIM/Camera/doc.jpg", g); f("Download/rg.pdf", "segredo".getBytes()); f("Android/data/x", g); new File(r, "DCIM/Camera/doc.jpg").setLastModified(1500000000000L);
    String id = Cofre.guardar(r, "DCIM/Camera/doc.jpg", b);
    ok(id != null && !tem("DCIM/Camera/doc.jpg"), "guardou e tirou o original do armazenamento");
    List<Cofre.Item> l = Cofre.listar(b);
    ok(l.size() == 1 && l.get(0).nome.equals("doc.jpg") && l.get(0).origem.equals("DCIM/Camera/doc.jpg") && l.get(0).tam == 300000 && l.get(0).mod == 1500000000000L, "lista o cofre com nome, origem, tamanho e data");
    ok(java.util.Arrays.equals(java.nio.file.Files.readAllBytes(l.get(0).arquivo.toPath()), g), "conteudo guardado e identico");
    ok(Cofre.guardar(r, "naoexiste", b) == null && Cofre.guardar(r, "DCIM", b) == null && Cofre.guardar(r, "../privado/cofre/" + id + "/dados", b) == null && Cofre.guardar(r, "Android/data/x", b) == null && Cofre.listar(b).size() == 1 && tem("Android/data/x"), "recusa inexistente, pasta, .. e Android sem mexer em nada");
    f("DCIM/Camera/doc.jpg", "outro".getBytes());
    String volta = Cofre.tirar(r, b, id);
    ok("DCIM/Camera/doc (do cofre).jpg".equals(volta) && java.util.Arrays.equals(java.nio.file.Files.readAllBytes(new File(r, volta).toPath()), g) && new File(r, "DCIM/Camera/doc.jpg").length() == 5, "tirar devolve sem sobrescrever: " + volta);
    ok(new File(r, volta).lastModified() == 1500000000000L && Cofre.listar(b).isEmpty(), "data original mantida e cofre vazio");
    String id2 = Cofre.guardar(r, "Download/rg.pdf", b);
    ok(!Cofre.apagar(b, "../x") && !Cofre.apagar(b, "abc") && Cofre.tirar(r, b, "9-9") == null && Cofre.listar(b).size() == 1, "ids invalidos nao fazem nada");
    ok(Cofre.apagar(b, id2) && Cofre.listar(b).isEmpty() && !tem("Download/rg.pdf"), "apagar de vez remove so o item");
    // PIN
    Tranca t = new Tranca(priv);
    ok(!t.temPin() && !t.definir("12") && !t.definir("abcd") && !t.definir("1234567890123") && t.conferir("1234", 0) == -1, "sem PIN e PIN invalido recusado");
    ok(t.definir("4821") && t.temPin(), "define PIN");
    String bruto = new String(java.nio.file.Files.readAllBytes(new File(priv, "tranca.properties").toPath()));
    ok(!bruto.contains("4821"), "o arquivo nao guarda o PIN");
    long agora = 1000000;
    ok(t.conferir("4821", agora) == 0 && t.conferir("0000", agora) == -1 && t.errosSeguidos() == 1 && t.conferir("4821", agora) == 0 && t.errosSeguidos() == 0, "certo, errado e zera erros ao acertar");
    for (int i = 0; i < 4; i++) ok(t.conferir("1111", agora) == -1, "erro " + (i + 1) + " ainda sem espera");
    ok(t.conferir("1111", agora) == 30, "quinto erro: espera 30 s");
    ok(t.conferir("4821", agora + 5000) == 25 && t.espera(agora + 5000) == 25, "durante a espera nem o PIN certo entra");
    ok(t.conferir("1111", agora + 31000) == 60, "sexto erro dobra a espera");
    ok(t.conferir("4821", agora + 31000 + 61000) == 0 && t.errosSeguidos() == 0, "depois da espera o PIN certo entra");
    ok(new Tranca(priv).conferir("4821", agora + 200000) == 0, "PIN continua valendo ao reabrir");
    ok(t.definir("777777") && t.conferir("4821", agora + 300000) == -1 && t.conferir("777777", agora + 300000) == 0, "trocar o PIN");
  }
}
