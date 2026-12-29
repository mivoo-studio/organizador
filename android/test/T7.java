import com.mivoo.organizador.*;
import java.io.File;
import java.util.List;
public class T7 {
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    File d = new File(a[0]);
    PdfFotos.Pagina p1 = PdfFotos.ler(new File(d, "cor.jpg"), 0), p2 = PdfFotos.ler(new File(d, "cinza.jpg"), 0), p3 = PdfFotos.ler(new File(d, "deitada.jpg"), 90), p4 = PdfFotos.ler(new File(d, "progressiva.jpg"), 0);
    ok(p1 != null && p1.larg == 1200 && p1.alt == 800 && p1.cores == 3, "lê medidas do JPG colorido");
    ok(p2 != null && p2.larg == 300 && p2.alt == 500 && p2.cores == 1, "lê JPG em tons de cinza");
    ok(p3 != null && p3.giro == 90, "guarda o giro da foto deitada");
    ok(p4 != null && p4.larg == 640 && p4.alt == 480, "lê JPG progressivo");
    ok(PdfFotos.ler(new File(d, "nao.png"), 0) == null && PdfFotos.ler(new File(d, "lixo.jpg"), 0) == null && PdfFotos.ler(new File(d, "nao-existe.jpg"), 0) == null, "recusa o que não é JPG");
    List<PdfFotos.Pagina> l = PdfFotos.lista(); l.add(p1); l.add(p2); l.add(p3); l.add(p4);
    File s = new File(d, "saida.pdf");
    ok(PdfFotos.escrever(l, s) && s.length() > 1000, "escreve o PDF");
    ok(!PdfFotos.escrever(l, s), "não sobrescreve um arquivo que já existe");
    ok(!PdfFotos.escrever(PdfFotos.lista(), new File(d, "vazio.pdf")) && !new File(d, "vazio.pdf").exists(), "lista vazia não cria arquivo");
    File x = Arquivos.livre(d, "saida", ".pdf");
    ok(x.getName().equals("saida (2).pdf") && Arquivos.livre(d, "novo", ".jpg").getName().equals("novo.jpg") && Arquivos.livre(d, ".oculto", ".jpg") == null && Arquivos.livre(d, "  ", ".jpg") == null, "nome livre: " + x.getName());
  }
}
