#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/tools/jdk-17"
JAVA="$JAVA_HOME/bin/java"; JAVAC="$JAVA_HOME/bin/javac"
SDK="$HOME/android-sdk"; BT="$SDK/build-tools/34.0.0"; PLAT="$SDK/platforms/android-34/android.jar"
VERSION="5.2.3"
OUT="MyChat-${VERSION}.apk"
rm -rf build && mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$PLAT" --manifest AndroidManifest.xml --java build/gen \
  build/res.zip --min-sdk-version 23 --target-sdk-version 34 --version-code 26 --version-name "$VERSION"
"$JAVAC" --release 8 -nowarn -cp "$PLAT:libs/zxing-core-3.5.3.jar" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --release --min-api 23 --lib "$PLAT" --output build/dex $(find build/classes -name '*.class') libs/zxing-core-3.5.3.jar
python3 - <<'PY'
import zipfile, shutil
shutil.copy("build/base.apk", "build/unsigned.apk")
with zipfile.ZipFile("build/unsigned.apk", "a", zipfile.ZIP_DEFLATED) as z:
    z.write("build/dex/classes.dex", "classes.dex")
PY
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
if [ ! -f keys/mychat.jks ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore keys/mychat.jks -alias mychat -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass mychat2026 -keypass mychat2026 -dname "CN=My Chat, OU=Natity, O=Natity, L=Xinxiang, ST=Henan, C=CN"
fi
"$BT/apksigner" sign --ks keys/mychat.jks --ks-pass pass:mychat2026 --key-pass pass:mychat2026 \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk
"$BT/apksigner" verify --print-certs "$OUT" | head -4
ls -lh "$OUT"; sha256sum "$OUT"
