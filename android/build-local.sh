#!/bin/sh
# Montagem rápida sem Gradle (só para testar aqui). O APK oficial é o que o GitHub compila.
set -e
cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
V=$(cat versao.txt)
python3 -I ui/montar.py >/dev/null
rm -rf out && mkdir -p out/classes
grep -v 'tools:node' app/src/main/AndroidManifest.xml | sed 's/<manifest /<manifest package="com.mivoo.organizador" /; s# xmlns:tools="http://schemas.android.com/tools"##' > out/AndroidManifest.xml
javac -nowarn -encoding utf-8 -source 8 -target 8 -bootclasspath $J -d out/classes app/src/main/java/com/mivoo/organizador/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/classes
aapt package -f -M out/AndroidManifest.xml -S app/src/main/res -A app/src/main/assets -I $J --min-sdk-version 30 --target-sdk-version 34 --version-code ${V% *} --version-name ${V#* } -F out/unsigned.apk
(cd out && zip -q unsigned.apk classes.dex)
zipalign -f -p 4 out/unsigned.apk out/aligned.apk
apksigner sign --ks /home/claude/sign/organizador.jks --ks-key-alias organizador --ks-pass file:/home/claude/sign/pass --min-sdk-version 30 --v2-signing-enabled true --out out/Organizador.apk out/aligned.apk
