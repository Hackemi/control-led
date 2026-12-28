#!/bin/bash
# Genera ControlLED.apk sin Gradle. clave.jks firma las actualizaciones: no la borres.
set -e
cd "$(dirname "$0")"
SDK="$LOCALAPPDATA/Android/Sdk"; BT="$SDK/build-tools/36.0.0"; AJ="$SDK/platforms/android-36/android.jar"
J="/c/Program Files/Android/Android Studio/jbr/bin"
rm -rf out; mkdir -p out/cls
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link --java out/gen -o out/base.apk -I "$AJ" --manifest AndroidManifest.xml out/res.zip
"$J/javac" -encoding UTF-8 --release 11 -cp "$AJ" -d out/cls src/doppel/led/*.java out/gen/doppel/led/R.java
"$J/java" -cp out/cls doppel.led.Codigos
"$J/java" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --min-api 33 --lib "$AJ" --output out out/cls/doppel/led/*.class
"$J/jar" uf out/base.apk -C out classes.dex
"$BT/zipalign" -f 4 out/base.apk out/al.apk
[ -f clave.jks ] || "$J/keytool" -genkeypair -keystore clave.jks -alias led -storepass controlled -keyalg RSA -validity 10000 -dname CN=ControlLED
"$J/java" -jar "$BT/lib/apksigner.jar" sign --ks clave.jks --ks-pass pass:controlled --out ControlLED.apk out/al.apk
"$J/java" -jar "$BT/lib/apksigner.jar" verify ControlLED.apk
rm -rf out; ls -l ControlLED.apk
