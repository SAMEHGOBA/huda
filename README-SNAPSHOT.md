# huda — source snapshot 2.35 (versionCode 46)

This is the source that produced the published `huda-2.35.apk`
(SHA-256 a2a0c952796ed7bf5db342429e93e4a4697534fd5c4bd7e7048e280e47ec2748).

It is **not buildable as-is**: there is no Gradle wrapper in the snapshot, and the
release was built with the Android SDK command line only
(`aapt2 compile/link` → `javac` → `d8` → `zipalign` → `apksigner`).
Drop `src/`, `res/`, `assets/` and `AndroidManifest.xml` into an Android project
with `minSdk 26` / `targetSdk 34` to build it.

The signing keystore is deliberately **not** included.

What changed since 2.34 is in `CHANGELOG.md`.
