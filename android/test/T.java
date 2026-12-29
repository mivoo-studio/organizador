import com.mivoo.organizador.Scanner;
import java.io.File;
import java.io.FileOutputStream;
public class T {
  static File r;
  static void d(String p) { new File(r, p).mkdirs(); }
  static void f(String p, int n) throws Exception { File x = new File(r, p); x.getParentFile().mkdirs(); FileOutputStream o = new FileOutputStream(x); o.write(new byte[n]); o.close(); }
  static boolean tem(String p) { return new File(r, p).exists(); }
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    r = new File(a[0]).getCanonicalFile();
    d("Mae/Filha"); d("DCIM/Vazia"); d("Download/baixado/sub"); f("Pictures/foto.JPG", 10); d("Pictures/velha");
    f("Docs/a.pdf", 500); d("Docs/vazia"); f("Oculta/.nomedia", 0); d("SoOculta/.thumbs"); d("Android/data/x");
    f("Fundo/a/b/c.txt", 7); d("Fundo/a/z"); f("Movies/v.mp4", 1000); f("Movies/w.MKV", 3000); f("semext", 5); f("Download/app.apk", 9);
    java.nio.file.Files.createSymbolicLink(new File(r, "atalho").toPath(), new File(r, "Docs").toPath());
    Scanner.Mapa m = Scanner.mapear(r, 1);
    ok(m.total[0] == 4000 && m.qtd[0] == 2 && m.maiores.get(0).size() == 1 && m.maiores.get(0).get(0).caminho.equals("Movies/w.MKV"), "videos: total e maior");
    ok(m.total[2] == 10 && m.total[3] == 507 && m.total[5] == 9 && m.total[6] == 5 && m.qtd[3] == 2, "outras categorias (atalho nao conta em dobro)");
    Scanner.Resultado res = Scanner.procurar(r);
    java.util.Set<String> s = new java.util.TreeSet<String>();
    for (Scanner.Vazia v : res.vazias) s.add(v.dir.getPath().substring(r.getPath().length() + 1));
    System.out.println(s + " ocultas=" + res.ocultas);
    ok(s.toString().equals("[DCIM/Vazia, Docs/vazia, Download/baixado, Fundo/a/z, Mae, Pictures/velha]"), "lista de vazias certa");
    ok(res.ocultas == 2, "ocultas contadas");
    f("Pictures/velha/nova.jpg", 1); d("Mae/.oculta");
    int n = 0; for (Scanner.Vazia v : res.vazias) n += Scanner.apagar(v.dir);
    ok(tem("Pictures/velha/nova.jpg"), "arquivo que chegou depois da busca ficou");
    ok(tem("Mae/.oculta") && tem("Mae"), "pasta que ganhou item oculto ficou");
    ok(!tem("Mae/Filha") && !tem("Download/baixado") && !tem("DCIM/Vazia") && !tem("Docs/vazia") && !tem("Fundo/a/z"), "vazias apagadas");
    ok(tem("DCIM") && tem("Download") && tem("Android/data/x") && tem("SoOculta/.thumbs"), "padrao, Android e ocultas intactas");
    ok(tem("Docs/a.pdf") && tem("Fundo/a/b/c.txt") && tem("Oculta/.nomedia") && tem("Movies/v.mp4") && tem("semext"), "arquivos intactos");
    ok(n == 6, "contagem de apagadas = " + n);
  }
}
