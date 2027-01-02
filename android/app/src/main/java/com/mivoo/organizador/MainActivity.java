package com.mivoo.organizador;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
  private WebView web;
  private final Map<String, String> caixa = new ConcurrentHashMap<String, String>();
  private final ExecutorService fila = Executors.newSingleThreadExecutor();
  // as tarefas de IA demoram; têm fila própria para não travar as listas e miniaturas
  private final ExecutorService filaIa = Executors.newSingleThreadExecutor();
  private volatile boolean iaParar, iaOcupada;
  private File baseIa() { return new File(getFilesDir(), "ia"); }
  private Legendador legendadorPeca;
  private boolean legendadorTentado;
  private synchronized Legendador legendador() {
    if (!legendadorTentado) {
      legendadorTentado = true;
      try { legendadorPeca = (Legendador) Class.forName("com.mivoo.organizador.LegendadorSherpa").newInstance(); } catch (Throwable t) { legendadorPeca = null; }
    }
    return legendadorPeca;
  }
  private Tradutor tradutorPeca;
  private boolean tradutorTentado;
  private synchronized Tradutor tradutor() {
    if (!tradutorTentado) {
      tradutorTentado = true;
      try { tradutorPeca = (Tradutor) Class.forName("com.mivoo.organizador.TradutorOnnx").newInstance(); } catch (Throwable t) { tradutorPeca = null; }
    }
    return tradutorPeca;
  }
  /** O arquivo escondido, ao lado do vídeo, que guarda a tradução do texto da tela. */
  static File arquivoTela(File video) { return new File(video.getParentFile(), Converter.semExt(video.getName()) + ".traducao.json"); }
  private void progresso(String tipo, double parte, String texto) {
    try { caixa.put("iaProg", new JSONObject().put("tipo", tipo).put("parte", parte).put("texto", texto).toString()); avisar("iaProg"); } catch (Throwable t) { }
  }
  /**
   * Lê as linhas de uma imagem (foto ou página de PDF), traduz e devolve cada linha com o lugar exato, a cor do papel
   * em volta e a cor da letra. Linhas que continuam uma na outra são traduzidas juntas e repartidas de volta.
   * Devolve null se a pessoa cancelou. "ini" e "fatia" situam esta imagem na barra de progresso.
   */
  private JSONArray linhasTraduzidas(Bitmap b, LeitorTexto lt, Tradutor tr, JSONArray pares, StringBuilder txt, double ini, double fatia) throws Exception {
    java.util.List<java.util.List<TextoTela.Trecho>> blocos = lt.linhas(b);
    java.util.HashMap<TextoTela.Trecho, Integer> fundo = new java.util.HashMap<TextoTela.Trecho, Integer>();
    int total = 0;
    for (java.util.List<TextoTela.Trecho> bl : blocos) for (TextoTela.Trecho t : bl) { fundo.put(t, corFundo(b, t)); if (TextoTela.vale(t.texto)) total++; }
    JSONArray arr = new JSONArray();
    int n = 0;
    for (java.util.List<TextoTela.Trecho> bl : blocos) {
      java.util.List<String> textos = new java.util.ArrayList<String>();
      for (TextoTela.Trecho t : bl) textos.add(t.texto);
      for (int[] u : TextoTela.unidades(textos)) {
        if (iaParar) return null;
        if (arr.length() > 1500) break;
        StringBuilder o = new StringBuilder();
        float[] larg = new float[u.length];
        for (int k = 0; k < u.length; k++) { if (k > 0) o.append(' '); o.append(bl.get(u[k]).texto); larg[k] = bl.get(u[k]).w; }
        String orig = o.toString();
        if (!TextoTela.vale(orig)) continue;                       // número solto, preço: fica como está
        String pt = tr.traduzir(TextoTela.paraTraduzir(orig));
        String[] partes = TextoTela.repartir(pt, larg);
        for (int k = 0; k < u.length; k++) {
          TextoTela.Trecho t = bl.get(u[k]);
          int cor = fundo.get(t);
          int brilho = (((cor >> 16) & 255) * 299 + ((cor >> 8) & 255) * 587 + (cor & 255) * 114) / 1000;
          arr.put(new JSONObject().put("x", t.x).put("y", t.y).put("w", t.w).put("h", t.h).put("t", partes[k]).put("g", t.ang > 12 ? 1 : 0)
              .put("bg", String.format("#%06X", cor & 0xFFFFFF)).put("fg", brilho > 140 ? "#111111" : "#FFFFFF"));
        }
        pares.put(new JSONObject().put("o", orig).put("t", pt));
        txt.append(pt).append("\n");
        n += u.length;
        progresso("traduz", ini + fatia * Math.min(1.0, total == 0 ? 1.0 : (double) n / total), pt);
      }
    }
    return arr;
  }

  /** A cor do papel em volta de uma linha de texto: mediana dos pontos logo acima e logo abaixo dela. */
  private static int corFundo(Bitmap b, TextoTela.Trecho t) {
    int W = b.getWidth(), H = b.getHeight();
    int x0 = Math.max(0, (int) (t.x * W)), x1 = Math.min(W - 1, (int) ((t.x + t.w) * W));
    int[] ys = { Math.max(0, (int) (t.y * H) - 2), Math.min(H - 1, (int) ((t.y + t.h) * H) + 2) };
    int n = 0;
    int[] r = new int[48], g = new int[48], bl = new int[48];
    for (int y : ys) for (int k = 0; k < 24; k++) {
      int c = b.getPixel(Math.min(W - 1, x0 + (x1 - x0) * k / 23), y);
      r[n] = (c >> 16) & 255; g[n] = (c >> 8) & 255; bl[n] = c & 255; n++;
    }
    java.util.Arrays.sort(r); java.util.Arrays.sort(g); java.util.Arrays.sort(bl);
    return (r[24] << 16) | (g[24] << 8) | bl[24];
  }
  /** Guarda ao lado do PDF a tradução das páginas feitas até agora (troca o arquivo anterior, que também é do app). */
  private static boolean gravarTela(File pdf, String de, JSONArray pags) {
    File tmp = new File(pdf.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
    try {
      FileOutputStream o = new FileOutputStream(tmp);
      try { o.write(new JSONObject().put("v", 2).put("tipo", "pdf").put("de", de).put("paginas", pags).toString().getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
      File fim = arquivoTela(pdf);
      if (fim.exists() && !fim.delete()) { tmp.delete(); return false; }
      if (!tmp.renameTo(fim)) { tmp.delete(); return false; }
      return true;
    } catch (Throwable t) { tmp.delete(); return false; }
  }
  private boolean enviar(File f) {
    if (f == null || !f.isFile()) return false;
    android.net.Uri u = Porta.liberar(f);
    final Intent i = new Intent(Intent.ACTION_SEND);
    i.setType(Porta.tipo(f.getName()));
    i.putExtra(Intent.EXTRA_STREAM, u);
    i.setClipData(android.content.ClipData.newRawUri(f.getName(), u));
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    final Intent escolha = Intent.createChooser(i, "Compartilhar");
    runOnUiThread(new Runnable() { public void run() { try { startActivity(escolha); } catch (Throwable t) { } } });
    return true;
  }
  private boolean enviarVarios(List<File> l) {
    ArrayList<android.net.Uri> us = new ArrayList<android.net.Uri>();
    String tipo = null;
    for (File f : l) if (f != null && f.isFile()) { us.add(Porta.liberar(f)); String t = Porta.tipo(f.getName()); tipo = tipo == null || tipo.equals(t) ? t : "*/*"; }
    if (us.isEmpty()) return false;
    final Intent i = new Intent(Intent.ACTION_SEND_MULTIPLE);
    i.setType(tipo);
    i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, us);
    android.content.ClipData c = android.content.ClipData.newRawUri("", us.get(0));
    for (int k = 1; k < us.size(); k++) c.addItem(new android.content.ClipData.Item(us.get(k)));
    i.setClipData(c);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    final Intent escolha = Intent.createChooser(i, "Compartilhar");
    runOnUiThread(new Runnable() { public void run() { try { startActivity(escolha); } catch (Throwable t) { } } });
    return true;
  }

  // ----- organizar -----
  private volatile java.util.Map<String, Organizar.Lista> orgListas;
  private volatile List<Organizar.Passo> orgPlano;
  private volatile String orgRel;
  private File orgDiario() { return new File(getFilesDir(), "organizou.json"); }
  private List<Organizar.Arq> orgItens(String lista, String posicoes) throws Exception {
    java.util.Map<String, Organizar.Lista> m = orgListas;
    Organizar.Lista l = m == null ? null : m.get(lista);
    List<Organizar.Arq> r = new ArrayList<Organizar.Arq>();
    JSONArray a = new JSONArray(posicoes);
    for (int i = 0; l != null && i < a.length(); i++) { int p = a.getInt(i); if (p >= 0 && p < l.itens.size()) r.add(l.itens.get(p)); }
    return r;
  }
  private void orgMexeu(File r, List<String> mudou) { reler(r, mudou); ultimoMapa = null; ultimosDups = null; ultimo = null; listaAtual = null; ultimaGaleria = null; }

  private static String lerArquivo(File l, int max) throws java.io.IOException {
    byte[] b = new byte[(int) Math.min(l.length(), max)];
    FileInputStream in = new FileInputStream(l);
    int n = 0;
    try { while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
    return new String(b, 0, n, "UTF-8");
  }
  private void telaAcesa(final boolean sim) {
    runOnUiThread(new Runnable() { public void run() {
      try { if (sim) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } catch (Throwable t) { }
    } });
  }
  private void tarefaIa(final String chave, final java.util.concurrent.Callable<String> c) {
    filaIa.execute(new Runnable() { public void run() {
      iaOcupada = true; iaParar = false; telaAcesa(true);
      try { caixa.put(chave, c.call()); } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
      finally { iaOcupada = false; telaAcesa(false); }
      avisar(chave);
    } });
  }
  private final java.util.concurrent.ExecutorService filaCx = java.util.concurrent.Executors.newSingleThreadExecutor();
  private volatile boolean cxParar;
  private volatile File cxFeito;
  private volatile Scanner.Resultado ultimo;
  private volatile Scanner.Mapa ultimoMapa;
  private volatile List<Duplicados.Grupo> ultimosDups;
  private volatile List<Galeria.Item> ultimaGaleria;
  private volatile String pastaAtual;
  private Tranca tranca;
  private File baseCofre;
  private volatile boolean cofreAberto;
  private volatile File pdfAtual;
  private volatile boolean pdfDoCofre;
  private final Object travaPdf = new Object();
  private File gravaDe, gravaTmp;
  private volatile File gravaFim;
  private FileOutputStream gravaSaida;
  private long gravaTotal;
  /** Fecha a gravação em andamento; o provisório só sobrevive se já ganhou o nome final. */
  /** O provisório já está gravado: dá o nome final. Sem substituir vira "nome (editado).pdf"; substituindo, o original vai antes para a lixeira do app. */
  private String darNome(boolean substituir, String marca) throws Exception {
    File fim = null;
    boolean trocou = false;
    if (substituir) {
      File r = raiz(), orig = gravaDe;
      String p = orig.getPath(), rp = r.getPath() + File.separator;
      if (p.startsWith(rp) && Lixeira.mover(r, p.substring(rp.length())) && !orig.exists() && gravaTmp.renameTo(orig)) { fim = orig; trocou = true; }
    }
    if (fim == null) {
      fim = Arquivos.copiaLivre(gravaDe, marca);
      if (fim == null || fim.exists() || !gravaTmp.renameTo(fim)) { soltarGravacao(false); return "{\"erro\":true}"; }
    }
    gravaTmp = null; gravaFim = fim;
    ultimoMapa = null; ultimosDups = null; ultimo = null; ultimaGaleria = null;
    return new JSONObject().put("nome", fim.getName()).put("tam", fim.length()).put("substituiu", trocou).toString();
  }
  private volatile boolean gravandoGrande, leveParar;
  /** Quantas páginas tem o PDF, pelo leitor do próprio Android (rápido). -1 quando não dá para saber. */
  static int contarPaginas(File f) {
    android.graphics.pdf.PdfRenderer r = null;
    try { r = new android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY)); return r.getPageCount(); }
    catch (Throwable t) { return -1; }
    finally { try { if (r != null) r.close(); } catch (Throwable t) { } }
  }
  // Miniaturas das páginas de PDF: ficam no cache do app (o Android pode limpar à vontade; nada de configuração mora ali),
  // com teto de 50 MB: passou disso, saem as dos PDFs abertos há mais tempo. PDF do cofre nunca entra aqui.
  private File pastaMinis(File pdf) throws Exception {
    java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-1");
    byte[] h = d.digest((pdf.getAbsolutePath() + "|" + pdf.length() + "|" + pdf.lastModified()).getBytes("UTF-8"));
    StringBuilder n = new StringBuilder();
    for (int i = 0; i < 10; i++) n.append(String.format("%02x", h[i] & 255));
    return new File(new File(getCacheDir(), "minis"), n.toString());
  }
  private static long pesoPasta(File d) { long t = 0; File[] l = d.listFiles(); if (l != null) for (File f : l) t += f.isDirectory() ? pesoPasta(f) : f.length(); return t; }
  private void podarMinis(File atual) {
    try {
      File[] l = new File(getCacheDir(), "minis").listFiles();
      if (l == null) return;
      long total = 0;
      for (File f : l) total += pesoPasta(f);
      java.util.Arrays.sort(l, new java.util.Comparator<File>() { public int compare(File a, File b) { return Long.compare(a.lastModified(), b.lastModified()); } });
      for (int i = 0; i < l.length && total > 50L * 1024 * 1024; i++) {
        if (l[i].equals(atual)) continue;
        total -= pesoPasta(l[i]); limparPasta(l[i]); l[i].delete();
      }
    } catch (Throwable t) { }
  }
  /** Regrava uma foto JPEG com qualidade 85, do mesmo tamanho em pontos. null = não deu ou não convém (deixa a original). */
  static byte[] fotoLeve(byte[] jpeg, int larg, int alt) {
    try {
      android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      android.graphics.BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
      if (o.outWidth != larg || o.outHeight != alt || (long) larg * alt > 60000000L) return null;
      o = new android.graphics.BitmapFactory.Options();
      o.inPreferredConfig = Bitmap.Config.ARGB_8888;
      Bitmap b = android.graphics.BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
      if (b == null) return null;
      java.io.ByteArrayOutputStream s = new java.io.ByteArrayOutputStream(jpeg.length / 3);
      boolean ok = b.compress(Bitmap.CompressFormat.JPEG, 85, s);
      b.recycle();
      return ok ? s.toByteArray() : null;
    } catch (Throwable t) { return null; }
  }
  private EditorPdf editorPdf() {
    try {
      try { Class.forName("com.tom_roush.pdfbox.android.PDFBoxResourceLoader").getMethod("init", android.content.Context.class).invoke(null, getApplicationContext()); } catch (Throwable t) { }
      return (EditorPdf) Class.forName("com.mivoo.organizador.EditorPdfBox").newInstance();
    } catch (Throwable t) { return null; }
  }
  private static void limparPasta(File d) { File[] l = d == null ? null : d.listFiles(); if (l != null) for (File f : l) f.delete(); }
  private void soltarGravacao(boolean manter) {
    try { if (gravaSaida != null) gravaSaida.close(); } catch (Throwable t) { }
    gravaSaida = null;
    if (!manter && gravaTmp != null) gravaTmp.delete();
    gravaTmp = null; gravaDe = null; gravaTotal = 0;
  }
  private volatile List<Arquivos.Ent> listaAtual;
  private final ExecutorService filaMini = Executors.newFixedThreadPool(2);

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    tranca = new Tranca(getFilesDir());
    baseCofre = new File(getFilesDir(), "cofre");
    web = new WebView(this);
    web.setBackgroundColor(0xff07090d);
    WebSettings s = web.getSettings();
    // por padrão o WebView não desenha letra menor que 8: a tradução por cima de texto miúdo precisa de menos
    s.setMinimumFontSize(1);
    s.setMediaPlaybackRequiresUserGesture(false);   // o vídeo começa no primeiro toque
    web.setWebChromeClient(new android.webkit.WebChromeClient() {
      // sem isto o Android desenha um "play" cinza gigante enquanto o vídeo carrega
      @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); }
    });
    s.setMinimumLogicalFontSize(1);
    s.setJavaScriptEnabled(true);
    s.setBlockNetworkLoads(true);
    s.setAllowContentAccess(false);
    s.setAllowFileAccess(true);            // só para mostrar fotos e vídeos do aparelho; a página é a do próprio app
    s.setTextZoom(100);
    web.addJavascriptInterface(new Ponte(), "App");
    web.loadUrl("file:///android_asset/index.html");
    setContentView(web);
  }

  @Override protected void onResume() {
    super.onResume();
    web.evaluateJavascript("window.voltou&&voltou()", null);
  }

  /** Sair do app tranca o cofre. */
  @Override protected void onStop() {
    super.onStop();
    trancarCofre();
  }

  private void trancarCofre() {
    boolean estava = cofreAberto;
    cofreAberto = false;
    File[] fs = new File(getCacheDir(), "cofre-ver").listFiles();
    if (fs != null) for (File f : fs) f.delete();
    if (pdfDoCofre) { pdfAtual = null; pdfDoCofre = false; limparPdf(); }
    if (estava) web.post(new Runnable() { public void run() { web.evaluateJavascript("window.trancou&&trancou()", null); } });
  }

  @Override protected void onActivityResult(int pedido, int resultado, Intent dados) {
    super.onActivityResult(pedido, resultado, dados);
    if (pedido == 77 && resultado == RESULT_OK) {
      cofreAberto = true;
      web.post(new Runnable() { public void run() { web.evaluateJavascript("window.abriuCofre&&abriuCofre()", null); } });
    }
  }

  private void limparPdf() {
    File[] fs = new File(getCacheDir(), "pdf").listFiles();
    if (fs != null) for (File f : fs) f.delete();
  }

  /** Prepara um PDF para leitura dentro do app e devolve quantas páginas tem. */
  private String abrirPdf(File f, boolean doCofre) {
    synchronized (travaPdf) {
      try {
        limparPdf();
        pdfAtual = null;
        PdfRenderer r = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
        int n;
        try { n = r.getPageCount(); } finally { r.close(); }
        pdfAtual = f; pdfDoCofre = doCofre;
        return new JSONObject().put("paginas", n).put("tam", f.length()).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }
  }

  /** Desenha uma página do PDF aberto numa imagem guardada no cache do app. */
  private String paginaPdf(int n) {
    synchronized (travaPdf) {
      try {
        File f = pdfAtual;
        if (f == null) return "";
        File dir = new File(getCacheDir(), "pdf");
        dir.mkdirs();
        File out = new File(dir, "p" + n + ".jpg");
        if (out.isFile() && out.length() > 0) return Uri.fromFile(out).toString();
        PdfRenderer r = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
        try {
          if (n < 0 || n >= r.getPageCount()) return "";
          PdfRenderer.Page p = r.openPage(n);
          try {
            double escala = Math.min(1440.0 / p.getWidth(), 2600.0 / p.getHeight());
            Bitmap b = Bitmap.createBitmap(Math.max(1, (int) (p.getWidth() * escala)), Math.max(1, (int) (p.getHeight() * escala)), Bitmap.Config.ARGB_8888);
            b.eraseColor(0xffffffff);
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return gravar(b, out, 88) ? Uri.fromFile(out).toString() : "";
          } finally { p.close(); }
        } finally { r.close(); }
      } catch (Throwable t) { return ""; }
    }
  }

  private File miniCofre(Cofre.Item it) {
    try {
      String e = Galeria.ext(it.nome);
      if (!e.equals("pdf") && !Galeria.VIDEO.contains(e) && !Galeria.FOTO.contains(e)) return null;
      File out = new File(it.arquivo.getParentFile(), "mini.jpg");
      if (out.isFile() && out.length() > 0) return out;
      Bitmap q = imagemPequena(it.arquivo, e);
      if (q == null) return null;
      if (q.getWidth() > 256) q = Bitmap.createScaledBitmap(q, 256, 256, true);
      return gravar(q, out, 82) ? out : null;
    } catch (Throwable t) { return null; }
  }

  @Override public void onBackPressed() {
    // a tela decide primeiro: fecha o pop-up, a seleção ou o álbum; só se não houver nada disso volta uma página
    web.evaluateJavascript("window.voltarApp?voltarApp():false", new android.webkit.ValueCallback<String>() {
      public void onReceiveValue(String r) { if (!"true".equals(r)) voltarPagina(); }
    });
  }
  private void voltarPagina() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

  @Override protected void onDestroy() {
    fila.shutdownNow();
    iaParar = true; filaIa.shutdownNow();
    filaMini.shutdownNow();
    cxParar = true; filaCx.shutdownNow();
    super.onDestroy();
  }

  private void avisar(final String chave) {
    web.post(new Runnable() { public void run() { web.evaluateJavascript("chegou('" + chave + "')", null); } });
  }

  private static File raiz() throws Exception {
    return Environment.getExternalStorageDirectory().getCanonicalFile();
  }

  private String lerMapa() throws Exception {
    File r = raiz();
    Scanner.Mapa m = Scanner.mapear(r, 300);
    ultimoMapa = m;
    JSONArray cats = new JSONArray();
    long soma = 0;
    for (int i = 0; i < Scanner.CATS.length; i++) {
      JSONArray arqs = new JSONArray();
      for (Scanner.Arq a : m.maiores.get(i)) arqs.put(new JSONObject().put("c", a.caminho).put("t", a.tam));
      cats.put(new JSONObject().put("id", Scanner.CATS[i]).put("total", m.total[i]).put("qtd", m.qtd[i]).put("arqs", arqs));
      soma += m.total[i];
    }
    return new JSONObject().put("cats", cats).put("soma", soma).put("lixo", Lixeira.total(r)).toString();
  }

  private String lerGaleria() throws Exception {
    List<Galeria.Item> l = Galeria.listar(raiz());
    ultimaGaleria = l;
    JSONArray a = new JSONArray();
    java.util.HashMap<String, java.util.HashSet<String>> pastas = new java.util.HashMap<String, java.util.HashSet<String>>();
    for (Galeria.Item i : l) a.put(new JSONArray().put(i.caminho).put(i.tam).put(i.mod).put(i.tipo).put(i.video ? marcas(i.caminho, pastas) : ""));
    return new JSONObject().put("itens", a).toString();
  }

  /** O que um vídeo já tem ao lado dele: "L" = legenda, "T" + idioma de origem = tradução do texto da tela (ex.: "LTfr"). */
  private String marcas(String caminho, java.util.HashMap<String, java.util.HashSet<String>> pastas) {
    try {
      File f = new File(raiz(), caminho), d = f.getParentFile();
      java.util.HashSet<String> nomes = pastas.get(d.getPath());
      if (nomes == null) {
        nomes = new java.util.HashSet<String>();
        String[] ls = d.list();
        if (ls != null) for (String n : ls) if (n.endsWith(".srt") || n.endsWith(".traducao.json")) nomes.add(n);
        pastas.put(d.getPath(), nomes);
      }
      if (nomes.isEmpty()) return "";
      String base = Converter.semExt(f.getName()), o = "";
      if (Srt.aoLado(f) != null) o = "L";
      if (nomes.contains(base + ".traducao.json")) {
        String de = "";
        File t = arquivoTela(f);
        if (t.length() < 2 * 1024 * 1024) {
          byte[] b = new byte[(int) t.length()];
          FileInputStream in = new FileInputStream(t);
          int n = 0;
          try { while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
          java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"de\":\"([a-z]{2})\"").matcher(new String(b, 0, n, "UTF-8"));
          if (m.find()) de = m.group(1);
        }
        o += "T" + de;
      }
      return o;
    } catch (Throwable t) { return ""; }
  }

  private Galeria.Item item(int idx) {
    List<Galeria.Item> l = ultimaGaleria;
    return l != null && idx >= 0 && idx < l.size() ? l.get(idx) : null;
  }

  private static String chave(Galeria.Item it) throws Exception {
    byte[] d = MessageDigest.getInstance("SHA-1").digest((it.caminho + "|" + it.mod + "|" + it.tam).getBytes("UTF-8"));
    StringBuilder b = new StringBuilder();
    for (byte x : d) b.append(String.format("%02x", x));
    return b.toString();
  }

  private static Bitmap decodificar(File f, int alvo) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeFile(f.getPath(), o);
    if (o.outWidth <= 0 || o.outHeight <= 0) return null;
    int s = 1;
    while (Math.min(o.outWidth, o.outHeight) / (s * 2) >= alvo) s *= 2;
    o = new BitmapFactory.Options();
    o.inSampleSize = s;
    Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
    if (b == null) return null;
    int graus = 0;
    try { int ori = new ExifInterface(f.getPath()).getAttributeInt("Orientation", 1); graus = ori == 6 ? 90 : ori == 3 ? 180 : ori == 8 ? 270 : 0; } catch (Throwable t) { }
    if (graus != 0) { Matrix m = new Matrix(); m.postRotate(graus); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
    return b;
  }

  private static boolean gravar(Bitmap b, File destino, int qualidade) throws Exception {
    File tmp = new File(destino.getPath() + "." + Thread.currentThread().getId() + ".tmp");
    FileOutputStream o = new FileOutputStream(tmp);
    try { b.compress(Bitmap.CompressFormat.JPEG, qualidade, o); } finally { o.close(); }
    return tmp.renameTo(destino);
  }

  /** Primeira página de um PDF, como imagem pequena. */
  private Bitmap capaPdf(File f) {
    synchronized (travaPdf) {
      try {
        PdfRenderer r = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
        try {
          if (r.getPageCount() < 1) return null;
          PdfRenderer.Page p = r.openPage(0);
          try {
            double e = 300.0 / Math.min(p.getWidth(), p.getHeight());
            Bitmap b = Bitmap.createBitmap(Math.max(1, (int) (p.getWidth() * e)), Math.max(1, (int) (p.getHeight() * e)), Bitmap.Config.ARGB_8888);
            b.eraseColor(0xffffffff);
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return b;
          } finally { p.close(); }
        } finally { r.close(); }
      } catch (Throwable t) { return null; }
    }
  }

  /** Imagem pequena de uma foto, de um vídeo ou da capa de um PDF. PDF mostra o topo da página. */
  private Bitmap imagemPequena(File f, String ext) {
    if (ext.equals("pdf")) { Bitmap b = capaPdf(f); if (b == null) return null; int l = Math.min(b.getWidth(), b.getHeight()); return Bitmap.createBitmap(b, (b.getWidth() - l) / 2, 0, l, l); }
    Bitmap b = Galeria.VIDEO.contains(ext) ? ThumbnailUtils.createVideoThumbnail(f.getPath(), 1) : Galeria.FOTO.contains(ext) ? decodificar(f, 256) : null;
    if (b == null) return null;
    int l = Math.min(b.getWidth(), b.getHeight());
    return Bitmap.createBitmap(b, (b.getWidth() - l) / 2, (b.getHeight() - l) / 2, l, l);
  }

  /** Miniatura de um arquivo qualquer do armazenamento, guardada no cache do app. */
  private File miniArquivo(File f, String rel) {
    try {
      String e = Galeria.ext(f.getName());
      if (!e.equals("pdf") && !Galeria.FOTO.contains(e) && !Galeria.VIDEO.contains(e)) return null;
      File dir = new File(getCacheDir(), "mini");
      dir.mkdirs();
      File out = new File(dir, chave(new Galeria.Item("a:" + rel, f.length(), f.lastModified(), 0)) + ".jpg");
      if (out.isFile() && out.length() > 0) return out;
      Bitmap q = imagemPequena(f, e);
      if (q == null) return null;
      if (q.getWidth() > 256) q = Bitmap.createScaledBitmap(q, 256, 256, true);
      return gravar(q, out, 82) ? out : null;
    } catch (Throwable t) { return null; }
  }

  /** Miniatura quadrada guardada no cache do app. */
  private File mini(File r, Galeria.Item it) {
    try {
      File dir = new File(getCacheDir(), "mini");
      dir.mkdirs();
      File out = new File(dir, chave(it) + ".jpg");
      if (out.isFile() && out.length() > 0) return out;
      File f = new File(r, it.caminho);
      if (it.tipo == 3 && f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
        // PDF: a primeira página, a partir do topo, em fundo branco
        android.os.ParcelFileDescriptor pfd = android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY);
        try {
          android.graphics.pdf.PdfRenderer pr = new android.graphics.pdf.PdfRenderer(pfd);
          try {
            if (pr.getPageCount() < 1) return null;
            android.graphics.pdf.PdfRenderer.Page pg = pr.openPage(0);
            try {
              int w = 256, h = Math.max(1, Math.min(1024, Math.round(256f * pg.getHeight() / Math.max(1, pg.getWidth()))));
              Bitmap pb = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
              pb.eraseColor(0xFFFFFFFF);
              pg.render(pb, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
              int lado = Math.min(w, h);
              Bitmap q = Bitmap.createBitmap(pb, (w - lado) / 2, 0, lado, lado);
              return gravar(q, out, 82) ? out : null;
            } finally { pg.close(); }
          } finally { pr.close(); }
        } finally { try { pfd.close(); } catch (Throwable t) { } }
      }
      if (it.tipo >= 2) return null;                       // áudio e os outros documentos não têm miniatura
      Bitmap b = it.video ? ThumbnailUtils.createVideoThumbnail(f.getPath(), 1) : decodificar(f, 256);
      if (b == null) return null;
      int lado = Math.min(b.getWidth(), b.getHeight());
      Bitmap q = Bitmap.createBitmap(b, (b.getWidth() - lado) / 2, (b.getHeight() - lado) / 2, lado, lado);
      if (lado > 256) q = Bitmap.createScaledBitmap(q, 256, 256, true);
      return gravar(q, out, 82) ? out : null;
    } catch (Throwable t) { return null; }
  }

  /** Endereço para mostrar o arquivo em tela cheia. HEIC vira uma cópia JPEG no cache, porque a tela não lê HEIC. */
  private String urlDe(File r, Galeria.Item it) {
    try {
      File f = new File(r, it.caminho);
      if (!f.isFile()) return "";
      String e = Galeria.ext(f.getName());
      if (!e.equals("heic") && !e.equals("heif")) return Uri.fromFile(f).toString();
      File dir = new File(getCacheDir(), "ver");
      dir.mkdirs();
      File out = new File(dir, chave(it) + ".jpg");
      if (out.isFile() && out.length() > 0) return Uri.fromFile(out).toString();
      File[] velhos = dir.listFiles();
      if (velhos != null && velhos.length > 40) for (File v : velhos) v.delete();
      Bitmap b = decodificar(f, 1440);
      return b != null && gravar(b, out, 90) ? Uri.fromFile(out).toString() : "";
    } catch (Throwable t) { return ""; }
  }

  /** Latitude e longitude gravadas no arquivo, ou null. */
  private static double[] coords(File f, boolean video) {
    try {
      if (video) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
          r.setDataSource(f.getPath());
          String l = r.extractMetadata(23);
          java.util.regex.Matcher m = l == null ? null : java.util.regex.Pattern.compile("^([+-]\\d+(?:\\.\\d+)?)([+-]\\d+(?:\\.\\d+)?)").matcher(l);
          return m != null && m.find() ? new double[]{Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2))} : null;
        } finally { r.release(); }
      }
      float[] ll = new float[2];
      return new ExifInterface(f.getPath()).getLatLong(ll) ? new double[]{ll[0], ll[1]} : null;
    } catch (Throwable t) { return null; }
  }

  private static void par(JSONArray a, String rotulo, String valor, String extra) { if (valor != null && valor.trim().length() > 0) a.put(new JSONArray().put(rotulo).put(valor.trim()).put(extra == null ? "" : extra)); }
  private static void grupo(JSONArray g, String titulo, JSONArray linhas) { if (linhas.length() > 0) g.put(new JSONArray().put(titulo).put(linhas)); }
  private static String nr(double x) { String s = String.format(java.util.Locale.US, x >= 10 ? "%.0f" : "%.1f", x).replace('.', ','); return s.endsWith(",0") ? s.substring(0, s.length() - 2) : s; }
  private static final java.util.Locale BR = new java.util.Locale("pt", "BR");
  /** {dia por extenso, hora}. ms em UTC; fuso como "+0200" ou null para usar o do celular. */
  private static String[] quando(long ms, String fuso) {
    java.util.TimeZone z = fuso != null && fuso.matches("[+-]\\d\\d:?\\d\\d") ? java.util.TimeZone.getTimeZone("GMT" + fuso) : java.util.TimeZone.getDefault();
    java.text.SimpleDateFormat d = new java.text.SimpleDateFormat("EEE, d 'de' MMMM 'de' yyyy", BR), h = new java.text.SimpleDateFormat("HH:mm", BR);
    d.setTimeZone(z); h.setTimeZone(z);
    String a = d.format(new java.util.Date(ms));
    return new String[] {a.substring(0, 1).toUpperCase(BR) + a.substring(1), h.format(new java.util.Date(ms))};
  }
  /** Dia e hora que o nome do arquivo conta ("20250905_135452", "IMG-20270102-WA0001"): {ms como se fosse UTC, 1 se tem hora} ou null. */
  static long[] dataDoNome(String n) {
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<!\\d)(20\\d\\d)[-_]?(0[1-9]|1[0-2])[-_]?(0[1-9]|[12]\\d|3[01])(?:[-_ ]?([01]\\d|2[0-3])[-_.]?([0-5]\\d)[-_.]?([0-5]\\d))?(?!\\d)").matcher(n);
    if (!m.find()) return null;
    java.util.GregorianCalendar c = new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"));
    c.clear(); c.setLenient(false);
    try { c.set(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) - 1, Integer.parseInt(m.group(3)), m.group(4) == null ? 12 : Integer.parseInt(m.group(4)), m.group(4) == null ? 0 : Integer.parseInt(m.group(5)), m.group(4) == null ? 0 : Integer.parseInt(m.group(6))); return new long[] {c.getTimeInMillis(), m.group(4) == null ? 0 : 1}; }
    catch (Throwable t) { return null; }
  }
  private static int fusoMs(String fuso, long ms) {
    if (fuso != null && fuso.matches("[+-]\\d\\d:?\\d\\d")) return java.util.TimeZone.getTimeZone("GMT" + fuso).getRawOffset();
    return java.util.TimeZone.getDefault().getOffset(ms);
  }
  /** O celular grava no vídeo a hora em que a gravação terminou; se o nome traz a hora do começo e as duas combinam, vale a do começo. */
  static long comecoVideo(String nome, long gravado, double seg, String fuso) {
    long[] n = dataDoNome(nome);
    if (n == null || n[1] == 0 || gravado <= 0) return gravado;
    long ini = n[0] - fusoMs(fuso, gravado);
    return Math.abs(gravado - seg * 1000 - ini) < 180000 ? ini : gravado;
  }

  private static String utc(String fuso) {
    if (fuso == null || !fuso.matches("[+-]\\d\\d:?\\d\\d")) return "";
    String m = fuso.substring(fuso.length() - 2);
    return "UTC" + fuso.charAt(0) + Integer.parseInt(fuso.substring(1, 3)) + (m.equals("00") ? "" : ":" + m);
  }
  private static String aparelho(String marca, String modelo) {
    if (modelo == null || modelo.trim().length() == 0) return marca == null ? "" : marca.trim();
    marca = marca == null ? "" : marca.trim(); modelo = modelo.trim();
    if (marca.length() > 0) marca = marca.substring(0, 1).toUpperCase(BR) + marca.substring(1);
    return marca.length() == 0 || modelo.toLowerCase(BR).startsWith(marca.toLowerCase(BR)) ? modelo : marca + " " + modelo;
  }
  private static String nomeRes(int w, int h) { int a = Math.min(w, h), b = Math.max(w, h); return b >= 7600 ? "8K" : b >= 3800 ? "4K" : b >= 2500 && a >= 1400 ? "Quad HD" : a >= 1070 && b >= 1900 ? "Full HD" : a >= 700 && b >= 1270 ? "HD" : ""; }
  private static int inteiro(String s, int seNao) { try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return seNao; } }
  private static int campo(android.media.MediaFormat f, String k, int seNao) { try { return f.containsKey(k) ? f.getInteger(k) : seNao; } catch (Throwable t) { try { return Math.round(f.getFloat(k)); } catch (Throwable u) { return seNao; } } }
  private static String codec(String m) {
    String[][] t = {{"video/hevc", "H.265 (HEVC)"}, {"video/avc", "H.264 (AVC)"}, {"video/av01", "AV1"}, {"vp9", "VP9"}, {"vp8", "VP8"}, {"dolby-vision", "Dolby Vision"}, {"video/3gpp", "H.263"}, {"mp4v", "MPEG-4"}, {"audio/mp4a", "AAC"}, {"audio/mpeg", "MP3"}, {"opus", "Opus"}, {"vorbis", "Vorbis"}, {"flac", "FLAC"}, {"audio/3gpp", "AMR"}, {"amr", "AMR"}, {"audio/raw", "PCM"}, {"eac3", "Dolby Digital+"}, {"ac3", "Dolby Digital"}};
    for (String[] x : t) if (m.contains(x[0])) return x[1];
    return m.substring(m.indexOf('/') + 1).toUpperCase(java.util.Locale.ROOT);
  }

  /** Dados do arquivo já decifrados: "pr" são os principais e "gr" todos, em grupos. A linha "@local" vira o botão do mapa na tela. */
  private String lerInfo(Galeria.Item it) throws Exception {
    File f = new File(raiz(), it.caminho);
    String ext = Galeria.ext(f.getName());
    JSONObject o = new JSONObject();
    JSONArray pr = new JSONArray(), gr = new JSONArray(), a1 = new JSONArray(), a2 = new JSONArray(), a3 = new JSONArray(), a4 = new JSONArray(), a5 = new JSONArray(), a6 = new JSONArray();
    boolean gps = coords(f, it.video) != null;
    JSONArray local = new JSONArray().put("@local").put("").put("");
    String tipo = ext.toUpperCase(java.util.Locale.ROOT);
    if (it.video || it.tipo == 2) {
      java.util.Map<String, String> x = Metadados.lerMp4(f);
      int w = 0, h = 0, rot = 0, bits = 0; double seg = 0;
      MediaMetadataRetriever r = new MediaMetadataRetriever();
      String data = null;
      try {
        r.setDataSource(f.getPath());
        w = inteiro(String.valueOf(r.extractMetadata(18)), 0); h = inteiro(String.valueOf(r.extractMetadata(19)), 0); rot = inteiro(String.valueOf(r.extractMetadata(24)), 0);
        bits = inteiro(String.valueOf(r.extractMetadata(20)), 0); data = r.extractMetadata(5);
        seg = inteiro(String.valueOf(r.extractMetadata(9)), 0) / 1000.0;
        if (it.tipo == 2) { par(a6, "Título", r.extractMetadata(7), ""); par(a6, "Artista", r.extractMetadata(2), ""); par(a6, "Álbum", r.extractMetadata(1), ""); par(a6, "Ano", r.extractMetadata(8), ""); par(a6, "Gênero", r.extractMetadata(6), ""); }
      } catch (Throwable t) { } finally { try { r.release(); } catch (Throwable t) { } }
      if (rot == 90 || rot == 270) { int q = w; w = h; h = q; }
      if (seg > 0) { long s = (long) seg; o.put("dur", s >= 3600 ? s / 3600 + " h " + s % 3600 / 60 + " min" : s >= 60 ? s / 60 + " min" + (s % 60 > 0 ? " " + s % 60 + " s" : "") : s + " s"); }
      long criado = 0;
      if (x.containsKey("criado")) criado = Long.parseLong(x.get("criado")) * 1000;
      else if (data != null && data.matches("\\d{8}T\\d{6}.*")) { java.text.SimpleDateFormat p = new java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss", java.util.Locale.US); p.setTimeZone(java.util.TimeZone.getTimeZone("UTC")); try { criado = p.parse(data.substring(0, 15)).getTime(); } catch (Throwable t) { } }
      if (criado > 631152000000L) { String[] q = quando(comecoVideo(f.getName(), criado, seg, x.get("fuso")), x.get("fuso")); par(pr, "Criado em", q[0], q[1]); par(a1, "Criado em", q[0], q[1] + (x.containsKey("fuso") ? " · " + utc(x.get("fuso")) : "")); }
      String ap = aparelho(x.get("marca"), x.containsKey("modelo") ? x.get("modelo") : x.get("codigo"));
      par(pr, "Aparelho", ap, ""); par(a2, "Modelo", ap, x.containsKey("modelo") && x.containsKey("codigo") ? x.get("codigo") : ""); par(a2, "Sistema", x.get("sistema"), ""); par(a2, "Programa", x.get("programa"), "");
      android.media.MediaExtractor me = new android.media.MediaExtractor();
      try {
        me.setDataSource(f.getPath());
        for (int i = 0; i < me.getTrackCount(); i++) {
          android.media.MediaFormat m = me.getTrackFormat(i); String mi = m.getString("mime"); if (mi == null) continue;
          if (mi.startsWith("video/") && a3.length() == 0) {
            if (w > 0) par(a3, "Resolução", w + " × " + h, (nomeRes(w, h).length() > 0 ? nomeRes(w, h) + ", " : "") + (w > h ? "deitado" : w < h ? "em pé" : "quadrado"));
            double fps = x.containsKey("quadros") && seg > 0.5 ? Double.parseDouble(x.get("quadros")) / seg : campo(m, "frame-rate", 0);
            if (fps > 0) { o.put("fps", fps); double c = Math.rint(fps); par(a3, "Quadros por segundo", Math.abs(fps - c) < .35 ? String.valueOf((int) c) : nr(fps), ""); }
            if (bits > 0) par(a3, "Qualidade", nr(bits / 1e6) + " Mbps", "cerca de " + nr(bits / 8.0 * 60 / 1e6) + " MB por minuto");
            int ct = campo(m, "color-transfer", 0), pf = campo(m, "profile", 0); boolean dez = mi.contains("hevc") && (pf == 2 || pf >= 4096) || mi.contains("vp9") && pf >= 4 || mi.contains("av01") && pf >= 2;
            par(a3, "Cores", (ct == 6 || ct == 7 ? "HDR" : "Padrão") + (dez ? ", 10 bits" : ""), ct == 7 ? "HLG" : ct == 6 ? "HDR10" : "");
            par(a3, "Formato", codec(mi), "");
          } else if (mi.startsWith("audio/") && a4.length() == 0) {
            int ch = campo(m, "channel-count", 0), hz = campo(m, "sample-rate", 0), br = campo(m, "bitrate", 0);
            if (br == 0 && it.tipo == 2) br = bits;
            par(a4, "Canais", ch == 1 ? "Mono" : ch == 2 ? "Estéreo" : ch > 2 ? ch + " canais" : "", "");
            if (br > 0) par(a4, "Qualidade", br / 1000 + " kbps", hz > 0 ? nr(hz / 1000.0) + " kHz" : ""); else if (hz > 0) par(a4, "Qualidade", nr(hz / 1000.0) + " kHz", "");
            par(a4, "Formato", codec(mi), "");
          }
        }
      } catch (Throwable t) { } finally { try { me.release(); } catch (Throwable t) { } }
      if (it.video && a4.length() == 0 && a3.length() > 0) par(a4, "Som", "Este vídeo não tem som", "");
      if (w > 0) o.put("w", w).put("h", h).put("res", nomeRes(w, h));
      if (x.containsKey("quadros")) par(a5, "Total de quadros", String.format(BR, "%,d", Long.parseLong(x.get("quadros"))), "");
      par(a5, "Camadas de vídeo", x.get("camadas"), ""); par(a5, "Padrão do arquivo", x.get("padrao"), ""); par(a5, "Marcas da Samsung", x.get("marcas"), "");
    } else if (it.tipo == 0) {
      BitmapFactory.Options b = new BitmapFactory.Options();
      b.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(f.getPath(), b);
      int w = b.outWidth, h = b.outHeight;
      try {
        ExifInterface x = new ExifInterface(f.getPath());
        int or = x.getAttributeInt("Orientation", 1);
        if (or >= 5) { int q = w; w = h; h = q; }
        String dt = x.getAttribute("DateTimeOriginal"); if (dt == null) dt = x.getAttribute("DateTime");
        if (dt != null && dt.matches("\\d{4}:\\d\\d:\\d\\d \\d\\d:\\d\\d.*") && !dt.startsWith("0000")) {
          java.text.SimpleDateFormat p = new java.text.SimpleDateFormat("yyyy:MM:dd HH:mm", java.util.Locale.US); p.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
          String[] q = quando(p.parse(dt.substring(0, 16)).getTime(), "+0000"); String fz = x.getAttribute("OffsetTimeOriginal");
          par(pr, "Criado em", q[0], q[1]); par(a1, "Criado em", q[0], q[1] + (utc(fz).length() > 0 ? " · " + utc(fz) : ""));
        }
        String ap = aparelho(x.getAttribute("Make"), x.getAttribute("Model"));
        par(pr, "Aparelho", ap, ""); par(a2, "Modelo", ap, "");
        double v = x.getAttributeDouble("FNumber", 0); if (v > 0) par(a2, "Abertura", "f/" + String.format(java.util.Locale.US, "%.1f", v).replace('.', ','), "");
        v = x.getAttributeDouble("ExposureTime", 0); if (v > 0) par(a2, "Tempo de exposição", v >= .5 ? nr(v) + " s" : "1/" + Math.round(1 / v) + " s", "");
        String iso = x.getAttribute("ISOSpeedRatings"); if (iso == null) iso = x.getAttribute("PhotographicSensitivity"); if (!"0".equals(iso)) par(a2, "ISO", iso, "sensibilidade à luz");
        int mm = x.getAttributeInt("FocalLengthIn35mmFilm", 0); double fr = x.getAttributeDouble("FocalLength", 0);
        if (mm > 0) par(a2, "Lente", mm + " mm", mm < 18 ? "ultra-angular" : mm < 35 ? "angular" : mm > 60 ? "aproximação" : ""); else if (fr > 0) par(a2, "Lente", nr(fr) + " mm", "");
        v = x.getAttributeDouble("DigitalZoomRatio", 0); if (v > 1.01) par(a2, "Zoom digital", nr(v) + "×", "");
        if (x.getAttribute("Flash") != null) par(a2, "Flash", (x.getAttributeInt("Flash", 0) & 1) == 1 ? "Disparou" : "Não disparou", "");
        if (x.getAttribute("WhiteBalance") != null) par(a2, "Equilíbrio de cor", x.getAttributeInt("WhiteBalance", 0) == 1 ? "Manual" : "Automático", "");
        double alt = x.getAltitude(Double.NaN); if (gps && !Double.isNaN(alt) && alt != 0) par(a1, "Altitude", Math.round(alt) + " m", "");
        par(a2, "Programa", x.getAttribute("Software"), "");
      } catch (Throwable t) { }
      if (w > 0) { double mp = w * (double) h / 1e6; o.put("w", w).put("h", h).put("res", mp >= .95 ? nr(mp) + " MP" : ""); par(a5, "Resolução", w + " × " + h, mp >= .95 ? nr(mp) + " milhões de pontos" : ""); }
    }
    String[] mo = quando(f.lastModified(), null);
    if (a1.length() == 0 || !"Criado em".equals(a1.getJSONArray(0).optString(0))) {       // sem data dentro do arquivo: usa a do nome, quando ele traz
      long[] dn = dataDoNome(f.getName());
      if (dn != null) { String[] q = quando(dn[0], "+0000"); JSONArray n1 = new JSONArray(), n2 = new JSONArray(); par(n1, "Criado em", q[0], dn[1] == 1 ? q[1] : ""); par(n2, "Criado em", q[0], (dn[1] == 1 ? q[1] + " · " : "") + "pelo nome do arquivo"); for (int i = 0; i < pr.length(); i++) n1.put(pr.get(i)); for (int i = 0; i < a1.length(); i++) n2.put(a1.get(i)); pr = n1; a1 = n2; }
    }
    JSONArray p2 = new JSONArray(); boolean pos = false;       // "Modificado em" logo depois de "Criado em"
    if (pr.length() == 0 || !"Criado em".equals(pr.getJSONArray(0).optString(0))) { par(p2, "Modificado em", mo[0], mo[1]); pos = true; }
    for (int i = 0; i < pr.length(); i++) { p2.put(pr.get(i)); if (!pos) { par(p2, "Modificado em", mo[0], mo[1]); pos = true; } }
    pr = p2;
    if (gps) { pr.put(local); a1.put(local); }
    String pasta = f.getParentFile().equals(raiz()) ? "Raiz do celular" : Arquivos.rel(raiz(), f.getParentFile());
    par(pr, "Pasta", pasta, "");
    JSONArray arq = new JSONArray();
    par(arq, "Tipo", tipo.length() > 0 ? tipo : "Sem extensão", ""); par(arq, "Pasta", pasta, "");
    par(arq, "Modificado em", mo[0], mo[1]);
    grupo(gr, "Quando e onde", a1); grupo(gr, it.video ? "Aparelho" : "Câmera", a2); grupo(gr, "Vídeo", a3); grupo(gr, "Música", a6); grupo(gr, "Som", a4);
    if (it.tipo == 0 && !it.video) grupo(gr, "Imagem", a5);
    grupo(gr, "Arquivo", arq);
    if (it.video) grupo(gr, "Técnicos", a5);
    return o.put("pr", pr).put("gr", gr).put("gps", gps).put("limpa", it.tipo < 2 && Metadados.podeLimpar(f.getName())).toString();
  }

  private File arquivoDados() { return new File(getFilesDir(), "dados.json"); }

  private String lerDups() throws Exception {
    List<Duplicados.Grupo> gs = Duplicados.procurar(raiz(), 200);
    ultimosDups = gs;
    JSONArray a = new JSONArray();
    for (Duplicados.Grupo g : gs) a.put(new JSONObject().put("t", g.tam).put("arqs", new JSONArray(g.arqs)));
    return new JSONObject().put("grupos", a).toString();
  }

  private String lerLixeira() throws Exception {
    JSONArray a = new JSONArray();
    long total = 0;
    for (Lixeira.Item i : Lixeira.listar(raiz())) { a.put(new JSONObject().put("id", i.id).put("n", i.nome).put("o", i.origem).put("t", i.tam)); total += i.tam; }
    return new JSONObject().put("itens", a).put("total", total).toString();
  }

  /** Avisa a galeria do sistema que estes caminhos mudaram. */
  private static void juntarArquivos(File d, List<File> fs, int nivel) {
    File[] l = nivel > 40 || fs.size() >= 5000 ? null : d.listFiles();
    if (l == null) return;
    for (File f : l) {
      if (f.getName().startsWith(".")) continue;
      if (f.isDirectory()) juntarArquivos(f, fs, nivel + 1);
      else if (f.isFile() && fs.size() < 5000) fs.add(f);
    }
  }
  /** Apaga a pasta e as subpastas só se estiverem totalmente vazias (File.delete não apaga pasta com conteúdo). */
  private static void apagarVazias(File d, int nivel) {
    File[] l = nivel > 40 ? null : d.listFiles();
    if (l == null) return;
    for (File f : l) if (f.isDirectory()) apagarVazias(f, nivel + 1);
    String[] resto = d.list();
    if (resto != null && resto.length == 0) d.delete();
  }
  private LeitorTexto leitorTexto;
  private boolean leitorTentado;
  /** A peça de leitura de texto, se este app foi montado com ela. */
  private synchronized LeitorTexto leitor() {
    if (!leitorTentado) {
      leitorTentado = true;
      try { leitorTexto = (LeitorTexto) Class.forName("com.mivoo.organizador.LeitorMlKit").newInstance(); } catch (Throwable t) { leitorTexto = null; }
    }
    return leitorTexto;
  }
  private void reler(File r, List<String> rels) {
    if (rels.isEmpty()) return;
    String[] p = new String[rels.size()];
    for (int i = 0; i < p.length; i++) p[i] = new File(r, rels.get(i)).getPath();
    try { MediaScannerConnection.scanFile(getApplicationContext(), p, null, null); } catch (Throwable t) { }
  }

  private void tarefa(final String chave, final java.util.concurrent.Callable<String> c) {
    fila.execute(new Runnable() { public void run() {
      try { caixa.put(chave, c.call()); } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
      avisar(chave);
    } });
  }

  private String lerVazias() throws Exception {
    File r = raiz();
    Scanner.Resultado res = Scanner.procurar(r);
    Collections.sort(res.vazias, new Comparator<Scanner.Vazia>() {
      public int compare(Scanner.Vazia a, Scanner.Vazia b) { return a.dir.getPath().compareToIgnoreCase(b.dir.getPath()); }
    });
    ultimo = res;
    JSONArray a = new JSONArray();
    int corte = r.getPath().length() + 1;
    for (Scanner.Vazia v : res.vazias) a.put(new JSONObject().put("c", v.dir.getPath().substring(corte)).put("d", v.dentro));
    return new JSONObject().put("lista", a).put("ocultas", res.ocultas).toString();
  }

  private class Ponte {
    @JavascriptInterface public boolean temAcesso() {
      try { return (Boolean) Environment.class.getMethod("isExternalStorageManager").invoke(null); }
      catch (Exception e) { return false; }
    }

    @JavascriptInterface public void pedirAcesso() {
      try {
        startActivity(new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", Uri.parse("package:" + getPackageName())));
      } catch (Exception e) {
        try { startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION")); } catch (Exception e2) { }
      }
    }

    @JavascriptInterface public String espaco() {
      try {
        StatFs f = new StatFs(Environment.getExternalStorageDirectory().getPath());
        long dados = f.getTotalBytes(), total = dados;
        try {   // tamanho "de caixa" do aparelho (256 GB), que inclui a parte do sistema
          Object ssm = getSystemService("storagestats");
          UUID u = (UUID) Class.forName("android.os.storage.StorageManager").getField("UUID_DEFAULT").get(null);
          long t = (Long) ssm.getClass().getMethod("getTotalBytes", UUID.class).invoke(ssm, u);
          if (t % (1L << 30) == 0) t = (t >> 30) * 1000000000L;   // o sistema devolve 256 x 2^30; o "256 GB" da caixa (e da Samsung) é 256 x 10^9
          if (t >= dados) total = t;
        } catch (Throwable t) { }
        return new JSONObject().put("total", total).put("dados", dados).put("livre", f.getAvailableBytes()).toString();
      } catch (Exception e) { return "{}"; }
    }

    @JavascriptInterface public void iniciar(final String oQue) {
      if (!"mapa".equals(oQue) && !"vazias".equals(oQue) && !"dups".equals(oQue) && !"lixeira".equals(oQue) && !"galeria".equals(oQue)) return;
      tarefa(oQue, new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        return "mapa".equals(oQue) ? lerMapa() : "vazias".equals(oQue) ? lerVazias() : "dups".equals(oQue) ? lerDups() : "galeria".equals(oQue) ? lerGaleria() : lerLixeira();
      } });
    }

    @JavascriptInterface public String pegar(String chave) {
      String v = chave != null && (chave.startsWith("mini") || chave.startsWith("ver") || chave.startsWith("cmini") || chave.startsWith("pdf") || chave.startsWith("amini")) ? caixa.remove(chave) : caixa.get(chave);
      return v == null ? "{\"erro\":true}" : v;
    }

    @JavascriptInterface public void miniaturas(final String pedido) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "mini0";
        try {
          JSONObject o = new JSONObject(pedido);
          chave = "mini" + o.getInt("id");
          JSONArray idx = o.getJSONArray("idx");
          JSONObject m = new JSONObject();
          File r = raiz();
          for (int i = 0; i < idx.length(); i++) {
            Galeria.Item it = item(idx.getInt(i));
            File f = it == null ? null : mini(r, it);
            m.put(String.valueOf(idx.getInt(i)), f == null ? "" : Uri.fromFile(f).toString());
          }
          caixa.put(chave, new JSONObject().put("m", m).toString());
        } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        avisar(chave);
      } });
    }

    @JavascriptInterface public void abrir(final String pedido) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "ver0";
        try {
          JSONObject o = new JSONObject(pedido);
          chave = "ver" + o.getInt("id");
          Galeria.Item it = item(o.getInt("idx"));
          caixa.put(chave, new JSONObject().put("idx", o.getInt("idx")).put("url", it == null ? "" : urlDe(raiz(), it)).toString());
        } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        avisar(chave);
      } });
    }

    @JavascriptInterface public String info(int idx) {
      try { Galeria.Item it = item(idx); return it == null ? "{}" : lerInfo(it); } catch (Throwable t) { return "{}"; }
    }

    // ----- cofre -----
    @JavascriptInterface public String cofreEstado() {
      try {
        boolean bloqueio = false;
        try { bloqueio = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardSecure(); } catch (Throwable t) { }
        return new JSONObject().put("temPin", tranca.temPin()).put("aberto", cofreAberto).put("espera", tranca.espera(System.currentTimeMillis())).put("bloqueio", bloqueio).toString();
      } catch (Throwable t) { return "{}"; }
    }

    /** Cria o PIN (se ainda não existe) ou troca (só com o cofre aberto). */
    @JavascriptInterface public boolean cofreDefinir(String pin) {
      if (tranca.temPin() && !cofreAberto) return false;
      boolean ok = tranca.definir(pin);
      if (ok) cofreAberto = true;
      return ok;
    }

    @JavascriptInterface public String cofreAbrir(String pin) {
      try {
        long r = tranca.conferir(pin, System.currentTimeMillis());
        if (r == 0) cofreAberto = true;
        return new JSONObject().put("ok", r == 0).put("espera", r > 0 ? r : 0).put("erros", tranca.errosSeguidos()).toString();
      } catch (Throwable t) { return "{}"; }
    }

    /** Abre pelo bloqueio do próprio celular (digital, PIN ou desenho do aparelho), na tela do sistema. */
    @JavascriptInterface public boolean cofreDigital() {
      try {
        final Intent i = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).createConfirmDeviceCredentialIntent("Cofre do Organizador", "Confirme que é você para abrir o cofre");
        if (i == null) return false;
        runOnUiThread(new Runnable() { public void run() { try { startActivityForResult(i, 77); } catch (Throwable t) { } } });
        return true;
      } catch (Throwable t) { return false; }
    }

    /** Vídeo deitado ou em pé na tela; ao sair do vídeo o app volta a ficar em pé. */
    @JavascriptInterface public void girar(final boolean deitado) {
      runOnUiThread(new Runnable() { public void run() { setRequestedOrientation(deitado ? 6 : 1); } });      // 6 = deitado para qualquer lado, 1 = em pé
    }

    @JavascriptInterface public void cofreTrancar() { trancarCofre(); }

    /** Liga ou desliga a proteção que impede print e esconde a tela nos apps recentes. */
    @JavascriptInterface public void seguro(final boolean ligar) {
      runOnUiThread(new Runnable() { public void run() {
        if (ligar) getWindow().addFlags(0x2000); else getWindow().clearFlags(0x2000);     // FLAG_SECURE
      } });
    }

    @JavascriptInterface public void cofreListar() {
      tarefa("cofreLista", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        if (!cofreAberto) return "{\"fechado\":true}";
        JSONArray a = new JSONArray();
        long total = 0;
        for (Cofre.Item i : Cofre.listar(baseCofre)) { a.put(new JSONObject().put("id", i.id).put("n", i.nome).put("o", i.origem).put("t", i.tam).put("m", i.mod)); total += i.tam; }
        return new JSONObject().put("itens", a).put("total", total).toString();
      } });
    }

    @JavascriptInterface public void cofreMinis(final String pedido) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "cmini0";
        try {
          JSONObject o = new JSONObject(pedido);
          chave = "cmini" + o.getInt("id");
          JSONArray ids = o.getJSONArray("ids");
          JSONObject m = new JSONObject();
          for (int i = 0; cofreAberto && i < ids.length(); i++) {
            Cofre.Item it = Cofre.item(baseCofre, ids.getString(i));
            File f = it == null ? null : miniCofre(it);
            m.put(ids.getString(i), f == null ? "" : Uri.fromFile(f).toString());
          }
          caixa.put(chave, new JSONObject().put("m", m).toString());
        } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        avisar(chave);
      } });
    }

    /** Endereço para ver uma foto ou vídeo do cofre dentro do app. Só com o cofre aberto. */
    @JavascriptInterface public String cofreVer(String id) {
      try {
        if (!cofreAberto) return "";
        Cofre.Item it = Cofre.item(baseCofre, id);
        if (it == null) return "";
        String e = Galeria.ext(it.nome);
        if (!e.equals("heic") && !e.equals("heif")) return Uri.fromFile(it.arquivo).toString();
        File dir = new File(getCacheDir(), "cofre-ver");
        dir.mkdirs();
        File out = new File(dir, it.id + ".jpg");
        if (out.isFile() && out.length() > 0) return Uri.fromFile(out).toString();
        Bitmap b = decodificar(it.arquivo, 1440);
        return b != null && gravar(b, out, 90) ? Uri.fromFile(out).toString() : "";
      } catch (Throwable t) { return ""; }
    }

    private void guardar(final String posicoes, final boolean daGaleria) {
      tarefa("cofreGuardou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        if (!tranca.temPin()) return "{\"erro\":true}";
        JSONArray idx = new JSONArray(posicoes), ok = new JSONArray();
        File r = raiz();
        int falhou = 0;
        List<String> mudou = new ArrayList<String>();
        List<Galeria.Item> l = ultimaGaleria;
        for (int i = 0; i < idx.length(); i++) {
          int p = idx.getInt(i);
          String c = null;
          if (daGaleria) { Galeria.Item it = l != null && p >= 0 && p < l.size() ? l.get(p) : null; c = it == null ? null : it.caminho; }
          else if (!ehPasta(p)) c = caminhoDe(p);
          if (c != null && Cofre.guardar(r, c, baseCofre) != null) { ok.put(p); mudou.add(c); if (daGaleria) l.set(p, null); } else falhou++;
        }
        reler(r, mudou);
        ultimoMapa = null; ultimosDups = null; ultimo = null;
        if (!daGaleria) { ultimaGaleria = null; listaAtual = null; }
        return new JSONObject().put("galeria", daGaleria).put("ok", ok).put("falhou", falhou).toString();
      } });
    }

    /** Guarda no cofre todos os arquivos de uma pasta da lista aberta (com as subpastas) e apaga as pastas que ficarem vazias. */
    @JavascriptInterface public void cofreGuardarPasta(final int idx) {
      tarefa("cofreGuardou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        if (!tranca.temPin()) return "{\"erro\":true}";
        File r = raiz();
        String c = ehPasta(idx) ? caminhoDe(idx) : null;
        File d = c == null ? null : Arquivos.pasta(r, c);
        if (d == null || Arquivos.protegida(c)) return "{\"erro\":true}";
        List<File> fs = new ArrayList<File>();
        juntarArquivos(d, fs, 0);
        JSONArray ok = new JSONArray();
        int falhou = 0;
        List<String> mudou = new ArrayList<String>();
        String rp = r.getPath() + File.separator;
        for (File f : fs) {
          String rel = f.getPath().substring(rp.length());
          if (Cofre.guardar(r, rel, baseCofre) != null) { ok.put(mudou.size()); mudou.add(rel); } else falhou++;
        }
        apagarVazias(d, 0);
        reler(r, mudou);
        ultimoMapa = null; ultimosDups = null; ultimo = null; ultimaGaleria = null; listaAtual = null;
        return new JSONObject().put("galeria", false).put("ok", ok).put("falhou", falhou).toString();
      } });
    }

    /** Guarda no cofre itens da última leitura da galeria (posições, nunca caminhos). */
    @JavascriptInterface public void cofreGuardarMidia(String posicoes) { guardar(posicoes, true); }

    /** Guarda no cofre arquivos da pasta aberta na aba Arquivos (posições, nunca caminhos). */
    @JavascriptInterface public void cofreGuardarArq(String posicoes) { guardar(posicoes, false); }

    private void sairDoCofre(final String ids, final boolean devolver) {
      tarefa(devolver ? "cofreTirou" : "cofreApagou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        if (!cofreAberto) return "{\"erro\":true}";
        JSONArray a = new JSONArray(ids);
        File r = raiz();
        int n = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) {
          if (devolver) { String v = Cofre.tirar(r, baseCofre, a.getString(i)); if (v != null) { n++; mudou.add(v); } }
          else if (Cofre.apagar(baseCofre, a.getString(i))) n++;
        }
        reler(r, mudou);
        esquecer(); listaAtual = null;
        return new JSONObject().put("n", n).put("falhou", a.length() - n).toString();
      } });
    }

    @JavascriptInterface public void cofreTirar(String ids) { sairDoCofre(ids, true); }
    @JavascriptInterface public void cofreApagar(String ids) { sairDoCofre(ids, false); }

    // ----- aba Arquivos: tudo que altera recebe a posição na última listagem, nunca um caminho -----
    private String caminhoDe(int idx) {
      List<Arquivos.Ent> l = listaAtual; String p = pastaAtual;
      if (l == null || p == null || idx < 0 || idx >= l.size()) return null;
      return p.length() == 0 ? l.get(idx).nome : p + "/" + l.get(idx).nome;
    }
    private boolean ehPasta(int idx) { List<Arquivos.Ent> l = listaAtual; return l != null && idx >= 0 && idx < l.size() && l.get(idx).pasta; }
    private void esquecer() { ultimoMapa = null; ultimosDups = null; ultimo = null; ultimaGaleria = null; }

    @JavascriptInterface public void listarPasta(final String rel) {
      tarefa("pasta", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        List<Arquivos.Ent> l = Arquivos.listar(raiz(), rel);
        if (l == null) return new JSONObject().put("rel", rel).put("erro", true).toString();
        pastaAtual = rel; listaAtual = l;
        JSONArray a = new JSONArray();
        for (Arquivos.Ent e : l) a.put(new JSONArray().put(e.nome).put(e.pasta ? 1 : 0).put(e.tam).put(e.mod).put(e.filhos).put(!e.pasta && ehPacote(e.nome) && Resgate.incompleto(new File(rel.length() == 0 ? raiz() : new File(raiz(), rel), e.nome)) ? 1 : 0));
        return new JSONObject().put("rel", rel).put("itens", a).toString();
      } });
    }

    @JavascriptInterface public String arqRenomear(int idx, String novo) {
      try {
        String c = caminhoDe(idx);
        if (c == null) return "{\"erro\":true}";
        File r = raiz();
        if (ehPasta(idx) && Arquivos.protegida(c)) return "{\"erro\":true}";
        String v = ehPasta(idx) ? Galeria.renomearPasta(r, c, novo) : Galeria.renomear(r, c, novo);
        if (v == null) return "{\"erro\":true}";
        List<String> mudou = new ArrayList<String>();
        if (!ehPasta(idx)) { mudou.add(c); mudou.add(v); }
        reler(r, mudou);
        esquecer(); listaAtual = null;
        return "{\"ok\":true}";
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    @JavascriptInterface public String arqNovaPasta(String nome) {
      try {
        String p = pastaAtual;
        String v = p == null ? null : Arquivos.novaPasta(raiz(), p, nome);
        return v == null ? "{\"erro\":true}" : "{\"ok\":true}";
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Miniaturas dos arquivos da pasta aberta (fotos, vídeos e capa de PDF). */
    @JavascriptInterface public void arqMinis(final String pedido) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "amini0";
        try {
          JSONObject o = new JSONObject(pedido);
          chave = "amini" + o.getInt("id");
          JSONArray idx = o.getJSONArray("idx");
          JSONObject m = new JSONObject();
          File r = raiz();
          for (int i = 0; i < idx.length(); i++) {
            int p = idx.getInt(i);
            String c = ehPasta(p) ? null : caminhoDe(p);
            File f = c == null ? null : miniArquivo(new File(r, c), c);
            m.put(String.valueOf(p), f == null ? "" : Uri.fromFile(f).toString());
          }
          caixa.put(chave, new JSONObject().put("rel", o.optString("rel")).put("m", m).toString());
        } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        avisar(chave);
      } });
    }

    private File arquivoDe(int idx) throws Exception {
      String c = ehPasta(idx) ? null : caminhoDe(idx);
      File f = c == null ? null : new File(raiz(), c);
      return f != null && f.isFile() && f.getCanonicalPath().equals(f.getAbsolutePath()) ? f : null;
    }

    /** Endereço de um áudio da pasta aberta, para tocar dentro do app. */
    @JavascriptInterface public String arqUrl(int idx) {
      try { File f = arquivoDe(idx); return f == null ? "" : Uri.fromFile(f).toString(); } catch (Throwable t) { return ""; }
    }

    /** Começo de um arquivo de texto (até 300 KB), para ler dentro do app. */
    @JavascriptInterface public String arqTexto(int idx) {
      try {
        File f = arquivoDe(idx);
        if (f == null) return "{\"erro\":true}";
        byte[] b = new byte[(int) Math.min(f.length(), 300 * 1024)];
        FileInputStream in = new FileInputStream(f);
        int n = 0;
        try { while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
        return new JSONObject().put("texto", new String(b, 0, n, "UTF-8")).put("cortado", f.length() > b.length).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Compartilhar: entrega o arquivo ao app que a pessoa escolher na tela do sistema. Só acontece quando ela pede. */
    @JavascriptInterface public boolean compartilhar(int idx) { try { return enviar(arquivoDe(idx)); } catch (Throwable t) { return false; } }
    @JavascriptInterface public boolean galCompartilhar(int idx) {
      try { Galeria.Item it = item(idx); return it != null && enviar(new File(raiz(), it.caminho)); } catch (Throwable t) { return false; }
    }

    /** Entrega o arquivo ao app que o usuário escolher na tela "Abrir com" do sistema. */
    @JavascriptInterface public boolean abrirFora(int idx) {
      try {
        File f = arquivoDe(idx);
        if (f == null) return false;
        final Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Porta.liberar(f), Porta.tipo(f.getName()));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        final Intent escolha = Intent.createChooser(i, "Abrir com");
        runOnUiThread(new Runnable() { public void run() { try { startActivity(escolha); } catch (Throwable t) { } } });
        return true;
      } catch (Throwable t) { return false; }
    }

    /** Subpastas de uma pasta, para escolher o destino de "mover para". Só lê. */
    @JavascriptInterface public String subpastas(String rel) {
      try {
        List<String> l = Arquivos.subpastas(raiz(), rel);
        if (l == null) return "{\"erro\":true}";
        JSONArray q = new JSONArray();
        File d = Arquivos.pasta(raiz(), rel);
        for (String n : l) { int c = 0; String[] fs = new File(d, n).list(); if (fs != null) for (String x : fs) if (!x.startsWith(".")) c++; q.put(c); }
        return new JSONObject().put("pastas", new JSONArray(l)).put("qtd", q).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Cria uma pasta dentro de "rel" (na escolha do destino de um mover ou copiar) e devolve o caminho dela. */
    @JavascriptInterface public String novaPastaEm(String rel, String nome) {
      try {
        String v = Arquivos.novaPasta(raiz(), rel, nome);
        return v == null ? "{\"erro\":true}" : new JSONObject().put("rel", v).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Move itens da pasta aberta (posições na listagem) para a pasta de destino escolhida. Nunca sobrescreve. */
    @JavascriptInterface public void arqMover(final String posicoes, final String destino) {
      tarefa("arqMoveuPara", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes);
        File r = raiz();
        int n = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; i < idx.length(); i++) {
          int p = idx.getInt(i);
          String c = caminhoDe(p);
          String v = c == null ? null : Arquivos.moverComAnexos(r, c, destino);
          if (v != null) { n++; if (!ehPasta(p)) { mudou.add(c); mudou.add(v); } }
        }
        reler(r, mudou);
        esquecer(); listaAtual = null;
        return new JSONObject().put("n", n).put("falhou", idx.length() - n).put("destino", destino).toString();
      } });
    }

    @JavascriptInterface public void arqCopiar(final String posicoes, final String destino, final String nome) {
      tarefa("arqCopiou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes);
        File r = raiz();
        int n = 0;
        List<String> novos = new ArrayList<String>();
        for (int i = 0; i < idx.length(); i++) {
          int p = idx.getInt(i);
          String c = caminhoDe(p);
          String v = c == null || ehPasta(p) ? null : Arquivos.copiar(r, c, destino, idx.length() == 1 ? nome : null);
          if (v != null) { n++; novos.add(v); }
        }
        reler(r, novos);
        esquecer(); listaAtual = null;
        return new JSONObject().put("n", n).put("falhou", idx.length() - n).put("destino", destino).toString();
      } });
    }

    @JavascriptInterface public String pdfArq(int idx) {
      try {
        String c = caminhoDe(idx);
        File f = c == null || ehPasta(idx) ? null : new File(raiz(), c);
        return f == null || !f.isFile() ? "{\"erro\":true}" : abrirPdf(f, false);
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Abre no leitor do app um PDF da galeria (aba Documentos). */
    @JavascriptInterface public String pdfGal(int idx) {
      try {
        Galeria.Item it = item(idx);
        File f = it == null ? null : new File(raiz(), it.caminho);
        return f == null || !f.isFile() ? "{\"erro\":true}" : abrirPdf(f, false);
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Começo de um documento de texto da galeria (até 300 KB). */
    @JavascriptInterface public String galTexto(int idx) {
      try {
        Galeria.Item it = item(idx);
        File f = it == null ? null : new File(raiz(), it.caminho);
        if (f == null || !f.isFile()) return "{\"erro\":true}";
        return new JSONObject().put("texto", lerArquivo(f, 300 * 1024)).put("cortado", f.length() > 300 * 1024).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Entrega um arquivo da galeria ao app que o usuário escolher na tela "Abrir com" do sistema. */
    @JavascriptInterface public boolean galFora(int idx) {
      try {
        Galeria.Item it = item(idx);
        File f = it == null ? null : new File(raiz(), it.caminho);
        if (f == null || !f.isFile()) return false;
        final Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Porta.liberar(f), Porta.tipo(f.getName()));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        final Intent escolha = Intent.createChooser(i, "Abrir com");
        runOnUiThread(new Runnable() { public void run() { try { startActivity(escolha); } catch (Throwable t) { } } });
        return true;
      } catch (Throwable t) { return false; }
    }

    @JavascriptInterface public String pdfCofre(String id) {
      if (!cofreAberto) return "{\"erro\":true}";
      Cofre.Item it = Cofre.item(baseCofre, id);
      return it == null ? "{\"erro\":true}" : abrirPdf(it.arquivo, true);
    }

    /** Devolve um pedaço do PDF aberto (em base64), para o leitor ler só o que precisa. */
    @JavascriptInterface public String pdfLer(double inicio, int quanto) {
      try {
        File f = pdfAtual;
        if (f == null || quanto <= 0 || quanto > 4 * 1024 * 1024 || inicio < 0) return "";
        java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
        try {
          long pos = (long) inicio;
          if (pos >= r.length()) return "";
          byte[] b = new byte[(int) Math.min(quanto, r.length() - pos)];
          r.seek(pos);
          r.readFully(b);
          return android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
        } finally { r.close(); }
      } catch (Throwable t) { return ""; }
    }

    /** Dados do PDF aberto, para a tela de detalhes. Do cofre não sai o caminho. */
    /** Converte arquivos da última lista (posições, nunca caminhos). O resultado fica ao lado do original, com outro nome. */
    @JavascriptInterface public void converter(final boolean daGaleria, final String posicoes, final String tipo, final String fmt, final int q, final String nome) {
      tarefa("converteu", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes);
        File r = raiz();
        List<Galeria.Item> l = ultimaGaleria;
        List<String> rels = new ArrayList<String>(), novos = new ArrayList<String>();
        int falhou = 0, n = 0;
        for (int i = 0; i < idx.length(); i++) {
          int p = idx.getInt(i);
          String c = null;
          if (daGaleria) { Galeria.Item it = l != null && p >= 0 && p < l.size() ? l.get(p) : null; c = it == null ? null : it.caminho; }
          else if (!ehPasta(p)) c = caminhoDe(p);
          if (c == null) falhou++; else rels.add(c);
        }
        String f2 = "png".equals(fmt) ? "png" : "webp".equals(fmt) ? "webp" : "jpg", saida = "", rp = r.getPath() + File.separator;
        boolean[] reduziu = { false };
        boolean um = rels.size() == 1, semNome = nome == null || nome.trim().length() == 0;
        // um arquivo só, e o nome de saída já existe: pergunta o nome em vez de inventar um
        if (um && semNome && (("img".equals(tipo) && Converter.conflito(r, rels.get(0), f2, false)) || ("txtpdf".equals(tipo) && Converter.conflito(r, rels.get(0), "pdf", false)) || ("pdfimg".equals(tipo) && Converter.conflito(r, rels.get(0), "png".equals(fmt) ? "png" : "jpg", true))))
          return new JSONObject().put("conflito", true).put("base", Converter.semExt(new File(rels.get(0)).getName())).put("tipo", tipo).toString();
        if ("img".equals(tipo)) {
          for (String c : rels) {
            File o = Converter.imagem(r, c, f2, q, reduziu, um ? nome : null);
            if (o != null) { n++; saida = o.getName(); novos.add(o.getPath().substring(rp.length())); } else falhou++;
          }
        } else if ("imgpdf".equals(tipo)) {
          String nm = nome != null && Galeria.nomeValido(nome.trim() + ".pdf") ? nome.trim() : "Fotos";
          int[] fl = { 0 };
          File o = Converter.fotosParaPdf(r, rels, nm, getCacheDir(), fl);
          falhou += fl[0];
          if (o != null) { n = rels.size() - fl[0]; saida = o.getName(); } else falhou = idx.length();
        } else if ("pdfimg".equals(tipo) && rels.size() == 1) {
          List<File> fs = Converter.pdfParaImagens(r, rels.get(0), "png".equals(fmt) ? "png" : "jpg", nome);
          n = fs.size();
          if (n == 0) falhou++;
          for (File x : fs) { saida = x.getName(); novos.add(x.getPath().substring(rp.length())); }
        } else if ("txtpdf".equals(tipo) && rels.size() == 1) {
          File o = Converter.textoParaPdf(r, rels.get(0), nome);
          if (o != null) { n = 1; saida = o.getName(); } else falhou++;
        } else return "{\"erro\":true}";
        reler(r, novos);
        esquecer(); listaAtual = null; ultimaGaleria = null;
        return new JSONObject().put("n", n).put("falhou", falhou).put("saida", saida).put("tipo", tipo).put("reduziu", reduziu[0]).put("galeria", daGaleria).toString();
      } });
    }

    /** Caminho de um item da última lista da galeria ou da pasta aberta (null para pasta ou posição que não existe). */
    private String caminhoPara(boolean daGaleria, int p) {
      if (daGaleria) { List<Galeria.Item> l = ultimaGaleria; Galeria.Item it = l != null && p >= 0 && p < l.size() ? l.get(p) : null; return it == null ? null : it.caminho; }
      return ehPasta(p) ? null : caminhoDe(p);
    }

    /** Lê o texto de uma imagem da última lista (posição, nunca caminho), com o modelo que vem dentro do app. */
    @JavascriptInterface public void lerTexto(final boolean daGaleria, final int p) {
      tarefa("texto", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        LeitorTexto lt = leitor();
        if (lt == null) return "{\"indisponivel\":true}";
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        android.graphics.Bitmap b = f == null ? null : Converter.abrirReduzida(f, 2600);
        if (b == null) return "{\"erro\":true}";
        try { return new JSONObject().put("texto", lt.ler(b)).put("nome", f.getName()).put("galeria", daGaleria).put("p", p).toString(); }
        finally { b.recycle(); }
      } });
    }

    /** Guarda o texto lido num .txt ao lado da imagem (nome livre, sem sobrescrever nada). */
    @JavascriptInterface public String salvarTexto(boolean daGaleria, int p, String texto) {
      File tmp = null;
      try {
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        if (f == null || texto == null || texto.length() == 0 || texto.length() > 2000000) return "";
        File fim = Arquivos.livre(f.getParentFile(), Converter.semExt(f.getName()), ".txt");
        if (fim == null) return "";
        tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
        FileOutputStream o = new FileOutputStream(tmp);
        try { o.write(texto.getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
        if (!tmp.renameTo(fim)) { tmp.delete(); return ""; }
        esquecer(); listaAtual = null;
        return fim.getName();
      } catch (Throwable t) { if (tmp != null) tmp.delete(); return ""; }
    }

    /** Copia um texto para a área de transferência do celular. */
    @JavascriptInterface public boolean copiar(final String texto) {
      try {
        if (texto == null || texto.length() > 2000000) return false;
        runOnUiThread(new Runnable() { public void run() {
          try { ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("texto", texto)); } catch (Throwable t) { }
        } });
        return true;
      } catch (Throwable t) { return false; }
    }

    // ---------- pacotes de IA e legendas ----------
    /** O que este app sabe fazer de IA, que pacotes estão instalados e que pacotes baixados esperam na pasta Download. */
    @JavascriptInterface public String iaEstado() {
      try {
        JSONObject o = new JSONObject().put("ocupado", iaOcupada);
        o.put("pecas", new JSONObject().put("texto", leitor() != null).put("legenda", legendador() != null).put("traducao", tradutor() != null));
        JSONArray inst = new JSONArray(), zips = new JSONArray();
        File[] l = baseIa().listFiles();
        if (l != null) { java.util.Arrays.sort(l); for (File d : l) if (Pacotes.instalado(baseIa(), d.getName()) != null) inst.put(new JSONObject().put("id", d.getName()).put("tam", Pacotes.tamanho(d))); }
        File[] dl = new File(raiz(), "Download").listFiles();
        if (dl != null) { java.util.Arrays.sort(dl); for (File f : dl) { String id = f.isFile() ? Pacotes.idDe(f.getName()) : null; if (id != null) zips.put(new JSONObject().put("nome", f.getName()).put("id", id).put("tam", f.length())); } }
        return o.put("pacotes", inst).put("zips", zips).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /** Instala um pacote que a pessoa baixou para a pasta Download (o app não baixa nada sozinho). */
    @JavascriptInterface public void iaInstalar(final String nome) {
      tarefaIa("iaInstalou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        if (nome == null || nome.contains("/") || nome.contains("\\") || Pacotes.idDe(nome) == null) return "{\"erro\":true}";
        File z = new File(new File(raiz(), "Download"), nome);
        final long[] ultimo = { 0 };
        File d = Pacotes.instalar(z, baseIa(), new Pacotes.Andamento() { public void em(long feito, long total) {
          long agora = System.currentTimeMillis();
          if (agora - ultimo[0] < 300) return;
          ultimo[0] = agora;
          try { caixa.put("iaProg", new JSONObject().put("tipo", "instala").put("parte", total > 0 ? (double) feito / total : 0).toString()); avisar("iaProg"); } catch (Throwable t) { }
        } });
        return new JSONObject().put("id", d.getName()).put("nome", nome).toString();
      } });
    }

    @JavascriptInterface public boolean iaRemover(String id) {
      File d = iaOcupada ? null : Pacotes.instalado(baseIa(), id);
      if (d == null) return false;
      Pacotes.apagar(d);
      return true;
    }

    @JavascriptInterface public void iaCancelar() { iaParar = true; }

    /** Lê o texto de uma imagem, traduz para português bloco a bloco e devolve cada bloco com o lugar dele (nada é gravado). */
    @JavascriptInterface public void traduzirImagem(final boolean daGaleria, final int p, final String idioma) {
      tarefaIa("traduziuImg", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        LeitorTexto lt = leitor();
        Tradutor tr = tradutor();
        if (lt == null || tr == null) return "{\"indisponivel\":true}";
        boolean fr = "fr".equals(idioma);
        File enpt = Pacotes.instalado(baseIa(), "traducao-en-pt"), fren = fr ? Pacotes.instalado(baseIa(), "traducao-fr-en") : null;
        if (enpt == null || (fr && fren == null)) return "{\"semPacote\":true}";
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        Bitmap b = f == null ? null : Converter.abrirReduzida(f, 2600);
        if (b == null) return "{\"erro\":true}";
        try {
          progresso("traduz", 0.05, "");
          tr.abrir(fr ? new File[] { fren, enpt } : new File[] { enpt });
          JSONArray pares = new JSONArray(), arr;
          StringBuilder txt = new StringBuilder();
          try { arr = linhasTraduzidas(b, lt, tr, pares, txt, 0.05, 0.95); } finally { tr.fechar(); b.recycle(); }
          if (arr == null) return "{\"cancelado\":true}";
          if (arr.length() == 0) return "{\"vazio\":true}";
          return new JSONObject().put("blocos", arr).put("pares", pares).put("texto", txt.toString().trim()).put("nome", f.getName()).put("galeria", daGaleria).put("p", p).toString();
        } catch (Throwable e) { return new JSONObject().put("erro", true).put("motivo", String.valueOf(e)).toString(); }
      } });
    }

    /** Grava a tradução (já reordenada pelo leitor) ao lado do PDF que está aberto, depois de salvar páginas trocadas de lugar ou apagadas. */
    @JavascriptInterface public boolean pdfTelaGravar(String json) {
      try {
        File f = pdfAtual;
        if (f == null || pdfDoCofre || json == null || json.length() > 32 * 1024 * 1024) return false;
        JSONObject o = new JSONObject(json);
        JSONArray p = o.getJSONArray("paginas");
        return gravarTela(f, "fr".equals(o.optString("de")) ? "fr" : "en", p);
      } catch (Throwable t) { return false; }
    }

    /** A tradução guardada ao lado do PDF que está aberto (JSON), ou vazio. */
    @JavascriptInterface public String pdfTela() {
      try {
        File f = pdfAtual;
        File l = f == null || pdfDoCofre ? null : arquivoTela(f);
        return l != null && l.isFile() && l.length() < 32 * 1024 * 1024 ? lerArquivo(l, 32 * 1024 * 1024) : "";
      } catch (Throwable t) { return ""; }
    }

    /**
     * Traduz o PDF que está aberto, página por página: desenha a página, lê as linhas, traduz e guarda ao lado do PDF
     * cada linha com o lugar dela. O PDF não é alterado; o leitor do app mostra a tradução por cima.
     */
    @JavascriptInterface public void traduzirPdf(final String idioma, final boolean continuar) {
      tarefaIa("traduziuPdf", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        LeitorTexto lt = leitor();
        Tradutor tr = tradutor();
        if (lt == null || tr == null) return "{\"indisponivel\":true}";
        boolean fr = "fr".equals(idioma);
        File enpt = Pacotes.instalado(baseIa(), "traducao-en-pt"), fren = fr ? Pacotes.instalado(baseIa(), "traducao-fr-en") : null;
        if (enpt == null || (fr && fren == null)) return "{\"semPacote\":true}";
        final File f = pdfAtual;
        if (f == null || pdfDoCofre || !f.isFile()) return "{\"erro\":true}";
        long t0 = System.currentTimeMillis();
        File tmp = null;
        PdfRenderer pr = null;
        try {
          pr = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
          int n = pr.getPageCount(), feitas = Math.min(n, 3000), linhas = 0, ini = 0;
          JSONArray pags = new JSONArray();
          final String de = fr ? "fr" : "en";
          if (continuar) {
            // segue de onde parou: aproveita as páginas já traduzidas do mesmo idioma
            try {
              JSONObject ant = new JSONObject(lerArquivo(arquivoTela(f), 32 * 1024 * 1024));
              if ("pdf".equals(ant.optString("tipo")) && de.equals(ant.optString("de"))) {
                JSONArray a = ant.getJSONArray("paginas");
                for (int k = 0; k < a.length() && k < feitas; k++) { pags.put(a.getJSONArray(k)); linhas += a.getJSONArray(k).length(); }
                ini = pags.length();
              }
            } catch (Throwable e) { pags = new JSONArray(); ini = 0; linhas = 0; }
          }
          tr.abrir(fr ? new File[] { fren, enpt } : new File[] { enpt });
          StringBuilder amostra = new StringBuilder();
          try {
            for (int i = ini; i < feitas; i++) {
              PdfRenderer.Page pg = pr.openPage(i);
              Bitmap b;
              try {
                double e = 1800.0 / Math.max(1, pg.getWidth());
                if (pg.getWidth() * e * pg.getHeight() * e > 9e6) e = Math.sqrt(9e6 / ((double) pg.getWidth() * pg.getHeight()));
                b = Bitmap.createBitmap(Math.max(1, (int) (pg.getWidth() * e)), Math.max(1, (int) (pg.getHeight() * e)), Bitmap.Config.ARGB_8888);
                b.eraseColor(0xFFFFFFFF);
                pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
              } finally { pg.close(); }
              JSONArray pares = new JSONArray(), arr;
              try { arr = linhasTraduzidas(b, lt, tr, pares, new StringBuilder(), (double) (i - ini) / Math.max(1, feitas - ini), 1.0 / Math.max(1, feitas - ini)); } finally { b.recycle(); }
              if (arr == null) {                                   // cancelou: o que já foi feito fica guardado
                if (pags.length() > 0) gravarTela(f, de, pags);
                return new JSONObject().put("cancelado", true).put("paginas", pags.length()).put("total", n).toString();
              }
              pags.put(arr);
              if (pags.length() % 10 == 0) gravarTela(f, de, pags);   // guarda de dez em dez, para não perder se o app fechar
              linhas += arr.length();
              for (int k = 0; k < pares.length() && amostra.length() < 500; k++) amostra.append(pares.getJSONObject(k).getString("o")).append("\n→ ").append(pares.getJSONObject(k).getString("t")).append("\n\n");
            }
          } finally { tr.fechar(); }
          if (linhas == 0) return "{\"vazio\":true}";
          if (!gravarTela(f, de, pags)) return "{\"erro\":true}";
          listaAtual = null;
          return new JSONObject().put("paginas", feitas).put("total", n).put("linhas", linhas).put("seg", (System.currentTimeMillis() - t0) / 1000).put("amostra", amostra.toString().trim()).toString();
        } catch (Throwable e) { if (tmp != null) tmp.delete(); return new JSONObject().put("erro", true).put("motivo", String.valueOf(e)).toString(); }
        finally { try { if (pr != null) pr.close(); } catch (Throwable e) { } }
      } });
    }

    /** Dez quadros pequenos ao longo do vídeo, para a tira de miniaturas do tocador. */
    @JavascriptInterface public void tiraVideo(final int idx) {
      filaMini.execute(new Runnable() { public void run() {
        String sai = "{\"erro\":true,\"idx\":" + idx + "}";
        android.media.MediaMetadataRetriever mm = new android.media.MediaMetadataRetriever();
        try {
          File f = Converter.origem(raiz(), caminhoPara(true, idx));
          mm.setDataSource(f.getPath());
          long dur = Long.parseLong(mm.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION));
          java.lang.reflect.Method q = android.media.MediaMetadataRetriever.class.getMethod("getScaledFrameAtTime", long.class, int.class, int.class, int.class);
          JSONArray a = new JSONArray();
          for (int k = 0; k < 10; k++) {
            Bitmap b = null;
            try { b = (Bitmap) q.invoke(mm, (long) ((k + 0.5) / 10 * dur * 1000), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 160); } catch (Throwable e) { }
            if (b == null) { a.put(""); continue; }
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, 60, o);
            b.recycle();
            a.put("data:image/jpeg;base64," + android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.NO_WRAP));
          }
          sai = new JSONObject().put("idx", idx).put("q", a).toString();
        } catch (Throwable t) { }
        finally { try { mm.release(); } catch (Throwable t) { } }
        caixa.put("tira", sai);
        avisar("tira");
      } });
    }

    /** Salva como foto (JPG, ao lado do vídeo) o quadro que está na tela naquele segundo. O vídeo não é alterado. */
    @JavascriptInterface public void quadroFoto(final int idx, final double seg) {
      tarefa("quadro", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        File tmp = null;
        android.media.MediaMetadataRetriever mm = new android.media.MediaMetadataRetriever();
        try {
          File f = Converter.origem(raiz(), caminhoPara(true, idx));
          if (f == null) return "{\"erro\":true}";
          mm.setDataSource(f.getPath());
          Bitmap b = mm.getFrameAtTime((long) (Math.max(0, seg) * 1e6), android.media.MediaMetadataRetriever.OPTION_CLOSEST);
          if (b == null) return "{\"erro\":true}";
          int s = (int) Math.max(0, seg);
          File fim = Arquivos.livre(f.getParentFile(), Converter.semExt(f.getName()) + " " + (s / 60) + "m" + String.format(java.util.Locale.US, "%02d", s % 60) + "s", ".jpg");
          if (fim == null) { b.recycle(); return "{\"erro\":true}"; }
          tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
          FileOutputStream o = new FileOutputStream(tmp);
          try { b.compress(Bitmap.CompressFormat.JPEG, 95, o); o.getFD().sync(); } finally { o.close(); b.recycle(); }
          try {       // a foto guarda o dia e a hora daquele momento do vídeo
            java.util.Map<String, String> md = Metadados.lerMp4(f); String fz = md.get("fuso");
            if (md.containsKey("criado")) {
              double dur = 0; try { dur = Long.parseLong(mm.extractMetadata(9)) / 1000.0; } catch (Throwable t) { }
              long q = comecoVideo(f.getName(), Long.parseLong(md.get("criado")) * 1000, dur, fz) + (long) (seg * 1000);
              java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.US); df.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
              ExifInterface ex = new ExifInterface(tmp.getPath());
              ex.setAttribute("DateTimeOriginal", df.format(new java.util.Date(q + fusoMs(fz, q)))); ex.setAttribute("DateTime", df.format(new java.util.Date(q + fusoMs(fz, q))));
              if (fz != null && fz.matches("[+-]\\d{4}")) ex.setAttribute("OffsetTimeOriginal", fz.substring(0, 3) + ":" + fz.substring(3));
              ex.saveAttributes();
            }
          } catch (Throwable t) { }
          if (!tmp.renameTo(fim)) { tmp.delete(); return "{\"erro\":true}"; }
          // sem este aviso a foto existe na pasta, mas a galeria do celular não fica sabendo dela
          try { MediaScannerConnection.scanFile(getApplicationContext(), new String[] { fim.getPath() }, null, null); } catch (Throwable t) { }
          return new JSONObject().put("nome", fim.getName()).put("pasta", fim.getParentFile().getName()).toString();
        } catch (Throwable t) { if (tmp != null) tmp.delete(); return "{\"erro\":true}"; }
        finally { try { mm.release(); } catch (Throwable t) { } }
      } });
    }

    /** A tradução do texto da tela guardada ao lado de um vídeo (JSON), ou vazio. */
    @JavascriptInterface public String telaDe(boolean daGaleria, int idx) {
      try {
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, idx));
        File l = f == null ? null : arquivoTela(f);
        if (l == null || !l.isFile() || l.length() > 2 * 1024 * 1024) return "";
        byte[] b = new byte[(int) l.length()];
        FileInputStream in = new FileInputStream(l);
        int n = 0;
        try { while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
        return new String(b, 0, n, "UTF-8");
      } catch (Throwable t) { return ""; }
    }

    /**
     * Lê o texto que aparece na imagem de um vídeo (dois quadros por segundo), traduz para português
     * e guarda o resultado ao lado do vídeo, para mostrar por cima quando ele tocar.
     */
    @JavascriptInterface public void traduzirVideo(final boolean daGaleria, final int p, final String idioma, final boolean soLegenda) {
      tarefaIa("traduziu", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        LeitorTexto lt = leitor();
        Tradutor tr = tradutor();
        if (lt == null || tr == null) return "{\"indisponivel\":true}";
        boolean fr = "fr".equals(idioma);
        File enpt = Pacotes.instalado(baseIa(), "traducao-en-pt"), fren = fr ? Pacotes.instalado(baseIa(), "traducao-fr-en") : null;
        if (enpt == null || (fr && fren == null)) return "{\"semPacote\":true}";
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        if (f == null) return "{\"erro\":true}";
        long t0 = System.currentTimeMillis();
        File tmp = null;
        android.media.MediaMetadataRetriever mm = new android.media.MediaMetadataRetriever();
        try {
          mm.setDataSource(f.getPath());
          double dur = Long.parseLong(mm.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)) / 1000.0;
          if (dur <= 0) return "{\"erro\":true}";
          // legenda de vídeo curto troca rápido (duas ou três palavras por vez): olha quatro quadros por segundo
          double passo = dur > 1200 ? 1.0 : dur > 240 ? 0.5 : 0.25;
          // quadro já reduzido (existe desde o Android 8.1; chamado pelo nome porque a montagem rápida de teste usa uma biblioteca mais antiga)
          java.lang.reflect.Method quadroMenor = android.media.MediaMetadataRetriever.class.getMethod("getScaledFrameAtTime", long.class, int.class, int.class, int.class);
          TextoTela.Agrupador ag = new TextoTela.Agrupador();
          long ultimo = 0;
          for (double t = 0; t < dur; t += passo) {
            if (iaParar) return "{\"cancelado\":true}";
            Bitmap b = null;
            try { b = (Bitmap) quadroMenor.invoke(mm, (long) (t * 1e6), android.media.MediaMetadataRetriever.OPTION_CLOSEST, 960, 960); } catch (Throwable e) { }
            if (b != null) {
              try { ag.quadro(t, passo, lt.trechos(b)); } finally { b.recycle(); }
            }
            long agora = System.currentTimeMillis();
            if (agora - ultimo >= 400) { ultimo = agora; progresso("le", t / dur * 0.7, ""); }
          }
          java.util.List<TextoTela.Fala> falas = ag.fim();
          int lidos = falas.size();
          if (soLegenda) falas = TextoTela.frases(TextoTela.sobreposto(falas));
          if (falas.isEmpty()) return lidos > 0 ? "{\"vazio\":true,\"soCenario\":true}" : "{\"vazio\":true}";
          if (falas.size() > 3000) falas = falas.subList(0, 3000);
          progresso("traduz", 0.7, "");
          tr.abrir(fr ? new File[] { fren, enpt } : new File[] { enpt });
          java.util.HashMap<String, String[]> feito = new java.util.HashMap<String, String[]>();
          JSONArray arr = new JSONArray();
          int n = 0;
          try {
            for (TextoTela.Fala x : falas) {
              if (iaParar) return "{\"cancelado\":true}";
              String o = TextoTela.paraTraduzir(x.o);
              String[] ps = feito.get(o);
              if (ps == null) { ps = tr.passos(o); feito.put(o, ps); }
              String t = ps[ps.length - 1];
              x.t = t;
              arr.put(new JSONObject().put("a", Math.round(x.a * 100) / 100.0).put("z", Math.round(x.z * 100) / 100.0).put("x", x.x).put("y", x.y).put("w", x.w).put("h", x.h).put("o", x.o).put("t", t).put("f", x.faixa).put("e", fr && ps.length > 1 ? ps[0] : ""));
              n++;
              long agora = System.currentTimeMillis();
              if (agora - ultimo >= 400) { ultimo = agora; progresso("traduz", 0.7 + 0.3 * n / falas.size(), t); }
            }
          } finally { tr.fechar(); }
          File fim = arquivoTela(f);
          tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
          FileOutputStream os = new FileOutputStream(tmp);
          try { os.write(new JSONObject().put("v", 1).put("de", fr ? "fr" : "en").put("soLegenda", soLegenda).put("falas", arr).toString().getBytes("UTF-8")); os.getFD().sync(); } finally { os.close(); }
          // refazer a tradução do mesmo vídeo troca o arquivo de tradução anterior (ele é feito pelo app; o vídeo não é tocado)
          if (fim.exists() && !fim.delete()) { tmp.delete(); return "{\"erro\":true}"; }
          if (!tmp.renameTo(fim)) { tmp.delete(); return "{\"erro\":true}"; }
          if (!daGaleria) listaAtual = null;
          StringBuilder amostra = new StringBuilder();
          for (int i = 0; i < Math.min(4, falas.size()); i++) amostra.append(falas.get(i).o.replace('\n', ' ')).append("\n→ ").append(falas.get(i).t).append("\n\n");
          return new JSONObject().put("falas", falas.size()).put("lidos", lidos).put("seg", (System.currentTimeMillis() - t0) / 1000).put("dur", dur).put("amostra", amostra.toString().trim()).put("galeria", daGaleria).toString();
        } catch (Throwable e) { if (tmp != null) tmp.delete(); return new JSONObject().put("erro", true).put("motivo", String.valueOf(e)).toString(); }
        finally { try { mm.release(); } catch (Throwable e) { } }
      } });
    }

    /** Apaga de vez a tradução da tela ("tela"), só a legenda em português ("pt") ou a legenda com a tradução dela ("leg"). O vídeo não é tocado. */
    @JavascriptInterface public boolean apagarLegenda(int idx, String oque) {
      try {
        File f = Converter.origem(raiz(), caminhoPara(true, idx));
        if (f == null) return false;
        boolean fez = false;
        if ("tela".equals(oque)) return arquivoTela(f).isFile() && arquivoTela(f).delete();
        if (!"pt".equals(oque) && !"leg".equals(oque)) return false;
        File pt = Srt.traduzida(f);
        if (pt != null && pt.isFile()) fez = pt.delete();
        // pode haver mais de uma tentativa guardada ("nome (2).srt"): se sobrasse uma, a legenda antiga voltava
        if ("leg".equals(oque)) for (int k = 0; k < 50; k++) { File l = Srt.aoLado(f); if (l == null) break; if (!l.delete()) return false; fez = true; }
        return fez;
      } catch (Throwable t) { return false; }
    }

    /** A legenda já traduzida para português ("nome.pt.srt"), ou vazio. */
    @JavascriptInterface public String legendaPtDe(boolean daGaleria, int idx) {
      try {
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, idx));
        File l = f == null ? null : Srt.traduzida(f);
        return l != null && l.isFile() ? lerArquivo(l, 400 * 1024) : "";
      } catch (Throwable t) { return ""; }
    }

    /** Traduz para português a legenda da fala (.srt) de um vídeo ou áudio e grava "nome.pt.srt" ao lado. A legenda original fica como está. */
    @JavascriptInterface public void traduzirLegenda(final boolean daGaleria, final int p, final String idioma) {
      tarefaIa("traduziuLeg", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Tradutor tr = tradutor();
        if (tr == null) return "{\"indisponivel\":true}";
        boolean fr = "fr".equals(idioma);
        File enpt = Pacotes.instalado(baseIa(), "traducao-en-pt"), fren = fr ? Pacotes.instalado(baseIa(), "traducao-fr-en") : null;
        if (enpt == null || (fr && fren == null)) return "{\"semPacote\":true}";
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        File leg = f == null ? null : Srt.aoLado(f);
        if (leg == null) return "{\"semLegenda\":true}";
        java.util.List<Srt.Fala> falas = Srt.ler(lerArquivo(leg, 2 * 1024 * 1024));
        if (falas.isEmpty()) return "{\"vazio\":true}";
        long t0 = System.currentTimeMillis();
        File tmp = null;
        try {
          tr.abrir(fr ? new File[] { fren, enpt } : new File[] { enpt });
          Srt sai = new Srt();
          StringBuilder amostra = new StringBuilder();
          int n = 0;
          long ultimo = 0;
          try {
            for (Srt.Fala x : falas) {
              if (iaParar) return "{\"cancelado\":true}";
              String t = tr.traduzir(TextoTela.paraTraduzir(x.texto));
              sai.juntar(x.a, x.z, t);
              if (n < 4) amostra.append(x.texto.replace('\n', ' ')).append("\n→ ").append(t).append("\n\n");
              n++;
              long agora = System.currentTimeMillis();
              if (agora - ultimo >= 400) { ultimo = agora; progresso("traduz", (double) n / falas.size(), t); }
            }
          } finally { tr.fechar(); }
          File fim = Srt.traduzida(f);
          tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
          FileOutputStream o = new FileOutputStream(tmp);
          try { o.write(sai.toString().getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
          // refazer troca a tradução anterior (arquivo feito pelo app); a legenda original e o vídeo não são tocados
          if (fim.exists() && !fim.delete()) { tmp.delete(); return "{\"erro\":true}"; }
          if (!tmp.renameTo(fim)) { tmp.delete(); return "{\"erro\":true}"; }
          if (!daGaleria) listaAtual = null;
          return new JSONObject().put("falas", sai.falas()).put("seg", (System.currentTimeMillis() - t0) / 1000).put("saida", fim.getName()).put("amostra", amostra.toString().trim()).put("galeria", daGaleria).toString();
        } catch (Throwable e) { if (tmp != null) tmp.delete(); return new JSONObject().put("erro", true).put("motivo", String.valueOf(e)).toString(); }
      } });
    }

    /** A legenda (.srt) mais nova que estiver ao lado de um vídeo ou áudio, para mostrar por cima dele. Vazio se não houver. */
    @JavascriptInterface public String legendaDe(boolean daGaleria, int idx) {
      try {
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, idx));
        File l = f == null ? null : Srt.aoLado(f);
        if (l == null) return "";
        byte[] b = new byte[(int) Math.min(l.length(), 400 * 1024)];
        FileInputStream in = new FileInputStream(l);
        int n = 0;
        try { while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
        return new String(b, 0, n, "UTF-8");
      } catch (Throwable t) { return ""; }
    }

    /** Ouve um vídeo ou áudio da última lista e grava a legenda .srt ao lado dele. */
    @JavascriptInterface public void legendar(final boolean daGaleria, final int p, final String idioma, final String pacote) {
      tarefaIa("legendou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Legendador lg = legendador();
        if (lg == null) return "{\"indisponivel\":true}";
        File mod = Pacotes.instalado(baseIa(), pacote);
        if (mod == null) return "{\"semPacote\":true}";
        File f = Converter.origem(raiz(), caminhoPara(daGaleria, p));
        if (f == null) return "{\"erro\":true}";
        String id = "en".equals(idioma) || "fr".equals(idioma) || "pt".equals(idioma) ? idioma : "";
        long t0 = System.currentTimeMillis();
        Audio16k som;
        try { som = new Audio16k(f); } catch (Throwable t) { return "{\"semSom\":true}"; }
        File tmp = null;
        try {
          final long[] ultimo = { 0 };
          Srt s = lg.legendar(mod, id, som, new Legendador.Aviso() { public boolean andou(float parte, int falas, String ultima) {
            long agora = System.currentTimeMillis();
            if (agora - ultimo[0] >= 400) {
              ultimo[0] = agora;
              try { caixa.put("iaProg", new JSONObject().put("tipo", "legenda").put("parte", parte).put("falas", falas).put("ultima", ultima).toString()); avisar("iaProg"); } catch (Throwable t) { }
            }
            return !iaParar;
          } });
          if (s == null) return "{\"cancelado\":true}";
          if (s.falas() == 0) return "{\"vazio\":true}";
          File fim = Arquivos.livre(f.getParentFile(), Converter.semExt(f.getName()), ".srt");
          if (fim == null) return "{\"erro\":true}";
          tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
          FileOutputStream o = new FileOutputStream(tmp);
          try { o.write(s.toString().getBytes("UTF-8")); o.getFD().sync(); } finally { o.close(); }
          if (!tmp.renameTo(fim)) { tmp.delete(); return "{\"erro\":true}"; }
          if (!daGaleria) listaAtual = null;
          String txt = s.toString();
          return new JSONObject().put("texto", txt.length() > 200000 ? txt.substring(0, 200000) : txt).put("saida", fim.getName()).put("falas", s.falas()).put("seg", (System.currentTimeMillis() - t0) / 1000).put("dur", som.segundos()).put("galeria", daGaleria).toString();
        } catch (Throwable t) { if (tmp != null) tmp.delete(); return new JSONObject().put("erro", true).put("motivo", String.valueOf(t)).toString(); }
        finally { som.fechar(); }
      } });
    }

    /** Toque de resposta (vibração curta do próprio sistema; não pede permissão). tipo 1 = segurar. */
    @JavascriptInterface public void vibrar(final int tipo) {
      runOnUiThread(new Runnable() { public void run() {
        try { 
          // 0: toque comum, o mais fraco que o Android oferece; 1: segurar; 2: ação importante (apagar, mover para a lixeira)
          int q = tipo == 1 ? 0 /* LONG_PRESS */ : tipo == 2 ? 1 /* VIRTUAL_KEY */ : android.os.Build.VERSION.SDK_INT >= 34 ? 27 /* SEGMENT_FREQUENT_TICK */ : 9 /* TEXT_HANDLE_MOVE */;
          web.performHapticFeedback(q); } catch (Throwable t) { }
      } });
    }

    /** Abre no leitor a cópia que acabou de ser gravada. */
    @JavascriptInterface public String pdfAbrirSalvo() {
      try {
        File f = gravaFim;
        return f == null || !f.isFile() ? "{\"erro\":true}" : abrirPdf(f, false);
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    @JavascriptInterface public String pdfInfo() {
      try {
        File f = pdfAtual;
        if (f == null) return "{}";
        JSONObject o = new JSONObject().put("tam", f.length()).put("cofre", pdfDoCofre);
        if (!pdfDoCofre) {
          String r = raiz().getPath(), p = f.getParentFile().getPath();
          o.put("mod", f.lastModified()).put("local", p.startsWith(r) ? p.substring(r.length()).replaceFirst("^/", "") : "");
        }
        return o.toString();
      } catch (Throwable t) { return "{}"; }
    }

    // Gravar uma cópia do PDF com as mudanças: a tela manda os pedaços, que vão para um arquivo provisório
    // na mesma pasta; só no fim ele ganha um nome livre. O original nunca é tocado e nada é sobrescrito.
    @JavascriptInterface public boolean pdfSalvarIni() {
      synchronized (travaPdf) {
        soltarGravacao(false);
        try {
          File f = pdfAtual;
          if (f == null || pdfDoCofre || !f.isFile()) return false;
          gravaDe = f;
          gravaTmp = new File(f.getParentFile(), ".organizador-" + System.currentTimeMillis() + ".parte");
          gravaSaida = new FileOutputStream(gravaTmp);
          gravaTotal = 0;
          return true;
        } catch (Throwable t) { soltarGravacao(false); return false; }
      }
    }

    @JavascriptInterface public boolean pdfSalvarParte(String b64) {
      synchronized (travaPdf) {
        try {
          if (gravaSaida == null || b64 == null) return false;
          byte[] b = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
          if (gravaTotal == 0 && (b.length < 5 || b[0] != '%' || b[1] != 'P' || b[2] != 'D' || b[3] != 'F')) return false;
          gravaTotal += b.length;
          if (gravaTotal > 600L * 1024 * 1024) return false;
          gravaSaida.write(b);
          return true;
        } catch (Throwable t) { return false; }
      }
    }

    /**
     * PDF grande demais para a tela regravar: o app regrava direto no disco, em segundo plano, e avisa com "salvouPdfG".
     * Mesmas regras: provisório na mesma pasta, o original não é tocado, nada é sobrescrito.
     */
    @JavascriptInterface public boolean pdfSalvarGrande(String ordemJson, String giraJson, final int n, final boolean substituir) {
      final int[] ordem, giro;
      final File de, tmp;
      try {
        org.json.JSONArray a = new org.json.JSONArray(ordemJson);
        JSONObject g = new JSONObject(giraJson == null || giraJson.isEmpty() ? "{}" : giraJson);
        if (n < 1 || n > 100000 || a.length() < 1 || a.length() > n) return false;
        ordem = new int[a.length()]; giro = new int[n];
        for (int i = 0; i < ordem.length; i++) ordem[i] = a.getInt(i);
        for (java.util.Iterator<String> it = g.keys(); it.hasNext();) { String k = it.next(); int i = Integer.parseInt(k); if (i >= 0 && i < n) giro[i] = g.getInt(k); }
      } catch (Throwable t) { return false; }
      final EditorPdf ed = editorPdf();
      if (ed == null) return false;
      synchronized (travaPdf) {
        if (gravandoGrande) return false;
        soltarGravacao(false);
        de = pdfAtual;
        if (de == null || pdfDoCofre || !de.isFile()) return false;
        tmp = new File(de.getParentFile(), ".organizador-" + System.currentTimeMillis() + ".parte");
        gravandoGrande = true;
      }
      new Thread(new Runnable() { public void run() {
        String r;
        File rasc = new File(getCacheDir(), "pdf");
        telaAcesa(true);
        try {
          rasc.mkdirs(); limparPasta(rasc);
          // precisa caber o rascunho e a cópia nova, com folga
          if (de.getParentFile().getUsableSpace() < de.length() * 2 + 200L * 1024 * 1024) throw new Exception("espaco");
          ed.salvar(de, tmp, n, ordem, giro, rasc);
          if (tmp.length() < 20) throw new Exception("vazio");
          synchronized (travaPdf) { gravaDe = de; gravaTmp = tmp; r = darNome(substituir, "editado"); }
        } catch (Throwable t) {
          tmp.delete();
          synchronized (travaPdf) { gravaTmp = null; gravaDe = null; }
          String m = String.valueOf(t.getMessage());
          String qual = "senha".equals(m) || "paginas".equals(m) || "espaco".equals(m) ? m : t instanceof OutOfMemoryError ? "memoria" : "erro";
          r = "{\"erro\":\"" + qual + "\"}";
        } finally { limparPasta(rasc); gravandoGrande = false; telaAcesa(false); }
        caixa.put("salvouPdfG", r); avisar("salvouPdfG");
      } }).start();
      return true;
    }

    /**
     * Cópia mais leve do PDF aberto: as fotos são regravadas com compressão melhor, do mesmo tamanho em pontos.
     * Em segundo plano; avisa o andamento com "levePdf" e o fim com "levouPdf". O original não é tocado.
     */
    @JavascriptInterface public boolean pdfAliviar() {
      final EditorPdf ed = editorPdf();
      if (ed == null) return false;
      final File de, tmp;
      synchronized (travaPdf) {
        if (gravandoGrande) return false;
        soltarGravacao(false);
        de = pdfAtual;
        if (de == null || pdfDoCofre || !de.isFile()) return false;
        tmp = new File(de.getParentFile(), ".organizador-" + System.currentTimeMillis() + ".parte");
        gravandoGrande = true; leveParar = false;
      }
      new Thread(new Runnable() { public void run() {
        String r;
        File rasc = new File(getCacheDir(), "pdf");
        final long antes = de.length();
        telaAcesa(true);
        try {
          rasc.mkdirs(); limparPasta(rasc);
          if (de.getParentFile().getUsableSpace() < antes * 2 + 200L * 1024 * 1024) throw new Exception("espaco");
          final long[] ult = {0};
          long[] q = ed.aliviar(de, tmp, rasc, new EditorPdf.Foto() { public byte[] refazer(byte[] jpeg, int larg, int alt) { return fotoLeve(jpeg, larg, alt); } },
            new EditorPdf.Passo() { public boolean pagina(int feita, int total) {
              long agora = System.currentTimeMillis();
              if (agora - ult[0] > 400 || feita == total) { ult[0] = agora; caixa.put("levePdf", "{\"feita\":" + feita + ",\"total\":" + total + "}"); avisar("levePdf"); }
              return !leveParar;
            } });
          if (tmp.length() < 20) throw new Exception("vazio");
          if (tmp.length() > antes * 0.9) throw new Exception("pouco");
          synchronized (travaPdf) { gravaDe = de; gravaTmp = tmp; r = darNome(false, "leve"); }
          r = new JSONObject(r).put("antes", antes).put("fotos", q[0]).toString();
        } catch (Throwable t) {
          tmp.delete();
          synchronized (travaPdf) { gravaTmp = null; gravaDe = null; }
          String m = String.valueOf(t.getMessage());
          String qual = "senha".equals(m) || "nada".equals(m) || "pouco".equals(m) || "espaco".equals(m) || "cancelado".equals(m) ? m : t instanceof OutOfMemoryError ? "memoria" : "erro";
          r = "{\"erro\":\"" + qual + "\"}";
        } finally { limparPasta(rasc); gravandoGrande = false; telaAcesa(false); }
        caixa.put("levouPdf", r); avisar("levouPdf");
      } }).start();
      return true;
    }
    @JavascriptInterface public void pdfAliviarParar() { leveParar = true; }

    /** Miniatura já guardada da página "o" do PDF aberto (com o giro "rot"), ou vazio. */
    @JavascriptInterface public String pdfMiniLer(int o, int rot) {
      try {
        File f = pdfAtual;
        if (f == null || pdfDoCofre || o < 0 || o > 100000 || rot < 0 || rot > 270) return "";
        File m = new File(pastaMinis(f), o + "_" + rot + ".jpg");
        if (!m.isFile() || m.length() > 300 * 1024) return "";
        byte[] b = new byte[(int) m.length()];
        java.io.FileInputStream in = new java.io.FileInputStream(m);
        try { int p = 0, n; while (p < b.length && (n = in.read(b, p, b.length - p)) > 0) p += n; } finally { in.close(); }
        return "data:image/jpeg;base64," + android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP);
      } catch (Throwable t) { return ""; }
    }
    @JavascriptInterface public void pdfMiniGuardar(int o, int rot, String url) {
      try {
        File f = pdfAtual;
        String ini = "data:image/jpeg;base64,";
        if (f == null || pdfDoCofre || url == null || !url.startsWith(ini) || url.length() > 400 * 1024 || o < 0 || o > 100000 || rot < 0 || rot > 270) return;
        byte[] b = android.util.Base64.decode(url.substring(ini.length()), android.util.Base64.DEFAULT);
        if (b.length < 4 || (b[0] & 255) != 0xFF || (b[1] & 255) != 0xD8) return;
        File d = pastaMinis(f);
        boolean nova = !d.isDirectory();
        d.mkdirs();
        java.io.FileOutputStream s = new java.io.FileOutputStream(new File(d, o + "_" + rot + ".jpg"));
        try { s.write(b); } finally { s.close(); }
        d.setLastModified(System.currentTimeMillis());
        if (nova) podarMinis(d);
      } catch (Throwable t) { }
    }

    /** Quantas páginas tem cada PDF marcado na pasta aberta (para a lista de juntar). */
    @JavascriptInterface public String pdfContar(String posicoes) {
      try {
        org.json.JSONArray a = new org.json.JSONArray(posicoes), r = new org.json.JSONArray();
        for (int i = 0; i < a.length() && i < 50; i++) { File f = arquivoDe(a.getInt(i)); r.put(f == null ? -1 : contarPaginas(f)); }
        return r.toString();
      } catch (Throwable t) { return "[]"; }
    }

    /**
     * Junta os PDFs marcados, na ordem recebida, num arquivo novo na mesma pasta ("nome do primeiro (junto).pdf").
     * Cada PDF entra inteiro, um atrás do outro. Os originais não são tocados. Avisa o fim com "juntouPdf".
     */
    @JavascriptInterface public boolean juntarPdfs(String posicoes) { return juntarOsPdfs(posicoes, false); }
    /** O mesmo, com PDFs marcados na Galeria (posições da última leitura da galeria). */
    @JavascriptInterface public boolean galJuntarPdfs(String posicoes) { return juntarOsPdfs(posicoes, true); }
    @JavascriptInterface public String galPdfContar(String posicoes) {
      try {
        org.json.JSONArray a = new org.json.JSONArray(posicoes), r = new org.json.JSONArray();
        for (int i = 0; i < a.length() && i < 50; i++) { File f = arquivoGal(a.getInt(i)); r.put(f == null ? -1 : contarPaginas(f)); }
        return r.toString();
      } catch (Throwable t) { return "[]"; }
    }
    private File arquivoGal(int idx) throws Exception {
      Galeria.Item it = item(idx);
      File f = it == null ? null : new File(raiz(), it.caminho);
      return f != null && f.isFile() && f.getCanonicalPath().equals(f.getAbsolutePath()) ? f : null;
    }

    /**
     * Procura, da pasta "rel" para dentro, os arquivos com a extensão pedida. Pastas ocultas e as de outros apps ficam de fora.
     * Resposta em "busca": {ext, rel, itens:[[caminho, tamanho, data]...], cortou}.
     */
    @JavascriptInterface public void buscarExt(final String rel, final String ext) {
      tarefa("busca", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        String e = ext == null ? "" : ext.trim().toLowerCase(java.util.Locale.ROOT);
        File r = raiz(), d = Arquivos.pasta(r, rel);
        if (d == null || !e.matches("[a-z0-9]{1,10}")) return "{\"erro\":true}";
        String fimNome = "." + e;
        org.json.JSONArray l = new org.json.JSONArray();
        java.util.ArrayDeque<File> pilha = new java.util.ArrayDeque<File>();
        pilha.push(d);
        boolean cortou = false;
        int vistas = 0;
        while (!pilha.isEmpty() && !cortou) {
          File p = pilha.pop();
          File[] fs = p.listFiles();
          if (fs == null || ++vistas > 200000) continue;
          for (File f : fs) {
            String n = f.getName();
            if (n.startsWith(".") || (p.equals(r) && n.equals("Android"))) continue;
            if (f.isDirectory()) { if (f.getCanonicalPath().equals(f.getAbsolutePath())) pilha.push(f); }
            else if (n.length() > fimNome.length() && n.toLowerCase(java.util.Locale.ROOT).endsWith(fimNome)) {
              if (l.length() >= 3000) { cortou = true; break; }
              l.put(new org.json.JSONArray().put(Arquivos.rel(r, f)).put(f.length()).put(f.lastModified()));
            }
          }
        }
        return new JSONObject().put("ext", e).put("rel", rel).put("itens", l).put("cortou", cortou).toString();
      } });
    }

    private boolean juntarOsPdfs(String posicoes, boolean daGaleria) {
      final EditorPdf ed = editorPdf();
      if (ed == null) return false;
      final File[] de;
      final File tmp;
      try {
        org.json.JSONArray a = new org.json.JSONArray(posicoes);
        if (a.length() < 2 || a.length() > 50) return false;
        de = new File[a.length()];
        java.util.HashSet<Integer> visto = new java.util.HashSet<Integer>();
        for (int i = 0; i < de.length; i++) {
          int idx = a.getInt(i);
          if (!visto.add(idx)) return false;
          de[i] = daGaleria ? arquivoGal(idx) : arquivoDe(idx);
          if (de[i] == null || !de[i].getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) return false;
        }
      } catch (Throwable t) { return false; }
      synchronized (travaPdf) {
        if (gravandoGrande) return false;
        tmp = new File(de[0].getParentFile(), ".organizador-" + System.currentTimeMillis() + ".parte");
        gravandoGrande = true;
      }
      new Thread(new Runnable() { public void run() {
        String r;
        File rasc = new File(getCacheDir(), "pdf");
        telaAcesa(true);
        try {
          rasc.mkdirs(); limparPasta(rasc);
          long soma = 0; int pags = 0; boolean sei = true;
          for (File f : de) { soma += f.length(); int n = contarPaginas(f); if (n < 0) sei = false; else pags += n; }
          if (de[0].getParentFile().getUsableSpace() < soma * 2 + 200L * 1024 * 1024) throw new Exception("espaco");
          ed.juntar(de, tmp, rasc);
          if (tmp.length() < 20) throw new Exception("vazio");
          int saiu = contarPaginas(tmp);
          if (sei && saiu >= 0 && saiu != pags) throw new Exception("paginas");
          File fim = Arquivos.copiaLivre(de[0], "junto");
          if (fim == null || fim.exists() || !tmp.renameTo(fim)) throw new Exception("nome");
          ultimoMapa = null; ultimosDups = null; ultimo = null; ultimaGaleria = null;
          r = new JSONObject().put("nome", fim.getName()).put("tam", fim.length()).put("paginas", saiu).put("quantos", de.length).toString();
        } catch (Throwable t) {
          tmp.delete();
          String m = String.valueOf(t.getMessage());
          String qual = "senha".equals(m) || "paginas".equals(m) || "espaco".equals(m) ? m : t instanceof OutOfMemoryError ? "memoria" : "erro";
          r = "{\"erro\":\"" + qual + "\"}";
        } finally { limparPasta(rasc); gravandoGrande = false; telaAcesa(false); }
        caixa.put("juntouPdf", r); avisar("juntouPdf");
      } }).start();
      return true;
    }

    /** Termina a gravação. Sem substituir: vira "nome (editado).pdf". Substituindo: o original vai antes para a lixeira do app (dá para restaurar) e o novo fica com o nome dele. */
    @JavascriptInterface public String pdfSalvarFim(boolean ok, boolean substituir) {
      synchronized (travaPdf) {
        try {
          if (!ok || gravaSaida == null || gravaTotal < 20) { soltarGravacao(false); return "{\"erro\":true}"; }
          gravaSaida.getFD().sync();
          gravaSaida.close(); gravaSaida = null;
          return darNome(substituir, "editado");
        } catch (Throwable t) { soltarGravacao(false); return "{\"erro\":true}"; }
      }
    }

    @JavascriptInterface public void pdfPagina(final int id, final int n) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "pdf" + id;
        try { caixa.put(chave, new JSONObject().put("n", n).put("url", paginaPdf(n)).toString()); }
        catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        avisar(chave);
      } });
    }

    @JavascriptInterface public void arqLixo(final String posicoes) {
      tarefa("arqMoveu", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes);
        File r = raiz();
        int n = 0, falhou = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; i < idx.length(); i++) {
          int p = idx.getInt(i);
          String c = caminhoDe(p);
          if (c == null) { falhou++; continue; }
          if (ehPasta(p)) { List<String> mv = Arquivos.pastaParaLixeira(r, c); n += mv.size(); mudou.addAll(mv); if (new File(r, c).exists()) falhou++; }
          else if (Lixeira.mover(r, c)) { n++; mudou.add(c); } else falhou++;
        }
        reler(r, mudou);
        esquecer(); listaAtual = null;
        return new JSONObject().put("n", n).put("falhou", falhou).toString();
      } });
    }

    @JavascriptInterface public void arqResumo(final int idx) {
      tarefa("resumo", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        String c = caminhoDe(idx);
        File d = c == null ? null : Arquivos.pasta(raiz(), c);
        if (d == null) return "{\"erro\":true}";
        long[] s = Arquivos.resumo(d);
        return new JSONObject().put("nome", d.getName()).put("arq", s[0]).put("pastas", s[1]).put("bytes", s[2]).put("mod", d.lastModified()).put("c", c).toString();
      } });
    }

    // ---------- zip, rar e 7z ----------
    private boolean ehPacote(String n) { return " zip rar 7z ".contains(" " + Galeria.ext(n) + " "); }
    private File pacoteDe(int idx) { try { String c = ehPasta(idx) ? null : caminhoDe(idx); return c == null || !ehPacote(c) ? null : Converter.origem(raiz(), c); } catch (Throwable t) { return null; } }
    private Caixa caixaLibs() { try { return (Caixa) Class.forName("com.mivoo.organizador.CaixaLibs").newInstance(); } catch (Throwable t) { return null; } }
    private Caixa.Passo passoCx(final String id) {
      return new Caixa.Passo() { long ult; public boolean anda(double p) {
        long ag = System.currentTimeMillis();
        if (ag - ult >= 200) { ult = ag; try { caixa.put("cxProg", new JSONObject().put("id", id).put("p", p).toString()); avisar("cxProg"); } catch (Throwable t) { } }
        return !cxParar;
      } };
    }
    private String erroCx(Throwable t) {
      String m = String.valueOf(t.getMessage());
      try { return new JSONObject().put("erro", m.equals("senha") || m.equals("espaco") || m.equals("cancelado") || m.equals("nada") || m.equals("nome") || m.equals("cifrado") ? m : "quebrado").toString(); } catch (Throwable u) { return "{\"erro\":true}"; }
    }
    private void tarefaCx(final String chave, final java.util.concurrent.Callable<String> c) {
      filaCx.execute(new Runnable() { public void run() {
        cxParar = false; telaAcesa(true);
        try { caixa.put(chave, c.call()); } catch (Throwable t) { caixa.put(chave, erroCx(t)); } finally { telaAcesa(iaOcupada); }
        avisar(chave);
      } });
    }
    @JavascriptInterface public void cxCancelar() { cxParar = true; }

    /** O que há dentro do pacote. Se ele chegou pela metade, passa por tudo para dizer o que dá para recuperar. */
    @JavascriptInterface public void cxVer(final int idx, final String senha) {
      final File f = pacoteDe(idx);
      tarefaCx("cxVer", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Caixa c = caixaLibs();
        if (f == null || c == null) throw new Exception("quebrado");
        String s = senha == null || senha.length() == 0 ? null : senha;
        JSONObject o = new JSONObject().put("i", idx).put("tipo", Resgate.tipo(f));
        boolean cortado = Resgate.incompleto(f);
        List<Caixa.Item> l = null;
        if (!cortado) try { l = c.listar(f, s); } catch (Exception e) { if (!"quebrado".equals(e.getMessage())) throw e; cortado = true; }
        JSONArray a = new JSONArray(); long total = 0; int inteiros = 0, pedacos = 0, qtd = 0;
        if (l != null) for (Caixa.Item x : l) { qtd++; total += Math.max(0, x.tam); if (a.length() < 300) a.put(new JSONArray().put(x.nome).put(x.tam).put(1)); }
        else for (Desempacota.Achado x : Desempacota.conferir(c, f, s, passoCx("ver"))) { qtd++; total += x.tam; if (x.inteiro) inteiros++; else pedacos++; if (a.length() < 300 || !x.inteiro) a.put(new JSONArray().put(x.nome).put(x.tam).put(x.inteiro ? 1 : 0)); }
        return o.put("cortado", cortado).put("itens", a).put("qtd", qtd).put("total", total).put("inteiros", inteiros).put("pedacos", pedacos).toString();
      } });
    }

    @JavascriptInterface public void cxExtrair(final int idx, final String senha, final boolean pedacos) {
      final File f = pacoteDe(idx);
      tarefaCx("cxFim", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Caixa c = caixaLibs();
        if (f == null || c == null) throw new Exception("quebrado");
        Desempacota.Fim x = Desempacota.extrair(c, f, senha == null || senha.length() == 0 ? null : senha, pedacos, passoCx("extrair"));
        esquecer(); listaAtual = null;
        avisarNovos(x.pasta);
        return new JSONObject().put("pasta", Arquivos.rel(raiz(), x.pasta)).put("inteiros", x.inteiros).put("pedacos", x.pedacos).put("ruins", x.ruins).toString();
      } });
    }
    private void avisarNovos(File f) {
      List<File> l = new ArrayList<File>();
      if (f.isDirectory()) juntarArquivos(f, l, 0); else l.add(f);
      String[] p = new String[l.size()]; for (int i = 0; i < p.length; i++) p[i] = l.get(i).getPath();
      if (p.length > 0) try { MediaScannerConnection.scanFile(getApplicationContext(), p, null, null); } catch (Throwable t) { }
    }

    /** Junta os itens num zip ou 7z novo. Da galeria vai para Download; de Arquivos fica na pasta aberta. Os originais não mudam. */
    @JavascriptInterface public void cxCriar(final boolean daGaleria, final String posicoes, final String nome, final String formato, final int nivel, final String senha) {
      final List<File> l = new ArrayList<File>();
      File dir = null, r0 = null;
      try {
        final File r = r0 = raiz();
        JSONArray a = new JSONArray(posicoes);
        for (int i = 0; i < a.length(); i++) {
          int p = a.getInt(i);
          if (!daGaleria && ehPasta(p)) { File d = Arquivos.pasta(r, caminhoDe(p)); if (d != null) l.add(d); }
          else { File f = Converter.origem(r, caminhoPara(daGaleria, p)); if (f != null) l.add(f); }
        }
        dir = daGaleria ? new File(r, "Download") : Arquivos.pasta(r, pastaAtual);
      } catch (Throwable t) { }
      final File destino = dir, r = r0;
      tarefaCx("cxFez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Caixa c = caixaLibs();
        if (c == null || destino == null || l.isEmpty()) throw new Exception("nada");
        if (!destino.isDirectory() && !destino.mkdirs()) throw new Exception("nada");
        String n = nome == null ? "" : nome.trim(), fo = "7z".equals(formato) ? "7z" : "zip";
        if (!Galeria.nomeValido(n)) throw new Exception("nome");
        long soma = 0; for (File f : l) soma += f.isDirectory() ? Arquivos.resumo(f)[2] : f.length();
        if (soma + (50L << 20) > destino.getUsableSpace()) throw new Exception("espaco");
        File tmp = new File(destino, ".organizador-" + System.nanoTime() + ".parte"), fim;
        boolean deu = false;
        try {
          c.compactar(l, tmp, fo, nivel, senha == null || senha.length() == 0 ? null : senha, passoCx("criar"));
          fim = Arquivos.livre(destino, n, "." + fo);
          if (fim == null || !tmp.renameTo(fim)) throw new Exception("nome");
          deu = true;
        } finally { if (!deu) tmp.delete(); }
        esquecer(); listaAtual = null; avisarNovos(fim); cxFeito = fim;
        return new JSONObject().put("nome", fim.getName()).put("pasta", Arquivos.rel(r, destino)).put("tam", fim.length()).put("antes", soma).toString();
      } });
    }
    /** Compartilha o pacote que acabou de ser criado. */
    @JavascriptInterface public boolean cxEnviar() { File f = cxFeito; return f != null && f.isFile() && enviar(f); }

    /** Tira localização (1), aparelho (2) e data (4) de uma foto ou vídeo: numa cópia nova ou no próprio arquivo. */
    @JavascriptInterface public void limparDados(final int idx, final int oque, final boolean copia) {
      tarefa("limpou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        Galeria.Item it = item(idx);
        File f = it == null ? null : Converter.origem(raiz(), it.caminho);
        if (f == null || oque < 1 || oque > 7 || !Metadados.podeLimpar(f.getName())) return "{\"erro\":true}";
        if (f.length() + (50L << 20) > f.getParentFile().getUsableSpace()) return "{\"erro\":\"espaco\"}";
        File tmp = new File(f.getParentFile(), ".organizador-" + System.nanoTime() + ".parte");
        boolean deu = false;
        try {
          Metadados.copiaLimpa(f, tmp, oque);
          // só troca de nome depois de conferir que a foto ou o vídeo continua abrindo
          if (it.video) { MediaMetadataRetriever r = new MediaMetadataRetriever(); try { r.setDataSource(tmp.getPath()); if (r.extractMetadata(9) == null) return "{\"erro\":true}"; } finally { r.release(); } }
          else { BitmapFactory.Options b = new BitmapFactory.Options(); b.inJustDecodeBounds = true; BitmapFactory.decodeFile(tmp.getPath(), b); if (b.outWidth <= 0) return "{\"erro\":true}"; }
          if ((oque & 4) == 0 || !copia) tmp.setLastModified(f.lastModified());
          File fim = copia ? Arquivos.copiaLivre(f, "limpo") : f;
          if (fim == null || tmp.length() != f.length() || !tmp.renameTo(fim)) return "{\"erro\":true}";
          deu = true;
          avisarNovos(fim);
          return new JSONObject().put("nome", fim.getName()).put("copia", copia).put("i", idx).toString();
        } finally { if (!deu) tmp.delete(); }
      } });
    }

    /** Abre a localização gravada na foto ou no vídeo no app de mapas do celular. */
    @JavascriptInterface public boolean abrirMapa(int idx) {
      try {
        Galeria.Item it = item(idx);
        double[] c = it == null ? null : coords(new File(raiz(), it.caminho), it.video);
        if (c == null) return false;
        String p = c[0] + "," + c[1];
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + p + "?q=" + p)));
        return true;
      } catch (Throwable t) { return false; }
    }

    /** Renomeia a pasta onde está o item indicado (recebe a posição de um item, nunca um caminho). */
    @JavascriptInterface public String renomearAlbum(int idxDeUmItem, String novo) {
      try {
        Galeria.Item it = item(idxDeUmItem);
        int b = it == null ? -1 : it.caminho.lastIndexOf('/');
        if (b <= 0) return "{\"erro\":true}";
        String de = it.caminho.substring(0, b);
        File r = raiz();
        String para = Galeria.renomearPasta(r, de, novo);
        if (para == null) return "{\"erro\":true}";
        List<String> mudou = new ArrayList<String>();
        List<Galeria.Item> l = ultimaGaleria;
        if (l != null) for (Galeria.Item x : l) if (x != null && x.caminho.startsWith(de + "/")) { mudou.add(x.caminho); x.caminho = para + x.caminho.substring(de.length()); mudou.add(x.caminho); }
        reler(r, mudou);
        ultimoMapa = null; ultimosDups = null; ultimo = null;
        return new JSONObject().put("de", de).put("para", para).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    @JavascriptInterface public String renomear(int idx, String novo) {
      try {
        Galeria.Item it = item(idx);
        File r = raiz();
        String v = it == null ? null : Galeria.renomear(r, it.caminho, novo);
        if (v == null) return "{\"erro\":true}";
        List<String> mudou = new ArrayList<String>();
        mudou.add(it.caminho); mudou.add(v);
        it.caminho = v;
        reler(r, mudou);
        return new JSONObject().put("c", v).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }

    /**
     * Itens da galeria vão para outra pasta (álbum): recebe posições, nunca caminhos de origem.
     * Com "novo", cria antes a pasta DCIM/novo. Não sobrescreve: nome repetido no destino fica onde está.
     */
    @JavascriptInterface public void galMover(final String posicoes, final String destino, final String novo) {
      tarefa("galMoveu", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes), ok = new JSONArray();
        File r = raiz();
        String d = destino;
        if (novo != null && novo.trim().length() > 0) {
          d = Arquivos.novaPasta(r, "DCIM", novo);
          if (d == null) return "{\"erro\":\"nome\"}";
        }
        if (d == null || Arquivos.pasta(r, d) == null) return "{\"erro\":\"destino\"}";
        int falhou = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; i < idx.length(); i++) {
          Galeria.Item it = item(idx.getInt(i));
          String v = it == null ? null : Arquivos.moverComAnexos(r, it.caminho, d);
          if (v == null) { falhou++; continue; }
          mudou.add(it.caminho); mudou.add(v);
          it.caminho = v;
          ok.put(new JSONArray().put(idx.getInt(i)).put(v));
        }
        reler(r, mudou);
        ultimoMapa = null; ultimosDups = null; ultimo = null; listaAtual = null;
        return new JSONObject().put("ok", ok).put("falhou", falhou).put("destino", d).toString();
      } });
    }

    /** O que está acumulado: capturas, downloads antigos, arquivos grandes e o que chegou agora. */
    @JavascriptInterface public void orgLer() {
      tarefa("org", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        java.util.Map<String, Organizar.Lista> m = Organizar.revisar(raiz(), System.currentTimeMillis());
        orgListas = m;
        JSONObject o = new JSONObject();
        for (java.util.Map.Entry<String, Organizar.Lista> e : m.entrySet()) {
          JSONArray a = new JSONArray();
          for (Organizar.Arq x : e.getValue().itens) a.put(new JSONArray().put(x.c).put(x.t).put(x.m));
          o.put(e.getKey(), new JSONObject().put("q", e.getValue().q).put("t", e.getValue().t).put("itens", a));
        }
        return o.put("desfaz", orgDiario().isFile()).toString();
      } });
    }
    /** Move itens de uma das listas (posições, nunca caminhos) para outra pasta. Não sobrescreve. */
    @JavascriptInterface public void orgMover(final String lista, final String posicoes, final String destino) {
      tarefa("orgFez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        File r = raiz();
        List<Organizar.Arq> l = orgItens(lista, posicoes);
        List<String> mudou = new ArrayList<String>();
        if (destino == null || Arquivos.pasta(r, destino) == null) return "{\"erro\":true}";
        for (Organizar.Arq a : l) { String v = Arquivos.moverComAnexos(r, a.c, destino); if (v != null) { mudou.add(a.c); mudou.add(v); } }
        orgMexeu(r, mudou);
        return new JSONObject().put("n", mudou.size() / 2).put("falhou", l.size() - mudou.size() / 2).put("destino", destino).toString();
      } });
    }
    @JavascriptInterface public void orgLixo(final String lista, final String posicoes) {
      tarefa("orgFez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        File r = raiz();
        List<Organizar.Arq> l = orgItens(lista, posicoes);
        List<String> mudou = new ArrayList<String>();
        for (Organizar.Arq a : l) if (Lixeira.mover(r, a.c)) mudou.add(a.c);
        orgMexeu(r, mudou);
        return new JSONObject().put("n", mudou.size()).put("falhou", l.size() - mudou.size()).put("lixo", true).toString();
      } });
    }
    @JavascriptInterface public boolean orgEnviar(String lista, String posicoes) {
      try { List<File> f = new ArrayList<File>(); for (Organizar.Arq a : orgItens(lista, posicoes)) f.add(new File(raiz(), a.c)); return enviarVarios(f); } catch (Throwable t) { return false; }
    }
    /** Prévia de separar a pasta por tipo ou por mês: só conta, não mexe. */
    @JavascriptInterface public String orgVer(String rel, boolean porMes) {
      try {
        List<Organizar.Passo> l = Organizar.plano(raiz(), rel, porMes);
        orgPlano = l; orgRel = rel;
        if (l == null) return "{\"erro\":true}";
        java.util.TreeMap<String, long[]> g = new java.util.TreeMap<String, long[]>();
        for (Organizar.Passo p : l) { long[] x = g.get(p.grupo); if (x == null) g.put(p.grupo, x = new long[2]); x[0]++; x[1] += p.t; }
        JSONArray a = new JSONArray();
        for (java.util.Map.Entry<String, long[]> e : g.entrySet()) a.put(new JSONArray().put(e.getKey()).put(e.getValue()[0]).put(e.getValue()[1]));
        return new JSONObject().put("grupos", a).put("n", l.size()).toString();
      } catch (Throwable t) { return "{\"erro\":true}"; }
    }
    /** Faz exatamente a última prévia e guarda o caminho de volta para o Desfazer. */
    @JavascriptInterface public void orgAplicar() {
      tarefa("orgFez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        File r = raiz();
        List<Organizar.Passo> l = orgPlano; String rel = orgRel;
        orgPlano = null;
        if (l == null || rel == null) return "{\"erro\":true}";
        List<String> criadas = new ArrayList<String>(), mudou = new ArrayList<String>();
        List<String[]> ok = Organizar.aplicar(r, rel, l, criadas);
        JSONArray pares = new JSONArray();
        for (String[] p : ok) { pares.put(new JSONArray().put(p[0]).put(p[1])); mudou.add(p[0]); mudou.add(p[1]); }
        if (!ok.isEmpty()) {
          FileOutputStream s = new FileOutputStream(orgDiario());
          try { s.write(new JSONObject().put("pares", pares).put("criadas", new JSONArray(criadas)).toString().getBytes("UTF-8")); } finally { s.close(); }
        }
        orgMexeu(r, mudou);
        return new JSONObject().put("n", ok.size()).put("falhou", l.size() - ok.size()).put("separou", rel).toString();
      } });
    }
    @JavascriptInterface public void orgDesfazer() {
      tarefa("orgFez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        File r = raiz(), d = orgDiario();
        JSONObject o = new JSONObject(lerArquivo(d, 32 * 1024 * 1024));
        JSONArray a = o.getJSONArray("pares"), c = o.getJSONArray("criadas");
        List<String[]> pares = new ArrayList<String[]>(); List<String> criadas = new ArrayList<String>(), mudou = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) { String[] p = {a.getJSONArray(i).getString(0), a.getJSONArray(i).getString(1)}; pares.add(p); mudou.add(p[0]); mudou.add(p[1]); }
        for (int i = 0; i < c.length(); i++) criadas.add(c.getString(i));
        int n = Organizar.desfazer(r, pares, criadas);
        d.delete();
        orgMexeu(r, mudou);
        return new JSONObject().put("n", n).put("falhou", pares.size() - n).put("desfez", true).toString();
      } });
    }
    @JavascriptInterface public void galCopiar(final String posicoes, final String destino) {
      tarefa("galCopiou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes);
        File r = raiz();
        List<String> novos = new ArrayList<String>();
        for (int i = 0; i < idx.length(); i++) { Galeria.Item it = item(idx.getInt(i)); String v = it == null ? null : Arquivos.copiar(r, it.caminho, destino, null); if (v != null) novos.add(v); }
        reler(r, novos);
        ultimoMapa = null; ultimosDups = null; listaAtual = null;
        return new JSONObject().put("n", novos.size()).put("falhou", idx.length() - novos.size()).put("destino", destino).toString();
      } });
    }
    @JavascriptInterface public boolean galCompartilharVarios(String posicoes) {
      try {
        JSONArray idx = new JSONArray(posicoes); List<File> f = new ArrayList<File>();
        for (int i = 0; i < idx.length(); i++) { Galeria.Item it = item(idx.getInt(i)); if (it != null) f.add(new File(raiz(), it.caminho)); }
        return enviarVarios(f);
      } catch (Throwable t) { return false; }
    }
    /** Primeiro quadro do vídeo, inteiro (sem cortar): aparece enquanto ele não começa. */
    @JavascriptInterface public void capaVideo(final String pedido) {
      filaMini.execute(new Runnable() { public void run() {
        String chave = "vercapa0";
        android.media.MediaMetadataRetriever mm = new android.media.MediaMetadataRetriever();
        try {
          JSONObject o = new JSONObject(pedido);
          chave = "vercapa" + o.getInt("id");
          Galeria.Item it = item(o.getInt("idx"));
          mm.setDataSource(new File(raiz(), it.caminho).getPath());
          Bitmap b = mm.getFrameAtTime(0);
          int lado = Math.max(b.getWidth(), b.getHeight());
          if (lado > 1080) { Bitmap p = Bitmap.createScaledBitmap(b, Math.max(1, b.getWidth() * 1080 / lado), Math.max(1, b.getHeight() * 1080 / lado), true); if (p != b) b.recycle(); b = p; }
          java.io.ByteArrayOutputStream s = new java.io.ByteArrayOutputStream();
          b.compress(Bitmap.CompressFormat.JPEG, 80, s);
          b.recycle();
          caixa.put(chave, new JSONObject().put("idx", o.getInt("idx")).put("capa", "data:image/jpeg;base64," + android.util.Base64.encodeToString(s.toByteArray(), android.util.Base64.NO_WRAP)).toString());
        } catch (Throwable t) { caixa.put(chave, "{\"erro\":true}"); }
        try { mm.release(); } catch (Throwable t) { }
        avisar(chave);
      } });
    }

    /** Fotos e vídeos da última leitura da galeria vão para a lixeira: recebe posições, nunca caminhos. */
    @JavascriptInterface public void moverMidia(final String posicoes) {
      tarefa("moveuMidia", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray idx = new JSONArray(posicoes), ok = new JSONArray();
        List<Galeria.Item> l = ultimaGaleria;
        File r = raiz();
        int falhou = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; l != null && i < idx.length(); i++) {
          int p = idx.getInt(i);
          Galeria.Item it = p >= 0 && p < l.size() ? l.get(p) : null;
          if (it != null && Lixeira.mover(r, it.caminho)) { l.set(p, null); ok.put(p); mudou.add(it.caminho); } else falhou++;
        }
        reler(r, mudou);
        return new JSONObject().put("ok", ok).put("falhou", falhou).toString();
      } });
    }

    /** Favoritos e álbuns criados no app (só uma lista de nomes; não mexe em arquivo nenhum do aparelho). */
    @JavascriptInterface public String dados() {
      try {
        File f = arquivoDados();
        if (!f.isFile() || f.length() > 4000000) return "{}";
        byte[] b = new byte[(int) f.length()];
        FileInputStream in = new FileInputStream(f);
        try { int n = 0; while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
        return new String(b, "UTF-8");
      } catch (Throwable t) { return "{}"; }
    }

    @JavascriptInterface public boolean salvarDados(String json) {
      try {
        if (json == null || json.length() > 2000000) return false;
        new JSONObject(json);
        File tmp = new File(getFilesDir(), "dados.tmp");
        FileOutputStream o = new FileOutputStream(tmp);
        try { o.write(json.getBytes("UTF-8")); } finally { o.close(); }
        return tmp.renameTo(arquivoDados());
      } catch (Throwable t) { return false; }
    }

    /** Manda para a lixeira arquivos da última leitura: recebe categoria e posições, nunca caminhos. */
    @JavascriptInterface public void moverLista(final String pedido) {
      tarefa("moveu", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONObject o = new JSONObject(pedido);
        Scanner.Mapa m = ultimoMapa;
        int c = java.util.Arrays.asList(Scanner.CATS).indexOf(o.getString("cat"));
        JSONArray idx = o.getJSONArray("idx"), ok = new JSONArray();
        int falhou = 0;
        File r = raiz();
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; m != null && c >= 0 && i < idx.length(); i++) {
          int p = idx.getInt(i);
          List<Scanner.Arq> l = m.maiores.get(c);
          Scanner.Arq a = p >= 0 && p < l.size() ? l.get(p) : null;
          if (a != null && Lixeira.mover(r, a.caminho)) { l.set(p, null); ok.put(p); mudou.add(a.caminho); } else falhou++;
        }
        reler(r, mudou);
        return new JSONObject().put("cat", o.getString("cat")).put("ok", ok).put("falhou", falhou).toString();
      } });
    }

    /** Recebe pares [grupo, posição da cópia que fica]. As outras cópias vão para a lixeira. */
    @JavascriptInterface public void moverDups(final String pedido) {
      final List<Duplicados.Grupo> gs = ultimosDups;
      ultimosDups = null;
      tarefa("moveuDups", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray a = new JSONArray(pedido);
        File r = raiz();
        int n = 0, falhou = 0; long bytes = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; gs != null && i < a.length(); i++) {
          int g = a.getJSONArray(i).getInt(0), fica = a.getJSONArray(i).getInt(1);
          if (g < 0 || g >= gs.size()) continue;
          Duplicados.Grupo gr = gs.get(g);
          if (fica < 0 || fica >= gr.arqs.size()) continue;
          File f = new File(r, gr.arqs.get(fica));
          if (!f.isFile() || f.length() != gr.tam) continue;                       // a cópia que fica precisa continuar lá
          for (int j = 0; j < gr.arqs.size(); j++) {
            if (j == fica) continue;
            File x = new File(r, gr.arqs.get(j));
            if (x.isFile() && x.length() == gr.tam && Lixeira.mover(r, gr.arqs.get(j))) { n++; bytes += gr.tam; mudou.add(gr.arqs.get(j)); } else falhou++;
          }
        }
        reler(r, mudou);
        return new JSONObject().put("n", n).put("bytes", bytes).put("falhou", falhou).toString();
      } });
    }

    @JavascriptInterface public void restaurar(final String ids) {
      tarefa("restaurou", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray a = new JSONArray(ids);
        File r = raiz();
        int n = 0;
        List<String> mudou = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) { String v = Lixeira.restaurar(r, a.getString(i)); if (v != null) { n++; mudou.add(v); } }
        reler(r, mudou);
        return new JSONObject().put("n", n).put("falhou", a.length() - n).toString();
      } });
    }

    /** Apaga para sempre, e só o que já está na lixeira. */
    @JavascriptInterface public void apagarDeVez(final String ids) {
      tarefa("apagouDeVez", new java.util.concurrent.Callable<String>() { public String call() throws Exception {
        JSONArray a = new JSONArray(ids);
        File r = raiz();
        int n = 0;
        for (int i = 0; i < a.length(); i++) if (Lixeira.apagarDeVez(r, a.getString(i))) n++;
        return new JSONObject().put("n", n).toString();
      } });
    }

    /** Só apaga o que a última busca encontrou: recebe posições da lista, nunca caminhos. */
    @JavascriptInterface public void apagar(final String posicoes) {
      final Scanner.Resultado r = ultimo;
      ultimo = null;
      fila.execute(new Runnable() { public void run() {
        int n = 0;
        try {
          JSONArray a = new JSONArray(posicoes);
          for (int i = 0; r != null && i < a.length(); i++) {
            int p = a.getInt(i);
            if (p >= 0 && p < r.vazias.size()) n += Scanner.apagar(r.vazias.get(p).dir);
          }
        } catch (Throwable t) { }
        caixa.put("apagou", "{\"n\":" + n + "}");
        avisar("apagou");
      } });
    }
  }
}
