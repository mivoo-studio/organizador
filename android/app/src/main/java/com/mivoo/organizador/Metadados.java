package com.mivoo.organizador;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * Lê os dados escondidos de vídeos MP4 e limpa localização, aparelho e data de fotos e vídeos.
 * A limpeza só apaga as etiquetas, no lugar onde estão: imagem e som não são recomprimidos nem mudam de posição.
 */
public final class Metadados {
  private Metadados() {}
  public static final int LOCAL = 1, APARELHO = 2, DATA = 4;

  public static boolean podeLimpar(String nome) {
    String e = Galeria.ext(nome);
    return " mp4 mov m4v 3gp jpg jpeg png webp heic heif ".contains(" " + e + " ");
  }

  // ---------- acesso ao arquivo ----------
  private static final class Arq {
    final RandomAccessFile r; final byte[] b = new byte[1 << 16]; long ini = -1; int n; final long tam;
    Arq(File f, boolean grava) throws IOException { r = new RandomAccessFile(f, grava ? "rw" : "r"); tam = r.length(); }
    int em(long p) throws IOException {
      if (p < 0 || p >= tam) return -1;
      if (ini < 0 || p < ini || p >= ini + n) { ini = p; r.seek(p); n = (int) Math.min(b.length, tam - p); r.readFully(b, 0, n); }
      return b[(int) (p - ini)] & 255;
    }
    long be(long p, int q) throws IOException { long v = 0; for (int i = 0; i < q; i++) { int x = em(p + i); if (x < 0) throw new IOException("fim"); v = v << 8 | x; } return v; }
    long le(long p, int q) throws IOException { long v = 0; for (int i = q - 1; i >= 0; i--) { int x = em(p + i); if (x < 0) throw new IOException("fim"); v = v << 8 | x; } return v; }
    String txt(long p, int q) throws IOException { byte[] c = lote(p, q); return new String(c, "ISO-8859-1"); }
    byte[] lote(long p, int q) throws IOException { byte[] c = new byte[q]; r.seek(p); r.readFully(c); return c; }
    void poe(long p, byte[] c) throws IOException { r.seek(p); r.write(c); ini = -1; }
    void zera(long p, long q) throws IOException { if (q <= 0 || p < 0 || p + q > tam) return; byte[] z = new byte[(int) Math.min(q, 1 << 16)]; r.seek(p); while (q > 0) { int k = (int) Math.min(q, z.length); r.write(z, 0, k); q -= k; } ini = -1; }
  }

  // ---------- MP4 ----------
  private static final class Cx { String t; long p, dados, fim; }
  private static List<Cx> caixas(Arq a, long p, long fim) throws IOException {
    List<Cx> l = new ArrayList<Cx>();
    while (p + 8 <= fim && l.size() < 10000) {
      long n = a.be(p, 4); Cx c = new Cx(); c.p = p; c.t = a.txt(p + 4, 4); c.dados = p + 8;
      if (n == 1) { n = a.be(p + 8, 8); c.dados = p + 16; } else if (n == 0) n = fim - p;
      if (n < c.dados - p || p + n > fim) break;
      c.fim = p + n; l.add(c); p += n;
    }
    return l;
  }
  private static Cx acha(List<Cx> l, String t) { for (Cx c : l) if (c.t.equals(t)) return c; return null; }
  /** "meta" às vezes tem 4 bytes de versão antes do conteúdo (MP4) e às vezes não (MOV). */
  private static List<Cx> dentroMeta(Arq a, Cx m) throws IOException {
    boolean direto = m.fim - m.dados >= 8 && a.txt(m.dados + 4, 4).equals("hdlr");
    return caixas(a, m.dados + (direto ? 0 : 4), m.fim);
  }
  private static String texto(Arq a, long p, long q) throws IOException {
    if (q <= 0 || q > 4096) return "";
    String s = new String(a.lote(p, (int) q), "UTF-8").replace("\0", "").trim();
    return s;
  }

  /** marca, modelo, codigo, sistema, fuso, criado (segundos desde 1970, UTC), quadros, padrao, marcas, camadas. */
  public static Map<String, String> lerMp4(File f) {
    Map<String, String> m = new LinkedHashMap<String, String>();
    try {
      Arq a = new Arq(f, false);
      try {
        List<Cx> topo = caixas(a, 0, a.tam);
        Cx ft = acha(topo, "ftyp"), mv = acha(topo, "moov");
        if (ft != null) m.put("padrao", a.txt(ft.dados, 4).trim());
        if (mv == null) return m;
        List<String> marcas = new ArrayList<String>();
        for (Cx c : caixas(a, mv.dados, mv.fim)) {
          if (c.t.equals("mvhd")) { long s = a.em(c.dados) == 1 ? a.be(c.dados + 4, 8) : a.be(c.dados + 4, 4); s -= 2082844800L; if (s > 0) m.put("criado", String.valueOf(s)); }
          else if (c.t.equals("trak")) {
            Cx md = acha(caixas(a, c.dados, c.fim), "mdia"); if (md == null) continue;
            List<Cx> l = caixas(a, md.dados, md.fim); Cx h = acha(l, "hdlr"), mi = acha(l, "minf");
            if (h == null || mi == null || !a.txt(h.dados + 8, 4).equals("vide") || m.containsKey("quadros")) continue;
            Cx st = acha(caixas(a, mi.dados, mi.fim), "stbl"); if (st == null) continue;
            Cx sz = acha(caixas(a, st.dados, st.fim), "stsz"); if (sz != null) m.put("quadros", String.valueOf(a.be(sz.dados + 8, 4)));
          } else if (c.t.equals("udta")) {
            for (Cx u : caixas(a, c.dados, c.fim)) {
              if (u.t.equals("auth")) m.put("modelo", texto(a, u.dados + 6, u.fim - u.dados - 6));
              else if (u.t.equals("smta")) { Cx x = acha(caixas(a, u.dados + 4, u.fim), "mdln"); if (x != null) m.put("codigo", texto(a, x.dados, x.fim - x.dados)); m.put("marca", "Samsung"); }
              else if (u.t.equals("SDLN") || u.t.equals("smrd")) marcas.add(texto(a, u.dados, u.fim - u.dados));
              else if (u.t.equals("\u00a9mak")) m.put("marca", texto(a, u.dados + 4, u.fim - u.dados - 4));
              else if (u.t.equals("\u00a9mod")) m.put("modelo", texto(a, u.dados + 4, u.fim - u.dados - 4));
              else if (u.t.equals("\u00a9swr")) m.put("programa", texto(a, u.dados + 4, u.fim - u.dados - 4));
            }
          } else if (c.t.equals("meta")) {
            for (Object[] k : chaves(a, c)) {
              String n = (String) k[0], v = valor(a, (Long) k[1], (Long) k[2]);
              if (v.length() == 0) continue;
              if (n.equals("com.android.version")) m.put("sistema", "Android " + v);
              else if (n.equals("com.android.manufacturer") || n.endsWith("quicktime.make")) m.put("marca", v);
              else if (n.equals("com.android.model") || n.endsWith("quicktime.model")) m.put("modelo", v);
              else if (n.endsWith("quicktime.software")) m.put("programa", v);
              else if (n.endsWith("utc_offset")) m.put("fuso", v);
              else if (n.endsWith("temporal_layers_count")) m.put("camadas", v);
            }
          }
        }
        StringBuilder s = new StringBuilder(); for (String x : marcas) if (x.length() > 0) s.append(s.length() > 0 ? ", " : "").append(x);
        if (s.length() > 0) m.put("marcas", s.toString());
      } finally { a.r.close(); }
    } catch (Throwable t) { }
    for (java.util.Iterator<String> i = m.values().iterator(); i.hasNext(); ) if (i.next().length() == 0) i.remove();
    return m;
  }
  /** Lista {nome da chave, início do valor, fim do valor} de um bloco "meta" com chaves por extenso. */
  private static List<Object[]> chaves(Arq a, Cx meta) throws IOException {
    List<Object[]> r = new ArrayList<Object[]>();
    List<Cx> l = dentroMeta(a, meta); Cx k = acha(l, "keys"), il = acha(l, "ilst");
    if (k == null || il == null) return r;
    List<String> ns = new ArrayList<String>();
    long p = k.dados + 8; int q = (int) Math.min(1000, a.be(k.dados + 4, 4));
    for (int i = 0; i < q && p + 8 <= k.fim; i++) { long n = a.be(p, 4); if (n < 8 || p + n > k.fim) break; ns.add(a.txt(p + 8, (int) Math.min(300, n - 8))); p += n; }
    for (Cx x : caixas(a, il.dados, il.fim)) { int i = (int) a.be(x.p + 4, 4); if (i >= 1 && i <= ns.size()) r.add(new Object[] {ns.get(i - 1), x.dados, x.fim}); }
    return r;
  }
  private static String valor(Arq a, long p, long fim) throws IOException {
    for (Cx d : caixas(a, p, fim)) if (d.t.equals("data") && d.fim - d.dados > 8) {
      int tp = (int) a.be(d.dados, 4); long v = d.dados + 8, q = d.fim - v;
      if (tp == 1) return texto(a, v, q);
      if (tp == 23 && q == 4) { float x = Float.intBitsToFloat((int) a.be(v, 4)); return x == Math.rint(x) ? String.valueOf((long) x) : String.valueOf(x); }
      if ((tp == 21 || tp == 22 || tp == 67) && q <= 8) return String.valueOf(a.be(v, (int) q));
    }
    return "";
  }

  private static boolean tira(String n, int o) {
    String s = n.toLowerCase(java.util.Locale.US);
    boolean l = s.contains("location") || s.contains("gps"), d = s.contains("date") || s.contains("utc_offset") || s.contains("time");
    if (s.contains("temporal")) return false;
    if (l) return (o & LOCAL) != 0;
    if (d) return (o & DATA) != 0;
    return (o & APARELHO) != 0 && (s.contains("android.version") || s.contains("manufacturer") || s.contains("model") || s.endsWith(".make") || s.contains("software") || s.contains("camera") || s.contains("lens") || s.contains("author"));
  }
  /** Apaga uma caixa: vira espaço livre, do mesmo tamanho. */
  private static void some(Arq a, Cx c) throws IOException { a.poe(c.p + 4, new byte[] {'f', 'r', 'e', 'e'}); a.zera(c.dados, c.fim - c.dados); }

  private static void limparMp4(Arq a, long ini, long fim, int o) throws IOException {
    for (Cx c : caixas(a, ini, fim)) {
      if (c.t.equals("uuid") && c.dados + 16 < c.fim && c.fim - c.dados < 8 << 20) xmp(a, c.dados + 16, c.fim, o);
      if (c.t.equals("sefd")) sef(a, c.fim, o);
      if (c.t.equals("moov") || c.t.equals("moof")) limparMoov(a, c, o);
      if (c.t.equals("meta")) limparMeta(a, c, o);
    }
  }
  private static void limparMoov(Arq a, Cx m, int o) throws IOException {
    for (Cx c : caixas(a, m.dados, m.fim)) {
      if ((o & DATA) != 0 && (c.t.equals("mvhd") || c.t.equals("tkhd") || c.t.equals("mdhd"))) a.zera(c.dados + 4, a.em(c.dados) == 1 ? 16 : 8);
      else if (c.t.equals("trak") || c.t.equals("mdia")) limparMoov(a, c, o);
      else if (c.t.equals("meta")) limparMeta(a, c, o);
      else if (c.t.equals("udta")) for (Cx u : caixas(a, c.dados, c.fim)) {
        String t = u.t;
        if (t.equals("meta")) { limparMeta(a, u, o); continue; }
        if (t.equals("XMP_")) { xmp(a, u.dados, u.fim, o); continue; }
        boolean l = t.equals("\u00a9xyz") || t.equals("loci"), d = t.equals("\u00a9day") || t.equals("date"),
          ap = " auth smta SDLN smrd manu modl slno cami lens \u00a9mak \u00a9mod \u00a9swr \u00a9aut ".contains(" " + t + " ");
        if (l && (o & LOCAL) != 0 || d && (o & DATA) != 0 || ap && (o & APARELHO) != 0) some(a, u);
      }
    }
  }
  private static void limparMeta(Arq a, Cx m, int o) throws IOException {
    for (Object[] k : chaves(a, m)) if (tira((String) k[0], o)) for (Cx d : caixas(a, (Long) k[1], (Long) k[2])) if (d.t.equals("data") && d.fim - d.dados > 8) a.zera(d.dados + 8, d.fim - d.dados - 8);
    Cx il = acha(dentroMeta(a, m), "ilst");
    if (il != null) for (Cx x : caixas(a, il.dados, il.fim)) {
      boolean d = x.t.equals("\u00a9day"), ap = x.t.equals("\u00a9too");
      if (d && (o & DATA) != 0 || ap && (o & APARELHO) != 0) for (Cx q : caixas(a, x.dados, x.fim)) if (q.t.equals("data") && q.fim - q.dados > 8) a.zera(q.dados + 8, q.fim - q.dados - 8);
    }
  }

  // ---------- fotos ----------
  private static final int[] T_AP = {0x10F, 0x110, 0x131, 0x13B, 0x13C, 0x927C, 0xA420, 0xA430, 0xA431, 0xA432, 0xA433, 0xA434, 0xA435, 0xC62F, 0xC614}, T_DT = {0x132, 0x9003, 0x9004, 0x9010, 0x9011, 0x9012, 0x9290, 0x9291, 0x9292};
  private static boolean tem(int[] l, int t) { for (int x : l) if (x == t) return true; return false; }
  private static final int[] TAM = {1, 1, 1, 2, 4, 8, 1, 1, 2, 4, 8, 4, 8, 4};

  /** Bloco EXIF que começa em p ("II*" ou "MM*"). */
  private static void exif(Arq a, long p, long fim, int o) throws IOException {
    boolean le = a.em(p) == 'I';
    long d = le ? a.le(p + 4, 4) : a.be(p + 4, 4);
    List<Long> vistos = new ArrayList<Long>();
    while (d >= 8 && p + d + 2 <= fim && !vistos.contains(d) && vistos.size() < 8) { vistos.add(d); d = ifd(a, p, p + d, fim, le, o, false, 0); }
  }
  private static long num(Arq a, long p, int q, boolean le) throws IOException { return le ? a.le(p, q) : a.be(p, q); }
  /** Limpa um índice de etiquetas e devolve onde está o próximo. */
  private static long ifd(Arq a, long base, long p, long fim, boolean le, int o, boolean gps, int nivel) throws IOException {
    int n = (int) num(a, p, 2, le), fica = 0;
    if (n > 2000 || p + 2 + 12L * n > fim) return 0;
    for (int i = 0; i < n; i++) {
      long e = p + 2 + 12L * i; int t = (int) num(a, e, 2, le), tp = (int) num(a, e + 2, 2, le); long q = num(a, e + 4, 4, le), v = num(a, e + 8, 4, le), tam = q * TAM[tp >= 0 && tp < TAM.length ? tp : 0];
      boolean fora = gps ? (o & LOCAL) != 0 || (o & DATA) != 0 && (t == 7 || t == 0x1D) : (o & APARELHO) != 0 && tem(T_AP, t) || (o & DATA) != 0 && tem(T_DT, t) || (o & LOCAL) != 0 && t == 0x8825;
      if (!gps && nivel < 3 && v >= 8 && base + v + 2 <= fim && (t == 0x8769 || t == 0x8825)) ifd(a, base, base + v, fim, le, o, t == 0x8825, nivel + 1);
      if (fora) { if (tam > 4 && t != 0x8825 && base + v + tam <= fim) a.zera(base + v, tam); continue; }
      if (fica != i) a.poe(p + 2 + 12L * fica, a.lote(e, 12));
      fica++;
    }
    long prox = p + 2 + 12L * n + 4 <= fim ? num(a, p + 2 + 12L * n, 4, le) : 0;
    if (fica != n) {
      byte[] c = a.lote(p + 2 + 12L * n, 4);
      a.poe(p, le ? new byte[] {(byte) fica, (byte) (fica >> 8)} : new byte[] {(byte) (fica >> 8), (byte) fica});
      a.poe(p + 2 + 12L * fica, c);
      a.zera(p + 2 + 12L * fica + 4, 12L * (n - fica));
    }
    return prox;
  }

  private static final String X_L = "exif:GPS\\w*|photoshop:(?:City|State|Country)|Iptc4xmpCore:(?:Location|CountryCode)", X_A = "tiff:(?:Make|Model|Software)|xmp:CreatorTool|aux:\\w+|exifEX:\\w+|dc:creator|xmpMM:\\w+",
    X_D = "xmp:(?:CreateDate|ModifyDate|MetadataDate)|photoshop:DateCreated|exif:DateTime\\w*|tiff:DateTime|exif:GPSTimeStamp";
  /** Texto XMP: troca os valores por espaços, sem mudar o tamanho. */
  private static void xmp(Arq a, long p, long fim, int o) throws IOException {
    if (fim - p > 8 << 20 || fim <= p) return;
    String s = a.txt(p, (int) (fim - p)), r = ((o & LOCAL) != 0 ? X_L : "") + ((o & APARELHO) != 0 ? "|" + X_A : "") + ((o & DATA) != 0 ? "|" + X_D : "");
    if (r.startsWith("|")) r = r.substring(1);
    StringBuilder b = new StringBuilder(s); boolean mudou = false;
    Matcher m = Pattern.compile("(?:" + r + ")\\s*=\\s*(\"[^\"]*\"|'[^']*')").matcher(s);
    while (m.find()) { for (int i = m.start(1) + 1; i < m.end(1) - 1; i++) b.setCharAt(i, ' '); mudou = true; }
    m = Pattern.compile("<(" + r + ")(?:\\s[^>]*)?>(.*?)</\\1>", Pattern.DOTALL).matcher(s);
    while (m.find()) { boolean tag = false; for (int i = m.start(2); i < m.end(2); i++) { char c = s.charAt(i); if (c == '<') tag = true; if (!tag) b.setCharAt(i, ' '); if (c == '>') tag = false; } mudou = true; }
    if (mudou) a.poe(p, b.toString().getBytes("ISO-8859-1"));
  }

  /** Blocos que a Samsung põe no fim: país da operadora e hora exata. */
  private static void sef(Arq a, long fim, int o) throws IOException {
    if (fim < 24 || !a.txt(fim - 4, 4).equals("SEFT")) return;
    long n = a.le(fim - 8, 4), h = fim - 8 - n;
    if (h < 0 || !a.txt(h, 4).equals("SEFH")) return;
    int q = (int) a.le(h + 8, 4);
    for (int i = 0; i < q && i < 200; i++) {
      long e = h + 12 + 12L * i, p = h - a.le(e + 4, 4), t = a.le(e + 8, 4);
      if (p < 0 || t < 8 || p + t > h) continue;
      int k = (int) a.le(p + 4, 4); if (k < 1 || k > 200 || 8 + k > t) continue;
      String s = a.txt(p + 8, k);
      if (s.equals("MCC_Data") && (o & LOCAL) != 0 || s.equals("Image_UTC_Data") && (o & DATA) != 0 || (s.contains("Camera") || s.contains("Model")) && (o & APARELHO) != 0) a.zera(p + 8 + k, t - 8 - k);
    }
  }

  private static void limparFoto(Arq a, String ext, int o) throws IOException {
    if (ext.equals("png")) { png(a, o); return; }
    byte[] b = new byte[(1 << 20) + 64]; long p = 0;
    List<Long> ex = new ArrayList<Long>(), xm = new ArrayList<Long>(), vd = new ArrayList<Long>();
    while (p < a.tam) {       // procura as etiquetas no arquivo inteiro: vale para JPG, HEIC, WEBP e para o vídeo da foto com movimento
      a.r.seek(p); int n = (int) Math.min(b.length, a.tam - p); a.r.readFully(b, 0, n);
      for (int i = 0; i + 12 < n && i < 1 << 20; i++) {
        int c = b[i];
        if (c == 'E' && b[i + 1] == 'x' && b[i + 2] == 'i' && b[i + 3] == 'f' && b[i + 4] == 0 && b[i + 5] == 0 && tiff(b, i + 6)) ex.add(p + i + 6);
        else if (c == 'E' && b[i + 1] == 'X' && b[i + 2] == 'I' && b[i + 3] == 'F' && tiff(b, i + 8)) ex.add(p + i + 8);
        else if (c == '<' && b[i + 1] == 'x' && b[i + 2] == ':' && b[i + 3] == 'x' && b[i + 4] == 'm' && b[i + 5] == 'p' && b[i + 6] == 'm') xm.add(p + i);
        else if (c == 'f' && b[i + 1] == 't' && b[i + 2] == 'y' && b[i + 3] == 'p' && p + i > 4) vd.add(p + i - 4);
      }
      if (n < b.length) break;
      p += 1 << 20;
    }
    a.ini = -1;
    for (long x : ex) { try { exif(a, x, a.tam, o); } catch (IOException e) { } }
    for (long x : xm) { String s = a.txt(x, (int) Math.min(a.tam - x, 4 << 20)); int f = s.indexOf("</x:xmpmeta>"); if (f > 0) xmp(a, x, x + f, o); }
    for (long x : vd) limparMp4(a, x, a.tam, o);
    sef(a, a.tam, o);
  }
  private static boolean tiff(byte[] b, int i) { return i + 4 <= b.length && (b[i] == 'I' && b[i + 1] == 'I' && b[i + 2] == 42 && b[i + 3] == 0 || b[i] == 'M' && b[i + 1] == 'M' && b[i + 2] == 0 && b[i + 3] == 42); }
  private static void png(Arq a, int o) throws IOException {
    long p = 8;
    while (p + 12 <= a.tam) {
      long n = a.be(p, 4); String t = a.txt(p + 4, 4);
      if (p + 12 + n > a.tam) break;
      boolean mexe = false;
      if (t.equals("eXIf") && n > 8) { exif(a, p + 8, p + 8 + n, o); mexe = true; }
      else if (t.equals("tIME") && n == 7 && (o & DATA) != 0) { a.poe(p + 8, new byte[] {7, (byte) 178, 1, 1, 0, 0, 0}); mexe = true; }
      else if ((t.equals("tEXt") || t.equals("zTXt") || t.equals("iTXt")) && n > 2 && n < 8 << 20) {
        String s = a.txt(p + 8, (int) n); int z = s.indexOf('\0'); String k = z > 0 ? s.substring(0, z).toLowerCase(java.util.Locale.US) : "";
        if (k.startsWith("xml:com.adobe") && s.contains("<x:xmpmeta")) { xmp(a, p + 8, p + 8 + n, o); mexe = true; }
        else if (k.contains("time") || k.contains("date") ? (o & DATA) != 0 : k.startsWith("raw profile") || k.startsWith("xml:com.adobe") || (o & APARELHO) != 0 && (k.equals("software") || k.equals("author") || k.equals("source"))) {
          byte[] c = new byte[(int) n]; java.util.Arrays.fill(c, (byte) ' '); c[0] = 'x'; c[1] = 0; a.poe(p + 4, "tEXt".getBytes("US-ASCII"));
          a.poe(p + 8, c); mexe = true;
        }
      }
      if (mexe) { CRC32 c = new CRC32(); c.update(a.lote(p + 4, (int) n + 4)); long v = c.getValue(); a.poe(p + 8 + n, new byte[] {(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v}); }
      p += 12 + n;
      if (t.equals("IEND")) break;
    }
  }

  /** Copia "de" para "para" (que não pode existir) e limpa a cópia. */
  public static void copiaLimpa(File de, File para, int o) throws IOException {
    if (para.exists()) throw new IOException("já existe");
    FileInputStream in = new FileInputStream(de); FileOutputStream s = new FileOutputStream(para);
    try { byte[] b = new byte[1 << 18]; int k; while ((k = in.read(b)) > 0) s.write(b, 0, k); } finally { in.close(); s.close(); }
    Arq a = new Arq(para, true);
    try {
      String e = Galeria.ext(de.getName());
      if (" mp4 mov m4v 3gp ".contains(" " + e + " ")) limparMp4(a, 0, a.tam, o); else limparFoto(a, e, o);
      if (a.r.length() != a.tam) throw new IOException("tamanho");
      a.r.getFD().sync();
    } finally { a.r.close(); }
  }
}
