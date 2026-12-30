import com.mivoo.organizador.*;
import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
public class T8 {
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "ERRO ") + m); if (!c) System.exit(1); }
  static File zip(File dir, String nome, String[][] itens) throws Exception {
    File z = new File(dir, nome); ZipOutputStream o = new ZipOutputStream(new FileOutputStream(z));
    for (String[] i : itens) { o.putNextEntry(new ZipEntry(i[0])); o.write(i[1].getBytes("UTF-8")); o.closeEntry(); }
    o.close(); return z;
  }
  public static void main(String[] a) throws Exception {
    ok(Srt.tempo(0).equals("00:00:00,000") && Srt.tempo(3723.4567).equals("01:02:03,457") && Srt.tempo(-5).equals("00:00:00,000"), "tempo no formato da legenda");
    ok(Srt.quebrar("Curta.").equals("Curta.") && Srt.quebrar("Esta fala e bem mais comprida do que cabe numa linha so").equals("Esta fala e bem mais comprida\ndo que cabe numa linha so"), "fala comprida quebra em duas linhas perto do meio");
    Srt s = new Srt();
    s.juntar(1.0, 2.5, "  Primeira fala.  "); s.juntar(2.0, 4.0, "Segunda, que começaria antes do fim da primeira."); s.juntar(5, 5.05, "Curtinha"); s.juntar(6, 7, "   "); s.juntar(6, 7, null);
    String t = s.toString();
    ok(s.falas() == 3 && t.startsWith("1\n00:00:01,000 --> 00:00:02,500\nPrimeira fala.\n\n2\n00:00:02,500 --> 00:00:04,000\n") && t.contains("3\n00:00:05,000 --> 00:00:05,300\nCurtinha\n"), "numera, não sobrepõe, dá duração mínima e ignora fala vazia");
    java.util.List<Srt.Fala> lidas = Srt.ler(t + "\n\nlixo sem tempo\n\n9\r\n00:01:00.250 --> 00:01:03,000\r\nDuas\r\nlinhas\r\n");
    ok(lidas.size() == 4 && lidas.get(0).a == 1.0 && lidas.get(0).z == 2.5 && lidas.get(0).texto.equals("Primeira fala.") && lidas.get(3).a == 60.25 && lidas.get(3).texto.equals("Duas\nlinhas"), "lê de volta o .srt (tempos e texto), ignora bloco sem tempo");
    java.io.File vv = new java.io.File(a[0], "meu.video.mp4");
    ok(Srt.traduzida(vv).getName().equals("meu.video.pt.srt"), "nome da legenda traduzida");

    File d = new File(a[0]).getCanonicalFile(), dl = new File(d, "Download"), base = new File(d, "ia"); dl.mkdirs();
    ok("legendas-rapido".equals(Pacotes.idDe("organizador-pacote-legendas-rapido.zip")) && "legendas-rapido".equals(Pacotes.idDe("organizador-pacote-legendas-rapido (1).zip")) && Pacotes.idDe("fotos.zip") == null && Pacotes.idDe("organizador-pacote-../x.zip") == null && Pacotes.idDe(null) == null, "reconhece pacote pelo nome (inclusive baixado duas vezes) e recusa o resto");
    File z = zip(dl, "organizador-pacote-legendas-rapido.zip", new String[][] { {"pacote.json", "{\"id\":\"legendas-rapido\"}"}, {"small-encoder.int8.onnx", "ENC"}, {"small-decoder.int8.onnx", "DEC"}, {"small-tokens.txt", "TOK"}, {"silero_vad.onnx", "VAD"} });
    final long[] v = { 0 };
    File p = Pacotes.instalar(z, base, new Pacotes.Andamento() { public void em(long f, long t) { v[0]++; } });
    ok(p.getName().equals("legendas-rapido") && Pacotes.instalado(base, "legendas-rapido") != null && v[0] > 0 && z.isFile(), "instala na área do app e não mexe no zip");
    ok(Pacotes.achar(p, "encoder.int8.onnx").getName().equals("small-encoder.int8.onnx") && Pacotes.achar(p, "vad.onnx").getName().equals("silero_vad.onnx") && Pacotes.achar(p, "nada.bin") == null && Pacotes.tamanho(p) > 10, "acha os modelos pelo fim do nome");
    File z2 = zip(dl, "organizador-pacote-legendas-rapido (1).zip", new String[][] { {"pacote.json", "{}"}, {"turbo-encoder.int8.onnx", "NOVO"} });
    Pacotes.instalar(z2, base, null);
    ok(Pacotes.achar(p, "encoder.int8.onnx").getName().equals("turbo-encoder.int8.onnx") && Pacotes.achar(p, "decoder.int8.onnx") == null, "instalar de novo troca o pacote inteiro");
    String[][][] ruins = { { {"pacote.json", "{}"}, {"../fora.txt", "x"} }, { {"pacote.json", "{}"}, {"sub/dentro.txt", "x"} }, { {"modelo.onnx", "sem ficha"} }, { {"pacote.json", "{}"}, {".escondido", "x"} } };
    int recusados = 0;
    for (int i = 0; i < ruins.length; i++) { try { Pacotes.instalar(zip(dl, "organizador-pacote-teste-" + i + ".zip", ruins[i]), base, null); } catch (java.io.IOException e) { recusados++; } }
    ok(recusados == 4 && !new File(d, "fora.txt").exists() && Pacotes.instalado(base, "teste-0") == null && new File(base, "teste-1.parte").exists() == false, "recusa zip com caminho para fora, subpasta, sem ficha ou arquivo escondido, e não deixa resto");
    ok(Pacotes.instalado(base, "../ia") == null && Pacotes.instalado(base, "nao-existe") == null, "identidade estranha não vira pasta");
    Pacotes.apagar(p); ok(Pacotes.instalado(base, "legendas-rapido") == null, "remove o pacote");
  }
}
class T8b {
  public static void main(String[] a) throws Exception {
    java.io.File d = new java.io.File(a[0], "leg"); d.mkdirs();
    java.io.File v = new java.io.File(d, "clipe.mp4"); v.createNewFile();
    T8.ok(com.mivoo.organizador.Srt.aoLado(v) == null, "sem legenda ao lado: nada");
    String[] n = { "clipe.srt", "clipe (2).srt", "clipe final.srt", "clipe.txt", "outro.srt" };
    long t = 1700000000000L;
    for (String x : n) { java.io.File f = new java.io.File(d, x); f.createNewFile(); f.setLastModified(t += 60000); }
    T8.ok(com.mivoo.organizador.Srt.aoLado(v).getName().equals("clipe (2).srt"), "pega a legenda mais nova do mesmo vídeo e ignora as de outros nomes");
  }
}
