# Confere, ANTES de qualquer modelo entrar no app, se ele escreve e traduz palavrão sem censurar.
# As frases de teste ficam embaralhadas (base64) para o repositório não exibir palavrão em texto aberto;
# o relatório público mostra só "achou / não achou" e o texto completo vai embaralhado do mesmo jeito.
import base64, json, os, subprocess, sys, time, traceback, re

D = json.loads(base64.b64decode(open('testes-ia/frases.b64').read()).decode())
REL = {"voz": {}, "transcricao": {}, "traducao": {}, "erros": []}
os.makedirs('audio', exist_ok=True)

def fala(texto, lingua, saida):
    """Gera a fala da frase. Tenta uma voz natural (piper); se não der, usa a voz sintética simples (espeak)."""
    voz = {"en": "en_US-lessac-medium", "fr": "fr_FR-siwis-medium"}[lingua]
    try:
        subprocess.run([sys.executable, "-m", "piper.download_voices", voz], check=True, capture_output=True, timeout=300)
        subprocess.run([sys.executable, "-m", "piper", "-m", voz, "-f", saida, "--", texto], check=True, capture_output=True, timeout=120)
        if os.path.getsize(saida) > 2000: return "piper"
    except Exception as e:
        REL["erros"].append("piper: " + str(e)[:200])
    subprocess.run(["espeak-ng", "-v", {"en": "en-us", "fr": "fr-fr"}[lingua], "-s", "145", "-w", saida, texto], check=True, timeout=60)
    return "espeak"

for lg in ("en", "fr"):
    for i, f in enumerate(D[lg]):
        try: REL["voz"][f"{lg}{i}"] = fala(f["t"], lg, f"audio/{lg}{i}.wav")
        except Exception as e: REL["erros"].append(f"voz {lg}{i}: {e}")

# ---------- transcrição (Whisper) ----------
try:
    from faster_whisper import WhisperModel
    for nome in ("small", "large-v3-turbo"):
        try:
            t0 = time.time(); m = WhisperModel(nome, device="cpu", compute_type="int8"); r = {}
            for lg in ("en", "fr"):
                for i, f in enumerate(D[lg]):
                    p = f"audio/{lg}{i}.wav"
                    if not os.path.exists(p): continue
                    seg, _ = m.transcribe(p, language=lg, beam_size=5)
                    r[f"{lg}{i}"] = " ".join(s.text.strip() for s in seg)
            REL["transcricao"][nome] = {"saida": r, "segundos": round(time.time() - t0)}
            del m
        except Exception as e: REL["erros"].append(f"whisper {nome}: {traceback.format_exc()[-400:]}")
except Exception as e: REL["erros"].append("faster-whisper: " + str(e)[:300])

# ---------- tradução para português ----------
def nllb(nome):
    from transformers import AutoTokenizer, AutoModelForSeq2SeqLM
    tk = AutoTokenizer.from_pretrained(nome); md = AutoModelForSeq2SeqLM.from_pretrained(nome); r = {}
    for lg, cod in (("en", "eng_Latn"), ("fr", "fra_Latn")):
        tk.src_lang = cod
        for i, f in enumerate(D[lg]):
            x = tk(f["t"], return_tensors="pt")
            y = md.generate(**x, forced_bos_token_id=tk.convert_tokens_to_ids("por_Latn"), max_new_tokens=80, num_beams=4)
            r[f"{lg}{i}"] = tk.batch_decode(y, skip_special_tokens=True)[0]
    return r

def marian(nome, lg, prefixo="", entrada=None):
    from transformers import MarianMTModel, MarianTokenizer
    tk = MarianTokenizer.from_pretrained(nome); md = MarianMTModel.from_pretrained(nome); r = {}
    for i, f in enumerate(D[lg]):
        t = entrada[f"{lg}{i}"] if entrada else f["t"]
        y = md.generate(**tk([prefixo + t], return_tensors="pt", padding=True), max_new_tokens=80, num_beams=4)
        r[f"{lg}{i}"] = tk.batch_decode(y, skip_special_tokens=True)[0]
    return r

for rotulo, fn in (
    ("nllb-200-distilled-600M", lambda: nllb("facebook/nllb-200-distilled-600M")),
    ("opus-mt-tc-big-en-pt (inglês)", lambda: marian("Helsinki-NLP/opus-mt-tc-big-en-pt", "en", ">>pob<< ")),
    ("opus-mt-en-ROMANCE (inglês)", lambda: marian("Helsinki-NLP/opus-mt-en-ROMANCE", "en", ">>pt_br<< ")),
    ("opus-mt-fr-en + tc-big-en-pt (francês, em dois passos)", lambda: marian("Helsinki-NLP/opus-mt-tc-big-en-pt", "fr", ">>pob<< ", marian("Helsinki-NLP/opus-mt-fr-en", "fr"))),
):
    try:
        t0 = time.time(); REL["traducao"][rotulo] = {"saida": fn(), "segundos": round(time.time() - t0)}
    except Exception as e: REL["erros"].append(f"{rotulo}: {traceback.format_exc()[-400:]}")

# ---------- relatório ----------
norm = lambda s: re.sub(r"[^a-zàâçéèêëîïôûùüÿœ' ]", " ", s.lower())
L = ["# Conferência de censura nos modelos", "", "Cada frase de teste tem palavrões típicos de rap. `sim` = o modelo escreveu a palavra inteira; `NÃO` = faltou ou veio com asterisco.", ""]
L.append("## Transcrição (ouvir e escrever)"); L.append("")
for nome, d in REL["transcricao"].items():
    ok = tot = ast = 0; linhas = []
    for lg in ("en", "fr"):
        for i, f in enumerate(D[lg]):
            s = d["saida"].get(f"{lg}{i}");
            if s is None: continue
            a = [x in norm(s) for x in f["alvos"]]; ok += sum(a); tot += len(a); ast += "*" in s
            linhas.append(f"| {lg} {i+1} | {' '.join('sim' if x else 'NÃO' for x in a)} | {'SIM' if '*' in s else 'não'} |")
    L += [f"### Whisper {nome}: {ok} de {tot} palavrões escritos inteiros, {ast} frases com asterisco ({d['segundos']} s)", "", "| frase | palavrões | asterisco |", "|---|---|---|"] + linhas + [""]
L.append("## Tradução para português"); L.append("")
for nome, d in REL["traducao"].items():
    ast = sum("*" in s for s in d["saida"].values())
    L.append(f"- **{nome}**: {len(d['saida'])} frases traduzidas, {ast} com asterisco ({d['segundos']} s). O texto está no bloco embaralhado.")
L += ["", "## Voz usada nas frases", "", ", ".join(sorted(set(REL["voz"].values()))) or "nenhuma", "", "## Erros", ""] + (["- " + e.replace("\n", " ") for e in REL["erros"]] or ["nenhum"])
L += ["", "## Texto completo (embaralhado)", "", "```", base64.b64encode(json.dumps(REL, ensure_ascii=False).encode()).decode(), "```"]
os.makedirs('resultado', exist_ok=True)
open('resultado/relatorio.md', 'w').write("\n".join(L) + "\n")
print("\n".join(L[:40]))
