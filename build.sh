set -e
cd "${HUDA_SRC:-/tmp/app}"
# --- SNAPSHOT: the tree is archived and its README is generated, never hand-written ---
VN=$(grep -o 'android:versionName="[^"]*"' AndroidManifest.xml | head -1 | sed 's/.*="//;s/"$//')
VC=$(grep -o 'android:versionCode="[^"]*"' AndroidManifest.xml | head -1 | sed 's/.*="//;s/"$//')
OUT="${HUDA_OUT:-/downloads}"
SNAP="$OUT/huda-source-${VN}.tgz"
write_readme() {
  cat > README-SNAPSHOT.md <<EOS
# huda — source snapshot ${VN} (versionCode ${VC})

This is the source that produced \`huda-${VN}.apk\`
(SHA-256 ${1:-not recorded}).

Build it with \`build.sh\` at the root of this tree — see \`README-BUILD.md\` for the
toolchain versions and the environment variables it needs.

The signing keystore is deliberately **not** included.

Published releases and what changed in each are in \`CHANGELOG.md\`.
EOS
}
write_readme ""
export JAVA_HOME="${JAVA_HOME:-/tmp/jdk/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="${ANDROID_BUILD_TOOLS:-/tmp/sdk/build-tools/34.0.0}"; AJ="${ANDROID_JAR:-/tmp/sdk/platforms/android-34/android.jar}"
rm -rf build; mkdir -p build/gen build/cls build/res "$OUT"
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $AJ --manifest AndroidManifest.xml -A assets --java build/gen build/res.zip --min-sdk-version 26 --target-sdk-version 34
if ! javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d build/cls $(find src build/gen -name '*.java') > /tmp/javac.log 2>&1; then echo "FATAL: javac failed"; grep -v -i 'warning' /tmp/javac.log | head -40; exit 1; fi
grep -i 'error' /tmp/javac.log || true
$BT/d8 --min-api 26 --lib $AJ --output build $(find build/cls -name '*.class')
cp build/base.apk build/app.apk; (cd build && zip -qj app.apk classes.dex)
$BT/zipalign -f -p 4 build/app.apk build/aligned.apk
# Signing key comes from the environment only. NEVER regenerate it: losing it means every
# user must uninstall before the next install. Nothing secret lives in this file.
: "${HUDA_KS:?set HUDA_KS to the keystore path}"
: "${HUDA_KS_PASS_FILE:?set HUDA_KS_PASS_FILE to a file containing the keystore password}"
[ -f "$HUDA_KS" ] || { echo "FATAL: keystore not found at HUDA_KS"; exit 1; }
[ -f "$HUDA_KS_PASS_FILE" ] || { echo "FATAL: password file not found at HUDA_KS_PASS_FILE"; exit 1; }
# huda's keystore uses the SAME password for the store and for the key, which is why the key
# password defaults to the store password file. A different keystore sets HUDA_KEY_PASS_FILE.
KEYPASS_FILE="${HUDA_KEY_PASS_FILE:-$HUDA_KS_PASS_FILE}"
rm -f $OUT/sadaqa-jariya.apk
$BT/apksigner sign --ks "$HUDA_KS" --ks-pass "file:$HUDA_KS_PASS_FILE" --key-pass "file:$KEYPASS_FILE" --out $OUT/sadaqa-jariya.apk build/aligned.apk
ls -la $OUT/sadaqa-jariya.apk
$BT/apksigner verify --verbose $OUT/sadaqa-jariya.apk | head -3
APKHASH=$(sha256sum $OUT/sadaqa-jariya.apk | cut -d' ' -f1)
write_readme "$APKHASH"
rm -f "$SNAP"
tar czf "$SNAP" -C "$HUDA_SRC" --exclude=build --exclude='*.apk' --exclude='*.jks' --exclude='*.keystore' . || { echo "FATAL: source snapshot failed"; exit 1; }
[ -s "$SNAP" ] || { echo "FATAL: source snapshot missing or empty ($SNAP)"; exit 1; }
echo "snapshot: $SNAP ($(stat -c%s "$SNAP") bytes) sha256 $(sha256sum "$SNAP" | cut -d' ' -f1)"
$BT/aapt2 dump badging $OUT/sadaqa-jariya.apk | head -6
unzip -l $OUT/sadaqa-jariya.apk | tail -12
