# Confere os modelos EXATOS que vão no pacote (os mesmos arquivos que o celular vai usar):
# gera as frases de teste com voz, passa pelo detector de voz + Whisper e vê se os palavrões saem inteiros.
import base64, json, os, subprocess, sys, time, re, wave
import numpy as np, sherpa_onnx

D = json.loads(base64.b64decode(open('testes-ia/frases.b64').read()).decode())
os.makedirs('audio', exist_ok=True)
def fala(texto, lingua, saida):
    voz = {"en": "en_US-lessac-medium", "fr": "fr_FR-siwis-medium"}[lingua]
    try:
        subprocess.run([sys.executable, "-m", "piper.download_voices", voz], check=True, capture_output=True, timeout=300)
        subprocess.run([sys.executable, "-m", "piper", "-m", voz, "-f", saida, "--", texto], check=True, capture_output=True, timeout=120)
        if os.path.getsize(saida) > 2000: return
    except Exception: pass
    subprocess.run(["espeak-ng", "-v", {"en": "en-us", "fr": "fr-fr"}[lingua], "-s", "145", "-w", saida, texto], check=True, timeout=60)
def ler16k(arq):
    w = wave.open(arq); n = w.getnframes(); x = np.frombuffer(w.readframes(n), dtype=np.int16).astype(np.float32) / 32768
    if w.getnchannels() > 1: x = x.reshape(-1, w.getnchannels()).mean(axis=1)
    r = w.getframerate()
    if r != 16000: x = np.interp(np.arange(0, len(x), r / 16000), np.arange(len(x)), x).astype(np.float32)
    return x
for lg in ("en", "fr"):
    for i, f in enumerate(D[lg]): fala(f["t"], lg, f"audio/{lg}{i}.wav")

norm = lambda s: re.sub(r"[^a-zàâçéèêëîïôûùüÿœ' ]", " ", s.lower())
L = ["# Conferência dos pacotes de legenda (os arquivos que vão para o celular)", ""]
bruto = {}
for pasta in sys.argv[1:]:
    achar = lambda fim: next(os.path.join(pasta, n) for n in sorted(os.listdir(pasta)) if n.endswith(fim))
    t0 = time.time(); ok = tot = ast = 0; saidas = {}
    for lg in ("en", "fr"):
        rec = sherpa_onnx.OfflineRecognizer.from_whisper(encoder=achar("encoder.int8.onnx"), decoder=achar("decoder.int8.onnx"), tokens=achar("tokens.txt"), language=lg, task="transcribe", num_threads=4)
        for i, f in enumerate(D[lg]):
            # mesmo caminho do app: o detector de voz corta os trechos e o Whisper escreve cada um
            cfg = sherpa_onnx.VadModelConfig(); cfg.silero_vad.model = achar("vad.onnx"); cfg.silero_vad.threshold = 0.4
            cfg.silero_vad.min_silence_duration = 0.35; cfg.silero_vad.max_speech_duration = 9; cfg.sample_rate = 16000
            vad = sherpa_onnx.VoiceActivityDetector(cfg, buffer_size_in_seconds=60)
            x = ler16k(f"audio/{lg}{i}.wav"); partes = []
            for k in range(0, len(x) - 511, 512): vad.accept_waveform(x[k:k + 512])
            vad.flush()
            while not vad.empty():
                s = rec.create_stream(); s.accept_waveform(16000, vad.front.samples); rec.decode_stream(s); partes.append(s.result.text.strip()); vad.pop()
            txt = " ".join(partes); saidas[f"{lg}{i}"] = txt
            a = [w in norm(txt) for w in f["alvos"]]; ok += sum(a); tot += len(a); ast += "*" in txt
    tam = sum(os.path.getsize(os.path.join(pasta, n)) for n in os.listdir(pasta))
    L.append(f"- **{os.path.basename(pasta)}** ({tam/1e6:.0f} MB): {ok} de {tot} palavrões escritos inteiros, {ast} frases com asterisco, {time.time()-t0:.0f} s para as 16 frases neste servidor.")
    bruto[os.path.basename(pasta)] = saidas
L += ["", "```", base64.b64encode(json.dumps(bruto, ensure_ascii=False).encode()).decode(), "```"]
os.makedirs('resultado', exist_ok=True)
open('resultado/pacotes.md', 'a').write("\n".join(L) + "\n")
print("\n".join(L[:6]))
