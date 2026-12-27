#!/bin/sh
# Construit Triptyk.apk sans Gradle. Ubuntu : apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java openjdk-21-jdk-headless
set -e
cd "$(dirname "$0")"
SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
CLE=${CLE:-triptyk.jks}; : "${MDP:?indiquer le mot de passe de la clé : MDP=... ./construire.sh}"
# ESSAI=1 : une appli séparée (fr.triptyk.essai), installable à côté de la vraie.
SUFFIXE=${ESSAI:+--rename-manifest-package fr.triptyk.essai}
rm -rf build; mkdir -p build/gen build/classes
sed ${ESSAI:+-e 's/label="Triptyk"/label="Triptyk essai"/'} -e '' AndroidManifest.xml > build/AndroidManifest.xml
aapt package -f -m -J build/gen -M build/AndroidManifest.xml -S res -A assets -I "$SDK" -F build/a.apk $SUFFIXE
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath "$SDK" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=build/classes.dex build/classes
(cd build && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 build/a.apk build/b.apk
[ -f "$CLE" ] || { echo "Clé $CLE introuvable : sans elle, la mise à jour serait refusée par les téléphones." >&2; exit 1; }
apksigner sign --ks "$CLE" --ks-pass "pass:$MDP" --ks-key-alias triptyk --out Triptyk.apk build/b.apk
echo "Triptyk.apk est prêt."
