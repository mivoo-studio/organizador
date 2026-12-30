package com.mivoo.organizador;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.Normalizer;
import java.util.HashMap;

/**
 * Corta um texto nas "peças" que o modelo de tradução entende e monta de volta a frase que ele devolve.
 * É o mesmo método da biblioteca original (SentencePiece, melhor caminho pelas pontuações das peças),
 * conferido frase a frase contra ela antes de entrar no app. Lê três arquivos do pacote:
 * pecas.tsv (pontuação e peça), vocab.tsv (número e peça) e modelo.txt (números especiais).
 */
public final class Pecas {
  private final HashMap<String, Float> pontos = new HashMap<String, Float>();
  private final HashMap<String, Integer> numero = new HashMap<String, Integer>();
  private final HashMap<Integer, String> peca = new HashMap<Integer, String>();
  private int maior = 1;
  private float pontoDesconhecida = 0;
  public int eos, ini, pad, unk, pre = -1;

  public static Pecas ler(File pasta) throws IOException {
    Pecas p = new Pecas();
    float menor = 0;
    BufferedReader r = abrir(new File(pasta, "pecas.tsv"));
    try {
      for (String l; (l = r.readLine()) != null; ) {
        int t = l.indexOf('\t');
        if (t <= 0 || t == l.length() - 1) continue;
        String x = l.substring(t + 1);
        float v = Float.parseFloat(l.substring(0, t));
        p.pontos.put(x, v);
        p.maior = Math.max(p.maior, x.codePointCount(0, x.length()));
        if (v < menor) menor = v;
      }
    } finally { r.close(); }
    p.pontoDesconhecida = menor - 10;
    r = abrir(new File(pasta, "vocab.tsv"));
    try {
      for (String l; (l = r.readLine()) != null; ) {
        int t = l.indexOf('\t');
        if (t <= 0 || t == l.length() - 1) continue;
        int n = Integer.parseInt(l.substring(0, t));
        p.numero.put(l.substring(t + 1), n);
        p.peca.put(n, l.substring(t + 1));
      }
    } finally { r.close(); }
    r = abrir(new File(pasta, "modelo.txt"));
    try {
      for (String l; (l = r.readLine()) != null; ) {
        int t = l.indexOf('=');
        if (t <= 0 || t == l.length() - 1) continue;
        String k = l.substring(0, t).trim();
        int v = Integer.parseInt(l.substring(t + 1).trim());
        if (k.equals("eos")) p.eos = v; else if (k.equals("ini")) p.ini = v; else if (k.equals("pad")) p.pad = v; else if (k.equals("unk")) p.unk = v; else if (k.equals("pre")) p.pre = v;
      }
    } finally { r.close(); }
    if (p.pontos.isEmpty() || p.numero.isEmpty()) throw new IOException("pacote sem vocabulário");
    return p;
  }

  private static BufferedReader abrir(File f) throws IOException { return new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"), 1 << 16); }

  /** Texto -> números das peças, já com o marcador de idioma (se o modelo usa) e o de fim. */
  public int[] ids(String texto) {
    String t = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFKC).trim();
    StringBuilder sb = new StringBuilder();
    // separa nas brancas de qualquer tipo (sem expressão regular: o Android não aceita a opção de Unicode que o computador aceita)
    boolean dentro = false;
    for (int i = 0; i < t.length(); i++) {
      char c = t.charAt(i);
      if (Character.isWhitespace(c) || Character.isSpaceChar(c)) { dentro = false; continue; }
      if (!dentro) { sb.append('\u2581'); dentro = true; }
      sb.append(c);
    }
    String tudo = sb.toString();
    int n = tudo.codePointCount(0, tudo.length());
    int[] cp = new int[n];
    for (int i = 0, j = 0; i < n; i++) { cp[i] = tudo.codePointAt(j); j += Character.charCount(cp[i]); }
    double[] melhor = new double[n + 1];
    int[] volta = new int[n + 1];
    java.util.Arrays.fill(melhor, -1e18);
    melhor[0] = 0;
    for (int i = 0; i < n; i++) {
      if (melhor[i] <= -1e17) continue;
      int lim = Math.min(maior, n - i);
      for (int k = 1; k <= lim; k++) {
        Float sc = pontos.get(new String(cp, i, k));
        double v;
        if (sc == null) { if (k > 1) continue; v = pontoDesconhecida; } else v = sc;
        if (melhor[i] + v > melhor[i + k]) { melhor[i + k] = melhor[i] + v; volta[i + k] = i; }
      }
    }
    java.util.ArrayList<Integer> o = new java.util.ArrayList<Integer>();
    for (int i = n; i > 0; i = volta[i]) { Integer id = numero.get(new String(cp, volta[i], i - volta[i])); o.add(id == null ? unk : id); }
    int[] r = new int[o.size() + (pre >= 0 ? 2 : 1)];
    int k = 0;
    if (pre >= 0) r[k++] = pre;
    for (int i = o.size() - 1; i >= 0; i--) r[k++] = o.get(i);
    r[k] = eos;
    return r;
  }

  /** Números devolvidos pelo modelo -> frase. */
  public String texto(long[] y, int de, int ate) {
    StringBuilder s = new StringBuilder();
    for (int i = de; i < ate; i++) {
      int id = (int) y[i];
      if (id == eos || id == pad || id == unk) continue;
      String p = peca.get(id);
      if (p != null) s.append(p);
    }
    return s.toString().replace('\u2581', ' ').trim();
  }
}
