#!/bin/bash
# EG.Train native build: aapt2 link + javac + d8 + apksigner, no Gradle.
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
TC="$ROOT/../toolchain"
BT="$TC/bt/android-14"
JDK="$TC/jdk-17.0.21.1+2"
AJAR="$TC/plat/android-34/android.jar"
KS="$ROOT/../private/ks.jks"
PASS="$(cat "$ROOT/../private/ks.pass")"
VC=${1:-40}
VN=${2:-5.0}
OUT=${3:-$ROOT/../out/EG.Train-$VN.apk}
MANIFEST=${4:-$ROOT/AndroidManifest.xml}
LIBS="$ROOT/../fcm/lib"
BUILD="$ROOT/../build-work"
rm -rf "$BUILD"
mkdir -p "$BUILD/cls" "$BUILD/dex" "$BUILD/pkg" "$(dirname "$OUT")"

LIBJARS=$(find "$LIBS" -name '*.jar' 2>/dev/null | sort | tr '\n' ':')

# Off-phone tests run on every build. A red test stops the build here, before anything is packed.
bash "$ROOT/../tests/run-tests.sh" "$ROOT"

"$BT/aapt2" compile "$ROOT/res/values/firebase.xml" -o "$ROOT/c/"

"$BT/aapt2" link --manifest "$MANIFEST" -I "$AJAR" -R "$ROOT"/c/*.flat \
  --min-sdk-version 21 --target-sdk-version 34 --version-code "$VC" --version-name "$VN" \
  --compile-sdk-version-code 35 --custom-package eg.train --java "$BUILD/gen" -o "$BUILD/base.apk"

"$JDK/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn -cp "$AJAR:$LIBJARS" -d "$BUILD/cls" $(find "$ROOT/src" "$BUILD/gen" -name '*.java')

"$JDK/bin/java" -Xmx2g -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 21 --lib "$AJAR" \
  --pg-conf "$ROOT/../fcm/r8.pro" --output "$BUILD/dex" \
  $(find "$BUILD/cls" -name '*.class') $(find "$LIBS" -name '*.jar' 2>/dev/null)

cp -r "$ROOT/assets" "$BUILD/pkg/assets"
python3 - "$BUILD" <<'PY'
import sys, zipfile, os
b = sys.argv[1]
z = zipfile.ZipFile(os.path.join(b, 'base.apk'))
o = zipfile.ZipFile(os.path.join(b, 'unsigned.apk'), 'w', zipfile.ZIP_DEFLATED)
for i in z.infolist():
    o.writestr(i.filename, z.read(i.filename))
for f in sorted(os.listdir(os.path.join(b, 'dex'))):
    if f.endswith('.dex'):
        o.write(os.path.join(b, 'dex', f), f)
for root, _, files in os.walk(os.path.join(b, 'pkg/assets')):
    for f in files:
        full = os.path.join(root, f)
        rel = 'assets/' + os.path.relpath(full, os.path.join(b, 'pkg/assets'))
        o.write(full, rel)
o.close()
PY

python3 "$ROOT/align.py" "$BUILD"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias egt --ks-pass "pass:$PASS" --key-pass "pass:$PASS" --out "$OUT" "$BUILD/aligned.apk"
"$BT/apksigner" verify "$OUT"
"$BT/aapt" dump badging "$OUT" | head -3
echo "built $OUT"
ls -l "$OUT"
