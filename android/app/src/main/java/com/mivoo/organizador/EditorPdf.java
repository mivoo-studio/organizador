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
}
