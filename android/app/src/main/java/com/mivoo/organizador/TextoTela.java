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
    public Trecho(String texto, float x, float y, float w, float h) { this.texto = texto; this.x = x; this.y = y; this.w = w; this.h = h; }
  }

  public static final class Fala {
    public double a, z;
    public String o, t = "";
    public float x, y, w, h;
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
          igual.z = t + passo; igual.falhas = 0;
          float x2 = Math.max(igual.x + igual.w, r.x + r.w), y2 = Math.max(igual.y + igual.h, r.y + r.h);
          igual.x = Math.min(igual.x, r.x); igual.y = Math.min(igual.y, r.y); igual.w = x2 - igual.x; igual.h = y2 - igual.y;
        } else {
          Fala f = new Fala();
          f.a = t; f.z = t + passo; f.o = r.texto.trim(); f.chave = k; f.x = r.x; f.y = r.y; f.w = r.w; f.h = r.h;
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
}
