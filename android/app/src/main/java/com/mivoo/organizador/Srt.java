package com.mivoo.organizador;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Monta um arquivo de legenda .srt: número, tempo de início e fim, e o texto em até duas linhas. */
public final class Srt {
  private final List<String> blocos = new ArrayList<String>();
  private double ultimoFim = 0;

  /** "01:02:03,450" */
  public static String tempo(double seg) {
    if (seg < 0 || Double.isNaN(seg)) seg = 0;
    long ms = Math.round(seg * 1000);
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", ms / 3600000, (ms / 60000) % 60, (ms / 1000) % 60, ms % 1000);
  }

  /** Quebra o texto em duas linhas parecidas quando passa de 42 letras (o costume das legendas). */
  public static String quebrar(String t) {
    t = t.trim().replaceAll("\\s+", " ");
    if (t.length() <= 42) return t;
    int meio = t.length() / 2, melhor = -1;
    for (int i = 0; i < t.length(); i++) if (t.charAt(i) == ' ' && (melhor < 0 || Math.abs(i - meio) < Math.abs(melhor - meio))) melhor = i;
    return melhor < 0 ? t : t.substring(0, melhor) + "\n" + t.substring(melhor + 1);
  }

  /** Acrescenta uma fala. Texto vazio é ignorado; o tempo nunca volta para trás nem se sobrepõe à fala anterior. */
  public void juntar(double inicio, double fim, String texto) {
    if (texto == null) return;
    texto = texto.trim();
    if (texto.length() == 0) return;
    if (inicio < ultimoFim) inicio = ultimoFim;
    if (fim < inicio + 0.3) fim = inicio + 0.3;
    blocos.add((blocos.size() + 1) + "\n" + tempo(inicio) + " --> " + tempo(fim) + "\n" + quebrar(texto) + "\n");
    ultimoFim = fim;
  }

  public int falas() { return blocos.size(); }

  @Override public String toString() {
    StringBuilder s = new StringBuilder();
    for (String b : blocos) s.append(b).append('\n');
    return s.toString();
  }
}
