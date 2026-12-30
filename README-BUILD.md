# بناء هدى من الشجرة دي

## اللي محتاجه

- **JDK 17** — السكربت بيترجم بـ`javac -source 8 -target 8`.
- **Android build-tools 34.0.0** — فيه `aapt2` و`d8` و`zipalign` و`apksigner`.
- **`platforms/android-34/android.jar`**.
- **مفيش Gradle ولا Maven.** البناء كله بأدوات الـSDK من سطر الأوامر.

## الخط

`aapt2 compile` → `aapt2 link` → `javac` → `d8` → `zip classes.dex` → `zipalign` → `apksigner sign`

## متغيرات البيئة

| المتغير | الافتراضي | يعني إيه |
|---|---|---|
| `HUDA_SRC` | `/tmp/app` | مكان الشجرة اللي بتتبني |
| `HUDA_OUT` | `/downloads` | مكان الـAPK الناتج والسنابشوت |
| `ANDROID_BUILD_TOOLS` | `/tmp/sdk/build-tools/34.0.0` | مجلد build-tools |
| `ANDROID_JAR` | `/tmp/sdk/platforms/android-34/android.jar` | الـandroid.jar |
| `JAVA_HOME` | `/tmp/jdk/jdk-17.0.21.1+2` | الـJDK |
| `HUDA_KS` | — **إجباري** | مسار الـkeystore للتوقيع |
| `HUDA_KS_PASS_FILE` | — **إجباري** | ملف فيه باسبور الـkeystore |

السكربت بيقف فورًا لو `HUDA_KS` أو `HUDA_KS_PASS_FILE` مش موجودين. المفتاح والباسبور مش في الشجرة ومكانهم مش منها.

## رقم الإصدار

**`versionCode` و`versionName` بيتعدلوا في `AndroidManifest.xml` بإيدك قبل البناء.** مفيش خيار في سطر الأوامر بيغيّرهم، ومفيش `VC=`/`VN=` زي سكربت مكرر. السكربت بيقرا الرقمين من المانيفست ويكتبهم في `README-SNAPSHOT.md`، فلو غيّرت المانيفست اتغيّروا معاه.

## صور المعاينة

`res/drawable-nodpi/prev_*.png` ملفات موجودة في الشجرة. مش بتتولد وقت البناء، ولو ناقصة البناء هيفشل.

## `README-SNAPSHOT.md`

السكربت بيولّده في آخر البناء من رقم الإصدار اللي في المانيفست وهاش الـAPK بعد التوقيع. **مش بيتكتب بإيد**، عشان ميقولش رقم غلط.

## السنابشوت

آخر خطوة بيعمل `huda-source-<الإصدار>.tgz` في `HUDA_OUT`، من غير `build/` ومن غير أي `*.apk` أو `*.jks` أو `*.keystore`.
