# Monta os pacotes de tradução (modelos OPUS em ONNX de 8 bits + vocabulário em arquivos simples)
# e grava "vetores" de conferência: para várias frases, as peças e a tradução que os arquivos do pacote produzem.
import base64, json, os, sys, zipfile, datetime
sys.path.insert(0, 'testes-ia')
import tradutor_lab as T   # reaproveita a conversão; roda o laboratório de novo ao importar (serve de conferência)

def pacote(m, id, nome):
    d = 'pac/' + id; os.makedirs(d, exist_ok=True)
    os.replace(m.pasta + '/encoder_model.int8.onnx', d + '/encoder.int8.onnx'); os.replace(m.pasta + '/decoder_model.int8.onnx', d + '/decoder.int8.onnx')
    with open(d + '/pecas.tsv', 'w', encoding='utf-8') as f:
        for p, s in m.pcs.items():
            if '\t' not in p and '\n' not in p and '\r' not in p and p: f.write(f"{s:.6f}\t{p}\n")
    with open(d + '/vocab.tsv', 'w', encoding='utf-8') as f:
        for p, i in m.vocab.items():
            if '\t' not in p and '\n' not in p and '\r' not in p and p: f.write(f"{i}\t{p}\n")
    with open(d + '/modelo.txt', 'w') as f:
        f.write(f"eos={m.eos}\nini={m.ini}\npad={m.pad}\nunk={m.unk}\n" + (f"pre={m.pre[0]}\n" if m.pre else ""))
    json.dump({"id": id, "nome": nome, "modelo": m.nome + " (ONNX int8)", "licenca": "CC-BY 4.0 (OPUS-MT, Helsinki-NLP)", "feito": datetime.date.today().isoformat()}, open(d + '/pacote.json', 'w'), ensure_ascii=False)
    z = f"organizador-pacote-{id}.zip"
    with zipfile.ZipFile(z, 'w', zipfile.ZIP_STORED) as zf:
        for n in sorted(os.listdir(d)): zf.write(d + '/' + n, n)
    os.makedirs('resultado/' + id, exist_ok=True)
    for n in ('pecas.tsv', 'vocab.tsv', 'modelo.txt'): open(f'resultado/{id}/{n}', 'wb').write(open(f'{d}/{n}', 'rb').read())
    return os.path.getsize(z)

frases_en = T.en + ["It's 3 a.m. and I can't sleep \U0001F634", "Wait… what?!", "100% FREE — limited offer", "naïve café déjà vu", "  spaces   everywhere  ", "x"]
frases_fr = T.fr + ["Qu'est-ce que c'est ?", "Ça va ? Très bien, merci !", "L'œuvre d'art coûte 3 000 €"]
v = {"traducao-en-pt": [{"t": f, "ids": T.enpt.tk(T.enpt.prefixo + f)["input_ids"], "meu": T.enpt.ids(f), "sai": T.enpt.meu(f)} for f in frases_en],
     "traducao-fr-en": [{"t": f, "ids": T.fren.tk(f)["input_ids"], "meu": T.fren.ids(f), "sai": T.fren.meu(f)} for f in frases_fr]}
a = pacote(T.enpt, "traducao-en-pt", "Tradução: inglês para português"); b = pacote(T.fren, "traducao-fr-en", "Tradução: francês (usa junto o pacote de inglês)")
open('resultado/vetores.b64', 'w').write(base64.b64encode(json.dumps(v, ensure_ascii=False).encode()).decode())
open('resultado/tradutor.md', 'a').write(f"\n## Pacotes\n- traducao-en-pt: {a/1e6:.0f} MB\n- traducao-fr-en: {b/1e6:.0f} MB\n- vetores: " + ", ".join(f"{k} {sum(x['ids']==x['meu'] for x in l)}/{len(l)} peças iguais" for k, l in v.items()) + "\n")
