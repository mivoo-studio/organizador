import com.mivoo.organizador.*;
import java.util.*;
public class T9 {
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  static TextoTela.Trecho t(String s, double y) { return new TextoTela.Trecho(s, 0.2f, (float) y, 0.6f, 0.08f); }
  static List<TextoTela.Trecho> l(TextoTela.Trecho... a) { return Arrays.asList(a); }
  public static void main(String[] a) throws Exception {
    ok(TextoTela.chave("Hello, World! 123").equals("helloworld123") && TextoTela.vale("ab") && !TextoTela.vale("1 2 3") && !TextoTela.vale("a 1"), "chave de comparação e filtro de sujeira");
    ok(TextoTela.parecido("wherewereyoulastnight", "wherewereyou1astnight") && !TextoTela.parecido("wherewereyou", "idontknow") && !TextoTela.parecido("abc", "abcdefgh"), "aceita erro de uma letra, recusa textos diferentes");
    ok(TextoTela.paraTraduzir("WHERE WERE YOU\nLAST NIGHT? I WAITED.").equals("Where were you last night? I waited.") && TextoTela.paraTraduzir("Normal text\nhere").equals("Normal text here") && TextoTela.paraTraduzir("OK").equals("OK"), "maiúsculas viram frase normal; quebra de linha vira espaço");
    TextoTela.Agrupador g = new TextoTela.Agrupador();
    g.quadro(0.0, 0.5, l());
    g.quadro(0.5, 0.5, l(t("Hello there", 0.8), t("@canal", 0.05)));
    g.quadro(1.0, 0.5, l(t("Hel1o there", 0.8), t("@canal", 0.05)));
    g.quadro(1.5, 0.5, l(t("@canal", 0.05)));                                   // a leitura falhou num quadro
    g.quadro(2.0, 0.5, l(t("Hello there", 0.8), t("@canal", 0.05)));
    g.quadro(2.5, 0.5, l(t("How are you?", 0.8), t("@canal", 0.05), t("12:30", 0.5)));
    g.quadro(3.0, 0.5, l(t("How are you?", 0.8), t("@canal", 0.05)));
    g.quadro(3.5, 0.5, null);
    g.quadro(4.0, 0.5, l(t("Hello there", 0.3)));                               // mesmo texto, outro lugar: outra fala
    List<TextoTela.Fala> f = g.fim();
    StringBuilder s = new StringBuilder();
    for (TextoTela.Fala x : f) s.append(x.o).append('@').append(x.a).append('-').append(x.z).append(';');
    ok(s.toString().equals("Hello there@0.5-2.5;@canal@0.5-3.5;How are you?@2.5-3.5;Hello there@4.0-4.5;"), "junta os quadros em falas com começo e fim: " + s);
    if (a.length > 1) {
      // confere o cortador em Java contra os vetores gravados pelo GitHub (biblioteca original)
      for (String id : new String[] { "traducao-en-pt", "traducao-fr-en" }) {
        Pecas p = Pecas.ler(new java.io.File(a[1], id));
        java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(new java.io.File(a[1], id + ".vet")), "UTF-8"));
        int n = 0, iguais = 0; String ruim = "";
        for (String tx; (tx = r.readLine()) != null; ) {
          String ids = r.readLine(); n++;
          String meu = Arrays.toString(p.ids(tx.replace("\\n", "\n"))).replace(" ", "");
          if (meu.equals(ids)) iguais++; else if (ruim.isEmpty()) ruim = tx + " => " + meu + " x " + ids;
        }
        ok(n > 5 && iguais == n, id + ": peças iguais às da biblioteca original em " + iguais + " de " + n + " frases " + ruim);
        int[] y = p.ids("Hello"); long[] z = new long[y.length + 1]; z[0] = p.ini; for (int i = 0; i < y.length; i++) z[i + 1] = y[i];
        ok(p.texto(z, 1, z.length).length() > 0, id + ": monta a frase de volta: " + p.texto(z, 1, z.length));
      }
    }
  }
}
