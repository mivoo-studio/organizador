package com.mivoo.organizador;

import com.k2fsa.sherpa.onnx.OfflineModelConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineStream;
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig;
import com.k2fsa.sherpa.onnx.SileroVadModelConfig;
import com.k2fsa.sherpa.onnx.SpeechSegment;
import com.k2fsa.sherpa.onnx.Vad;
import com.k2fsa.sherpa.onnx.VadModelConfig;

import java.io.File;

/**
 * Legenda com modelos que rodam no próprio celular (sherpa-onnx): um detector acha os trechos com voz
 * e o Whisper escreve o que foi dito em cada um. Nada sai do aparelho.
 * Só entra na montagem feita pelo GitHub.
 */
public final class LegendadorSherpa implements Legendador {
  private static final int TAXA = 16000;

  @Override public Srt legendar(File modelos, String idioma, FontePcm fonte, Aviso aviso) throws Exception {
    File enc = Pacotes.achar(modelos, "encoder.int8.onnx"), dec = Pacotes.achar(modelos, "decoder.int8.onnx"),
        tok = Pacotes.achar(modelos, "tokens.txt"), vadArq = Pacotes.achar(modelos, "vad.onnx");
    if (enc == null) enc = Pacotes.achar(modelos, "encoder.onnx");
    if (dec == null) dec = Pacotes.achar(modelos, "decoder.onnx");
    if (enc == null || dec == null || tok == null || vadArq == null) throw new java.io.IOException("pacote incompleto");

    SileroVadModelConfig sv = new SileroVadModelConfig();
    sv.setModel(vadArq.getPath());
    sv.setThreshold(0.4f);
    sv.setMinSilenceDuration(0.35f);
    sv.setMinSpeechDuration(0.25f);
    sv.setWindowSize(512);
    sv.setMaxSpeechDuration(9f);             // falas curtas: uma legenda por frase, não um parágrafo
    VadModelConfig vc = new VadModelConfig();
    vc.setSileroVadModelConfig(sv);
    vc.setSampleRate(TAXA);
    vc.setNumThreads(1);

    OfflineWhisperModelConfig w = new OfflineWhisperModelConfig();
    w.setEncoder(enc.getPath());
    w.setDecoder(dec.getPath());
    w.setLanguage(idioma == null ? "" : idioma);
    w.setTask("transcribe");
    OfflineModelConfig mc = new OfflineModelConfig();
    mc.setWhisper(w);
    mc.setTokens(tok.getPath());
    mc.setModelType("whisper");
    mc.setNumThreads(Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors() - 2)));
    OfflineRecognizerConfig rc = new OfflineRecognizerConfig();
    rc.setModelConfig(mc);

    Vad vad = new Vad(null, vc);
    OfflineRecognizer rec = null;
    Srt srt = new Srt();
    try {
      rec = new OfflineRecognizer(null, rc);
      float[] janela = new float[512];
      int cheio = 0;
      boolean acabou = false, parar = false;
      while (!parar) {
        if (!acabou) {
          float[] resto = new float[512 - cheio];
          int n = fonte.ler(resto);
          if (n < 0) { acabou = true; vad.flush(); }
          else {
            System.arraycopy(resto, 0, janela, cheio, n);
            cheio += n;
            if (cheio < 512) continue;
            vad.acceptWaveform(janela);
            janela = new float[512];
            cheio = 0;
          }
        }
        while (!vad.empty()) {
          SpeechSegment s = vad.front();
          vad.pop();
          float[] som = s.getSamples();
          OfflineStream st = rec.createStream();
          String texto;
          try { st.acceptWaveform(som, TAXA); rec.decode(st); texto = rec.getResult(st).getText(); }
          finally { st.release(); }
          double ini = s.getStart() / (double) TAXA;
          srt.juntar(ini, ini + som.length / (double) TAXA, texto);
          if (aviso != null && !aviso.andou(fonte.andamento(), srt.falas(), texto == null ? "" : texto.trim())) { parar = true; break; }
        }
        if (acabou) break;
      }
      return parar ? null : srt;
    } finally {
      try { vad.release(); } catch (Throwable t) { }
      try { if (rec != null) rec.release(); } catch (Throwable t) { }
    }
  }
}
