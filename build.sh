#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-$HOME/Android/Sdk}"
tools="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
work=$(mktemp -d "${TMPDIR:-/tmp}/matebook-build.XXXXXXXX")
mkdir "$work/classes"
javac --release 11 -d "$work/tests" TagMatch.java TagMatchTest.java
java -cp "$work/tests" org.matebook.tap.TagMatchTest
"$tools/aapt2" compile --dir res -o "$work/res.zip"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml --java "$work" -o "$work/base.apk" "$work/res.zip"
javac --release 11 -cp "$jar" -d "$work/classes" Tap.java TagMatch.java "$work/org/matebook/tap/R.java"
"$tools/d8" --min-api 30 --lib "$jar" --output "$work" "$work"/classes/org/matebook/tap/*.class
(cd "$work" && export TZ=UTC && touch -t 200001010000 classes.dex && zip -Xq base.apk classes.dex)
"$tools/zipalign" -f 4 "$work/base.apk" "$work/aligned.apk"
keys="${XDG_DATA_HOME:-$HOME/.local/share}/matebook-tap"
mkdir -p "$keys"
if [[ ! -e "$keys/signing.p12" && ! -e "$keys/pass" ]]; then
    openssl rand -hex 32 > "$keys/pass"
    keytool -genkeypair -keystore "$keys/signing.p12" -storepass:file "$keys/pass" -alias tap -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=MateBook Tap"
fi
"$tools/apksigner" sign --ks "$keys/signing.p12" --ks-pass "file:$keys/pass" --out MateBookTap.apk "$work/aligned.apk"
"$tools/apksigner" verify --verbose MateBookTap.apk
"$tools/aapt" dump permissions MateBookTap.apk
permissions=$("$tools/aapt" dump permissions MateBookTap.apk | grep '^uses-permission')
if [[ "$permissions" != "uses-permission: name='android.permission.NFC'" ]]; then
    echo "Unexpected permissions in MateBookTap.apk" >&2
    exit 1
fi
