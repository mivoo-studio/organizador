package com.mivoo.organizador;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Tira o som de qualquer vídeo ou áudio que o celular saiba tocar e entrega do jeito que a IA ouve:
 * um canal, 16 mil amostras por segundo. Vai lendo aos poucos, sem carregar o arquivo inteiro na memória.
 */
final class Audio16k implements FontePcm {
  private final MediaExtractor ex = new MediaExtractor();
  private MediaCodec dec;
  private int taxa, canais;
  private boolean emFloat, fimEntrada, fimSaida;
  private long duracaoUs, tempoUs;
  private float[] fila = new float[1 << 16];
  private int ini, fim;
  // conversão para 16 kHz: cada amostra de saída é a média das de entrada que caem no intervalo dela
  private double proxima;
  private long lidas;
  private float soma;
  private int cont;

  Audio16k(File f) throws Exception {
    ex.setDataSource(f.getPath());
    MediaFormat fmt = null;
    for (int i = 0; i < ex.getTrackCount(); i++) {
      MediaFormat m = ex.getTrackFormat(i);
      String mime = m.getString(MediaFormat.KEY_MIME);
      if (mime != null && mime.startsWith("audio/")) { ex.selectTrack(i); fmt = m; break; }
    }
    if (fmt == null) throw new java.io.IOException("sem som");
    taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
    canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
    duracaoUs = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : 0;
    dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
    dec.configure(fmt, null, null, 0);
    dec.start();
    proxima = taxa / 16000.0;
  }

  double segundos() { return duracaoUs / 1e6; }

  @Override public float andamento() { return duracaoUs <= 0 ? 0 : Math.max(0f, Math.min(1f, (float) tempoUs / duracaoUs)); }

  @Override public int ler(float[] destino) throws Exception {
    while (fim - ini < destino.length && !fimSaida) decodificar();
    int n = Math.min(destino.length, fim - ini);
    if (n == 0) return -1;
    System.arraycopy(fila, ini, destino, 0, n);
    ini += n;
    if (ini == fim) ini = fim = 0;
    return n;
  }

  private void emitir(float x) {
    if (fim == fila.length) {
      if (ini > 0) { System.arraycopy(fila, ini, fila, 0, fim - ini); fim -= ini; ini = 0; }
      else fila = java.util.Arrays.copyOf(fila, fila.length * 2);
    }
    fila[fim++] = x;
  }

  private void amostra(float x) {
    soma += x; cont++; lidas++;
    double passo = taxa / 16000.0;
    while (proxima <= lidas) { emitir(cont > 0 ? soma / cont : x); soma = 0; cont = 0; proxima += passo; }
  }

  private void decodificar() {
    if (!fimEntrada) {
      int i = dec.dequeueInputBuffer(10000);
      if (i >= 0) {
        ByteBuffer b = dec.getInputBuffer(i);
        int n = b == null ? -1 : ex.readSampleData(b, 0);
        if (n < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fimEntrada = true; }
        else { tempoUs = ex.getSampleTime(); dec.queueInputBuffer(i, 0, n, tempoUs, 0); ex.advance(); }
      }
    }
    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    int o = dec.dequeueOutputBuffer(info, 10000);
    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
      MediaFormat m = dec.getOutputFormat();
      taxa = m.getInteger(MediaFormat.KEY_SAMPLE_RATE);
      canais = m.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
      emFloat = m.containsKey("pcm-encoding") && m.getInteger("pcm-encoding") == 4;
      return;
    }
    if (o < 0) return;
    ByteBuffer b = dec.getOutputBuffer(o);
    if (b != null && info.size > 0) {
      b.position(info.offset); b.limit(info.offset + info.size);
      b.order(ByteOrder.nativeOrder());
      int c = Math.max(1, canais);
      if (emFloat) {
        java.nio.FloatBuffer fb = b.asFloatBuffer();
        while (fb.remaining() >= c) { float s = 0; for (int k = 0; k < c; k++) s += fb.get(); amostra(s / c); }
      } else {
        java.nio.ShortBuffer sb = b.asShortBuffer();
        while (sb.remaining() >= c) { int s = 0; for (int k = 0; k < c; k++) s += sb.get(); amostra(s / (32768f * c)); }
      }
    }
    dec.releaseOutputBuffer(o, false);
    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) fimSaida = true;
  }

  void fechar() {
    try { dec.stop(); } catch (Throwable t) { }
    try { dec.release(); } catch (Throwable t) { }
    try { ex.release(); } catch (Throwable t) { }
  }
}
