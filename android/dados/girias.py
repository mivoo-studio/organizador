#!/usr/bin/env python3
"""Dicionário de gírias de rap (inglês e francês -> português do Brasil), usado para a tradução não suavizar.
Fica comprimido (girias.b64) para o repositório não exibir palavrão em texto aberto.
  python3 girias.py ler            mostra tudo (termo <TAB> tradução)
  python3 girias.py gravar en.tsv fr.tsv   regrava a partir de dois arquivos de texto
Feito à mão para este app; não é cópia de dicionário publicado."""
import base64, gzip, json, os, sys
AQUI = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'girias.b64')
def ler(): return json.loads(gzip.decompress(base64.b64decode(open(AQUI).read())).decode())
if __name__ == '__main__':
    if sys.argv[1:2] == ['gravar']:
        d = {}
        for lg, arq in zip(('en', 'fr'), sys.argv[2:4]):
            d[lg] = [l.rstrip('\n').split('\t')[:2] for l in open(arq, encoding='utf-8') if '\t' in l]
        open(AQUI, 'w').write(base64.b64encode(gzip.compress(json.dumps(d, ensure_ascii=False).encode(), mtime=0)).decode())
        print({k: len(v) for k, v in d.items()})
    else:
        for lg, l in ler().items():
            for t, p in l: print(lg, t, p, sep='\t')
