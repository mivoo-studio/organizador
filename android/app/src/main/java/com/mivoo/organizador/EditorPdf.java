package com.mivoo.organizador;

import java.io.File;

/** Regrava um PDF de qualquer tamanho com as páginas em outra ordem, giradas ou sem algumas. A peça de verdade só existe no app montado pelo GitHub. */
public interface EditorPdf {
  /**
   * Lê "origem" (que não é alterada) e grava "destino".
   * n: quantas páginas a tela contou; ordem: as páginas que ficam, na ordem nova (números da contagem original, a partir de 0);
   * giro: quanto girar cada página original, em graus; tmp: pasta para o rascunho em disco (o arquivo não vai para a memória).
   * Erros conhecidos vêm na mensagem: "senha", "paginas", "ordem".
   */
  void salvar(File origem, File destino, int n, int[] ordem, int[] giro, File tmp) throws Exception;

  /** Quem regrava uma foto (JPEG) mais leve, do mesmo tamanho em pontos. Devolve null para deixar a foto como está. */
  interface Foto { byte[] refazer(byte[] jpeg, int larg, int alt); }
  /** Avisa a cada página pronta; devolver false manda parar. */
  interface Passo { boolean pagina(int feita, int total); }
  /**
   * Grava em "destino" uma cópia com as fotos regravadas mais leves; o resto do PDF fica como é.
   * Devolve {fotos trocadas, peso delas antes, peso delas depois}. Erros conhecidos: "senha", "nada" (nenhuma foto para trocar), "cancelado".
   */
  long[] aliviar(File origem, File destino, File tmp, Foto foto, Passo passo) throws Exception;

  /** Cola os PDFs um atrás do outro, na ordem dada, num arquivo novo. Cada um entra inteiro; as páginas não se misturam. Erro conhecido: "senha". */
  void juntar(File[] origens, File destino, File tmp) throws Exception;
}
