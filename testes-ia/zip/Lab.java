import com.mivoo.organizador.*;
import java.io.*; import java.nio.file.*; import java.security.*; import java.util.*;
import com.mivoo.organizador.Resgate2;
public class Lab {
  static int ok, er; static StringBuilder rel = new StringBuilder();
  static void ck(String n, boolean c, Object x) { if (c) ok++; else er++; String l = (c ? "- ok: " : "- **ERRO**: ") + n + " — " + x; rel.append(l).append("\n"); System.out.println(l); }
  static String h(File f) throws Exception { MessageDigest m = MessageDigest.getInstance("MD5"); m.update(Files.readAllBytes(f.toPath())); return new java.math.BigInteger(1, m.digest()).toString(16); }
  static void anda(File d, List<File> l) { File[] fs = d.listFiles(); if (fs != null) for (File f : fs) if (f.isDirectory()) anda(f, l); else l.add(f); }
  static Set<String> somas(File d) throws Exception { List<File> l = new ArrayList<>(); anda(d, l); Set<String> s = new TreeSet<>(); for (File f : l) s.add(h(f)); return s; }
  static File corta(File f, double k, File em) throws Exception { byte[] b = Files.readAllBytes(f.toPath()); File o = new File(em, f.getName()); Files.write(o.toPath(), Arrays.copyOf(b, (int) (b.length * k))); return o; }
  static final Caixa.Passo P = new Caixa.Passo() { public boolean anda(double p) { return true; } };
  static String tenta(Caixa c, File f, String s) { try { Desempacota.Fim x = Desempacota.extrair(c, f, s, false, P); return "ok " + x.inteiros; } catch (Throwable t) { return String.valueOf(t.getMessage()); } }
  static File sub(File b, String n) { File d = new File(b, n); d.mkdirs(); return d; }
  public static void main(String[] a) throws Exception {
    File t = new File(a[0]).getCanonicalFile(), orig = new File(t, "orig"); Caixa c = (Caixa) Class.forName("com.mivoo.organizador.CaixaLibs").newInstance();
    try {
      Set<String> ref = somas(orig); int n = ref.size();
      File[] fs = new File(t, "pac").listFiles(); Arrays.sort(fs);
      for (File f : fs) {
        String senha = f.getName().contains("senha") ? "abc 123é" : null; File w = sub(t, "w/" + f.getName()); File g = new File(w, f.getName()); Files.copy(f.toPath(), g.toPath());
        boolean meu = !f.getName().startsWith("rar-");
        try {
          ck(f.getName() + " não é dado como cortado", !Resgate2.incompleto(g), f.length());
          if (senha != null) { ck(f.getName() + " sem senha avisa", tenta(c, g, null).equals("senha") , tenta(c, g, null)); ck(f.getName() + " com senha errada avisa", tenta(c, g, "errada").equals("senha"), ""); String l; try { c.listar(g, null); l = "abriu"; } catch (Exception e) { l = e.getMessage(); } ck(f.getName() + " listar pede senha", l.equals("senha"), l); }
          int q = c.listar(g, senha).size(); Desempacota.Fim x = Desempacota.extrair(c, g, senha, false, P); Set<String> s = somas(x.pasta);
          ck(f.getName() + " inteiro", x.inteiros == q && (!meu || s.equals(ref)), x.inteiros + " de " + q + "; ruins " + x.ruins);
          if (senha == null) for (double k : new double[] {.85, .6, .3}) {
            File y = corta(f, k, sub(w, "c" + (int) (k * 100))); String m; int certo = 0, tot = 0, ped = 0;
            try { Desempacota.Fim z = Desempacota.extrair(c, y, null, true, P); List<File> l = new ArrayList<>(); anda(z.pasta, l); for (File v : l) if (s.contains(h(v))) certo++; tot = z.inteiros; ped = z.pedacos; m = certo + " certos de " + q + " (disse " + tot + " inteiros, " + ped + " incompletos)"; } catch (Exception e) { m = e.getMessage() + " / " + e.getCause(); }
            boolean carece = q == 1 && !f.getName().contains("7z"); ck(f.getName() + " cortado em " + (int) (k * 100) + "%", Resgate2.incompleto(y) && tot == certo && (certo > 0 || ped > 0 || carece || k < .5), m + (Resgate2.incompleto(y) ? "" : " NÃO PERCEBEU"));
            File sobra[] = y.getParentFile().listFiles(); for (File v : sobra) if (v.getName().endsWith(".parte")) ck("sem rascunho", false, v);
          }
        } catch (Throwable e) { StringWriter sw = new StringWriter(); e.printStackTrace(new PrintWriter(sw)); ck(f.getName(), false, sw.toString().substring(0, Math.min(900, sw.toString().length()))); }
      }
      List<File> it = Arrays.asList(orig.listFiles());
      for (String fo : new String[] {"zip", "7z"}) for (int nv = 0; nv < 3; nv++) for (String s : new String[] {null, "çã 9"}) {
        File o = new File(sub(t, "cria/" + fo + nv + (s != null)), "novo." + fo); long ms = System.currentTimeMillis();
        try { c.compactar(it, o, fo, nv, s, P); ms = System.currentTimeMillis() - ms; Desempacota.Fim x = Desempacota.extrair(c, o, s, false, P);
          Process pr = new ProcessBuilder("7z", "t", "-p" + (s == null ? "" : s), o.getPath()).redirectErrorStream(true).start(); String out = new String(pr.getInputStream().readAllBytes()); pr.waitFor();
          ck("criar " + fo + " nível " + nv + (s != null ? " com senha" : ""), somas(x.pasta).equals(ref) && pr.exitValue() == 0, o.length() / 1024 + " KB em " + ms + " ms; 7-Zip confere: " + (pr.exitValue() == 0) + (s != null ? "; sem senha: " + tenta(c, o, null) + ", errada: " + tenta(c, o, "x") : ""));
          if (s != null) ck("  protegido de verdade", tenta(c, o, null).equals("senha") && tenta(c, o, "x").equals("senha"), "");
        } catch (Throwable e) { StringWriter sw = new StringWriter(); e.printStackTrace(new PrintWriter(sw)); ck("criar " + fo + nv, false, sw.toString().substring(0, Math.min(900, sw.toString().length()))); } }
      File mau = new File(t, "mau.zip"); java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new FileOutputStream(mau)); for (String nm : new String[] {"../../fora.txt", "/raiz.txt", "a/../../b.txt", "a:b?.txt", "x", "x/y.txt"}) { z.putNextEntry(new java.util.zip.ZipEntry(nm)); z.write(nm.getBytes()); z.closeEntry(); } z.close();
      Desempacota.Fim x = Desempacota.extrair(c, mau, null, false, P); ck("nomes maldosos ficam dentro da pasta", x.inteiros == 6 && !new File(t, "fora.txt").exists() && !new File(t.getParentFile(), "fora.txt").exists(), Arrays.toString(x.pasta.list()));
      File lixo = new File(t, "lixo.rar"); Files.write(lixo.toPath(), "isto não é um rar".getBytes()); ck("arquivo que não é pacote", tenta(c, lixo, null).equals("quebrado") && !new File(t, "lixo").exists(), tenta(c, lixo, null));
    } finally { String s = "# Zip, rar e 7z\n\nok " + ok + ", erros " + er + "\n\n" + rel; Files.write(Paths.get(a[1]), s.getBytes("UTF-8")); }
  }
}
