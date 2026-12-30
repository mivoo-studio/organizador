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
    // legenda de verdade (reta, no centro, sempre na mesma altura) no meio de texto de cenário
    TextoTela.Agrupador h = new TextoTela.Agrupador();
    String[] leg = { "BONJOUR BONJOUR", "POUR UNE SEULE", "PERSONNE OUI", "EXACTEMENT ÇA VA", "VOUS ALLEZ BIEN" };
    for (int i = 0; i < 20; i++) {
      double tt = i * 0.25;
      List<TextoTela.Trecho> q = new ArrayList<TextoTela.Trecho>();
      q.add(new TextoTela.Trecho(leg[i / 4], 0.25f, 0.76f, 0.5f, 0.035f, 0.5f, 0.035f));
      if (i > 6) q.add(new TextoTela.Trecho("MEMENTO", 0.6f, 0.3f + i * 0.01f, 0.1f, 0.2f, 78f, 0.03f));              // tatuagem, de lado
      if (i > 8) q.add(new TextoTela.Trecho("YUMMY", 0.05f + i * 0.004f, 0.6f, 0.2f, 0.03f, 3f, 0.03f));               // embalagem: reta, mas anda com a câmera
      if (i >= 10 && i < 16) q.add(new TextoTela.Trecho("Look out!\nBehind you", 0.62f, 0.12f, 0.3f, 0.08f, 1f, 0.04f));   // balão: fora do centro, parado
      if (i % 5 == 0) q.add(new TextoTela.Trecho("DONT WASTE FOOD " + i, 0.3f, 0.4f + i * 0.012f, 0.4f, 0.05f, 2f, 0.05f)); // reto e no centro, mas cada hora num lugar
      h.quadro(tt, 0.25, q);
    }
    List<TextoTela.Fala> todas = h.fim(), so = TextoTela.sobreposto(todas);
    StringBuilder s2 = new StringBuilder();
    for (TextoTela.Fala x : so) s2.append(x.o.replace('\n', ' ')).append(x.faixa ? "" : "*").append('|');
    ok(todas.size() > 8 && s2.toString().equals("BONJOUR BONJOUR|POUR UNE SEULE|PERSONNE OUI|Look out! Behind you*|EXACTEMENT ÇA VA|VOUS ALLEZ BIEN|"), "legenda e balão ficam; tatuagem, embalagem que anda e texto solto saem (" + todas.size() + " lidos): " + s2);
    List<TextoTela.Fala> fr = TextoTela.frases(so);
    ok(fr.size() == 2 && fr.get(0).o.equals("BONJOUR BONJOUR POUR UNE SEULE PERSONNE OUI EXACTEMENT ÇA VA VOUS ALLEZ BIEN") && fr.get(0).a == 0.0 && fr.get(0).z == 5.0 && fr.get(1).o.equals("Look out!\nBehind you") && !fr.get(1).faixa && fr.get(1).a == 2.5 && fr.get(1).z == 4.0, "junta os pedaços da legenda em frase e deixa o balão inteiro, no lugar e na hora dele: " + fr.get(0).o + " / " + fr.get(1).o.replace('\n', ' '));
    ok(TextoTela.paraTraduzir(fr.get(0).o).equals("Bonjour bonjour pour une seule personne oui exactement ça va vous allez bien"), "a frase junta vai para o tradutor em letra normal");
    TextoTela.Fala p1 = new TextoTela.Fala(), p2 = new TextoTela.Fala(), p3 = new TextoTela.Fala();
    p1.a = 0; p1.z = 1; p1.o = "I want a"; p2.a = 1; p2.z = 2; p2.o = "want a burger."; p3.a = 2.1; p3.z = 3; p3.o = "Good choice";
    for (TextoTela.Fala x : new TextoTela.Fala[] { p1, p2, p3 }) { x.x = 0.3f; x.y = 0.8f; x.w = 0.4f; x.h = 0.04f; x.linha = 0.04f; x.faixa = true; }
    List<TextoTela.Fala> fz = TextoTela.frases(Arrays.asList(p1, p2, p3));
    ok(fz.size() == 2 && fz.get(0).o.equals("I want a burger.") && fz.get(1).o.equals("Good choice"), "legenda que desliza não repete palavras, e ponto final fecha a frase: " + fz.get(0).o);
    List<TextoTela.Fala> pouco = TextoTela.sobreposto(Arrays.asList(p1, p3));
    ok(pouco.size() == 2, "com pouco texto não arrisca: mantém o que é reto");
    List<int[]> un = TextoTela.unidades(Arrays.asList("67. Porc aux champignons chinois", "68. Porc aux noix de cajou", "Tous nos plats sont servis avec", "une portion de riz blanc.", "Veuillez compter 2,00", "de supplément", "Desserts"));
    StringBuilder su = new StringBuilder();
    for (int[] u : un) su.append(u.length);
    ok(su.toString().equals("11221"), "item de cardápio fica sozinho; frase que continua na linha de baixo fica junta: " + su);
    String[] rp = TextoTela.repartir("Todos os nossos pratos são servidos com uma porção de arroz branco.", new float[] { 0.5f, 0.4f });
    ok(rp.length == 2 && (rp[0] + " " + rp[1]).equals("Todos os nossos pratos são servidos com uma porção de arroz branco.") && rp[0].length() > rp[1].length() && rp[1].length() > 10, "reparte a tradução pelas linhas conforme a largura: " + rp[0] + " | " + rp[1]);
    String[] r1 = TextoTela.repartir("  Sobremesas  ", new float[] { 0.3f }), r3 = TextoTela.repartir("Oi", new float[] { 0.3f, 0.3f, 0.3f });
    ok(r1[0].equals("Sobremesas") && r3.length == 3 && (r3[0] + r3[1] + r3[2]).equals("Oi"), "linha única fica inteira; tradução curta não quebra");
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
