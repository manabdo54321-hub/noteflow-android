# إصدار NoteFlow — التوقيع والنشر

المستند ده فيه الخطوات اللي تخلي المشروع جاهز ينزل على Google Play. الكود نفسه
بيتبني من غير أي مفتاح، لكن أي نسخة تترفع للمتجر لازم تكون موقّعة بمفتاح ثابت.

## 1. ليه مفتاح توقيع

Google Play بيربط التطبيق بمفتاح التوقيع. لو المفتاح ده ضاع، مفيش تحديث تاني
لنفس التطبيق على المتجر. المفتاح بيتولّد مرة واحدة وبيفضل معاك طول عمر التطبيق.

## 2. توليد المفتاح (مرة واحدة، على جهازك مش على المستودع)

```bash
keytool -genkeypair -v \
  -keystore noteflow-release.jks \
  -alias noteflow \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storetype JKS
```

- الملف ده **مينفعش** يترفع على GitHub. موجود في `.gitignore` بالفعل.
- خزّنه في مكان آمن بره المشروع، واعمل نسخة احتياطية مشفّرة.
- كلمة السر تتخزن في مدير كلمات سر، مش في ملف على الجهاز.

## 3. بناء نسخة موقّعة على جهازك

اعمل ملف `keystore.properties` في جذر المشروع (موجود في `.gitignore`):

```properties
storeFile=/absolute/path/to/noteflow-release.jks
storePassword=كلمة_السر
keyAlias=noteflow
keyPassword=كلمة_السر
```

وبعدين:

```bash
./gradlew assembleRelease
# APK:   app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease
# AAB:   app/build/outputs/bundle/release/app-release.aab   ← ده اللي بيترفع على Play
```

لو `keystore.properties` مش موجود، `assembleRelease` بيكمل ويطلع APK
**غير موقّع** (`app-release-unsigned.apk`). ده مقصود: بيخلّي CI يتأكد إن R8
والـ shrinking شغالين من غير ما يحتاج أي مفتاح.

## 4. التوقيع من GitHub Actions (اختياري)

ضيف الـ secrets دي في `Settings → Secrets and variables → Actions`:

| Secret | القيمة |
| --- | --- |
| `NOTEFLOW_KEYSTORE_BASE64` | ناتج `base64 -w0 noteflow-release.jks` |
| `NOTEFLOW_KEYSTORE_PASSWORD` | كلمة سر الملف |
| `NOTEFLOW_KEY_ALIAS` | `noteflow` |
| `NOTEFLOW_KEY_PASSWORD` | كلمة سر المفتاح |
| `GROQ_API_KEY` | مفتاح Groq بتاع المساعد الذكي |

الـ workflow بيفك الملف تلقائياً لو الـ secret موجود، وبيسيب الـ release غير
موقّع لو مش موجود. من غير `GROQ_API_KEY` المساعد الذكي بيرد بخطأ "مفتاح ناقص".

## 5. رقم الإصدار

- `versionCode` = عدد الكوميتات في `main`، و`versionName` = `1.<الرقم>`.
- الرقم بيزيد لوحده مع كل كوميت، فمش محتاج تفتكره.
- لو البناء اشتغل من غير تاريخ git (مثلاً من zip)، الكود بيرجع لقيمة
  `noteflow.versionCodeFallback` في `gradle.properties` (1000).
- **قاعدة**: رقم الإصدار ممنوع ينزل عن اللي قبله، وإلا Play بيرفض الرفع.

## 6. تشيك ليست قبل كل إصدار

- [ ] `./gradlew :app:lintDebug :app:testDebugUnitTest` أخضر
- [ ] `./gradlew assembleRelease` بيطلع APK من غير أخطاء R8
- [ ] **تجربة APK الـ release على جهاز حقيقي**: R8 بيشيل كود مش مستخدم، فأي
      مشكلة reflection (زي Gson) بتظهر في الـ release بس مش في الـ debug
- [ ] Play Console: تعريف نوع الـ foreground service (`specialUse` / `pomodoro_focus_timer`)
- [ ] تحديث `ROADMAP.md` باللي خلص
