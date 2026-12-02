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
- صفر اختبارات آلية (unit/UI)، ومفيش release build موقّع ولا `minifyEnabled`.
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
- [x] شيل الكود الميت (`GraphEngine`, `MarkdownEngine`, `ObsidianTextEngine`) و`noteflow_src.zip`
- [x] شاشة إعدادات حقيقية
- [ ] تجربة يدوية على Android 11 و 13 (ملاحظة عربي/إنجليزي، autosave، بحث، تايمر في الخلفية، استيراد)

### المرحلة ٢ — جاهزية الإطلاق
- [ ] release build موقّع + `minifyEnabled` + `shrinkResources`
- [ ] مفتاح Groq من GitHub Secrets في الـ workflow
- [ ] `versionCode` صحيح (fetch-depth: 0 أو رقم يدوي)
- [ ] اختبارات unit للـ backup والـ tags، وlint نضيف
- [ ] أيقونة ٥١٢×٥١٢ + لقطات شاشة + سياسة خصوصية

### المرحلة ٣ — قيمة المستخدم
- [ ] استيراد من Obsidian (مجلد .md) وتصدير PDF
- [ ] Daily Notes وقوالب
- [ ] Slash Commands
- [ ] جدول `note_links` + backlinks حقيقية + Graph edges للمهام والتاجات
- [ ] تتبع عادات
- [ ] Canvas

### المرحلة ٤ — مزامنة (قرار منتج قبل الكود)
- [ ] تحديد: مزامنة محلية عبر SAF/مجلد، ولا حساب سحابي؟
- [ ] لو سحابي: اختيار الـ backend والتسعير قبل أي سطر كود

## ٤. مؤشرات الجودة المستهدفة
| المؤشر | الهدف |
|---|---|
| حجم APK | أقل من 25MB |
| Cold start | أقل من 1.5 ثانية |
| Crash rate | أقل من 0.5% |
| تغطية اختبارات للمنطق الأساسي | 60% على الأقل |
