#!/bin/bash
# Gate 5 — compare a freshly built APK with the reference 1.9.7 build.
# Every shipped APK must pass: a deflated resources.arsc, a bad alignment, a
# different signing certificate, extra/missing permissions, a different
# SDK range, a bigger accessibility API surface, or a missing manifest/Firebase
# class are all reasons to stop the build instead of shipping it.
#
# Usage: verify-apk.sh <new.apk> <reference.apk>
set -e
APK="${1:?usage: verify-apk.sh <new.apk> <reference.apk>}"
REF="${2:?usage: verify-apk.sh <new.apk> <reference.apk>}"
HERE="$(cd "$(dirname "$0")" && pwd)"
BT="${ANDROID_BUILD_TOOLS:-$HERE/../toolchain/android-14}"
EXPECT_CERT="8a0da2abffa7f8ddc9b92ac522c356669af4de959ec2b96c1707e7f686e0b7a1"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
fail() { echo "BUILD STOPPED: $*" >&2; exit 1; }

[ -f "$APK" ] || fail "missing apk: $APK"
[ -f "$REF" ] || fail "missing reference apk: $REF"

# 1. resources.arsc must be stored uncompressed (Android 11+ refuses otherwise)
python3 - "$APK" <<'PY' || fail "resources.arsc is compressed; Android 11+ will refuse to install"
import sys, zipfile
i = zipfile.ZipFile(sys.argv[1]).getinfo('resources.arsc')
raise SystemExit(0 if i.compress_type == zipfile.ZIP_STORED else 1)
PY

# 2. alignment
"$BT/zipalign" -c 4 "$APK" >/dev/null || fail "zipalign -c 4 failed"

# 3. signing certificate
"$BT/apksigner" verify --print-certs "$APK" 2>/dev/null | grep -qi "$EXPECT_CERT" \
  || fail "signing certificate is not the original EG.Train key ($EXPECT_CERT)"

# 4. permissions identical to the reference, both directions
"$BT/aapt2" dump permissions "$APK" | tail -n +2 | sort > "$TMP/perm_new"
"$BT/aapt2" dump permissions "$REF" | tail -n +2 | sort > "$TMP/perm_ref"
diff -u "$TMP/perm_ref" "$TMP/perm_new" >&2 || fail "permissions differ from the reference build"

# 5. SDK range
"$BT/aapt2" dump badging "$APK" 2>/dev/null | grep -q "sdkVersion:'21'" || fail "minSdkVersion is not 21"
"$BT/aapt2" dump badging "$APK" 2>/dev/null | grep -q "targetSdkVersion:'34'" || fail "targetSdkVersion is not 34"

# 6. dex surface: class count, accessibility API references, required classes
unzip -p "$APK" classes.dex > "$TMP/new.dex"
unzip -p "$REF" classes.dex > "$TMP/ref.dex"
python3 - "$TMP/new.dex" "$TMP/ref.dex" <<'PY'
import re, sys
REQUIRED = [
    'com/google/firebase/components/ComponentDiscoveryService',
    'com/google/firebase/provider/FirebaseInitProvider',
    'com/google/firebase/iid/FirebaseInstanceIdReceiver',
    'com/google/firebase/messaging/FirebaseMessagingService',
    # Firebase Analytics: the registrar and the three classes AndroidManifest.xml names.
    # Without them the SDK is never created and every event is dropped silently.
    'com/google/firebase/analytics/FirebaseAnalytics',
    'com/google/firebase/analytics/connector/internal/AnalyticsConnectorRegistrar',
    'com/google/android/gms/measurement/AppMeasurementReceiver',
    'com/google/android/gms/measurement/AppMeasurementService',
    'com/google/android/gms/measurement/AppMeasurementJobService',
    'eg/train/MainActivity', 'eg/train/UpdateJob',
    'eg/train/TripService', 'eg/train/Fcm', 'eg/train/WidgetConfig',
    'eg/train/WidgetSmall', 'eg/train/WidgetMedium', 'eg/train/WidgetLarge',
]
# A build can have every analytics class and still never upload a single event, because the
# measurement library hands its payloads to the datatransport runtime: without it the SDK logs
# events into a queue that nothing drains. 1.9.27 carries 249 datatransport classes and 40
# cloudmessaging ones; a build assembled from a short library list came out with 6 and 3.
# Keep the floors far below the real counts so ordinary shrinking never trips them.
MIN_PREFIX = {
    'com/google/android/datatransport/': 100,
    'com/google/android/gms/cloudmessaging/': 20,
}
def load(p):
    raw = open(p, 'rb').read()
    txt = raw.decode('latin-1')
    classes = set(re.findall(r'L([A-Za-z0-9_$/]{3,120});', txt))
    acc = sum(1 for chunk in txt.split('\x00') if 'ccessibility' in chunk)
    return classes, acc
new_c, new_acc = load(sys.argv[1])
ref_c, ref_acc = load(sys.argv[2])

def dex_classes(p):
    """(defined, referenced) type descriptors, parsed from the dex header/type_ids/class_defs."""
    import struct
    d = open(p, 'rb').read()
    def uleb(b, i):
        r = s = 0
        while True:
            x = b[i]; i += 1; r |= (x & 0x7f) << s
            if not x & 0x80:
                return r, i
            s += 7
    sid_n, sid_off, tid_n, tid_off, _p1, _p2, _f1, _f2, _m1, _m2, cd_n, cd_off = struct.unpack_from('<12I', d, 56)
    strs = []
    for k in range(sid_n):
        off = struct.unpack_from('<I', d, sid_off + 4 * k)[0]
        _, j = uleb(d, off)
        strs.append(d[j:d.index(b'\x00', j)].decode('utf-8', 'replace'))
    # class_defs store an index into type_ids, not into string_ids
    type_list = [strs[struct.unpack_from('<I', d, tid_off + 4 * k)[0]] for k in range(tid_n)]
    types = set(type_list)
    defined = set(type_list[struct.unpack_from('<I', d, cd_off + 32 * k)[0]] for k in range(cd_n))
    return defined, types

# An R class that the dex references but does not define is a crash on the code path that reads
# it, not a warning. Google's AARs ship R.txt instead of R.class, so a build without the resource
# merge (and the aapt2 --extra-packages R.java) leaves exactly this hole: 1.9.28-test died at
# launch with NoClassDefFoundError: Failed resolution of: Lcom/google/android/gms/common/R$string;
# from FirebaseInitProvider.onCreate. Check every R type, not one known name.
new_def, new_types = dex_classes(sys.argv[1])
dangling = sorted(t for t in new_types if '/R$' in t and t not in new_def)
if dangling:
    print('BUILD STOPPED: R classes referenced by the dex but not defined in it: %s' % ', '.join(dangling),
          file=sys.stderr)
    print('The libraries read their own R fields at runtime; merge the AAR resources and generate '
          'their R.java before shipping.', file=sys.stderr)
    raise SystemExit(1)
print('R classes: all %d referenced R types are defined in the dex'
      % len([t for t in new_types if '/R$' in t]))
print('classes: new %d, reference %d' % (len(new_c), len(ref_c)))
print('accessibility refs: new %d, reference %d (limit 5)' % (new_acc, ref_acc))
missing = [c for c in REQUIRED if c not in new_c]
if missing:
    print('BUILD STOPPED: required classes missing from the dex: %s' % ', '.join(missing), file=sys.stderr)
    raise SystemExit(1)
short = []
for prefix, floor in MIN_PREFIX.items():
    have = sum(1 for c in new_c if c.startswith(prefix))
    if have < floor:
        short.append('%s %d < %d' % (prefix, have, floor))
if short:
    print('BUILD STOPPED: the Firebase upload path is missing (%s); the analytics SDK would '
          'queue events and never send them. Build with the full FCM_LIB set from '
          'BUILD-CONFIG.md.' % '; '.join(short), file=sys.stderr)
    raise SystemExit(1)
if new_acc > 5:
    print('BUILD STOPPED: accessibility API references %d > 5 (Play Protect risk)' % new_acc, file=sys.stderr)
    raise SystemExit(1)
PY

# 7. the update path: the app fetches the APK itself into its own cache, so nothing is
# written to the Downloads folder, and it never installs anything itself
if grep -aq "Landroid/app/DownloadManager;" "$TMP/new.dex"; then
  fail "dex uses the system DownloadManager; the update would be written to the Downloads folder"
fi
# R8 renames the downloader class, so key on its own user-agent literal instead
if ! grep -aq "EG.Train (Android)" "$TMP/new.dex"; then
  fail "dex has no in-app APK downloader; the update download path is missing"
fi
if ! grep -aq "Leg/train/ApkProvider;" "$TMP/new.dex"; then
  fail "dex has no ApkProvider; the verified APK cannot be handed to the installer"
fi
if ! grep -aq "android.intent.action.VIEW" "$TMP/new.dex"; then
  fail "dex has no ACTION_VIEW; the update cannot open the install screen"
fi
if ! grep -aq "application/vnd.android.package-archive" "$TMP/new.dex"; then
  fail "dex does not declare the apk mime type"
fi
"$BT/aapt2" dump xmltree "$APK" --file AndroidManifest.xml > "$TMP/manifest.txt"
grep -q "eg.train.apk" "$TMP/manifest.txt" || fail "manifest has no provider authority eg.train.apk"
grep -q "grantUriPermissions" "$TMP/manifest.txt" || fail "the apk provider does not grant URI permissions"
for symbol in "android.intent.action.INSTALL_PACKAGE" "canRequestPackageInstalls" "MANAGE_UNKNOWN_APP_SOURCES"; do
  if grep -aq "$symbol" "$TMP/new.dex"; then
    fail "dex still references $symbol; the app must not install packages itself"
  fi
done

echo "gate 5 OK: arsc stored, aligned, cert, permissions (11 = reference), sdk 21/34, dex surface, ACTION_VIEW install hand-off"
