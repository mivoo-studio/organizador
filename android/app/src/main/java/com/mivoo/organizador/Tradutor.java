package com.mivoo.organizador;

import java.io.File;

/** Quem sabe traduzir sem internet. A peça de verdade (com o motor dos modelos) só existe no app montado pelo GitHub. */
public interface Tradutor {
  /** Carrega os modelos, na ordem em que o texto passa por eles (francês usa dois: francês->inglês e inglês->português). */
  void abrir(File[] pastas) throws Exception;
  String traduzir(String texto) throws Exception;
  /** O texto depois de cada modelo (no francês: primeiro o inglês, depois o português). */
  String[] passos(String texto) throws Exception;
  void fechar();
}
