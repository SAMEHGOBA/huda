# huda — source snapshot 2.43 (versionCode 54)

This is the source that produced `huda-2.43.apk`
(SHA-256 61d57a3151a404a17d2a221c9a3bf3e3487174505052f805796247d14c09edf4).

It is **not buildable as-is**: there is no Gradle wrapper here, and the release was built
with the Android SDK command line only
(`aapt2 compile/link` → `javac` → `d8` → `zipalign` → `apksigner`).
Drop `src/`, `res/`, `assets/` and `AndroidManifest.xml` into an Android project
with `minSdk 26` / `targetSdk 34` to build it.

The signing keystore is deliberately **not** included.

Published releases and what changed in each are in `CHANGELOG.md`.
