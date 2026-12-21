#!/bin/bash
# Runs the off-phone tests against the app's pure-Java classes.
# The build calls this before it packs the APK: a failing test stops the build.
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
APP="${1:-$ROOT/../app-84}"
TC="$ROOT/../toolchain"
JDK="${JDK:-$TC/jdk-17.0.21.1+2}"
OUT="$ROOT/../build-work/test-cls"

rm -rf "$OUT"
mkdir -p "$OUT"

"$JDK/bin/javac" -encoding UTF-8 -nowarn -cp "$ROOT/json.jar" -d "$OUT" \
  "$APP/src/eg/train/Model.java" \
  "$APP/src/eg/train/Fmt.java" \
  "$APP/src/eg/train/Planner.java" \
  "$ROOT"/planner/*.java

echo "--- planner regression ---"
"$JDK/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$OUT:$ROOT/json.jar" eg.train.PlannerRegressionTest
