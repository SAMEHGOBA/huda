# Building huda

The release APK is built with the Android SDK command line only. There is no Gradle project.

```
aapt2 compile → aapt2 link → javac → d8 → zip classes.dex → zipalign → apksigner sign
```

## What you need

| Tool | Version used for 2.35 – 2.43 |
|---|---|
| JDK | Temurin OpenJDK 17.0.21.1+2 (`javac -source 8 -target 8`) |
| Android build-tools | 34.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`) |
| Android platform jar | `platforms/android-34/android.jar` |
| Shell tools | `zip`, `tar`, `sha256sum`, `unzip`, `stat`, `grep`, `sed` |

`minSdk 26`, `targetSdk 34`.

## Running it

```sh
export HUDA_KS=/path/to/keystore.jks          # signing key — never regenerate it
export HUDA_KS_PASS_FILE=/path/to/pass.txt    # file holding the keystore password
export JAVA_HOME=/path/to/jdk-17
./build.sh
```

Optional overrides: `HUDA_SRC` (tree root, default `/tmp/app`), `HUDA_OUT` (output dir,
default `/downloads`), `HUDA_KEY_PASS_FILE` (only if the key password differs from the store
password — in huda they are the same), `ANDROID_BUILD_TOOLS`, `ANDROID_JAR`.

The script writes `$HUDA_OUT/sadaqa-jariya.apk`, verifies the signature, regenerates
`README-SNAPSHOT.md` with the real version and APK hash, and re-archives the tree as
`$HUDA_OUT/huda-source-<version>.tgz`.

## Releasing

1. Bump `android:versionCode` and `android:versionName` in `AndroidManifest.xml` — this is manual.
2. Run `build.sh`.
3. Publish a GitHub release tagged `v<versionName>` with the APK as an asset. **The release body
   must contain `versionCode: <n>` and `SHA-256: <64 hex>`** — the in-app updater parses exactly
   those two lines, and without them it cannot tell whether an update exists.
4. Commit the updated source tree to the repo, together with the regenerated
   `README-SNAPSHOT.md`. Do **not** commit the `huda-source-<version>.tgz` archive: it is a
   copy of this same tree for offline backup, and putting it inside the tree makes every
   later snapshot bigger than the one before it.

## Things that will bite you

- **RemoteViews accepts a fixed set of views.** A plain `<View>` in a widget layout throws at
  inflate time and the widget renders black with a broken preview. Stick to
  `FrameLayout`, `LinearLayout`, `ImageView`, `TextView`, `Chronometer`, `TextClock`.
- **A widget is drawn at the launcher's cell height, not at the design height.** Design against
  the smallest cell (100–110dp for a 4×2), not the comfortable one.
- **Never stretch a background bitmap with `fitXY`** when it carries a frame: it cannot line up
  with text at any other size. Use a shape drawable as `android:background`.
- The signing key must never be regenerated: a new key means every user has to uninstall first.
