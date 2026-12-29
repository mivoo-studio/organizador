package com.mivoo.organizador;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Properties;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** PIN do cofre: guarda só um resumo com sal (nunca o PIN) e faz esperar depois de erros seguidos. */
public class Tranca {
  private static final int VOLTAS = 120000;
  private final File arq;

  public Tranca(File pastaPrivada) { arq = new File(pastaPrivada, "tranca.properties"); }

  public static boolean pinValido(String p) { return p != null && p.matches("[0-9]{4,12}"); }

  private static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }
  private static byte[] deHex(String s) { byte[] b = new byte[s.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16); return b; }

  private static byte[] resumo(String pin, byte[] sal) throws Exception {
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(new PBEKeySpec(pin.toCharArray(), sal, VOLTAS, 256)).getEncoded();
  }

  private Properties ler() {
    Properties p = new Properties();
    try { if (arq.isFile()) { FileInputStream in = new FileInputStream(arq); try { p.load(in); } finally { in.close(); } } } catch (Exception e) { }
    return p;
  }

  private void gravar(Properties p) throws Exception {
    File tmp = new File(arq.getPath() + ".tmp");
    FileOutputStream o = new FileOutputStream(tmp);
    try { p.store(o, null); o.getFD().sync(); } finally { o.close(); }
    if (!tmp.renameTo(arq)) throw new Exception("gravar");
  }

  public synchronized boolean temPin() { Properties p = ler(); return p.getProperty("sal") != null && p.getProperty("resumo") != null; }

  public synchronized boolean definir(String pin) {
    try {
      if (!pinValido(pin)) return false;
      byte[] sal = new byte[16];
      new SecureRandom().nextBytes(sal);
      Properties p = new Properties();
      p.setProperty("sal", hex(sal)); p.setProperty("resumo", hex(resumo(pin, sal))); p.setProperty("erros", "0"); p.setProperty("ate", "0");
      gravar(p);
      return true;
    } catch (Exception e) { return false; }
  }

  /** Segundos que ainda falta esperar antes de poder tentar (0 = pode). */
  public synchronized long espera(long agora) {
    long ate = Long.parseLong(ler().getProperty("ate", "0"));
    return ate > agora ? (ate - agora + 999) / 1000 : 0;
  }

  /** 0 = PIN certo; -1 = errado; maior que zero = segundos de espera. */
  public synchronized long conferir(String pin, long agora) {
    try {
      Properties p = ler();
      if (p.getProperty("sal") == null) return -1;
      long e = espera(agora);
      if (e > 0) return e;
      boolean certo = pin != null && MessageDigest.isEqual(resumo(pin, deHex(p.getProperty("sal"))), deHex(p.getProperty("resumo")));
      int erros = certo ? 0 : Integer.parseInt(p.getProperty("erros", "0")) + 1;
      long pausa = erros < 5 ? 0 : Math.min(15 * 60, 30L << Math.min(erros - 5, 5));       // 30 s, 1 min, 2 min... até 15 min
      p.setProperty("erros", String.valueOf(erros));
      p.setProperty("ate", String.valueOf(pausa > 0 ? agora + pausa * 1000 : 0));
      gravar(p);
      return certo ? 0 : pausa > 0 ? pausa : -1;
    } catch (Exception e) { return -1; }
  }

  public synchronized int errosSeguidos() { return Integer.parseInt(ler().getProperty("erros", "0")); }
}
