package com.mivoo.organizador;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Entrega um arquivo a outro app quando o usuário manda "abrir com".
 * Só leitura, só o arquivo que acabou de ser pedido, por um endereço sorteado que o outro app recebe com permissão temporária.
 * Não é exportada: nenhum app consegue pedir arquivos por conta própria. O cofre nunca passa por aqui.
 */
public class Porta extends ContentProvider {
  static final String AUTORIDADE = "com.mivoo.organizador.arquivos";
  private static final Map<String, File> liberados = new LinkedHashMap<String, File>();

  static synchronized Uri liberar(File f) {
    while (liberados.size() >= 8) liberados.remove(liberados.keySet().iterator().next());
    String senha = UUID.randomUUID().toString();
    liberados.put(senha, f);
    return new Uri.Builder().scheme("content").authority(AUTORIDADE).appendPath(senha).appendPath(f.getName()).build();
  }

  static String tipo(String nome) {
    String t = MimeTypeMap.getSingleton().getMimeTypeFromExtension(Galeria.ext(nome));
    return t == null ? "*/*" : t;
  }

  private static synchronized File arquivo(Uri u) {
    java.util.List<String> p = u.getPathSegments();
    File f = p.isEmpty() ? null : liberados.get(p.get(0));
    return f != null && f.isFile() ? f : null;
  }

  @Override public boolean onCreate() { return true; }

  @Override public String getType(Uri u) { File f = arquivo(u); return f == null ? null : tipo(f.getName()); }

  @Override public Cursor query(Uri u, String[] colunas, String s, String[] a, String ordem) {
    File f = arquivo(u);
    if (f == null) return null;
    if (colunas == null) colunas = new String[]{"_display_name", "_size"};
    MatrixCursor c = new MatrixCursor(colunas, 1);
    Object[] linha = new Object[colunas.length];
    for (int i = 0; i < colunas.length; i++) linha[i] = "_display_name".equals(colunas[i]) ? f.getName() : "_size".equals(colunas[i]) ? (Object) f.length() : null;
    c.addRow(linha);
    return c;
  }

  @Override public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
    File f = arquivo(u);
    if (f == null || !"r".equals(modo)) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
  }

  @Override public Uri insert(Uri u, ContentValues v) { return null; }
  @Override public int delete(Uri u, String s, String[] a) { return 0; }
  @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
