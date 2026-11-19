#!/usr/bin/env bash
# Seeds demo data in target/demo-capture and saves every demo screen to demo-video/assets/screens/.
# A window opens and clicks through the app by itself for about a minute; leave it alone until it closes.
set -euo pipefail
cd "$(dirname "$0")/../.."
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/demo-cp.txt
python3 demo-video/capture/seed.py
CP="target/classes:$(cat target/demo-cp.txt)"
mkdir -p target/demo-capture/classes
javac -d target/demo-capture/classes -cp "$CP" demo-video/capture/Capture.java
OUT="$PWD/demo-video/assets/screens-hd"
PHOTOS="$PWD/demo-video/assets/photos"
rm -rf "$OUT"
cd target/demo-capture
java -cp "classes:../../target/classes:$(cat ../demo-cp.txt)" Capture "$OUT" "$PHOTOS"
