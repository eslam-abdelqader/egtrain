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

# 4. permissions: the reference set minus REQUEST_INSTALL_PACKAGES, and that one must be gone
"$BT/aapt2" dump permissions "$APK" | tail -n +2 | sort > "$TMP/perm_new"
"$BT/aapt2" dump permissions "$REF" | tail -n +2 | grep -v "REQUEST_INSTALL_PACKAGES" | sort > "$TMP/perm_ref"
diff -u "$TMP/perm_ref" "$TMP/perm_new" >&2 || fail "permissions differ from the reference build (minus REQUEST_INSTALL_PACKAGES)"
if grep -q "REQUEST_INSTALL_PACKAGES" "$TMP/perm_new"; then
  fail "REQUEST_INSTALL_PACKAGES is in the manifest; that permission is what gets the app flagged"
fi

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
    'eg/train/MainActivity', 'eg/train/UpdateJob',
    'eg/train/TripService', 'eg/train/Fcm', 'eg/train/WidgetConfig',
    'eg/train/WidgetSmall', 'eg/train/WidgetMedium', 'eg/train/WidgetLarge',
]
def load(p):
    raw = open(p, 'rb').read()
    txt = raw.decode('latin-1')
    classes = set(re.findall(r'L([A-Za-z0-9_$/]{3,120});', txt))
    acc = sum(1 for chunk in txt.split('\x00') if 'ccessibility' in chunk)
    return classes, acc
new_c, new_acc = load(sys.argv[1])
ref_c, ref_acc = load(sys.argv[2])
print('classes: new %d, reference %d' % (len(new_c), len(ref_c)))
print('accessibility refs: new %d, reference %d (limit 5)' % (new_acc, ref_acc))
missing = [c for c in REQUIRED if c not in new_c]
if missing:
    print('BUILD STOPPED: required classes missing from the dex: %s' % ', '.join(missing), file=sys.stderr)
    raise SystemExit(1)
if new_acc > 5:
    print('BUILD STOPPED: accessibility API references %d > 5 (Play Protect risk)' % new_acc, file=sys.stderr)
    raise SystemExit(1)
PY

# 7. the update path must be the system download manager, and never an installer
if ! grep -aq "Landroid/app/DownloadManager;" "$TMP/new.dex"; then
  fail "dex does not reference the system DownloadManager; the update download path is missing"
fi
if ! grep -aq "android.intent.action.VIEW" "$TMP/new.dex"; then
  fail "dex has no ACTION_VIEW; the update cannot open the install screen"
fi
if ! grep -aq "VIEW_DOWNLOADS" "$TMP/new.dex"; then
  fail "dex never opens the Downloads screen; the update notification has nowhere to go"
fi
if grep -aq "eg.train.apk" "$TMP/new.dex"; then
  fail "dex still references the apk provider; the app must not hand an APK to the installer"
fi
for symbol in "android.intent.action.INSTALL_PACKAGE" "canRequestPackageInstalls" "MANAGE_UNKNOWN_APP_SOURCES"; do
  if grep -aq "$symbol" "$TMP/new.dex"; then
    fail "dex still references $symbol; the app must not install packages itself"
  fi
done

echo "gate 5 OK: arsc stored, aligned, cert, permissions (10, no REQUEST_INSTALL_PACKAGES), sdk 21/34, dex surface, notification -> Downloads"
