#!/bin/bash
# EG.Train build: aapt2 link + javac + d8/R8 + apksigner, no Gradle.
#
# Needs:
#   JDK 17            (env JDK or ../toolchain/jdk-17.0.21.1+2)
#   Android SDK       build-tools (aapt2, d8, apksigner, zipalign) and platform-34/android.jar
#                     (env ANDROID_BUILD_TOOLS / ANDROID_JAR, or ../toolchain/android-14 and
#                      ../toolchain/plat/android-34/android.jar)
#   Firebase jars     firebase-messaging, firebase-common, firebase-installations, play-services-*,
#                     transport-* (env FCM_LIB, default ../fcm/lib with *.aar/*.jar)
#   Signing key       ../private/ks.jks + ../private/ks.pass (the original key, alias egt)
#
# Usage: ./build.sh <versionCode> <versionName> [out.apk]
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
JDK="${JDK:-$ROOT/../toolchain/jdk-17.0.21.1+2}"
BT="${ANDROID_BUILD_TOOLS:-$ROOT/../toolchain/android-14}"
AJAR="${ANDROID_JAR:-$ROOT/../toolchain/plat/android-34/android.jar}"
FCM="${FCM_LIB:-$ROOT/../fcm/lib}"
KS="${KEYSTORE:-$ROOT/../private/ks.jks}"
KSPASS="${KEYSTORE_PASS_FILE:-$ROOT/../private/ks.pass}"
VC="${1:?versionCode}"
VN="${2:?versionName}"
OUT="${3:-$ROOT/../out/EG.Train-$VN.apk}"
BUILD="$ROOT/../build-work"
rm -rf "$BUILD"; mkdir -p "$BUILD/cls" "$BUILD/dex" "$BUILD/pkg" "$(dirname "$OUT")"

# 0. refuse to build from a source tree that still has decompiler stubs.
#    A stub compiles fine and only blows up on the phone, so this gate is not optional.
if grep -rn "Method not decompiled" "$ROOT/src" >/dev/null 2>&1; then
  echo "BUILD STOPPED: decompiler stub(s) left in the source:" >&2
  grep -rn "Method not decompiled" "$ROOT/src" >&2
  echo "Reconstruct them before building." >&2
  exit 1
fi

# 1. tests first: a red test stops the build before anything is packed
bash "$ROOT/../tests/run-tests.sh" "$ROOT"

# 2. resources
"$BT/aapt2" compile --dir "$ROOT/res" -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/base.apk" -I "$AJAR" --manifest "$ROOT/AndroidManifest.xml" \
  -R "$BUILD/res.zip" --auto-add-overlay \
  --min-sdk-version 21 --target-sdk-version 34 --version-code "$VC" --version-name "$VN" \
  --custom-package eg.train --java "$BUILD/gen"

# 3. java -> class
LIB_ARR=()
for f in "$FCM"/*.jar; do LIB_ARR+=("$f"); done
for f in "$FCM"/*.aar; do
  n="$(basename "$f" .aar)"
  if unzip -p "$f" classes.jar > "$BUILD/$n-classes.jar" 2>/dev/null; then LIB_ARR+=("$BUILD/$n-classes.jar"); fi
done
LIBJARS="$(IFS=:; echo "${LIB_ARR[*]}")"
"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$AJAR" -cp "$AJAR$LIBJARS" -d "$BUILD/cls" \
  $(find "$ROOT/src" "$BUILD/gen" -name '*.java')

# 4. dex. "r8" as the 4th argument shrinks and obfuscates with fcm/r8.pro,
#    which is what a shipped build wants; d8 alone leaves ~2.4 MB.
if [ "${4:-}" = "r8" ]; then
  echo "--- dex with R8 ---"
  "$JDK/bin/java" -Xmx2g -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 21 \
    --lib "$AJAR" --pg-conf "${PG_CONF:-$ROOT/fcm/r8.pro}" --output "$BUILD/dex" \
    $(find "$BUILD/cls" -name '*.class') "${LIB_ARR[@]}"
else
  "$BT/d8" --min-api 21 --lib "$AJAR" --output "$BUILD/dex" $(find "$BUILD/cls" -name '*.class') "${LIB_ARR[@]}"
fi

# 5. assets: the bundled timetable is generated from the data file, never committed.
#    Store.load() reads assets/lines.json as the offline baseline and then keeps
#    whichever of (embedded, downloaded) has the higher rev, so a stale embedded
#    copy would leave a fresh install on old data until its first sync.
DATA_FILE="${DATA_FILE:-$ROOT/../data.json}"
[ -f "$DATA_FILE" ] || { echo "missing data file: $DATA_FILE" >&2; exit 1; }
rm -rf "$BUILD/assets"; mkdir -p "$BUILD/assets"
cp -r "$ROOT/assets/." "$BUILD/assets/"
python3 - "$DATA_FILE" "$BUILD/assets/lines.json" <<'PY2'
import json, sys
d = json.load(open(sys.argv[1], encoding='utf-8'))
json.dump({'rev': d['rev'], 'runs': d['runs'], 'lines': d['lines']},
          open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('bundled timetable: rev', d['rev'], len(d['runs']), 'runs')
PY2

# 6. package: base.apk + classes.dex + assets
python3 - "$BUILD" "$ROOT" <<'PY'
import sys, zipfile, os
b, root = sys.argv[1], sys.argv[2]
z = zipfile.ZipFile(os.path.join(b, 'base.apk'))
o = zipfile.ZipFile(os.path.join(b, 'unsigned.apk'), 'w', zipfile.ZIP_DEFLATED)
for i in z.infolist():
    data = z.read(i.filename)
    if i.filename == 'resources.arsc':
        # Android 11+ (targetSdk >= 30) refuses to install an APK whose
        # resources.arsc is deflated: the phone only says "App not installed".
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

# 6b. install-safety gate: a deflated resources.arsc makes every install fail
python3 - "$BUILD/unsigned.apk" <<'PY3'
import sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
i = z.getinfo('resources.arsc')
if i.compress_type != zipfile.ZIP_STORED:
    print('BUILD STOPPED: resources.arsc is compressed; Android 11+ will refuse to install', file=sys.stderr)
    raise SystemExit(1)
print('resources.arsc: stored uncompressed OK')
PY3

# 7. align + sign with the project key (same key = in-app updates keep working)
"$BT/zipalign" -p -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# passwords go in by file: so they never appear on a command line or in a transcript
# separate files: apksigner reads one password line per file
KPASS="${KEYSTORE_KEY_PASS_FILE:-$KSPASS}"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "${KEY_ALIAS:-egt}" \
  --ks-pass "file:$KSPASS" --key-pass "file:$KPASS" \
  --out "$OUT" "$BUILD/aligned.apk"
"$BT/apksigner" verify "$OUT"

# 8. gate 5: compare with the reference 1.9.7 build (arsc, alignment, certificate,
#    permissions, sdk range, accessibility surface, required classes)
ANDROID_BUILD_TOOLS="$BT" bash "$ROOT/../scripts/verify-apk.sh" "$OUT" "$ROOT/../reference/EG.Train-1.9.7.apk"

"$BT/aapt" dump badging "$OUT" | head -3
echo "built $OUT"
ls -l "$OUT"
