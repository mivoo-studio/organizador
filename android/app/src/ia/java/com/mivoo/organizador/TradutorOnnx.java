package com.mivoo.organizador;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.io.File;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tradução com os modelos OPUS-MT rodando no próprio celular (motor onnxruntime). Nada sai do aparelho.
 * O passo a passo (cortar em peças, rodar, escolher a próxima peça, montar a frase) é o mesmo que foi
 * conferido no laboratório contra a biblioteca original. Só entra na montagem feita pelo GitHub.
 */
public final class TradutorOnnx implements Tradutor {
  private static final class M { Pecas p; OrtSession enc, dec; }
  private final List<M> modelos = new ArrayList<M>();
  private OrtEnvironment env;

  @Override public void abrir(File[] pastas) throws Exception {
    fechar();
    env = OrtEnvironment.getEnvironment();
    for (File d : pastas) {
      M m = new M();
      m.p = Pecas.ler(d);
      OrtSession.SessionOptions o = new OrtSession.SessionOptions();
      o.setIntraOpNumThreads(Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors() - 2)));
      File e = Pacotes.achar(d, "encoder.int8.onnx"), c = Pacotes.achar(d, "decoder.int8.onnx");
      if (e == null || c == null) throw new java.io.IOException("pacote incompleto");
      m.enc = env.createSession(e.getPath(), o);
      m.dec = env.createSession(c.getPath(), o);
      modelos.add(m);
    }
  }

  @Override public String traduzir(String texto) throws Exception {
    String t = texto;
    for (M m : modelos) t = passo(m, t);
    return t;
  }

  @Override public String[] passos(String texto) throws Exception {
    String[] o = new String[modelos.size()];
    String t = texto;
    for (int i = 0; i < o.length; i++) { t = passo(modelos.get(i), t); o[i] = t; }
    return o;
  }

  private String passo(M m, String texto) throws Exception {
    int[] ids = m.p.ids(texto);
    if (ids.length > 220) { int[] c = java.util.Arrays.copyOf(ids, 220); c[219] = m.p.eos; ids = c; }
    int n = ids.length;
    long[] x = new long[n], um = new long[n];
    for (int i = 0; i < n; i++) { x[i] = ids[i]; um[i] = 1; }
    int max = Math.min(240, 2 * n + 12);
    long[] y = new long[max + 1];
    y[0] = m.p.ini;
    int k = 1, repetiu = 0;
    OnnxTensor tx = OnnxTensor.createTensor(env, LongBuffer.wrap(x), new long[] { 1, n });
    OnnxTensor tm = OnnxTensor.createTensor(env, LongBuffer.wrap(um), new long[] { 1, n });
    try {
      Map<String, OnnxTensor> in = new HashMap<String, OnnxTensor>();
      in.put("input_ids", tx);
      in.put("attention_mask", tm);
      OrtSession.Result re = m.enc.run(in);
      try {
        OnnxTensor h = (OnnxTensor) re.get(0);
        while (k <= max) {
          OnnxTensor ty = OnnxTensor.createTensor(env, LongBuffer.wrap(y, 0, k), new long[] { 1, k });
          int escolhida = -1;
          try {
            Map<String, OnnxTensor> d = new HashMap<String, OnnxTensor>();
            d.put("input_ids", ty);
            d.put("encoder_hidden_states", h);
            d.put("encoder_attention_mask", tm);
            OrtSession.Result rd = m.dec.run(d);
            try {
              OnnxTensor lg = (OnnxTensor) rd.get(0);
              int v = (int) lg.getInfo().getShape()[2];
              FloatBuffer fb = lg.getFloatBuffer();
              int base = (k - 1) * v;
              float melhor = Float.NEGATIVE_INFINITY;
              for (int i = 0; i < v; i++) { if (i == m.p.pad) continue; float f = fb.get(base + i); if (f > melhor) { melhor = f; escolhida = i; } }
            } finally { rd.close(); }
          } finally { ty.close(); }
          if (escolhida < 0 || escolhida == m.p.eos) break;
          repetiu = escolhida == y[k - 1] ? repetiu + 1 : 0;
          if (repetiu >= 4) break;                    // o modelo travou repetindo: para aqui
          y[k++] = escolhida;
        }
      } finally { re.close(); }
    } finally { tx.close(); tm.close(); }
    return m.p.texto(y, 1, k);
  }

  @Override public void fechar() {
    for (M m : modelos) {
      try { m.enc.close(); } catch (Throwable t) { }
      try { m.dec.close(); } catch (Throwable t) { }
    }
    modelos.clear();
  }
}
