package com.mivoo.organizador;

import android.graphics.Bitmap;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

/**
 * Leitura de texto em imagem com o modelo que vem DENTRO do app (ML Kit, versão "bundled").
 * Roda no próprio celular; o app continua sem permissão de internet, então nada sai do aparelho.
 * Só entra na montagem feita pelo GitHub (a biblioteca não existe na montagem rápida de teste).
 */
public final class LeitorMlKit implements LeitorTexto {
  private TextRecognizer leitor;

  @Override public synchronized String ler(Bitmap imagem) throws Exception {
    if (leitor == null) leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    Text t = Tasks.await(leitor.process(InputImage.fromBitmap(imagem, 0)), 60, java.util.concurrent.TimeUnit.SECONDS);
    StringBuilder s = new StringBuilder();
    for (Text.TextBlock b : t.getTextBlocks()) {
      for (Text.Line l : b.getLines()) s.append(l.getText()).append('\n');
      s.append('\n');
    }
    return s.toString().trim();
  }

  @Override public synchronized java.util.List<java.util.List<TextoTela.Trecho>> linhas(Bitmap imagem) throws Exception {
    if (leitor == null) leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    Text t = Tasks.await(leitor.process(InputImage.fromBitmap(imagem, 0)), 60, java.util.concurrent.TimeUnit.SECONDS);
    java.util.List<java.util.List<TextoTela.Trecho>> o = new java.util.ArrayList<java.util.List<TextoTela.Trecho>>();
    float w = Math.max(1, imagem.getWidth()), h = Math.max(1, imagem.getHeight());
    for (Text.TextBlock b : t.getTextBlocks()) {
      java.util.List<TextoTela.Trecho> ls = new java.util.ArrayList<TextoTela.Trecho>();
      for (Text.Line l : b.getLines()) {
        android.graphics.Rect r = l.getBoundingBox();
        if (r == null || l.getText() == null) continue;
        float ang = 0, alt = r.height() / h;
        android.graphics.Point[] c = l.getCornerPoints();
        if (c != null && c.length == 4) {
          double a = Math.abs(Math.toDegrees(Math.atan2(c[1].y - c[0].y, c[1].x - c[0].x)));
          if (a > 90) a = 180 - a;
          ang = (float) a;
          alt = (float) Math.hypot(c[3].x - c[0].x, c[3].y - c[0].y) / h;
        }
        ls.add(new TextoTela.Trecho(l.getText(), r.left / w, r.top / h, r.width() / w, r.height() / h, ang, alt));
      }
      if (!ls.isEmpty()) o.add(ls);
    }
    return o;
  }

  @Override public synchronized java.util.List<TextoTela.Trecho> trechos(Bitmap imagem) throws Exception {
    if (leitor == null) leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    Text t = Tasks.await(leitor.process(InputImage.fromBitmap(imagem, 0)), 60, java.util.concurrent.TimeUnit.SECONDS);
    java.util.List<TextoTela.Trecho> o = new java.util.ArrayList<TextoTela.Trecho>();
    float w = Math.max(1, imagem.getWidth()), h = Math.max(1, imagem.getHeight());
    for (Text.TextBlock b : t.getTextBlocks()) {
      android.graphics.Rect r = b.getBoundingBox();
      if (r == null) continue;
      StringBuilder s = new StringBuilder();
      float ang = 0, linha = 0;
      int nl = 0;
      for (Text.Line l : b.getLines()) {
        if (s.length() > 0) s.append('\n');
        s.append(l.getText());
        // inclinação e altura da linha pelos quatro cantos (o primeiro lado é a base do texto)
        android.graphics.Point[] c = l.getCornerPoints();
        if (c != null && c.length == 4) {
          double a = Math.abs(Math.toDegrees(Math.atan2(c[1].y - c[0].y, c[1].x - c[0].x)));
          if (a > 90) a = 180 - a;
          ang = Math.max(ang, (float) a);
          linha += (float) Math.hypot(c[3].x - c[0].x, c[3].y - c[0].y) / h;
          nl++;
        }
      }
      o.add(new TextoTela.Trecho(s.toString(), r.left / w, r.top / h, r.width() / w, r.height() / h, ang, nl > 0 ? linha / nl : r.height() / h / Math.max(1, b.getLines().size())));
    }
    return o;
  }
}
