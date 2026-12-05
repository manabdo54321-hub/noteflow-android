# بيئة البناء (BUILD)

كل حاجة تحت `/tmp` مؤقتة وبتتمسح، فلو الأدوات مش موجودة اتبع خطوات التجهيز تحت. الحاجات دي مش في الريبو، لازم تتعمل مرة في كل بيئة جديدة.

## النسخ المستخدمة (اللي اتبني بها آخر زوج APK: 1.534)

| الحاجة | النسخة | المسار |
| --- | --- | --- |
| JDK | Temurin 17.0.21+9 (17.0.21.1+2 مش موجود في Adoptium API وبيرجع 404) | `/tmp/tools/jdk-17` |
| Gradle | 8.4 | `/tmp/tools/gradle-8.4` |
| Android SDK | platforms `android-34`، build-tools `34.0.0`، platform-tools `37.0.3` | `/tmp/tools/android-sdk` |
| Gradle home (كاش الاعتماديات) | — | `/tmp/gradle-home` (~2.8 جيجا) |

نسخة الجافا الافتراضية على النظام هي 11، والبناء محتاج 17. لازم `source /tmp/env.sh` قبل أي أمر Gradle، وإلا هتفشل بـ"Unsupported class file major version".

## متغيرات البيئة

ملف `/tmp/env.sh`:

```bash
export JAVA_HOME=/tmp/tools/jdk-17
export GRADLE_USER_HOME=/tmp/gradle-home
export ANDROID_HOME=/tmp/tools/android-sdk
export PATH=$JAVA_HOME/bin:/tmp/tools/gradle-8.4/bin:$PATH
```

و`local.properties` في جذر المشروع (مش مرفوع على git):

```properties
sdk.dir=/tmp/tools/android-sdk
```

## تجهيز الأدوات من الصفر

```bash
mkdir -p /tmp/tools && cd /tmp/tools

# 1) JDK 17 (Adoptium/Temurin)
curl -L -o jdk17.tar.gz "$(curl -s 'https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse')"
tar xzf jdk17.tar.gz   # بيطلع مجلد زي jdk-17

# 2) Gradle 8.4
curl -L -o gradle.zip https://services.gradle.org/distributions/gradle-8.4-bin.zip
unzip -q gradle.zip

# 3) Android command line tools + SDK
curl -L -o cmdline.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
mkdir -p cmdline && unzip -q cmdline.zip -d cmdline
yes | cmdline/cmdline-tools/bin/sdkmanager --sdk_root=/tmp/tools/android-sdk --licenses
cmdline/cmdline-tools/bin/sdkmanager --sdk_root=/tmp/tools/android-sdk \
  "platforms;android-34" "build-tools;34.0.0" "platform-tools"

# 4) اكتب env.sh و local.properties زي اللي فوق
```

الريبو فيه `gradlew` و`gradle/wrapper` (8.4-bin)، بس الـwrapper محتاج إنترنت أول مرة ينزّل التوزيعة. لو `gradle` على الـPATH موجود استخدمه مباشرة زي الأوامر تحت.

## أمر البناء الكامل (بيطلع زوج الـAPK)

```bash
source /tmp/env.sh
cd /tmp/noteflow-android
git fetch origin main
git checkout -B main-build origin/main
rm -rf app/build            # مهم لو كنت لسه بدلت فرع

setsid nohup gradle :app:assembleDebug :app:assembleDebugAndroidTest \
  --offline --no-daemon -Dorg.gradle.jvmargs=-Xmx1280m > /tmp/build.log 2>&1 < /dev/null &
disown
```

البناء الكامل بياخد ٤–٦ دقايق، والزوّادة (incremental) حوالي دقيقة، فاستنى على اللوج:

```bash
grep -E "BUILD SUCCESSFUL|BUILD FAILED" /tmp/build.log
```

المخرجات:

```
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
```

الاختبارات (اختياري بس مستحسن قبل أي رفع):

```bash
gradle :app:testDebugUnitTest --offline --no-daemon -Dorg.gradle.jvmargs=-Xmx1280m
```

## رقم الإصدار

`versionCode` و`versionName` بيتحسبوا من عدد الـcommits: `versionName = "1." + git rev-list --count HEAD`، فاسحب `origin/main` الأول قبل البناء وإلا الرقم هيطلع غلط.

## مصايد معروفة

- **متزوّدش `-Xmx` فوق ١٢٨٠م** مع `--no-daemon`: جرّبنا ٢٥٦٠م والـdaemon وقع بـ"Gradle build daemon disappeared unexpectedly".
- **بعد تغيير الفرع** بـ`git checkout` فيه ملفات `.class` قديمة بتخلي `compileDebugKotlin` يفشل بـ`NoSuchFileException` على مسار في `app/build/tmp/kotlin-classes`. الحل: `rm -rf app/build` قبل البناء.
- **أول بناء في بيئة جديدة (كاش فاضي) من غير `--offline`**: بيحتاج إنترنت عشان ينزّل الاعتماديات. `--offline` بيتحط بعد كده.
- **جهاز رامه ~2GB**: استخدم `-Xmx1024m -Pkotlin.compiler.execution.strategy=in-process` (من غير الـflag التاني الـdaemon وقع أول مرة).
- **`--offline`** بيشتغل لأن `/tmp/gradle-home/caches` فيها كل الاعتماديات. لو الكاش اتمسح، شيل `--offline` وخلي البناء ينزّلها.
- **الـandroidTest APK** هو اللي فيه `MigrationOnDeviceTest` (اختبار الترقية 12→15 على جهاز حقيقي). لازم يترفع مع الـapp APK على Test Lab كـinstrumentation run.
- **الرفع على GitHub** من محرر الويب فقط: `https://github.com/manabdo54321-hub/noteflow-android/new/<branch>?filename=<path>` أو `/edit/<branch>/<path>`. شاشة Upload بتغيّر أسماء الملفات، متستخدمهاش.

## إزاي بنرفع على GitHub (من غير توكن)

مفيش توكن ولا SSH key ولا `git push`. الرفع كله من **متصفح سحابي** بجلسة GitHub مسجّلة بحساب `manabdo54321-hub` (اللوجين محفوظ في بروفايل المتصفح، مش في متغير بيئة ولا في ملف في الريبو). الخطوات:

1. `tools cloud_browser_scheduler acquire --config config-b` → بيرجّع `lease_id`.
2. **ملف جديد**: افتح `https://github.com/manabdo54321-hub/noteflow-android/new/<branch>?filename=<path>`، اكتب في مربع "Editing" محتوى الملف، اضغط "Commit changes" → "Commit changes".
3. **تعديل ملف موجود**: نفس الحكاية بس `/edit/<branch>/<path>`.
4. **حذف ملف**: `/delete/<branch>/<path>` → "Commit changes" → تأكيد.
5. **فرع جديد**: صفحة `/branches` → "New branch" → اكتب الاسم → "Create new branch" (بيتفرّع من `main`).
6. **PR**: افتح `https://github.com/manabdo54321-hub/noteflow-android/compare/main...<branch>?expand=1`، املا العنوان والوصف، اضغط "Create pull request".
7. **Merge**: افتح صفحة الـPR، اضغط "Merge pull request" → "Confirm merge". لازم الـCI يبقى أخضر الأول (بياخد ٥–١٥ دقيقة).
8. **التحقق من الرفع**: `https://api.github.com/repos/manabdo54321-hub/noteflow-android/contents/<path>?ref=<branch>` وطابق الـsha أو نزّل الملف من `https://raw.githubusercontent.com/.../<branch>/<path>` وقارنه بالنسخة المحلية.
9. بعد الشغل: `tools cloud_browser_scheduler release --lease-id <id>`.

**مهم:** شاشة `/upload/` بتغيّر أسماء الملفات (بتضيف prefix زي `1-File.kt`)، فمتستخدمهاش؛ استخدم المحرر.

الـclone المحلي بيتعمل بـ`git clone https://github.com/manabdo54321-hub/noteflow-android` (ريبو عام، قراءة بس، من غير credentials)، والـ`git fetch` شغال عادي. الـcommit المحلي بيتعمل بـ`git -c user.email=... -c user.name=... commit` ومش بيترفع؛ الرفع الفعلي هو اللي من المتصفح، وكل ملف = commit منفصل على الفرع.

الـversionCode بيتحسب من عدد الـcommits على الفرع المحلي، فلازم `git fetch origin main` وتشتغل على `origin/main` عشان الرقم يطابق اللي على GitHub.
