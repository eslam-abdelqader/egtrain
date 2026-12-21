#!/bin/bash
# EG.Train build: aapt2 link + javac + d8/R8 + zipalign + apksigner, no Gradle.
#
# Usage: ./build.sh <versionCode> <versionName> [out.apk] [r8]
#   env: JDK, ANDROID_BUILD_TOOLS, ANDROID_JAR, FCM_LIB, KEYSTORE,
#        KEYSTORE_PASS_FILE, KEYSTORE_KEY_PASS_FILE, DATA_FILE, PG_CONF
#
# The script refuses to produce an APK that would fail on a phone: it checks the
# timetable payload, the resource table compression, the alignment, the signing
# certificate, the permission set and the dex surface before it prints a path.
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
JDK="${JDK:-$ROOT/../toolchain/jdk-17.0.21.1+2}"
BT="${ANDROID_BUILD_TOOLS:-$ROOT/../toolchain/android-14}"
AJAR="${ANDROID_JAR:-$ROOT/../toolchain/plat/android-34/android.jar}"
FCM="${FCM_LIB:-$ROOT/../fcm/lib}"
KS="${KEYSTORE:-$ROOT/../private/ks.jks}"
KSPASS="${KEYSTORE_PASS_FILE:-$ROOT/../private/ks.pass}"
KPASS="${KEYSTORE_KEY_PASS_FILE:-$KSPASS}"
VC="${1:?versionCode}"
VN="${2:?versionName}"
OUT="${3:-$ROOT/../out/EG.Train-$VN.apk}"
BUILD="$ROOT/../build-work"
JAVAC="$JDK/bin/javac"; JAVA="$JDK/bin/java"
[ -x "$JAVAC" ] || { JAVAC=javac; JAVA=java; }   # any JDK 11+ works

rm -rf "$BUILD"; mkdir -p "$BUILD/cls" "$BUILD/dex" "$BUILD/pkg" "$(dirname "$OUT")"

# --- gate 1: a decompiler stub compiles fine and only fails on the phone.
if grep -rn "Method not decompiled" "$ROOT/src" >/dev/null 2>&1; then
  echo "BUILD STOPPED: decompiler stub left in the source:" >&2
  grep -rn "Method not decompiled" "$ROOT/src" >&2
  exit 1
fi

# --- gate 2: tests run first; a red test stops the build.
bash "$ROOT/../tests/run-tests.sh" "$ROOT" "$JDK"

# --- resources
"$BT/aapt2" compile --dir "$ROOT/res" -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/base.apk" -I "$AJAR" --manifest "$ROOT/AndroidManifest.xml" \
  -R "$BUILD/res.zip" --auto-add-overlay \
  --min-sdk-version 21 --target-sdk-version 34 --version-code "$VC" --version-name "$VN" \
  --custom-package eg.train --java "$BUILD/gen"

# --- java -> class
LIBS=()
for f in "$FCM"/*.jar; do LIBS+=("$f"); done
for f in "$FCM"/*.aar; do
  n="$(basename "$f" .aar)"
  if unzip -p "$f" classes.jar > "$BUILD/$n-classes.jar" 2>/dev/null; then LIBS+=("$BUILD/$n-classes.jar"); fi
done
LIBJARS="$(IFS=:; echo "${LIBS[*]}")"
"$JAVAC" -encoding UTF-8 -source 8 -target 8 -nowarn -Xlint:-options \
  -bootclasspath "$AJAR" -cp "$AJAR$LIBJARS" -d "$BUILD/cls" \
  $(find "$ROOT/src" "$BUILD/gen" -name '*.java')

# --- dex; "r8" as the 4th argument shrinks (required for a shippable build:
#     an unshrunk dex carries ~180 accessibility API references and Play Protect
#     classifies that as a harmful app).
if [ "${4:-}" = "r8" ]; then
  echo "--- dex with R8 ---"
  "$JAVA" -Xmx1200m -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 21 \
    --lib "$AJAR" --pg-conf "${PG_CONF:-$ROOT/fcm/r8.pro}" --output "$BUILD/dex" \
    $(find "$BUILD/cls" -name '*.class') "${LIBS[@]}"
else
  "$BT/d8" --min-api 21 --lib "$AJAR" --output "$BUILD/dex" $(find "$BUILD/cls" -name '*.class') "${LIBS[@]}"
fi

# --- assets: the offline baseline is generated from the data file, never committed.
DATA_FILE="${DATA_FILE:-$ROOT/../data.json}"
[ -f "$DATA_FILE" ] || { echo "missing data file: $DATA_FILE" >&2; exit 1; }
rm -rf "$BUILD/assets"; mkdir -p "$BUILD/assets"
cp -r "$ROOT/assets/." "$BUILD/assets/"
python3 - "$DATA_FILE" "$BUILD/assets/lines.json" <<'PY'
import json, sys
d = json.load(open(sys.argv[1], encoding='utf-8'))
json.dump({'rev': d['rev'], 'runs': d['runs'], 'lines': d['lines']},
          open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('bundled timetable: rev', d['rev'], len(d['runs']), 'runs')
PY

# --- package: base.apk + classes.dex + assets, resources.arsc stored uncompressed
python3 - "$BUILD" <<'PY'
import sys, zipfile, os
b = sys.argv[1]
z = zipfile.ZipFile(os.path.join(b, 'base.apk'))
o = zipfile.ZipFile(os.path.join(b, 'unsigned.apk'), 'w', zipfile.ZIP_DEFLATED)
for i in z.infolist():
    data = z.read(i.filename)
    if i.filename == 'resources.arsc':
        # Android 11+ refuses to install an APK whose resource table is deflated;
        # the phone only says "App not installed".
        info = zipfile.ZipInfo(i.filename, date_time=(1980, 1, 1, 0, 0, 0))
        info.compress_type = zipfile.ZIP_STORED
        info.external_attr = 0o644 << 16
        o.writestr(info, data)
    else:
        o.writestr(i.filename, data)
for f in sorted(os.listdir(os.path.join(b, 'dex'))):
    if f.endswith('.dex'):
        o.write(os.path.join(b, 'dex', f), f)
assets = os.path.join(b, 'assets')
for r, _, files in os.walk(assets):
    for f in files:
        p = os.path.join(r, f)
        o.write(p, 'assets/' + os.path.relpath(p, assets))
o.close()
PY

# --- gate 3: the resource table must be stored
python3 - "$BUILD/unsigned.apk" <<'PY'
import sys, zipfile
i = zipfile.ZipFile(sys.argv[1]).getinfo('resources.arsc')
if i.compress_type != zipfile.ZIP_STORED:
    print('BUILD STOPPED: resources.arsc is compressed; Android 11+ will refuse to install', file=sys.stderr)
    raise SystemExit(1)
print('resources.arsc: stored uncompressed OK')
PY

# --- align, then sign with the project key (same key keeps in-app updates working)
"$BT/zipalign" -p -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "${KEY_ALIAS:-egt}" \
  --ks-pass "file:$KSPASS" --key-pass "file:$KPASS" \
  --out "$OUT" "$BUILD/aligned.apk"
"$BT/apksigner" verify "$OUT"

# --- gates 4+5: certificate, permissions, sdk range, dex surface vs the 1.9.7 reference
ANDROID_BUILD_TOOLS="$BT" bash "$ROOT/../scripts/verify-apk.sh" "$OUT" "$ROOT/../reference/EG.Train-1.9.7.apk"

"$BT/aapt" dump badging "$OUT" | head -3
echo "built $OUT"
ls -l "$OUT"
