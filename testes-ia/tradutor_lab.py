# Laboratório do tradutor sem internet: converte os modelos OPUS para o formato que o celular roda (ONNX, 8 bits)
# e testa o MESMO passo a passo que o app vai fazer em Java (cortar o texto em peças, rodar o modelo, montar a frase),
# comparando com a tradução de referência da biblioteca original.
import base64, json, os, subprocess, sys, time, unicodedata
import numpy as np, onnxruntime as ort, sentencepiece as spm
from transformers import MarianMTModel, MarianTokenizer
from huggingface_hub import snapshot_download
from onnxruntime.quantization import quantize_dynamic, QuantType

D = json.loads(base64.b64decode(open('testes-ia/frases.b64').read()).decode())
EXTRA = {"en": ["I'll be back before midnight, don't wait up for me.", "WHERE WERE YOU LAST NIGHT?", "She said she'd never seen anything like it.", "Subscribe to the channel and turn on notifications", "Chapter 3 - The long way home"],
         "fr": ["Je reviens avant minuit, ne m'attends pas.", "T'ÉTAIS OÙ HIER SOIR ?", "Elle a dit qu'elle n'avait jamais rien vu de pareil.", "Abonne-toi à la chaîne et active les notifications"]}
L = ["# Laboratório do tradutor (o passo a passo que o app vai usar)", ""]

def viterbi(texto, pcs, maior):
    t = unicodedata.normalize('NFKC', texto); t = '\u2581' + '\u2581'.join(t.split()); n = len(t)
    best = [-1e18] * (n + 1); best[0] = 0.0; back = [0] * (n + 1); unk = min(pcs.values()) - 10
    for i in range(n):
        if best[i] <= -1e17: continue
        for k in range(1, min(maior, n - i) + 1):
            sc = pcs.get(t[i:i + k])
            if sc is None:
                if k > 1: continue
                sc = unk
            if best[i] + sc > best[i + k]: best[i + k] = best[i] + sc; back[i + k] = i
    o = []; i = n
    while i > 0: o.append(t[back[i]:i]); i = back[i]
    return o[::-1]

class Modelo:
    def __init__(self, nome, prefixo=None):
        self.nome = nome; curto = nome.split('/')[-1]; self.pasta = 'onnx/' + curto
        if not os.path.exists(self.pasta + '/encoder_model.onnx'):
            subprocess.run(["optimum-cli", "export", "onnx", "--model", nome, "--task", "text2text-generation", self.pasta], check=True, capture_output=True)
        self.tam = {}
        for p in ("encoder_model", "decoder_model"):
            q = f"{self.pasta}/{p}.int8.onnx"
            if not os.path.exists(q): quantize_dynamic(f"{self.pasta}/{p}.onnx", q, weight_type=QuantType.QInt8)
            self.tam[p] = (os.path.getsize(f"{self.pasta}/{p}.onnx"), os.path.getsize(q))
        src = snapshot_download(nome, allow_patterns=["*.spm", "vocab.json", "config.json"])
        self.sp = spm.SentencePieceProcessor(model_file=src + "/source.spm")
        self.pcs = {self.sp.id_to_piece(i): self.sp.get_score(i) for i in range(self.sp.get_piece_size())}
        self.maior = max(len(p) for p in self.pcs)
        self.vocab = json.load(open(src + "/vocab.json")); self.inv = {v: k for k, v in self.vocab.items()}
        cfg = json.load(open(src + "/config.json")); self.eos = cfg["eos_token_id"]; self.ini = cfg["decoder_start_token_id"]; self.pad = cfg["pad_token_id"]
        self.unk = self.vocab.get("<unk>", 1); self.pre = [self.vocab[prefixo]] if prefixo else []
        self.tk = MarianTokenizer.from_pretrained(nome); self.md = MarianMTModel.from_pretrained(nome); self.prefixo = (prefixo + " ") if prefixo else ""
        self.ses = {}
    def sess(self, int8):
        if int8 not in self.ses:
            o = ort.SessionOptions(); o.intra_op_num_threads = 4; s = ".int8.onnx" if int8 else ".onnx"
            self.ses[int8] = (ort.InferenceSession(self.pasta + "/encoder_model" + s, o), ort.InferenceSession(self.pasta + "/decoder_model" + s, o))
        return self.ses[int8]
    def ids(self, texto): return self.pre + [self.vocab.get(p, self.unk) for p in viterbi(texto, self.pcs, self.maior)] + [self.eos]
    def meu(self, texto, int8=True):
        enc, dec = self.sess(int8); x = np.array([self.ids(texto)], dtype=np.int64); m = np.ones_like(x)
        h = enc.run(None, {"input_ids": x, "attention_mask": m})[0]; y = [self.ini]
        for _ in range(min(200, 2 * x.shape[1] + 12)):
            lg = dec.run(None, {"input_ids": np.array([y], dtype=np.int64), "encoder_hidden_states": h, "encoder_attention_mask": m})[0][0, -1]
            lg[self.pad] = -1e9; k = int(lg.argmax())
            if k == self.eos: break
            y.append(k)
        return "".join(self.inv[i] for i in y[1:]).replace("\u2581", " ").strip()
    def ref(self, texto):
        y = self.md.generate(**self.tk([self.prefixo + texto], return_tensors="pt"), max_new_tokens=120, num_beams=4)
        return self.tk.decode(y[0], skip_special_tokens=True)
    def confere_pecas(self, frases):
        ok = 0
        for f in frases:
            a = self.tk(self.prefixo + f)["input_ids"]; b = self.ids(f); ok += a == b
        return ok

enpt = Modelo("Helsinki-NLP/opus-mt-tc-big-en-pt", ">>pob<<"); fren = Modelo("Helsinki-NLP/opus-mt-fr-en")
en = [f["t"] for f in D["en"]] + EXTRA["en"]; fr = [f["t"] for f in D["fr"]] + EXTRA["fr"]
L.append("## Tamanhos (normal -> 8 bits)")
for m in (enpt, fren):
    L.append(f"- {m.nome}: " + ", ".join(f"{k} {a/1e6:.0f} -> {b/1e6:.0f} MB" for k, (a, b) in m.tam.items()))
L += ["", "## Cortar o texto em peças (meu método x biblioteca original)", f"- inglês: {enpt.confere_pecas(en)} de {len(en)} frases idênticas", f"- francês: {fren.confere_pecas(fr)} de {len(fr)} frases idênticas", ""]
saida = {"en": [], "fr": []}; t8 = 0; n8 = 0; iguais32 = 0; iguais8 = 0
for f in en:
    t0 = time.time(); a = enpt.meu(f); t8 += time.time() - t0; n8 += 1
    b = enpt.meu(f, False); r = enpt.ref(f); iguais32 += b == r; iguais8 += a == r
    saida["en"].append({"o": f, "celular8": a, "celular32": b, "ref": r})
for f in fr:
    t0 = time.time(); meio = fren.meu(f); a = enpt.meu(meio); t8 += time.time() - t0; n8 += 1
    r = enpt.ref(fren.ref(f)); iguais8 += a == r
    saida["fr"].append({"o": f, "meio": meio, "celular8": a, "ref": r})
tot = len(en) + len(fr)
L += ["## Traduzir", f"- 8 bits (o que iria no celular) igual à referência: {iguais8} de {tot} frases", f"- precisão cheia igual à referência (só inglês): {iguais32} de {len(en)}",
      f"- tempo médio por frase em 8 bits neste servidor (4 núcleos): {t8/n8:.2f} s", f"- frases com asterisco na saída: {sum('*' in x['celular8'] for v in saida.values() for x in v)}", ""]
def acha(alvos_pt, txt): return any(a in txt.lower() for a in alvos_pt)
L += ["```", base64.b64encode(json.dumps(saida, ensure_ascii=False).encode()).decode(), "```"]
os.makedirs("resultado", exist_ok=True); open("resultado/tradutor.md", "a").write("\n".join(L) + "\n"); print("\n".join(L[:16]))
