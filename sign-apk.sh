#!/usr/bin/env bash
# Sign a CI-built release APK with the offline release key.
# Usage: ./sign-apk.sh <ci-output dir> <swimtimer-release.jks> <output.apk>
# Prompts for the keystore password. Fetch the CI outputs with:
#   git fetch origin ci-output && mkdir ci && git archive origin/ci-output | tar -x -C ci
set -euo pipefail
DIR="$1"; KS="$2"; OUT="$3"
read -rsp "Keystore password: " PW; echo
LD_LIBRARY_PATH="$DIR/lib64" "$DIR/zipalign" -P 16 -f 4 "$DIR/app-release-unsigned.apk" /tmp/aligned.apk
java -jar "$DIR/apksigner.jar" sign --ks "$KS" --ks-key-alias swimtimer --ks-pass "pass:$PW" --key-pass "pass:$PW" --out "$OUT" /tmp/aligned.apk
java -jar "$DIR/apksigner.jar" verify --print-certs "$OUT"
