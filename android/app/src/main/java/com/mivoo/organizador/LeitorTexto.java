package com.mivoo.organizador;

import android.graphics.Bitmap;

/** Quem sabe ler o texto de uma imagem. A peça de verdade (com o modelo de IA) só existe no app montado pelo GitHub. */
public interface LeitorTexto {
  String ler(Bitmap imagem) throws Exception;
  /** Cada bloco de texto com o lugar dele na imagem (para o texto que aparece em vídeos). */
  java.util.List<TextoTela.Trecho> trechos(Bitmap imagem) throws Exception;
  /** Cada bloco como a lista das linhas dele, cada linha com o lugar exato (para pôr a tradução em cima de cada linha). */
  java.util.List<java.util.List<TextoTela.Trecho>> linhas(Bitmap imagem) throws Exception;
}
