# NoteFlow — خارطة الطريق من حالة الكود الحقيقية

آخر تحديث: ٣ ديسمبر ٢٠٢٦. الملف ده بيوصف **الكود اللي في المستودع فعلاً**، مش الخطة القديمة اللي في Google Drive
(«الخطة الاستراتيجية الشاملة — NoteFlow Pro v3.0»). الخطة القديمة لسه مرجع للرؤية وقواعد توافق Android،
بس ترتيب المراحل فيها بقى متأخر عن الواقع.

## ١. الحالة الحقيقية (ديسمبر ٢٠٢٦)

- ٨٢٩٩ سطر Kotlin، ١٠٠+ ملف، معمارية `features/<feature>/{data,domain,presentation}` + Hilt + Room + Compose.
- قاعدة البيانات: الإصدار ٦ (notes, tasks, sessions, ai_chats, tags + cross refs, goals) مع migrations حقيقية `4→5` و `5→6`.
- البناء: GitHub Actions يبني debug APK على كل push على `main`.

### مكتمل وشغال
| المجال | الحالة |
|---|---|
| محرر Markdown | WebView + CodeMirror 6 offline، Live Preview لـ ٢٤ عنصر، Toolbar كامل بأوامر JS |
| ملاحظات | إنشاء/تعديل/حذف، autosave، backlinks نصية على `[[العنوان]]` |
| مهام | أولوية، ربط بملاحظة، إكمال، بحث |
| تايمر | بومودورو ٢٥/٥/١٥ + مدة مخصصة + وضع صارم (قلب الموبايل، DND، منع الخروج) + خدمة أمامية وإشعار |
| تاجات | كشف تلقائي، لوحة تاجات، فلترة |
| أهداف | CRUD + تقدّم |
| بحث | بحث فوري في الملاحظات والمهام |
| Graph | WebView + D3.js، عقد للملاحظات/المهام/الأهداف/التاجات |
| AI | Groq (llama-3.3-70b) + تنفيذ أوامر (إضافة/إكمال/حذف/تايمر) |
| نسخ احتياطي | تصدير/استيراد zip فيه Markdown لكل ملاحظة + tasks/goals.json |

### ناقص أو مش حقيقي
- مزامنة سحابية أو حساب مستخدم (الشاشة القديمة كانت بتوهم بوجودها، اتشالت).
- Export PDF، استيراد من Obsidian/Notion، Daily Notes، قوالب، Slash Commands، Canvas، تتبع عادات، Widgets.
- شاشة «عالم البناء» ما زالت placeholder.
- اختبارات وحدة موجودة لمنطق النسخ الاحتياطي بس (6 اختبارات)، مفيش UI tests.
- release build بقى بيعمل R8، لكن لسه غير موقّع لأن مفتاح التوقيع مش موجود.
- جدول `note_links` مش موجود؛ الروابط بتتحسب باستعلام LIKE.

## ٢. قواعد ثابتة (من تجربة أخطاء حقيقية)
1. أي Composable أكبر من ١٥٠ سطر يتقسم (VerifyError على Android 11).
2. `jvmTarget = 11`، وCompose BOM `2023.08.00`. متغيّرهاش.
3. ممنوع `Modifier.blur()` و`Divider`/`HorizontalDivider`.
4. أي تغيير في الـ schema: ارفع `version` واكتب `Migration` حقيقية. ممنوع `fallbackToDestructiveMigration`.
5. استخدم SAF للتصدير/الاستيراد، مش File API مباشرة.
6. أي إشعار على Android 13+ محتاج `POST_NOTIFICATIONS`.

## ٣. المراحل الجاية بالترتيب

### المرحلة ١ — تثبيت الأساس (خلاص شغل الكود، ناقصها تجربة على جهاز)
- [x] migrations حقيقية بدل المسح التلقائي
- [x] تصدير/استيراد Markdown zip
- [x] إشعار وخدمة أمامية للتايمر
- [x] شيل الكود الميت (`GraphEngine` + ملفات الـ Canvas Graph) و`noteflow_src.zip`
  (`MarkdownEngine` و`ObsidianTextEngine` فضلوا لأنهم مستخدمين فعلاً في شاشة الملاحظة والـ Toolbar)
- [x] شاشة إعدادات حقيقية
- [ ] تجربة يدوية على Android 11 و 13 (ملاحظة عربي/إنجليزي، autosave، بحث، تايمر في الخلفية، استيراد)

### المرحلة ٢ — جاهزية الإطلاق (خلاص شغل الكود، ناقصها مفتاح وقرار من المستخدم)
- [x] release build بـ `minifyEnabled` + `shrinkResources` + `proguard-rules.pro`
- [x] `signingConfig` بيقرا من `keystore.properties` أو من env (تفاصيل في `RELEASE.md`)
- [x] مفتاح Groq من GitHub Secrets في الـ workflow
- [x] `versionCode` من عدد الكوميتات مع fallback (و`fetch-depth: 0` موجود)
- [x] اختبارات unit للـ backup + lint في CI على كل push/PR
- [x] إشعار التايمر: قناة إشعار عالية الأهمية للإنهاء + منبه دقيق (Doze) + الجلسة بتترجع بعد قتل التطبيق
- [ ] **قرار المستخدم**: توليد مفتاح التوقيع (`keytool`) وحفظه — الخطوات في `RELEASE.md`
- [ ] تجربة APK الـ release على جهاز حقيقي (R8 بيشيل كود، فلازم تجربة)
- [ ] أيقونة ٥١٢×٥١٢ + لقطات شاشة + سياسة خصوصية

### المرحلة ٣ — قيمة المستخدم
- [x] تفعيل التاجات فعلياً: استخراج `#tag` من نص الملاحظة/المهمة/الهدف وربطها بالجداول
  (الدالة كانت موجودة ومحدش بينادي عليها، فلوحة التاجات والفلترة مكانوش بيشتغلوا تلقائي)
- [x] إصلاح عدّ استخدام التاج: كان بيزيد مع كل حفظ تلقائي ويتضخم بلا داعي
- [x] استيراد مجلد Obsidian كامل: بيقرا كل ملفات `.md` من المجلد اللي المستخدم بيختاره،
  وبيحوّل YAML front matter (العنوان/التواريخ/التاجات) لملاحظة NoteFlow، والتاجات بتتحول لـ `#tag`
- [ ] تصدير PDF
- [ ] Daily Notes وقوالب
- [ ] Slash Commands
- [ ] جدول `note_links` + backlinks حقيقية + Graph edges للمهام والتاجات
- [ ] تتبع عادات
- [ ] Canvas

### المرحلة ٤ — مزامنة (قرار منتج قبل الكود)
- [ ] تحديد: مزامنة محلية عبر SAF/مجلد، ولا حساب سحابي؟
- [ ] لو سحابي: اختيار الـ backend والتسعير قبل أي سطر كود

### المرحلة ٥ — تنظيم الكود (من غير أي تغيير في السلوك)
- [x] تقسيم `TimerScreen` (622 سطر) لـ `TimerScreen` + `TimerComponents` + `TimerDialogs`
- [x] تقسيم `HomeScreen` (935 سطر) لـ `HomeScreen` + `HomeComponents` + `HomeAiSheet`
- [x] تقسيم `NoteDetailScreen` (478 سطر) لـ `NoteDetailScreen` + `NoteDetailComponents` + `NoteDetailDialogs`
- [x] الملفات الجديدة كلها بتـ compile، والـ unit tests والـ lint نضيفين
- [ ] تقسيم شاشات تانية (Settings / Stats) لما نحتاج نعدّل فيها

## ٤. مؤشرات الجودة المستهدفة
| المؤشر | الهدف |
|---|---|
| حجم APK | أقل من 25MB |
| Cold start | أقل من 1.5 ثانية |
| Crash rate | أقل من 0.5% |
| تغطية اختبارات للمنطق الأساسي | 60% على الأقل |
