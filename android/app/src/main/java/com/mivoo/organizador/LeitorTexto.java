package com.mivoo.organizador;

import android.graphics.Bitmap;

/** Quem sabe ler o texto de uma imagem. A peça de verdade (com o modelo de IA) só existe no app montado pelo GitHub. */
public interface LeitorTexto {
  String ler(Bitmap imagem) throws Exception;
}
