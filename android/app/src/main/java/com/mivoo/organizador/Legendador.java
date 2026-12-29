package com.mivoo.organizador;

import java.io.File;

/** Quem sabe ouvir um som e devolver a legenda. A peça de verdade (com os modelos de IA) só existe no app montado pelo GitHub. */
public interface Legendador {
  interface Aviso {
    /** Chamado a cada fala pronta. Devolver false manda parar. */
    boolean andou(float parte, int falas, String ultima);
  }
  /** Ouve a fonte inteira e devolve a legenda. "modelos" é a pasta do pacote instalado; idioma "" deixa o modelo descobrir. */
  Srt legendar(File modelos, String idioma, FontePcm fonte, Aviso aviso) throws Exception;
}
