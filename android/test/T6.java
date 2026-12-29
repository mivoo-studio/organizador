import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
public class T6 {
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    File r = new File(a[0]).getCanonicalFile(); r.mkdirs();
    File o = new File(r, "contrato.final.pdf"); new FileOutputStream(o).close();
    File c1 = Arquivos.copiaLivre(o, "editado");
    ok(c1.getName().equals("contrato.final (editado).pdf") && c1.getParentFile().equals(r) && !c1.exists(), "primeira cópia: " + c1.getName());
    new FileOutputStream(c1).close();
    File c2 = Arquivos.copiaLivre(o, "editado");
    ok(c2.getName().equals("contrato.final (editado 2).pdf"), "segunda cópia não cai em cima da primeira: " + c2.getName());
    File s = new File(r, "semponto"); new FileOutputStream(s).close();
    ok(Arquivos.copiaLivre(s, "editado").getName().equals("semponto (editado)"), "arquivo sem extensão");
    StringBuilder g = new StringBuilder(); for (int i = 0; i < 240; i++) g.append('n');
    ok(Arquivos.copiaLivre(new File(r, g + ".pdf"), "editado").getName().length() < 255, "nome comprido é encurtado");
  }
}
