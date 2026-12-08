#!/usr/bin/env bash
# ARENA SPEEDO — build script (no Gradle: aapt2 + javac/ECJ + dx + apksigner).
# Usage: app/scripts/build.sh [output.apk]
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
APP="$ROOT/app"
OUT_APK="${1:-$ROOT/ARENA-SPEEDO.apk}"
BT="$APP/build"
TOOLS="$ROOT/tools"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA="$JAVA_HOME/bin/java"
elif [ -x "/usr/lib/jvm/java-17-openjdk-amd64/bin/java" ]; then
  JAVA="/usr/lib/jvm/java-17-openjdk-amd64/bin/java"
  JAVA_HOME="/usr/lib/jvm/java-17-openjdk-amd64"
elif command -v java >/dev/null 2>&1; then
  JAVA="$(command -v java)"
  JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$JAVA")")")"
else
  echo "ERROR: no Java runtime found (set JAVA_HOME)" >&2
  exit 1
fi

AAPT2="$TOOLS/bin/aapt2"
ANDROID_JAR="$TOOLS/framework/android.jar"
ECJ_JAR="$TOOLS/jar/ecj.jar"
DX_JAR="$TOOLS/jar/dx.jar"
APKSIGNER="$TOOLS/jar/apksigner.jar"
KEYSTORE="${KEYSTORE:-$ROOT/keys/arena-speedo.keystore}"
KEY_ALIAS="${KEY_ALIAS:-arena}"
STORE_PASS="${STORE_PASS:-arena123}"
KEY_PASS="${KEY_PASS:-$STORE_PASS}"

echo "== ARENA SPEEDO build"
echo "   java: $JAVA"
rm -rf "$BT"
mkdir -p "$BT/classes" "$BT/res" "$BT/dex" "$BT/apk" "$BT/gen"

echo "== [1/6] resources (aapt2 compile)"
find "$APP/res" -type f | sort > "$BT/res-files.txt"
xargs -a "$BT/res-files.txt" "$AAPT2" compile -o "$BT/res"
if ! ls "$BT/res"/*.flat >/dev/null 2>&1; then
  echo "ERROR: aapt2 compile produced no resources" >&2
  exit 1
fi

echo "== [2/6] link apk"
"$AAPT2" link \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  --min-sdk-version 21 \
  --target-sdk-version 34 \
  --version-code 2 \
  --version-name "1.1" \
  --java "$BT/gen" \
  -o "$BT/apk/base.apk" \
  "$BT"/res/*.flat
[ -f "$BT/apk/base.apk" ] || { echo "ERROR: aapt2 link failed" >&2; exit 1; }

echo "== [3/6] javac (ECJ, Java 6 bytecode)"
find "$APP/src" -name "*.java" | sort > "$BT/src-files.txt"
# IMPORTANT: sources are UTF-8 (Cyrillic UI strings). Without this the JVM's ASCII
# locale turns every non-Latin char into '?' inside the dex.
export LANG="${LANG:-C.UTF-8}" LC_ALL="${LC_ALL:-C.UTF-8}"
xargs -a "$BT/src-files.txt" "$JAVA" -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 \
  -jar "$ECJ_JAR" -source 1.6 -target 1.6 -nowarn -encoding UTF-8 \
  -bootclasspath "$ANDROID_JAR" -d "$BT/classes" > "$BT/ecj.log" 2>&1 || true
grep -E "ERROR in|problems|error" "$BT/ecj.log" | head -40 || true
if [ ! -f "$BT/classes/ru/arena/speedo/MainActivity.class" ]; then
  echo "---- ECJ log ----" >&2
  cat "$BT/ecj.log" >&2
  echo "ERROR: compile failed" >&2
  exit 1
fi

echo "== [4/6] dex (dx)"
# old dx has `public static int main` -> cannot be launched directly; use a tiny reflector
"$JAVA" -jar "$ECJ_JAR" -source 1.6 -target 1.6 -nowarn -bootclasspath "$ANDROID_JAR" -d "$BT" "$TOOLS/lib/DxRunner.java" 2>/dev/null || true
"$JAVA" -cp "$DX_JAR:$BT" DxRunner --dex --output "$BT/dex/classes.dex" "$BT/classes" 2>&1 | tail -5
[ -f "$BT/dex/classes.dex" ] || { echo "ERROR: dex failed" >&2; exit 1; }
# sanity check: Cyrillic UI strings must be real UTF-8 inside the dex, not '?'
python3 - "$BT/dex/classes.dex" <<'PY'
import sys
data = open(sys.argv[1], 'rb').read()
need = "Настройки".encode()
if need not in data:
    sys.exit("ERROR: dex lost Cyrillic strings (encoding bug: source was read as ASCII)")
print("   utf-8 strings ok")
PY

echo "== [5/6] package"
cp "$BT/apk/base.apk" "$BT/apk/app-unsigned.apk"
python3 "$APP/scripts/addzip.py" "$BT/apk/app-unsigned.apk" "$BT/dex/classes.dex"

echo "== [6/6] sign"
mkdir -p "$(dirname "$KEYSTORE")"
if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" -storepass "$STORE_PASS" \
    -keypass "$KEY_PASS" -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=ARENA SPEEDO, OU=Arena, O=Arena, L=Frankfurt, C=DE" 2>/dev/null
  echo "   created keystore $KEYSTORE"
fi
"$JAVA" -jar "$APKSIGNER" sign \
  --ks "$KEYSTORE" --ks-pass "pass:$STORE_PASS" --key-pass "pass:$KEY_PASS" \
  --ks-key-alias "$KEY_ALIAS" --min-sdk-version 21 \
  --out "$OUT_APK" "$BT/apk/app-unsigned.apk"
"$JAVA" -jar "$APKSIGNER" verify --min-sdk-version 21 "$OUT_APK" | head -1
ls -la "$OUT_APK"
echo "OK -> $OUT_APK"
