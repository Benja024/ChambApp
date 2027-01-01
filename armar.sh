#!/bin/bash
# Arma el APK en Ubuntu: apt install aapt apksigner zipalign libandroid-23-java dalvik-exchange default-jdk-headless
# Si no hay llave.jks, crea una firma propia (un APK con otra firma no actualiza al oficial).
set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf out
[ -f llave.jks ] || { head -c 18 /dev/urandom | base64 | tr -d '/+=' > clave.txt; keytool -genkeypair -keystore llave.jks -storepass:file clave.txt -alias app -keyalg RSA -keysize 2048 -validity 20000 -dname CN=ChambApp; }
mkdir -p out/c
mkdir -p out/r; aapt package -f -m -M AndroidManifest.xml -S res -I $J -J out/r
javac -nowarn -encoding UTF-8 --release 8 -cp $J -d out/c src/cl/misdias/app/*.java out/r/cl/misdias/app/R.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/c
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -F out/a.apk
(cd out && aapt add a.apk classes.dex >/dev/null)
zipalign -f -p 4 out/a.apk out/b.apk
apksigner sign --ks llave.jks --ks-pass file:clave.txt --out out/ChambApp.apk out/b.apk
apksigner verify --verbose out/ChambApp.apk | head -5
