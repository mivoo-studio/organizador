package com.mivoo.organizador;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * "Pacotes de IA": os modelos grandes não vão dentro do app. A pessoa baixa o .zip pelo navegador e o app,
 * que continua sem internet, instala a partir da pasta Download para a área particular dele.
 */
public final class Pacotes {
  private Pacotes() { }
  public static final String PREFIXO = "organizador-pacote-";

  public interface Andamento { void em(long feito, long total); }

  /** Identidade de um pacote pelo nome do arquivo: "organizador-pacote-legendas-rapido.zip" -> "legendas-rapido". Null se não for um pacote. */
  public static String idDe(String nomeZip) {
    if (nomeZip == null) return null;
    String n = nomeZip.toLowerCase(java.util.Locale.ROOT);
    if (!n.startsWith(PREFIXO) || !n.endsWith(".zip")) return null;
    String id = n.substring(PREFIXO.length(), n.length() - 4).replaceAll(" ?\\(\\d+\\)$", "");
    return id.matches("[a-z0-9][a-z0-9-]{1,40}") ? id : null;
  }

  /**
   * Abre o zip dentro de base/id. Só aceita arquivos soltos (sem subpastas, sem "..", sem nome escondido),
   * exige o "pacote.json" e troca o pacote antigo pelo novo só depois de tudo ter dado certo.
   */
  public static File instalar(File zip, File base, Andamento a) throws IOException {
    String id = idDe(zip.getName());
    if (id == null || !zip.isFile()) throw new IOException("não é um pacote");
    if (!base.isDirectory() && !base.mkdirs()) throw new IOException("sem pasta");
    File tmp = new File(base, id + ".parte"), fim = new File(base, id);
    apagar(tmp);
    if (!tmp.mkdir()) throw new IOException("sem pasta");
    long total = zip.length(), feito = 0;
    boolean temFicha = false;
    ZipInputStream z = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip), 1 << 16));
    try {
      byte[] b = new byte[1 << 16];
      ZipEntry e;
      int n = 0;
      while ((e = z.getNextEntry()) != null) {
        String nome = e.getName();
        if (e.isDirectory()) continue;
        if (nome.contains("/") || nome.contains("\\") || nome.startsWith(".") || nome.length() > 120 || ++n > 40) throw new IOException("pacote estranho");
        File s = new File(tmp, nome);
        if (!s.getCanonicalPath().equals(new File(tmp.getCanonicalFile(), nome).getPath())) throw new IOException("pacote estranho");
        FileOutputStream o = new FileOutputStream(s);
        try {
          int k;
          while ((k = z.read(b)) > 0) {
            o.write(b, 0, k);
            feito += k;
            if (feito > 3L * 1024 * 1024 * 1024) throw new IOException("grande demais");
            if (a != null) a.em(Math.min(feito, total), total);
          }
        } finally { o.close(); }
        if (nome.equals("pacote.json")) temFicha = true;
      }
    } catch (IOException e) { apagar(tmp); throw e; }
    finally { z.close(); }
    if (!temFicha) { apagar(tmp); throw new IOException("sem ficha"); }
    apagar(fim);
    if (!tmp.renameTo(fim)) { apagar(tmp); throw new IOException("não troquei"); }
    return fim;
  }

  /** Pasta do pacote instalado, ou null. */
  public static File instalado(File base, String id) {
    File d = new File(base, id);
    return id != null && id.matches("[a-z0-9][a-z0-9-]{1,40}") && new File(d, "pacote.json").isFile() ? d : null;
  }

  /** Primeiro arquivo da pasta cujo nome termina assim (os modelos mudam de nome conforme o tamanho). */
  public static File achar(File pasta, String fim) {
    String[] l = pasta == null ? null : pasta.list();
    if (l != null) { java.util.Arrays.sort(l); for (String n : l) if (n.endsWith(fim)) return new File(pasta, n); }
    return null;
  }

  public static long tamanho(File d) {
    long t = 0;
    File[] l = d.listFiles();
    if (l != null) for (File f : l) t += f.isDirectory() ? tamanho(f) : f.length();
    return t;
  }

  public static void apagar(File d) {
    File[] l = d.listFiles();
    if (l != null) for (File f : l) { if (f.isDirectory()) apagar(f); else f.delete(); }
    d.delete();
  }
}
