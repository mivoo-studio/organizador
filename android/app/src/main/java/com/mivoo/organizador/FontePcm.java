package com.mivoo.organizador;

/** Som já pronto para a IA ouvir: um canal só, 16 mil amostras por segundo, valores entre -1 e 1. */
public interface FontePcm {
  /** Enche "destino" e devolve quantas amostras pôs; -1 quando o som acabou. */
  int ler(float[] destino) throws Exception;
  /** Quanto já foi lido, de 0 a 1 (para a barra de progresso). */
  float andamento();
}
