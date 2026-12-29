"""Monta a tela do app (um HTML só, com as fontes embutidas) e copia o leitor de PDF para a pasta de assets."""
import base64, json, os, shutil
BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))      # pasta android/
RAIZ = os.path.dirname(BASE)                                            # raiz do repositório (onde estão as fontes)
SAIDA = os.path.join(BASE, 'app', 'src', 'main', 'assets')
os.makedirs(SAIDA, exist_ok=True)
css = ''
for fam, arq, peso in (('Inter', 'inter-400.woff2', '400'), ('Inter', 'inter-600.woff2', '500 700'), ('Space', 'space-700.woff2', '700')):
    b = base64.b64encode(open(os.path.join(RAIZ, arq), 'rb').read()).decode()
    css += "@font-face{font-family:%s;src:url(data:font/woff2;base64,%s);font-weight:%s}\n" % (fam, b, peso)
versao = open(os.path.join(BASE, 'versao.txt')).read().split()[1]
s = open(os.path.join(BASE, 'ui', 'app.html'), encoding='utf-8').read()
assert '/*FONTES*/' in s and '{{VERSAO}}' in s
open(os.path.join(SAIDA, 'index.html'), 'w', encoding='utf-8').write(s.replace('/*FONTES*/', css).replace('{{VERSAO}}', versao))
# leitor de PDF (PDF.js, licença Apache 2.0): o motor vai como arquivo; a parte "worker" vai como texto
shutil.copy(os.path.join(BASE, 'vendor', 'pdf.min.js'), os.path.join(SAIDA, 'pdf.min.js'))
# gravação de PDF (pdf-lib, licença MIT): só é carregada quando se salva uma cópia
shutil.copy(os.path.join(BASE, 'vendor', 'pdf-lib.min.js'), os.path.join(SAIDA, 'pdf-lib.min.js'))
w = open(os.path.join(BASE, 'vendor', 'pdf.worker.min.js'), encoding='utf-8').read()
open(os.path.join(SAIDA, 'pdf.worker.str.js'), 'w', encoding='utf-8').write('window.PDF_WORKER_SRC=' + json.dumps(w) + ';')
print('telas montadas, versão', versao)
