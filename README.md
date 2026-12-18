# MateBook Tap

A small Android shortcut for opening LocalSend from an NFC tag on a compatible MateBook. Choose a file or text in another app, tap **Share**, select **MateBook Tap**, then hold the unlocked phone near the laptop's tag. Once LocalSend opens, select the recipient yourself. The **Open LocalSend** button also works without reading a tag.

## Requirements

Use an NFC-capable phone running Android 11 or later and the LocalSend Android app with package ID `org.localsend.localsend_app`. For transfers, run LocalSend on the receiving device and connect both devices to the same local network. The laptop can run any system supported by LocalSend.

## What happens on a tap

The app checks the cached NDEF records for the Huawei handoff MIME type or an HTTP or HTTPS link on `consumer.huawei.com` whose path contains `huaweishare`. Open the app first to use its foreground NFC reader. A match launches LocalSend without following the link. Anyone can copy a tag, so verify the recipient in LocalSend.

The app requests only NFC permission. It forwards shared text and readable `content` URIs to the LocalSend package with temporary read access. It leaves device discovery and file transfers to LocalSend. The app does not implement the Huawei Share protocol.

## Build from source

Use Bash, JDK 27, Android SDK Platform 35, Build Tools 35.0.0, OpenSSL and zip. Set `ANDROID_HOME` to the SDK directory if it lives outside `$HOME/Android/Sdk`.

```sh
./build.sh
```

The script runs eight Java tests, compiles the app, signs `MateBookTap.apk`, verifies the signature and prints the requested permissions. It checks that NFC is the only requested permission. It creates a signing key on first use under `$XDG_DATA_HOME/matebook-tap` or `$HOME/.local/share/matebook-tap`. Keep the key and password private and retain both for updates. Each build replaces the APK in this checkout.

## Verification

Two builds on Linux using the same test key produced identical APK hashes. Both builds passed the NFC recognition tests and Android signature verification. The manifest requested only `android.permission.NFC`. The tests cover MIME matching, host and scheme restrictions, case handling, missing fields and unrelated paths. Physical tag detection, Android share-sheet behavior and end-to-end transfers still need a device test. No APK or signing material is distributed here.

This is an independent utility. It has no affiliation with Huawei or LocalSend.
