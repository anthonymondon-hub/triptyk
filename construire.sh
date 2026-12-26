#!/bin/sh
# Construit Triptyk.apk sans Gradle. Ubuntu : apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java openjdk-21-jdk-headless
set -e
cd "$(dirname "$0")"
SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
CLE=${CLE:-triptyk.jks}; MDP=${MDP:-triptyk}
rm -rf build; mkdir -p build/gen build/classes
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I "$SDK" -F build/a.apk
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath "$SDK" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=build/classes.dex build/classes
(cd build && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 build/a.apk build/b.apk
[ -f "$CLE" ] || keytool -genkeypair -keystore "$CLE" -storepass "$MDP" -keypass "$MDP" -alias triptyk -keyalg RSA -keysize 3072 -validity 12000 -dname "CN=Triptyk"
apksigner sign --ks "$CLE" --ks-pass "pass:$MDP" --ks-key-alias triptyk --out Triptyk.apk build/b.apk
echo "Triptyk.apk est prêt."
