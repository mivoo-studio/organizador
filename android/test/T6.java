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
    ok(Arquivos.copiaLivre(c1, "editado").getName().equals("contrato.final (editado 2).pdf"), "editar um arquivo já editado não empilha (editado) (editado)");
    File s = new File(r, "semponto"); new FileOutputStream(s).close();
    ok(Arquivos.copiaLivre(s, "editado").getName().equals("semponto (editado)"), "arquivo sem extensão");
    File raiz = new File(r, "raiz"); new File(raiz, "Documents/Brand").mkdirs(); new File(raiz, "Download").mkdirs(); new File(raiz, "Android/data").mkdirs();
    File orig = new File(raiz, "Documents/Brand/logo.pdf"); FileOutputStream fo = new FileOutputStream(orig); byte[] dados = new byte[300000]; new java.util.Random(7).nextBytes(dados); fo.write(dados); fo.close(); orig.setLastModified(1700000000000L);
    String v1 = Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", null);
    ok("Download/logo.pdf".equals(v1) && java.util.Arrays.equals(java.nio.file.Files.readAllBytes(new File(raiz, v1).toPath()), dados) && orig.isFile(), "copia para outra pasta, igual byte a byte, original fica: " + v1);
    ok(new File(raiz, v1).lastModified() == 1700000000000L, "a cópia guarda a data do original");
    ok("Download/logo (cópia).pdf".equals(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", null)), "mesmo nome no destino não sobrescreve: vira (cópia)");
    ok("Download/logo (cópia 2).pdf".equals(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", null)), "terceira vira (cópia 2)");
    ok("Documents/Brand/logo (cópia).pdf".equals(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Documents/Brand", "")), "copiar na mesma pasta");
    ok("Download/Marca nova.pdf".equals(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", "Marca nova")), "com outro nome, mantém a extensão");
    ok(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", "a/b") == null && Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Download", "..") == null, "nome com barra ou ponto na frente é recusado");
    ok(Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "Android/data", null) == null && Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "../fora", null) == null && Arquivos.copiar(raiz, "Documents/Brand/logo.pdf", "NaoExiste", null) == null, "destino protegido, fora do armazenamento ou inexistente é recusado");
    ok(Arquivos.copiar(raiz, "Documents/Brand", "Download", null) == null && Arquivos.copiar(raiz, "../" + o.getName(), "Download", null) == null, "pasta e arquivo de fora não são copiados");
    String[] sobras = new File(raiz, "Download").list(); int partes = 0; for (String x : sobras) if (x.endsWith(".parte")) partes++;
    ok(partes == 0 && sobras.length == 4, "nenhum provisório sobrou: " + java.util.Arrays.toString(sobras));
    StringBuilder g = new StringBuilder(); for (int i = 0; i < 240; i++) g.append('n');
    ok(Arquivos.copiaLivre(new File(r, g + ".pdf"), "editado").getName().length() < 255, "nome comprido é encurtado");
  }
}
