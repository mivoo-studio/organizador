package com.mivoo.organizador;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Texto que aparece na imagem de um vídeo (legenda gravada, letreiro): junta o que foi lido quadro a quadro
 * em "falas" com começo, fim e lugar na tela, para depois traduzir e mostrar por cima.
 */
public final class TextoTela {
  private TextoTela() { }

  /** Um texto lido num quadro. Posição e tamanho em fração da imagem (0 a 1). */
  public static final class Trecho {
    public final String texto; public final float x, y, w, h;
    /** Inclinação do texto em graus (0 = reto) e altura de uma linha, em fração da imagem. */
    public final float ang, linha;
    public Trecho(String texto, float x, float y, float w, float h) { this(texto, x, y, w, h, 0, h / Math.max(1, texto.split("\n").length)); }
    public Trecho(String texto, float x, float y, float w, float h, float ang, float linha) { this.texto = texto; this.x = x; this.y = y; this.w = w; this.h = h; this.ang = ang; this.linha = linha; }
  }

  public static final class Fala {
    public double a, z;
    public String o, t = "";
    public float x, y, w, h;
    public float ang, linha;
    /** Quantos quadros viram este texto, quanto ele andou na tela desde a primeira vez, e se faz parte da faixa fixa de legenda. */
    public int vistos = 1;
    public float deriva;
    public boolean faixa;
    float cx0, cy0;
    int falhas;
    String chave;
  }

  /** Só letras e números, minúsculo: para comparar duas leituras do mesmo texto. */
  public static String chave(String s) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (Character.isLetterOrDigit(c)) b.append(Character.toLowerCase(c)); }
    return b.toString();
  }

  /** Tem pelo menos duas letras (descarta números soltos e sujeira da leitura). */
  public static boolean vale(String s) {
    int n = 0;
    for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i)) && ++n >= 2) return true;
    return false;
  }

  /** As duas leituras são o mesmo texto? Aceita pequenas diferenças (a leitura erra uma letra de vez em quando). */
  public static boolean parecido(String a, String b) {
    if (a.equals(b)) return true;
    int n = a.length(), m = b.length(), maior = Math.max(n, m);
    if (maior == 0 || Math.abs(n - m) > maior / 4) return false;
    if (maior > 400) return false;
    int[] ant = new int[m + 1], cur = new int[m + 1];
    for (int j = 0; j <= m; j++) ant[j] = j;
    for (int i = 1; i <= n; i++) {
      cur[0] = i;
      for (int j = 1; j <= m; j++) cur[j] = Math.min(Math.min(cur[j - 1], ant[j]) + 1, ant[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
      int[] x = ant; ant = cur; cur = x;
    }
    return ant[m] * 5 <= maior;      // até 20% de diferença
  }

  /** Prepara o texto para o tradutor: uma linha só, e texto todo em maiúsculas vira frase normal (o tradutor erra com maiúsculas). */
  public static String paraTraduzir(String s) {
    s = s.replaceAll("\\s+", " ").trim();
    int mai = 0, min = 0;
    for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (Character.isUpperCase(c)) mai++; else if (Character.isLowerCase(c)) min++; }
    if (mai >= 4 && mai > min * 3) {
      StringBuilder b = new StringBuilder(s.toLowerCase(Locale.ROOT));
      boolean inicio = true;
      for (int i = 0; i < b.length(); i++) {
        char c = b.charAt(i);
        if (inicio && Character.isLetter(c)) { b.setCharAt(i, Character.toUpperCase(c)); inicio = false; }
        else if (c == '.' || c == '!' || c == '?') inicio = true;
      }
      s = b.toString().replaceAll("\\bi\\b", "I");
    }
    return s;
  }

  public static final class Agrupador {
    private final List<Fala> abertas = new ArrayList<Fala>(), prontas = new ArrayList<Fala>();

    /** Recebe o que foi lido no instante t (segundos). "passo" é o intervalo entre um quadro e o próximo. */
    public void quadro(double t, double passo, List<Trecho> lidos) {
      boolean[] visto = new boolean[abertas.size()];
      List<Fala> novas = new ArrayList<Fala>();
      if (lidos != null) for (Trecho r : lidos) {
        if (r == null || r.texto == null || !vale(r.texto)) continue;
        String k = chave(r.texto);
        Fala igual = null;
        for (int i = 0; i < abertas.size() && igual == null; i++) {
          Fala f = abertas.get(i);
          boolean perto = Math.abs((f.y + f.h / 2) - (r.y + r.h / 2)) < 0.08f && f.x < r.x + r.w && r.x < f.x + f.w;
          if (!visto[i] && perto && parecido(f.chave, k)) { igual = f; visto[i] = true; }
        }
        if (igual != null) {
          igual.z = t + passo; igual.falhas = 0; igual.vistos++;
          igual.deriva = Math.max(igual.deriva, Math.max(Math.abs(r.x + r.w / 2 - igual.cx0), Math.abs(r.y + r.h / 2 - igual.cy0)));
          float x2 = Math.max(igual.x + igual.w, r.x + r.w), y2 = Math.max(igual.y + igual.h, r.y + r.h);
          igual.x = Math.min(igual.x, r.x); igual.y = Math.min(igual.y, r.y); igual.w = x2 - igual.x; igual.h = y2 - igual.y;
        } else {
          Fala f = new Fala();
          f.a = t; f.z = t + passo; f.o = r.texto.trim(); f.chave = k; f.x = r.x; f.y = r.y; f.w = r.w; f.h = r.h; f.ang = Math.abs(r.ang); f.linha = r.linha; f.cx0 = r.x + r.w / 2; f.cy0 = r.y + r.h / 2;
          novas.add(f);
        }
      }
      // quem não apareceu neste quadro ganha uma chance (a leitura falha de vez em quando); na segunda falha, fecha
      for (int i = abertas.size() - 1; i >= 0; i--) if (!visto[i] && ++abertas.get(i).falhas >= 2) prontas.add(abertas.remove(i));
      abertas.addAll(novas);
    }

    public List<Fala> fim() {
      prontas.addAll(abertas);
      abertas.clear();
      Collections.sort(prontas, new Comparator<Fala>() { public int compare(Fala p, Fala q) { return Double.compare(p.a, q.a); } });
      return prontas;
    }
  }

  /**
   * Fica só com o texto posto POR CIMA do vídeo: a legenda (reta, no centro, sempre na mesma altura e tamanho)
   * e os balões e letreiros (retos e parados no lugar enquanto aparecem, em qualquer ponto da tela).
   * Texto do cenário (embalagem, placa, tatuagem) costuma estar torto ou andar junto com a câmera, e sai.
   * Se não der para reconhecer nada assim, devolve o texto reto que houver.
   */
  public static List<Fala> sobreposto(List<Fala> todas) {
    List<Fala> o = new ArrayList<Fala>(soLegenda(todas));
    boolean achouFaixa = false;
    for (Fala f : o) if (f.faixa) achouFaixa = true;
    if (!achouFaixa) o.clear();
    for (Fala f : todas) if (!o.contains(f) && f.ang <= 8f && f.vistos >= 2 && f.deriva <= 0.012f) o.add(f);
    if (o.isEmpty()) for (Fala f : todas) if (f.ang <= 8f) o.add(f);
    Collections.sort(o, new Comparator<Fala>() { public int compare(Fala p, Fala q) { return Double.compare(p.a, q.a); } });
    return o;
  }

  /** A faixa fixa de legenda (marca cada fala dela com "faixa"). Sem faixa reconhecível, devolve o texto reto, sem marcar. */
  public static List<Fala> soLegenda(List<Fala> todas) {
    List<Fala> retas = new ArrayList<Fala>(), cand = new ArrayList<Fala>();
    for (Fala f : todas) if (f.ang <= 8f) { retas.add(f); if (Math.abs(f.x + f.w / 2 - 0.5f) <= 0.15f) cand.add(f); }
    if (cand.size() < 3) return retas;
    final float passo = 0.02f;
    int[] conta = new int[(int) (1 / passo) + 3];
    for (Fala f : cand) conta[faixa(f, passo)]++;
    int melhor = 1, pMelhor = 0;
    int[] soma = new int[conta.length];
    for (int b = 1; b < conta.length - 1; b++) { soma[b] = conta[b - 1] + conta[b] + conta[b + 1]; if (soma[b] > pMelhor) { pMelhor = soma[b]; melhor = b; } }
    if (pMelhor < 3) return retas;
    List<Fala> o = new ArrayList<Fala>();
    for (int b = 1; b < conta.length - 1; b++) {
      // a faixa principal e qualquer outra quase tão cheia (legenda em cima e embaixo, por exemplo)
      boolean pico = soma[b] >= soma[b - 1] && soma[b] >= soma[b + 1];
      if (!(b == melhor || (pico && Math.abs(b - melhor) > 2 && soma[b] * 2 >= pMelhor))) continue;
      List<Float> alturas = new ArrayList<Float>();
      for (Fala f : cand) if (Math.abs(faixa(f, passo) - b) <= 1) alturas.add(f.linha);
      Collections.sort(alturas);
      float meio = alturas.get(alturas.size() / 2);
      for (Fala f : cand) if (Math.abs(faixa(f, passo) - b) <= 1 && f.linha >= meio * 0.7f && f.linha <= meio * 1.45f && !o.contains(f)) { f.faixa = true; o.add(f); }
    }
    Collections.sort(o, new Comparator<Fala>() { public int compare(Fala p, Fala q) { return Double.compare(p.a, q.a); } });
    return o;
  }

  /** Em que faixa de altura da tela a primeira linha do texto está. */
  private static int faixa(Fala f, float passo) { return 1 + Math.max(0, Math.min((int) (1 / passo), (int) ((f.y + f.linha / 2) / passo))); }

  /**
   * Legenda que aparece duas ou três palavras por vez: junta os pedaços seguidos numa frase só, para o tradutor
   * ver o sentido inteiro. A frase junta vale do começo do primeiro pedaço ao fim do último.
   */
  public static List<Fala> frases(List<Fala> falas) {
    List<Fala> o = new ArrayList<Fala>();
    Fala g = null;
    int palavras = 0;
    for (Fala f : falas) {
      if (!f.faixa) { o.add(f); continue; }          // balão ou letreiro: fica inteiro, no lugar e na hora dele
      String t = f.o.replaceAll("\\s+", " ").trim();
      int n = t.isEmpty() ? 0 : t.split(" ").length;
      boolean junta = g != null && f.a - g.z <= 0.7 && f.a >= g.a && f.z - g.a <= 6.0 && palavras + n <= 14
          && g.faixa && f.faixa && Math.abs((f.y + f.linha / 2) - (g.y + g.linha / 2)) <= 0.05f && !g.o.matches(".*[.!?…]$");
      if (!junta) {
        g = new Fala();
        g.a = f.a; g.z = f.z; g.o = t; g.x = f.x; g.y = f.y; g.w = f.w; g.h = f.h; g.ang = f.ang; g.linha = f.linha; g.chave = f.chave; g.faixa = f.faixa; g.vistos = f.vistos; g.deriva = f.deriva;
        palavras = n;
        o.add(g);
      } else {
        g.o = emenda(g.o, t);
        palavras = g.o.split(" ").length;
        g.z = Math.max(g.z, f.z);
        float x2 = Math.max(g.x + g.w, f.x + f.w), y2 = Math.max(g.y + g.h, f.y + f.h);
        g.x = Math.min(g.x, f.x); g.y = Math.min(g.y, f.y); g.w = x2 - g.x; g.h = y2 - g.y;
      }
    }
    Collections.sort(o, new Comparator<Fala>() { public int compare(Fala p, Fala q) { return Double.compare(p.a, q.a); } });
    return o;
  }

  /** Junta dois pedaços; se o segundo repete o fim do primeiro (legenda que desliza), não duplica as palavras. */
  static String emenda(String a, String b) {
    String[] pa = a.split(" "), pb = b.split(" ");
    for (int k = Math.min(pa.length, pb.length); k >= 1; k--) {
      boolean igual = true;
      for (int i = 0; i < k && igual; i++) igual = chave(pa[pa.length - k + i]).equals(chave(pb[i])) && !chave(pb[i]).isEmpty();
      if (igual) {
        StringBuilder s = new StringBuilder(a);
        for (int i = k; i < pb.length; i++) s.append(' ').append(pb[i]);
        return s.toString();
      }
    }
    return a + " " + b;
  }

  /**
   * Agrupa as linhas de um bloco em "unidades" para traduzir: uma linha que continua na de baixo (a de baixo começa
   * com letra minúscula e a de cima não terminou a frase) fica junto; item de lista, título e linha de cardápio ficam sozinhos.
   * Devolve, para cada unidade, os índices das linhas dela.
   */
  public static List<int[]> unidades(List<String> linhas) {
    List<int[]> o = new ArrayList<int[]>();
    int ini = 0;
    for (int i = 1; i <= linhas.size(); i++) {
      boolean continua = false;
      if (i < linhas.size()) {
        String a = linhas.get(i - 1).trim(), b = linhas.get(i).trim();
        continua = !a.isEmpty() && !b.isEmpty() && Character.isLowerCase(b.charAt(0)) && !a.matches(".*[.!?:;]$") && i - ini < 8;
      }
      if (!continua) {
        int[] u = new int[i - ini];
        for (int k = 0; k < u.length; k++) u[k] = ini + k;
        o.add(u);
        ini = i;
      }
    }
    return o;
  }

  /** Reparte a tradução de uma unidade pelas linhas dela, cada linha com um pedaço proporcional à largura que tinha. */
  public static String[] repartir(String traducao, float[] larguras) {
    String[] o = new String[larguras.length];
    String t = traducao.replaceAll("\\s+", " ").trim();
    if (o.length == 1) { o[0] = t; return o; }
    String[] p = t.isEmpty() ? new String[0] : t.split(" ");
    float total = 0;
    for (float l : larguras) total += Math.max(l, 0.0001f);
    int letras = t.length(), k = 0;
    for (int i = 0; i < o.length; i++) {
      StringBuilder b = new StringBuilder();
      float cota = letras * Math.max(larguras[i], 0.0001f) / total;
      int faltam = o.length - 1 - i;
      while (k < p.length - faltam || (i == o.length - 1 && k < p.length)) {
        if (i < o.length - 1 && b.length() > 0 && b.length() + 1 + p[k].length() > cota + 2) break;
        if (b.length() > 0) b.append(' ');
        b.append(p[k++]);
      }
      o[i] = b.toString();
    }
    return o;
  }
}
