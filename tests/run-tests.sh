#!/bin/bash
# Runs the off-phone tests against the app's pure-Java classes.
# build.sh calls this before it packs the APK: a failing test stops the build.
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
APP="${1:-$ROOT/../app}"
JDK="${2:-${JDK:-$ROOT/../toolchain/jdk-17.0.21.1+2}}"
OUT="$ROOT/../build-work/test-cls"
DATA="${DATA_FILE:-$ROOT/../data.json}"

rm -rf "$OUT"
mkdir -p "$OUT"

"$JDK/bin/javac" -encoding UTF-8 -nowarn -cp "$ROOT/json.jar" -d "$OUT" \
  "$APP/src/eg/train/Model.java" \
  "$APP/src/eg/train/Fmt.java" \
  "$APP/src/eg/train/Planner.java" \
  "$APP/src/eg/train/FeedSpec.java" \
  "$APP/src/eg/train/Geo.java" \
  "$APP/src/eg/train/UserCount.java" \
  "$ROOT"/planner/*.java \
  "$ROOT"/data/*.java \
  "$ROOT"/geo/*.java \
  "$ROOT"/user/*.java

echo "--- planner regression ---"
"$JDK/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$OUT:$ROOT/json.jar" eg.train.PlannerRegressionTest

echo "--- governorate table ---"
"$JDK/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$OUT:$ROOT/json.jar" eg.train.GeoTest

echo "--- monthly person count ---"
"$JDK/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$OUT:$ROOT/json.jar" eg.train.UserCountTest

echo "--- feed and data checks ---"
"$JDK/bin/java" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "$OUT:$ROOT/json.jar" eg.train.FeedTest "$DATA"
