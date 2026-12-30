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

  @Override public synchronized java.util.List<TextoTela.Trecho> trechos(Bitmap imagem) throws Exception {
    if (leitor == null) leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    Text t = Tasks.await(leitor.process(InputImage.fromBitmap(imagem, 0)), 60, java.util.concurrent.TimeUnit.SECONDS);
    java.util.List<TextoTela.Trecho> o = new java.util.ArrayList<TextoTela.Trecho>();
    float w = Math.max(1, imagem.getWidth()), h = Math.max(1, imagem.getHeight());
    for (Text.TextBlock b : t.getTextBlocks()) {
      android.graphics.Rect r = b.getBoundingBox();
      if (r == null) continue;
      StringBuilder s = new StringBuilder();
      for (Text.Line l : b.getLines()) { if (s.length() > 0) s.append('\n'); s.append(l.getText()); }
      o.add(new TextoTela.Trecho(s.toString(), r.left / w, r.top / h, r.width() / w, r.height() / h));
    }
    return o;
  }
}
