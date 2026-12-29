# sherpa-onnx: o que existe

Versão: v2.0.4

## Arquivos da versão (aar e java)
```
30287518	sherpa-onnx-2.0.4-rknn.aar
58117176	sherpa-onnx-2.0.4.aar
202123	sherpa-onnx-jvm-2.0.4.jar
14073429	sherpa-onnx-native-lib-linux-aarch64-2.0.4.jar
11421286	sherpa-onnx-native-lib-linux-x64-2.0.4.jar
10254320	sherpa-onnx-native-lib-osx-aarch64-2.0.4.jar
11650054	sherpa-onnx-native-lib-osx-x64-2.0.4.jar
8352549	sherpa-onnx-native-lib-win-arm64-2.0.4.jar
8784831	sherpa-onnx-native-lib-win-x64-2.0.4.jar
42076452	sherpa-onnx-static-link-onnxruntime-2.0.4.aar
25553463	sherpa-onnx-v2.0.4-android-aarch64-termux-shared.tar.bz2
45951873	sherpa-onnx-v2.0.4-axcl-linux-aarch64-shared.tar.bz2
43409558	sherpa-onnx-v2.0.4-axera-ax620q-linux-aarch64-shared.tar.bz2
43409646	sherpa-onnx-v2.0.4-axera-ax630c-linux-aarch64-shared.tar.bz2
43408549	sherpa-onnx-v2.0.4-axera-ax650-linux-aarch64-shared.tar.bz2
13605581	sherpa-onnx-v2.0.4-linux-aarch64-jni.tar.bz2
13572156	sherpa-onnx-v2.0.4-linux-aarch64-shared-cpu-lib.tar.bz2
43867763	sherpa-onnx-v2.0.4-linux-aarch64-shared-cpu.tar.bz2
21569423	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.11.0-lib.tar.bz2
51871503	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.11.0.tar.bz2
42581650	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.16.0-lib.tar.bz2
72973839	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.16.0.tar.bz2
55183407	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.18.0-lib.tar.bz2
85541897	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.18.0.tar.bz2
54255965	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.18.1-lib.tar.bz2
84612509	sherpa-onnx-v2.0.4-linux-aarch64-shared-gpu-onnxruntime-1.18.1.tar.bz2
23947180	sherpa-onnx-v2.0.4-linux-aarch64-static-lib.tar.bz2
386366091	sherpa-onnx-v2.0.4-linux-aarch64-static.tar.bz2
43864266	sherpa-onnx-v2.0.4-rknn-linux-aarch64-shared.tar.bz2
371870856	sherpa-onnx-v2.0.4-rknn-linux-aarch64-static.tar.bz2
```

## Modelos (whisper, vad, separação, redução de ruído)
```
--- asr-models
677661	fire_red_vad.int8.onnx
2312315	fire_red_vad.onnx
208576005	sherpa-onnx-whisper-base.en.tar.bz2
207557382	sherpa-onnx-whisper-base.tar.bz2
576607838	sherpa-onnx-whisper-distil-large-v2.tar.bz2
528659059	sherpa-onnx-whisper-distil-large-v3.5.tar.bz2
529350808	sherpa-onnx-whisper-distil-large-v3.tar.bz2
1007278599	sherpa-onnx-whisper-distil-medium.en.tar.bz2
453710017	sherpa-onnx-whisper-distil-small.en.tar.bz2
1068482488	sherpa-onnx-whisper-large-v3.tar.bz2
686537184	sherpa-onnx-whisper-medium-aishell.tar.bz2
1905872689	sherpa-onnx-whisper-medium.en.tar.bz2
1931372882	sherpa-onnx-whisper-medium.tar.bz2
635693775	sherpa-onnx-whisper-small.en.tar.bz2
639387718	sherpa-onnx-whisper-small.tar.bz2
118071777	sherpa-onnx-whisper-tiny.en.tar.bz2
116204861	sherpa-onnx-whisper-tiny.tar.bz2
563790207	sherpa-onnx-whisper-turbo.tar.bz2
212860	silero_vad.int8.onnx
643854	silero_vad.onnx
1807522	silero_vad_v4.onnx
2313101	silero_vad_v5.onnx
129534	ten-vad.int8.onnx
332211	ten-vad.onnx
1920044	test_silero_vad.wav
--- source-separation-models
35271738	sherpa-onnx-spleeter-2stems-fp16.tar.bz2
48623481	sherpa-onnx-spleeter-2stems-int8.tar.bz2
74682545	sherpa-onnx-spleeter-2stems.tar.bz2
--- speech-enhancement-models
10249356	dpdfnet2.onnx
10596848	dpdfnet2_48khz_hr.onnx
11707436	dpdfnet4.onnx
14623619	dpdfnet8.onnx
8791035	dpdfnet_baseline.onnx
535638	gtcrn_simple.onnx
```

## Dentro de sherpa-onnx-2.0.4.aar
```
203 AndroidManifest.xml
263418 classes.jar
22249560 jni/arm64-v8a/libonnxruntime.so
6535656 jni/arm64-v8a/libsherpa-onnx-c-api.so
1490296 jni/arm64-v8a/libsherpa-onnx-cxx-api.so
6957408 jni/arm64-v8a/libsherpa-onnx-jni.so
15359592 jni/armeabi-v7a/libonnxruntime.so
4654772 jni/armeabi-v7a/libsherpa-onnx-c-api.so
987932 jni/armeabi-v7a/libsherpa-onnx-cxx-api.so
4966292 jni/armeabi-v7a/libsherpa-onnx-jni.so
26491148 jni/x86/libonnxruntime.so
7322284 jni/x86/libsherpa-onnx-c-api.so
1439812 jni/x86/libsherpa-onnx-cxx-api.so
7749796 jni/x86/libsherpa-onnx-jni.so
25581120 jni/x86_64/libonnxruntime.so
7160104 jni/x86_64/libsherpa-onnx-c-api.so
1493464 jni/x86_64/libsherpa-onnx-cxx-api.so
7548728 jni/x86_64/libsherpa-onnx-jni.so
```

## Manifesto da biblioteca
```
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.k2fsa.sherpa.onnx" >

    <uses-sdk android:minSdkVersion="21" />

</manifest>```

## Todas as classes
```
com/k2fsa/sherpa/onnx/AlignmentInterval com/k2fsa/sherpa/onnx/AlignmentTier com/k2fsa/sherpa/onnx/AudioEvent com/k2fsa/sherpa/onnx/AudioTagging com/k2fsa/sherpa/onnx/AudioTaggingConfig com/k2fsa/sherpa/onnx/AudioTaggingKt com/k2fsa/sherpa/onnx/AudioTaggingModelConfig com/k2fsa/sherpa/onnx/DenoisedAudio com/k2fsa/sherpa/onnx/EndpointConfig com/k2fsa/sherpa/onnx/EndpointRule com/k2fsa/sherpa/onnx/FastClusteringConfig com/k2fsa/sherpa/onnx/FeatureConfig com/k2fsa/sherpa/onnx/FeatureConfigKt com/k2fsa/sherpa/onnx/ForcedAligner com/k2fsa/sherpa/onnx/ForcedAlignerConfig com/k2fsa/sherpa/onnx/ForcedAlignmentOptions com/k2fsa/sherpa/onnx/ForcedAlignmentResult com/k2fsa/sherpa/onnx/GeneratedAudio com/k2fsa/sherpa/onnx/GenerationConfig com/k2fsa/sherpa/onnx/HomophoneReplacerConfig com/k2fsa/sherpa/onnx/KaldiModelConfig com/k2fsa/sherpa/onnx/KeywordSpotter com/k2fsa/sherpa/onnx/KeywordSpotterConfig com/k2fsa/sherpa/onnx/KeywordSpotterKt com/k2fsa/sherpa/onnx/KeywordSpotterResult com/k2fsa/sherpa/onnx/OfflineCanaryModelConfig com/k2fsa/sherpa/onnx/OfflineCohereTranscribeModelConfig com/k2fsa/sherpa/onnx/OfflineCtcFstDecoderConfig com/k2fsa/sherpa/onnx/OfflineDolphinModelConfig com/k2fsa/sherpa/onnx/OfflineFireRedAsrCtcModelConfig com/k2fsa/sherpa/onnx/OfflineFireRedAsrModelConfig com/k2fsa/sherpa/onnx/OfflineFunAsrNanoModelConfig com/k2fsa/sherpa/onnx/OfflineMedAsrCtcModelConfig com/k2fsa/sherpa/onnx/OfflineModelConfig com/k2fsa/sherpa/onnx/OfflineMoonshineModelConfig com/k2fsa/sherpa/onnx/OfflineNemoEncDecCtcModelConfig com/k2fsa/sherpa/onnx/OfflineOmnilingualAsrCtcModelConfig com/k2fsa/sherpa/onnx/OfflineParaformerModelConfig com/k2fsa/sherpa/onnx/OfflinePunctuation com/k2fsa/sherpa/onnx/OfflinePunctuationConfig com/k2fsa/sherpa/onnx/OfflinePunctuationModelConfig com/k2fsa/sherpa/onnx/OfflineQwen3AsrModelConfig com/k2fsa/sherpa/onnx/OfflineRecognizer com/k2fsa/sherpa/onnx/OfflineRecognizerConfig com/k2fsa/sherpa/onnx/OfflineRecognizerKt com/k2fsa/sherpa/onnx/OfflineRecognizerResult com/k2fsa/sherpa/onnx/OfflineSenseVoiceModelConfig com/k2fsa/sherpa/onnx/OfflineSpeakerDiarization com/k2fsa/sherpa/onnx/OfflineSpeakerDiarizationConfig com/k2fsa/sherpa/onnx/OfflineSpeakerDiarizationSegment com/k2fsa/sherpa/onnx/OfflineSpeakerSegmentationModelConfig com/k2fsa/sherpa/onnx/OfflineSpeakerSegmentationPyannoteModelConfig com/k2fsa/sherpa/onnx/OfflineSpeechDenoiser com/k2fsa/sherpa/onnx/OfflineSpeechDenoiserConfig com/k2fsa/sherpa/onnx/OfflineSpeechDenoiserDpdfNetModelConfig com/k2fsa/sherpa/onnx/OfflineSpeechDenoiserGtcrnModelConfig com/k2fsa/sherpa/onnx/OfflineSpeechDenoiserModelConfig com/k2fsa/sherpa/onnx/OfflineSpeechDenoiserVoxLockModelConfig com/k2fsa/sherpa/onnx/OfflineStream com/k2fsa/sherpa/onnx/OfflineTransducerModelConfig com/k2fsa/sherpa/onnx/OfflineTts com/k2fsa/sherpa/onnx/OfflineTtsConfig com/k2fsa/sherpa/onnx/OfflineTtsKittenModelConfig com/k2fsa/sherpa/onnx/OfflineTtsKokoroModelConfig com/k2fsa/sherpa/onnx/OfflineTtsMatchaModelConfig com/k2fsa/sherpa/onnx/OfflineTtsModelConfig com/k2fsa/sherpa/onnx/OfflineTtsPocketModelConfig com/k2fsa/sherpa/onnx/OfflineTtsSupertonicModelConfig com/k2fsa/sherpa/onnx/OfflineTtsVitsModelConfig com/k2fsa/sherpa/onnx/OfflineTtsZipVoiceModelConfig com/k2fsa/sherpa/onnx/OfflineW2vBertCtcModelConfig com/k2fsa/sherpa/onnx/OfflineWenetCtcModelConfig com/k2fsa/sherpa/onnx/OfflineWhisperModelConfig com/k2fsa/sherpa/onnx/OfflineZipformerAudioTaggingModelConfig com/k2fsa/sherpa/onnx/OfflineZipformerCtcModelConfig com/k2fsa/sherpa/onnx/OnlineCtcFstDecoderConfig com/k2fsa/sherpa/onnx/OnlineLMConfig com/k2fsa/sherpa/onnx/OnlineModelConfig com/k2fsa/sherpa/onnx/OnlineNeMoCtcModelConfig com/k2fsa/sherpa/onnx/OnlineParaformerModelConfig com/k2fsa/sherpa/onnx/OnlinePunctuation com/k2fsa/sherpa/onnx/OnlinePunctuationConfig com/k2fsa/sherpa/onnx/OnlinePunctuationModelConfig com/k2fsa/sherpa/onnx/OnlineRecognizer com/k2fsa/sherpa/onnx/OnlineRecognizerConfig com/k2fsa/sherpa/onnx/OnlineRecognizerKt com/k2fsa/sherpa/onnx/OnlineRecognizerResult com/k2fsa/sherpa/onnx/OnlineSpeechDenoiser com/k2fsa/sherpa/onnx/OnlineSpeechDenoiserConfig com/k2fsa/sherpa/onnx/OnlineStream com/k2fsa/sherpa/onnx/OnlineToneCtcModelConfig com/k2fsa/sherpa/onnx/OnlineTransducerModelConfig com/k2fsa/sherpa/onnx/OnlineZipformer2CtcModelConfig com/k2fsa/sherpa/onnx/QnnConfig com/k2fsa/sherpa/onnx/SileroVadModelConfig com/k2fsa/sherpa/onnx/SpeakerEmbeddingExtractor com/k2fsa/sherpa/onnx/SpeakerEmbeddingExtractorConfig com/k2fsa/sherpa/onnx/SpeakerEmbeddingManager com/k2fsa/sherpa/onnx/SpeakerKt com/k2fsa/sherpa/onnx/SpeakerRecognition com/k2fsa/sherpa/onnx/SpeechSegment com/k2fsa/sherpa/onnx/SpokenLanguageIdentification com/k2fsa/sherpa/onnx/SpokenLanguageIdentificationConfig com/k2fsa/sherpa/onnx/SpokenLanguageIdentificationKt com/k2fsa/sherpa/onnx/SpokenLanguageIdentificationWhisperConfig com/k2fsa/sherpa/onnx/TenVadModelConfig com/k2fsa/sherpa/onnx/TtsKt com/k2fsa/sherpa/onnx/Vad com/k2fsa/sherpa/onnx/VadKt com/k2fsa/sherpa/onnx/VadModelConfig com/k2fsa/sherpa/onnx/VersionInfo com/k2fsa/sherpa/onnx/WaveData com/k2fsa/sherpa/onnx/WaveReader 
```

## Assinaturas
```
public final class com.k2fsa.sherpa.onnx.OfflineRecognizer {
  public static final com.k2fsa.sherpa.onnx.OfflineRecognizer$Companion Companion;
  public com.k2fsa.sherpa.onnx.OfflineRecognizer(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.OfflineRecognizerConfig);
  public com.k2fsa.sherpa.onnx.OfflineRecognizer(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.OfflineRecognizerConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.OfflineRecognizerConfig getConfig();
  protected final void finalize();
  public final void release();
  public final com.k2fsa.sherpa.onnx.OfflineStream createStream();
  public final com.k2fsa.sherpa.onnx.OfflineStream createStream(java.lang.String);
  public final com.k2fsa.sherpa.onnx.OfflineRecognizerResult getResult(com.k2fsa.sherpa.onnx.OfflineStream);
  public final void decode(com.k2fsa.sherpa.onnx.OfflineStream);
  public final void setConfig(com.k2fsa.sherpa.onnx.OfflineRecognizerConfig);
  public static final native void prependAdspLibraryPath(java.lang.String);
  static {};
}

public final class com.k2fsa.sherpa.onnx.OfflineRecognizerConfig {
  public com.k2fsa.sherpa.onnx.OfflineRecognizerConfig(com.k2fsa.sherpa.onnx.FeatureConfig, com.k2fsa.sherpa.onnx.OfflineModelConfig, com.k2fsa.sherpa.onnx.HomophoneReplacerConfig, java.lang.String, int, java.lang.String, float, java.lang.String, java.lang.String, float, com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig);
  public com.k2fsa.sherpa.onnx.OfflineRecognizerConfig(com.k2fsa.sherpa.onnx.FeatureConfig, com.k2fsa.sherpa.onnx.OfflineModelConfig, com.k2fsa.sherpa.onnx.HomophoneReplacerConfig, java.lang.String, int, java.lang.String, float, java.lang.String, java.lang.String, float, com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.FeatureConfig getFeatConfig();
  public final void setFeatConfig(com.k2fsa.sherpa.onnx.FeatureConfig);
  public final com.k2fsa.sherpa.onnx.OfflineModelConfig getModelConfig();
  public final void setModelConfig(com.k2fsa.sherpa.onnx.OfflineModelConfig);
  public final com.k2fsa.sherpa.onnx.HomophoneReplacerConfig getHr();
  public final void setHr(com.k2fsa.sherpa.onnx.HomophoneReplacerConfig);
  public final java.lang.String getDecodingMethod();
  public final void setDecodingMethod(java.lang.String);
  public final int getMaxActivePaths();
  public final void setMaxActivePaths(int);
  public final java.lang.String getHotwordsFile();
  public final void setHotwordsFile(java.lang.String);
  public final float getHotwordsScore();
  public final void setHotwordsScore(float);
  public final java.lang.String getRuleFsts();
  public final void setRuleFsts(java.lang.String);
  public final java.lang.String getRuleFars();
  public final void setRuleFars(java.lang.String);
  public final float getBlankPenalty();
  public final void setBlankPenalty(float);
  public final com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig getCtcFstDecoderConfig();
  public final void setCtcFstDecoderConfig(com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig);
  public final com.k2fsa.sherpa.onnx.FeatureConfig component1();
  public final com.k2fsa.sherpa.onnx.OfflineModelConfig component2();
  public final com.k2fsa.sherpa.onnx.HomophoneReplacerConfig component3();
  public final java.lang.String component4();
  public final int component5();
  public final java.lang.String component6();
  public final float component7();
  public final java.lang.String component8();
  public final java.lang.String component9();
  public final float component10();
  public final com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig component11();
  public final com.k2fsa.sherpa.onnx.OfflineRecognizerConfig copy(com.k2fsa.sherpa.onnx.FeatureConfig, com.k2fsa.sherpa.onnx.OfflineModelConfig, com.k2fsa.sherpa.onnx.HomophoneReplacerConfig, java.lang.String, int, java.lang.String, float, java.lang.String, java.lang.String, float, com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig);
  public static com.k2fsa.sherpa.onnx.OfflineRecognizerConfig copy$default(com.k2fsa.sherpa.onnx.OfflineRecognizerConfig, com.k2fsa.sherpa.onnx.FeatureConfig, com.k2fsa.sherpa.onnx.OfflineModelConfig, com.k2fsa.sherpa.onnx.HomophoneReplacerConfig, java.lang.String, int, java.lang.String, float, java.lang.String, java.lang.String, float, com.k2fsa.sherpa.onnx.OfflineCtcFstDecoderConfig, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineRecognizerConfig();
}

public final class com.k2fsa.sherpa.onnx.OfflineModelConfig {
  public com.k2fsa.sherpa.onnx.OfflineModelConfig(com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig, com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig, com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig, com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig, com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig, com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig, com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig, com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig, com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig, com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig, com.k2fsa.sherpa.onnx.KaldiModelConfig, java.lang.String, int, boolean, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String);
  public com.k2fsa.sherpa.onnx.OfflineModelConfig(com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig, com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig, com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig, com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig, com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig, com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig, com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig, com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig, com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig, com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig, com.k2fsa.sherpa.onnx.KaldiModelConfig, java.lang.String, int, boolean, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig getTransducer();
  public final void setTransducer(com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig getParaformer();
  public final void setParaformer(com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig getWhisper();
  public final void setWhisper(com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig getFireRedAsr();
  public final void setFireRedAsr(com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig getMoonshine();
  public final void setMoonshine(com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig getNemo();
  public final void setNemo(com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig getSenseVoice();
  public final void setSenseVoice(com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig getDolphin();
  public final void setDolphin(com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig getZipformerCtc();
  public final void setZipformerCtc(com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig getWenetCtc();
  public final void setWenetCtc(com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig getOmnilingual();
  public final void setOmnilingual(com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig getMedasr();
  public final void setMedasr(com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig getFunasrNano();
  public final void setFunasrNano(com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig getQwen3Asr();
  public final void setQwen3Asr(com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig getFireRedAsrCtc();
  public final void setFireRedAsrCtc(com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig getCanary();
  public final void setCanary(com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig getCohereTranscribe();
  public final void setCohereTranscribe(com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig getW2vBertCtc();
  public final void setW2vBertCtc(com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig);
  public final com.k2fsa.sherpa.onnx.KaldiModelConfig getKaldi();
  public final void setKaldi(com.k2fsa.sherpa.onnx.KaldiModelConfig);
  public final java.lang.String getTeleSpeech();
  public final void setTeleSpeech(java.lang.String);
  public final int getNumThreads();
  public final void setNumThreads(int);
  public final boolean getDebug();
  public final void setDebug(boolean);
  public final java.lang.String getProvider();
  public final void setProvider(java.lang.String);
  public final java.lang.String getModelType();
  public final void setModelType(java.lang.String);
  public final java.lang.String getTokens();
  public final void setTokens(java.lang.String);
  public final java.lang.String getModelingUnit();
  public final void setModelingUnit(java.lang.String);
  public final java.lang.String getBpeVocab();
  public final void setBpeVocab(java.lang.String);
  public final com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig component1();
  public final com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig component2();
  public final com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig component3();
  public final com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig component4();
  public final com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig component5();
  public final com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig component6();
  public final com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig component7();
  public final com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig component8();
  public final com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig component9();
  public final com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig component10();
  public final com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig component11();
  public final com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig component12();
  public final com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig component13();
  public final com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig component14();
  public final com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig component15();
  public final com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig component16();
  public final com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig component17();
  public final com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig component18();
  public final com.k2fsa.sherpa.onnx.KaldiModelConfig component19();
  public final java.lang.String component20();
  public final int component21();
  public final boolean component22();
  public final java.lang.String component23();
  public final java.lang.String component24();
  public final java.lang.String component25();
  public final java.lang.String component26();
  public final java.lang.String component27();
  public final com.k2fsa.sherpa.onnx.OfflineModelConfig copy(com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig, com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig, com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig, com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig, com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig, com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig, com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig, com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig, com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig, com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig, com.k2fsa.sherpa.onnx.KaldiModelConfig, java.lang.String, int, boolean, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String);
  public static com.k2fsa.sherpa.onnx.OfflineModelConfig copy$default(com.k2fsa.sherpa.onnx.OfflineModelConfig, com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig, com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig, com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrModelConfig, com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig, com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig, com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig, com.k2fsa.sherpa.onnx.OfflineZipformerCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineWenetCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineOmnilingualAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineMedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineFunAsrNanoModelConfig, com.k2fsa.sherpa.onnx.OfflineQwen3AsrModelConfig, com.k2fsa.sherpa.onnx.OfflineFireRedAsrCtcModelConfig, com.k2fsa.sherpa.onnx.OfflineCanaryModelConfig, com.k2fsa.sherpa.onnx.OfflineCohereTranscribeModelConfig, com.k2fsa.sherpa.onnx.OfflineW2vBertCtcModelConfig, com.k2fsa.sherpa.onnx.KaldiModelConfig, java.lang.String, int, boolean, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineModelConfig();
}

public final class com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig {
  public com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig(java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, boolean, boolean, com.k2fsa.sherpa.onnx.QnnConfig);
  public com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig(java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, boolean, boolean, com.k2fsa.sherpa.onnx.QnnConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final java.lang.String getEncoder();
  public final void setEncoder(java.lang.String);
  public final java.lang.String getDecoder();
  public final void setDecoder(java.lang.String);
  public final java.lang.String getLanguage();
  public final void setLanguage(java.lang.String);
  public final java.lang.String getTask();
  public final void setTask(java.lang.String);
  public final int getTailPaddings();
  public final void setTailPaddings(int);
  public final boolean getEnableTokenTimestamps();
  public final void setEnableTokenTimestamps(boolean);
  public final boolean getEnableSegmentTimestamps();
  public final void setEnableSegmentTimestamps(boolean);
  public final com.k2fsa.sherpa.onnx.QnnConfig getQnnConfig();
  public final void setQnnConfig(com.k2fsa.sherpa.onnx.QnnConfig);
  public final java.lang.String component1();
  public final java.lang.String component2();
  public final java.lang.String component3();
  public final java.lang.String component4();
  public final int component5();
  public final boolean component6();
  public final boolean component7();
  public final com.k2fsa.sherpa.onnx.QnnConfig component8();
  public final com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig copy(java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, boolean, boolean, com.k2fsa.sherpa.onnx.QnnConfig);
  public static com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig copy$default(com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig, java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, boolean, boolean, com.k2fsa.sherpa.onnx.QnnConfig, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig();
}

public final class com.k2fsa.sherpa.onnx.OfflineStream {
  public static final com.k2fsa.sherpa.onnx.OfflineStream$Companion Companion;
  public com.k2fsa.sherpa.onnx.OfflineStream(long);
  public final long getPtr();
  public final void setPtr(long);
  public final void acceptWaveform(float[], int);
  public final void setOption(java.lang.String, java.lang.String);
  public final java.lang.String getOption(java.lang.String);
  protected final void finalize();
  public final void release();
  public final void use(kotlin.jvm.functions.Function1<? super com.k2fsa.sherpa.onnx.OfflineStream, kotlin.Unit>);
  static {};
}

public final class com.k2fsa.sherpa.onnx.OfflineRecognizerResult {
  public com.k2fsa.sherpa.onnx.OfflineRecognizerResult(java.lang.String, java.lang.String[], float[], java.lang.String, java.lang.String, java.lang.String, float[], int[]);
  public com.k2fsa.sherpa.onnx.OfflineRecognizerResult(java.lang.String, java.lang.String[], float[], java.lang.String, java.lang.String, java.lang.String, float[], int[], int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final java.lang.String getText();
  public final java.lang.String[] getTokens();
  public final float[] getTimestamps();
  public final java.lang.String getLang();
  public final java.lang.String getEmotion();
  public final java.lang.String getEvent();
  public final float[] getDurations();
  public final int[] getWords();
  public final java.lang.String component1();
  public final java.lang.String[] component2();
  public final float[] component3();
  public final java.lang.String component4();
  public final java.lang.String component5();
  public final java.lang.String component6();
  public final float[] component7();
  public final int[] component8();
  public final com.k2fsa.sherpa.onnx.OfflineRecognizerResult copy(java.lang.String, java.lang.String[], float[], java.lang.String, java.lang.String, java.lang.String, float[], int[]);
  public static com.k2fsa.sherpa.onnx.OfflineRecognizerResult copy$default(com.k2fsa.sherpa.onnx.OfflineRecognizerResult, java.lang.String, java.lang.String[], float[], java.lang.String, java.lang.String, java.lang.String, float[], int[], int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
}

public final class com.k2fsa.sherpa.onnx.FeatureConfig {
  public com.k2fsa.sherpa.onnx.FeatureConfig(int, int, float);
  public com.k2fsa.sherpa.onnx.FeatureConfig(int, int, float, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final int getSampleRate();
  public final void setSampleRate(int);
  public final int getFeatureDim();
  public final void setFeatureDim(int);
  public final float getDither();
  public final void setDither(float);
  public final int component1();
  public final int component2();
  public final float component3();
  public final com.k2fsa.sherpa.onnx.FeatureConfig copy(int, int, float);
  public static com.k2fsa.sherpa.onnx.FeatureConfig copy$default(com.k2fsa.sherpa.onnx.FeatureConfig, int, int, float, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.FeatureConfig();
}

public final class com.k2fsa.sherpa.onnx.Vad {
  public static final com.k2fsa.sherpa.onnx.Vad$Companion Companion;
  public com.k2fsa.sherpa.onnx.Vad(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.VadModelConfig);
  public com.k2fsa.sherpa.onnx.Vad(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.VadModelConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.VadModelConfig getConfig();
  public final void setConfig(com.k2fsa.sherpa.onnx.VadModelConfig);
  protected final void finalize();
  public final void release();
  public final float compute(float[]);
  public final void acceptWaveform(float[]);
  public final boolean empty();
  public final void pop();
  public final com.k2fsa.sherpa.onnx.SpeechSegment front();
  public final void clear();
  public final boolean isSpeechDetected();
  public final void reset();
  public final void flush();
  static {};
}

public final class com.k2fsa.sherpa.onnx.VadModelConfig {
  public com.k2fsa.sherpa.onnx.VadModelConfig(com.k2fsa.sherpa.onnx.SileroVadModelConfig, com.k2fsa.sherpa.onnx.TenVadModelConfig, int, int, java.lang.String, boolean);
  public com.k2fsa.sherpa.onnx.VadModelConfig(com.k2fsa.sherpa.onnx.SileroVadModelConfig, com.k2fsa.sherpa.onnx.TenVadModelConfig, int, int, java.lang.String, boolean, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.SileroVadModelConfig getSileroVadModelConfig();
  public final void setSileroVadModelConfig(com.k2fsa.sherpa.onnx.SileroVadModelConfig);
  public final com.k2fsa.sherpa.onnx.TenVadModelConfig getTenVadModelConfig();
  public final void setTenVadModelConfig(com.k2fsa.sherpa.onnx.TenVadModelConfig);
  public final int getSampleRate();
  public final void setSampleRate(int);
  public final int getNumThreads();
  public final void setNumThreads(int);
  public final java.lang.String getProvider();
  public final void setProvider(java.lang.String);
  public final boolean getDebug();
  public final void setDebug(boolean);
  public final com.k2fsa.sherpa.onnx.SileroVadModelConfig component1();
  public final com.k2fsa.sherpa.onnx.TenVadModelConfig component2();
  public final int component3();
  public final int component4();
  public final java.lang.String component5();
  public final boolean component6();
  public final com.k2fsa.sherpa.onnx.VadModelConfig copy(com.k2fsa.sherpa.onnx.SileroVadModelConfig, com.k2fsa.sherpa.onnx.TenVadModelConfig, int, int, java.lang.String, boolean);
  public static com.k2fsa.sherpa.onnx.VadModelConfig copy$default(com.k2fsa.sherpa.onnx.VadModelConfig, com.k2fsa.sherpa.onnx.SileroVadModelConfig, com.k2fsa.sherpa.onnx.TenVadModelConfig, int, int, java.lang.String, boolean, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.VadModelConfig();
}

public final class com.k2fsa.sherpa.onnx.SileroVadModelConfig {
  public com.k2fsa.sherpa.onnx.SileroVadModelConfig(java.lang.String, float, float, float, int, float);
  public com.k2fsa.sherpa.onnx.SileroVadModelConfig(java.lang.String, float, float, float, int, float, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final java.lang.String getModel();
  public final void setModel(java.lang.String);
  public final float getThreshold();
  public final void setThreshold(float);
  public final float getMinSilenceDuration();
  public final void setMinSilenceDuration(float);
  public final float getMinSpeechDuration();
  public final void setMinSpeechDuration(float);
  public final int getWindowSize();
  public final void setWindowSize(int);
  public final float getMaxSpeechDuration();
  public final void setMaxSpeechDuration(float);
  public final java.lang.String component1();
  public final float component2();
  public final float component3();
  public final float component4();
  public final int component5();
  public final float component6();
  public final com.k2fsa.sherpa.onnx.SileroVadModelConfig copy(java.lang.String, float, float, float, int, float);
  public static com.k2fsa.sherpa.onnx.SileroVadModelConfig copy$default(com.k2fsa.sherpa.onnx.SileroVadModelConfig, java.lang.String, float, float, float, int, float, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.SileroVadModelConfig();
}

public final class com.k2fsa.sherpa.onnx.SpeechSegment {
  public com.k2fsa.sherpa.onnx.SpeechSegment(long, float[]);
  public final long getStart();
  public final float[] getSamples();
}

Error: class not found: com.k2fsa.sherpa.onnx.OfflineSourceSeparation

Error: class not found: com.k2fsa.sherpa.onnx.OfflineSourceSeparationConfig

Error: class not found: com.k2fsa.sherpa.onnx.OfflineSourceSeparationModelConfig

Error: class not found: com.k2fsa.sherpa.onnx.OfflineSourceSeparationSpleeterModelConfig

Error: class not found: com.k2fsa.sherpa.onnx.OfflineSourceSeparationUvrModelConfig

public final class com.k2fsa.sherpa.onnx.OfflineSpeechDenoiser {
  public static final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiser$Companion Companion;
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiser(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiser(android.content.res.AssetManager, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  protected final void finalize();
  public final void release();
  public final com.k2fsa.sherpa.onnx.DenoisedAudio run(float[], int);
  public final int getSampleRate();
  static {};
}

public final class com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig {
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig getModel();
  public final void setModel(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig component1();
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig copy(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig);
  public static com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig copy$default(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserConfig();
}

public final class com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig {
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig, int, boolean, java.lang.String);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig, int, boolean, java.lang.String, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig getGtcrn();
  public final void setGtcrn(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig getDpdfnet();
  public final void setDpdfnet(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig getVoxlock();
  public final void setVoxlock(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig);
  public final int getNumThreads();
  public final void setNumThreads(int);
  public final boolean getDebug();
  public final void setDebug(boolean);
  public final java.lang.String getProvider();
  public final void setProvider(java.lang.String);
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig component1();
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig component2();
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig component3();
  public final int component4();
  public final boolean component5();
  public final java.lang.String component6();
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig copy(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig, int, boolean, java.lang.String);
  public static com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig copy$default(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserDpdfNetModelConfig, com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserVoxLockModelConfig, int, boolean, java.lang.String, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserModelConfig();
}

public final class com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig {
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig(java.lang.String);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig(java.lang.String, int, kotlin.jvm.internal.DefaultConstructorMarker);
  public final java.lang.String getModel();
  public final void setModel(java.lang.String);
  public final java.lang.String component1();
  public final com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig copy(java.lang.String);
  public static com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig copy$default(com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig, java.lang.String, int, java.lang.Object);
  public java.lang.String toString();
  public int hashCode();
  public boolean equals(java.lang.Object);
  public com.k2fsa.sherpa.onnx.OfflineSpeechDenoiserGtcrnModelConfig();
}

public final class com.k2fsa.sherpa.onnx.DenoisedAudio {
  public com.k2fsa.sherpa.onnx.DenoisedAudio(float[], int);
  public final float[] getSamples();
  public final int getSampleRate();
  public final boolean save(java.lang.String);
}

public final class com.k2fsa.sherpa.onnx.WaveReader {
  public static final com.k2fsa.sherpa.onnx.WaveReader$Companion Companion;
  public com.k2fsa.sherpa.onnx.WaveReader();
  static {};
}

public final class com.k2fsa.sherpa.onnx.WaveData {
  public com.k2fsa.sherpa.onnx.WaveData(float[], int);
  public final float[] getSamples();
  public final int getSampleRate();
  public boolean equals(java.lang.Object);
  public int hashCode();
  public final float[] component1();
  public final int component2();
  public final com.k2fsa.sherpa.onnx.WaveData copy(float[], int);
  public static com.k2fsa.sherpa.onnx.WaveData copy$default(com.k2fsa.sherpa.onnx.WaveData, float[], int, int, java.lang.Object);
  public java.lang.String toString();
}

```
