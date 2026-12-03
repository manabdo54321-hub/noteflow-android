# بحث: إزاي Obsidian Graph View بيشتغل

تاريخ القراءة: 2026-12-03
الكاتب: فريق NoteFlow (بحث قبل التنفيذ)

> كل اللي تحت جاي من مصادر مقروءة النهاردة ومسجّلة في آخر الملف. أي حاجة مش موثّقة
> ومكتوب عليها **غير مؤكد**، ما ينفعش نبني عليها قرار.

## ١. Graph View في Obsidian بيعمل إيه

من صفحة المساعدة الرسمية:

- كل دايرة = ملاحظة (node)، وكل خط = لينك داخلي بين ملاحظتين.
- «كل ما نقط أكتر تشاور على نقطة، بتكبر أكتر» — يعني حجم النقطة تابع لعدد الروابط (degree).
- التفاعل: تمرير الماوس على نقطة يوضّح وصلاتها، الضغط يفتح الملاحظة، وكليك يمين يفتح قائمة.
- التنقل: زووم بعجلة الماوس أو `+`/`-`، وتحريك بالسحب أو الأسهم (Shift أسرع).

### الإعدادات اللي بتتحكم في الشكل

- **Filters**: بحث في الملفات، إظهار/إخفاء التاجات والمرفقات، «الملفات الموجودة بس»، وإظهار اليتيمة (بدون روابط).
- **Groups**: مجموعات بلون لكل مجموعة، بتتحدد بجملة بحث.
- **Display**: أسهم اتجاه الروابط، **Text fade threshold** (شفافية أسماء الملاحظات)، حجم النقطة، سُمك الخط، و«Animate» لعرض زمني.
- **Forces**: أربع قواة:
  - Center force: قد إيه الجراف متماسك/دائري.
  - Repel force: قد إيه النقطة بتدفع غيرها بعيد.
  - Link force: شد الروابط (زي الاستيك المطاطي).
  - Link distance: طول الخط.
- **Local graph**: نسخة محلية حوالين الملاحظة الحالية، وعمق (depth) بيتحكم فيه بسلايدر.

المصدر: [Graph view — Obsidian Help](https://obsidian.md/help/plugins/graph)

## ٢. محرك القوى

من نقاش مجتمعي مفصّل (ديسمبر ٢٠٢٣) على منتدى Obsidian:

- القوى الموصوفة هي نفس عيلة d3-force: قوة روابط (زي Hooke's law / استيك)، قوة تنافر بين كل الأزواج
  (زي Coulomb / many-body)، وقوة تمركز (position/center).
- **الادعّاء المهم**: «They used to use d3js. They replaced it with Pixi, which is just a webgl renderer»
  — يعني Obsidian كان بيستخدم d3 وبعدها اتحول لـ Pixi للرسم. **دي معلومة من عضو مجتمع مش من الفريق الرسمي، فهي غير مؤكدة.**
- التحسين اللي اتذكر: أزواج النقط اللي مسافتها أكبر من حد معين بتتجاهل في حساب التنافر.

المصدر: [Graph view, physics, and force directed graphs — Obsidian Forum](https://forum.obsidian.md/t/graph-view-physics-and-force-directed-graphs/72586)

### d3-force نفسه (اللي عندنا في التطبيق)

- بيعمل «velocity Verlet numerical integrator» — محاكاة فيزيائية بخطوات زمنية على جزيئات.
- بتعمل simulation على مصفوفة nodes، وبتضيف قواة، وتسمع لحدث `tick` عشان ترسم.
- الرسم مش جزء من المكتبة: «render the nodes as they update in your preferred graphics system, such as Canvas or SVG».

المصدر: [d3-force — D3 by Observable](https://d3js.org/d3-force)

## ٣. الرسم والأداء

- مقال تفصيلي (يوليو ٢٠٢٥) بيحكي تجربة حقيقية: ٥٠٠٠ نقطة بـ SVG جمّدت الصفحة، والتحويل لـ Canvas رجّع السرعة.
  السبب: SVG بيعمل DOM element لكل نقطة وخط، فتحديث كل frame بيكلّف تعديل DOM لكل العناصر.
  Canvas رسم فوري (immediate mode)، فالتكلفة رسم مش DOM.
- نقطة مهمة: مع Canvas مفيش عناصر تتنقر، فمحتاج تحسب إيه اللي تحت الإصبع بنفسك — والحل المذكور هو **quadtree**
  (شجرة مكانية) للبحث السريع عن أقرب نقطة.

المصدر: [Building a High-Performance Graph: From SVG Hell to Canvas Heaven — Anza Labidi (2025-07-08)](https://anzalabidi.dev/writing/building-a-high-performance-graph-from-svg-hell-to-canvas-heaven/)

- cosmos.gl مكتبة مفتوحة (MIT) بتوصف نفسها بـ «GPU-accelerated force graph layout and rendering»،
  يعني حتى الـ layout نفسه (مش الرسم بس) بيتحسب على الـ GPU. دي أعلى نقطة أداء شائعة، لكنها بتعتمد على WebGL.

المصدر: [cosmosgl/graph — GitHub](https://github.com/cosmosgl/graph/)

## ٤. اللي فهمته عن الكود عندنا دلوقتي

`app/src/main/assets/graph.html` بيستخدم d3 + SVG:

- `d3.forceSimulation(nodes)` مع `forceLink`, `forceManyBody().strength(-400)`, `forceCenter`, و`forceCollide`.
- الرسم في `<svg>` بطبقات (`zoom-layer`, `edges-layer`, `nodes-layer`) مع `d3.zoom`.

يعني إحنا على نفس عيلة القوى اللي Obsidian بيوصفها، لكن الرسم بـ SVG — وده بالظبط اللي المقال بيقول إنه
أول ما يقع مع الأعداد الكبيرة.

## ٥. نقطتين هنعملها أحسن من Obsidian (بعد البحث)

1. **رسم Canvas + LOD بدل SVG، وتجميد المحاكاة لما تستقر.**
   - الرسم بـ Canvas 2D بدل آلاف عناصر DOM.
   - الأسماء بتظهر تدريجياً حسب الزووم (LOD)، وبتختفي لما نبعد — بدل سلايدر يدوي.
   - المحاكاة بتتوقف فعليًا لما `alpha` تنزل تحت حد (settle) بدل ما تفضل بتستهلك CPU، وترجع تشتغل مع أي تفاعل.
   - النتيجة: ٥٠٠ نقطة تشتغل بسلاسة على موبايل متوسط، من غير استهلاك مستمر للمعالج.

2. **إبراز مسار الروابط بين نقطتين (shortest path).**
   - تدوس على نقطة A وبعدها B، فبنحسب أقصر مسار في شبكة الروابط (BFS) ونضوّي المسار كله والباقي يخفت.
   - Obsidian بيعمل إبراز للجيران المباشرين بس، فالمسار بين نقطتين بعيدتين حاجة إضافية عندنا.
   - منطق BFS ده نقي بالكامل، فبيتغطى باختبارات JS.

## ٦. حاجات غير مؤكدة (لازم تتحقق على جهاز)

- **غير مؤكد**: إن Obsidian بيستخدم Pixi/WebGL فعلاً — المصدر عضو مجتمع، مش الفريق.
- **غير مؤكد**: قيم الـ forces الافتراضية عند Obsidian (المنتدى بيقول إنها قابلة للتعديل، مش بيقول أرقام).
- إحساس السحب والزووم وسلاسة الحركة على موبايل فعلي: ده مش بيتقاس من غير جهاز.

## المصادر (كلها اتقريت 2026-12-03)

1. https://obsidian.md/help/plugins/graph — Obsidian Help، صفحة Graph view.
2. https://forum.obsidian.md/t/graph-view-physics-and-force-directed-graphs/72586 — نقاش المنتدى عن الفيزياء والمحرك (ديسمبر ٢٠٢٣).
3. https://d3js.org/d3-force — توثيق d3-force الرسمي.
4. https://anzalabidi.dev/writing/building-a-high-performance-graph-from-svg-hell-to-canvas-heaven/ — مقال عن SVG → Canvas (يوليو ٢٠٢٥).
5. https://github.com/cosmosgl/graph/ — cosmos.gl، مكتبة GPU للجراف.
