# NoteFlow — Android App

> ملف وصفي لحالة الكود، مش خطة معتمدة. الخطة الحقيقية هي مستند
> «الخطة الاستراتيجية الشاملة — NoteFlow Pro» v3.0 على Google Drive،
> والحالة الفعلية للمراحل موجودة في `ROADMAP.md` جوه المستودع.

## المشروع
- **الاسم:** NoteFlow
- **Package:** com.noteflow.app
- **GitHub:** manabdo54321-hub/noteflow-android
- **Branch:** main

## التقنيات
- Kotlin + Jetpack Compose
- Room (قاعدة البيانات) + Hilt (DI) + KSP
- Navigation Compose
- Coroutines + Flow
- WebView + CodeMirror 6 للمحرر (offline)
- OkHttp + Gson للمساعد الذكي (Groq)
- SensorManager (الوضع الصارم) / RingtoneManager / NotificationManager

## إعدادات البناء (مهم جداً - لا تغير)
- **minSdk:** 26 · **compileSdk:** 34 · **targetSdk:** 34
- **jvmTarget:** 11 · **source/targetCompatibility:** JavaVersion.VERSION_11
- **Compose BOM:** 2023.08.00 · **Kotlin Compiler Extension:** 1.5.8
- **AGP:** 8.2.0 · **Gradle:** 8.4 · **Kotlin:** 1.9.22 · **Hilt:** 2.50 · **Room:** 2.6.1
- **versionCode:** عدد كوميتات `main` (وبيرجع لـ `noteflow.versionCodeFallback` = 1000 لو git مش متاح)
- **versionName:** `1.<versionCode>`
- **release:** R8 (minify + shrinkResources) + `app/proguard-rules.pro`
- **التوقيع:** من `keystore.properties` أو env، والتفاصيل في `RELEASE.md`

## الصلاحيات في AndroidManifest
- INTERNET · VIBRATE · POST_NOTIFICATIONS
- FOREGROUND_SERVICE · FOREGROUND_SERVICE_SPECIAL_USE (خدمة التايمر)
- USE_EXACT_ALARM · ACCESS_NOTIFICATION_POLICY
- WRITE_EXTERNAL_STORAGE (تصدير/استيراد النسخ الاحتياطي)

## الثيم
- **themes.xml:** parent="Theme.AppCompat.DayNight.NoActionBar" (مش android:Theme.DeviceDefault)
- **windowSoftInputMode:** adjustResize
- الألوان: BgColor=#131313 · SurfaceColor=#1C1B1B · SurfaceHigh=#2A2A2A · PrimaryColor=#CABEFF · AccentColor=#8A70FF · TertiaryColor=#75D1FF

## قواعد Android 11 (أخطاء اتحصلت قبل كده)
1. VerifyError لأي Composable أكبر من 150 سطر — لازم يتقسم
2. `Modifier.blur()` مش موجود على Android 11
3. `CompositingStrategy.Offscreen` API 31+ فقط
4. Compose BOM 2024+ ممنوع مع المشروع ده
5. `jvmTarget = "17"` بيعمل VerifyError
6. `DatePickerDefaults.colors(navigationContentColor=)` مش موجود في BOM 2023.08.00
7. `HorizontalDivider` و`Divider` مش موجودين — استخدم `Box(height = 1.dp)`
8. `padding(bottom=)` في Modifier مش صحيح في الـ layouts دي — استخدم `offset(y = (-X).dp)`

## قواعد الكود
- ملف واحد في كل مرة، وأي Composable أكبر من 150 سطر يتقسم
- استخدم `TextFieldValue` بدل `String` لأي TextField محتاج تحكم في الكيرسور
- الفواصل: `SimpleDivider` / `SettingsDivider` (Box مخصص)

## الهيكل الفعلي

### Navigation
- مفيش Bottom Navigation Bar
- `TimerViewModel` بيتشارك على مستوى `AppNavigation`
- Routes: home, notes, note/{noteId}, tasks, timer, stats, settings, search, ai, world, tags, goals, graph

### المسارات المهمة
```
MainActivity.kt · NoteFlowApp.kt · CrashHandler.kt
core/database/AppDatabase.kt          ← version 6 + migrations حقيقية
core/di/AppModule.kt                  ← كل الـ providers + الـ migrations
core/navigation/AppNavigation.kt
core/sound/SoundManager.kt
core/timer/TimerService.kt            ← foreground service للتايمر
core/timer/TimerStateStore.kt         ← حفظ الجلسة (ترجع بعد قتل العملية)
features/backup/MarkdownBackupFormat.kt · NotesBackupManager.kt  ← تصدير/استيراد zip
features/notes/presentation/screens/NoteEditorWebView.kt
features/notes/presentation/screens/NoteDetailScreen.kt
features/home/presentation/HomeScreen.kt
features/timer/presentation/TimerViewModel.kt · screens/TimerScreen.kt
features/graph/presentation/GraphScreen.kt · GraphViewModel.kt
features/ai/**                        ← Groq + AiActionExecutor
ui/components/MarkdownEngine.kt       ← rendering للـ QuickWrite (Kotlin)
ui/components/ObsidianTextEngine.kt · ObsidianToolbar.kt
```

## المحرر (WebView + CodeMirror 6)
- الملفات: `app/src/main/assets/editor.html` · `cm6.bundle.js` (1.1MB offline) · `NoteEditorWebView.kt`
- `NoteFlowBridge` (JavascriptInterface) بيستقبل التغييرات، و`executeCommand` بتبعت أوامر JS
- Live Preview: 25 عنصر Markdown (bold, italic, highlight, code, headings, lists, tasks, links,
  wiki links, embeds, tables, footnotes, tags, comments, callouts...) — بيترندر بعيد عن الكيرسور
  وبيرجع raw لما الكيرسور يدخل جواه
- قاعدة الكيرسور: `sel.from <= to && sel.to >= from`
- تعديل الـ bundle: `cd ~/cm6-build && npx esbuild index.js --bundle --minify --outfile=<repo>/app/src/main/assets/cm6.bundle.js`

## قاعدة البيانات
- **version = 6**
- **migrations حقيقية** في `core/di/AppModule.kt` — مفيش `fallbackToDestructiveMigration`
- entities: NoteEntity, TaskEntity, SessionEntity, AiChatEntity, TagEntity,
  NoteTagCrossRef, TaskTagCrossRef, GoalTagCrossRef, GoalEntity
- أي تغيير في schema لازم migration جديد + رفع رقم الإصدار

## اللي خلص
- المراحل 0–17 (البناء، قاعدة البيانات، الملاحظات، المهام، البومودورو، الربط، إصلاحات Android 11،
  تقسيم الشاشات، HomeScreen، TimerScreen، SmartWrite، ObsidianToolbar، Tags، Goals، CrashLogScreen)
- المراحل A/B/C/C2 (محرر WebView + CodeMirror + Live Preview)
- المرحلة D (Graph بقى WebView + D3 بدل Canvas، و`GraphEngine`/`RenderModels`/`GraphRenderer` اتحذفوا)
- المرحلة 18 (جاهزية الكود): migrations حقيقية، تصدير/استيراد Markdown، خدمة التايمر،
  شاشة إعدادات حقيقية، حذف الكود الميت، أول اختبارات وحدة، CI على كل الفروع

## اللي ناقص
شوف `ROADMAP.md` — أهمها: تجربة الـ release APK على جهاز، Export PDF،
الضوضاء البيضاء (ملفات mp3)، تقسيم HomeScreen/TimerScreen/NoteDetailScreen
(أكبر من 150 سطر)، SearchScreen أعمق.

## أخطاء اتحلت (متكررهاش)
- `MarkdownVisualTransformation` كانت بتحذف الـ prefixes → اتحلت بـ `buildMarkdownAnnotated`
- `OffsetMapping.Identity` كان بيعمل crash — السبب كان في `buildMarkdownAnnotated`
- `ObsidianToolbar` مع `savedValue` + `LaunchedEffect` كان بيعمل stale state → اتحذفوا
- sceneview dependency 28MB بلا استخدام → اتحذف (APK من 44MB لـ 16MB)
- decorations overlap في livePreviewPlugin → اتحل بـ lastTo tracking
- `cursorInside` كانت `sel.from >= from && sel.to <= to` (غلط) → اتصححت
- `GraphEngine` وملفات الـ Canvas Graph بقوا كود ميت بعد التحول لـ D3 → اتحذفوا

## ملاحظات تشغيل
- البناء الرسمي على GitHub Actions، ومش محتاج تشغيل Gradle على التليفون
- مفتاح Groq بيتبعت من `secrets.GROQ_API_KEY` — من غيره المساعد الذكي بيرد بخطأ مفتاح ناقص
- ممنوع force-push أو حذف فروع مش بتاعتك
