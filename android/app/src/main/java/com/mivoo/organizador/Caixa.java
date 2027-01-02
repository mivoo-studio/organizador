package com.mivoo.organizador;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/** Abre e cria arquivos compactados (zip, rar e 7z). A peça completa só existe no app montado pelo GitHub. */
public interface Caixa {
  /** Um arquivo que está dentro do pacote. tam = -1 quando não dá para saber antes de extrair. */
  final class Item {
    final String nome; final long tam;
    Item(String nome, long tam) { this.nome = nome; this.tam = tam; }
  }
  /** Quem recebe o que sai do pacote. */
  interface Saida {
    /** Começa um arquivo. Devolve onde escrever. */
    OutputStream abre(String nome, long tam) throws IOException;
    /** Terminou o arquivo: inteiro (conferido) ou só um pedaço. */
    void fecha(boolean inteiro) throws IOException;
  }
  /** Andamento de 0 a 1. Devolver false manda parar. */
  interface Passo { boolean anda(double parte); }

  /** Erros conhecidos, na mensagem da exceção: "senha" (falta ou está errada), "quebrado", "cancelado". */
  List<Item> listar(File pacote, String senha) throws Exception;
  void extrair(File pacote, String senha, Saida saida, Passo passo) throws Exception;
  /** nivel: 0 mais rápido, 1 normal, 2 menor. formato: "zip" ou "7z". */
  void compactar(List<File> itens, File destino, String formato, int nivel, String senha, Passo passo) throws Exception;
}
