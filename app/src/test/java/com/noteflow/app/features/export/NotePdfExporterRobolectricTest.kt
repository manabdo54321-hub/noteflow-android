package com.noteflow.app.features.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.noteflow.app.features.notes.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * بيرسم صفحات الملاحظة بنفس كود الرسم اللي بيستخدمه [NotePdfExporter] في الـ PDF،
 * بس على Bitmap (PdfDocument محتاج كود أصلي مش متاح على JVM)، وبيسيب الصور على القرص
 * عشان تتراجع بالعين: اتصال الحروف، اتجاه RTL، والأرقام وسط العربي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ar-rEG-ldrtl")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotePdfExporterRobolectricTest {

    @Test
    fun rendersArabicPagesWithMultiplePages() {
        val note = Note(
            id = 1,
            title = "مُحاضَرة في النَحو العَرَبي: الجُملة الاسميّة والفِعليّة",
            content = SampleArabicNote.CONTENT,
            createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("2026-12-03 10:15")!!.time,
            updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("2026-12-03 12:40")!!.time
        )

        val exporter = NotePdfExporter()
        val layout = exporter.buildLayout(note)
        assertTrue("لازم صفحتين على الأقل، طلع ${layout.starts.size}", layout.starts.size >= 2)

        val outDir = File(System.getProperty("noteflow.render.dir") ?: "/tmp/noteflow-pdf-render")
        outDir.mkdirs()
        layout.starts.forEachIndexed { index, _ ->
            val bitmap = Bitmap.createBitmap(
                NotePdfExporter.PAGE_WIDTH,
                NotePdfExporter.PAGE_HEIGHT,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            exporter.drawPage(canvas, layout, index)
            val file = File(outDir, "page-${index + 1}.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue("الصفحة ${index + 1} فاضية", hasInk(bitmap))
            println("rendered=${file.absolutePath} size=${file.length()}")
        }
        assertEquals(layout.starts.size, outDir.listFiles { f -> f.name.startsWith("page-") }!!.size)
    }

    /** بيتأكد إن الصفحة فيها بكسلات مرسومة فعلًا، مش بيضاء بالكامل. */
    private fun hasInk(bitmap: Bitmap): Boolean {
        var dark = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                if (Color.red(pixel) < 200 && Color.green(pixel) < 200 && Color.blue(pixel) < 200) dark++
                x += 3
            }
            y += 3
        }
        return dark > 50
    }
}

/** نص عربي واقعي طويل: تشكيل، حروف متصلة، أرقام، وكلمة إنجليزي وسط العربي. */
internal object SampleArabicNote {
    val CONTENT = """
        الفِكرةُ الأساسيّة: الجُملةُ في العَرَبيّة إمّا اسميّة تبدأ باسم، أو فِعليّة تبدأ بفِعل. والقارئُ الخبيرُ يُميّز بينهما من غيرِ ما يقرأ آخرَ كلمة.

        أوّلًا: الجُملةُ الاسميّة
        تبدأ بمُبتدأ مرفوع، ويُكمِلُ معناه خبرٌ مرفوع كذلك. مثالٌ واضح: «العِلمُ نورٌ». المُبتدأ هنا «العِلمُ» والخبرُ «نورٌ»، والرابطُ بينهما معنويٌّ لا لفظيّ.
        وإذا كان الخبرُ جُملةً سُمِّيَ جُملةً خبريّة، مثل: «الطالِبُ يَكتُبُ الدَرسَ». وتُعرَبُ الجُملةُ في محلِّ رفعٍ خبر.
        وقد يتقدّم الخبرُ على المُبتدأ إذا كان الخبرُ شبهَ جُملة، مثل: «في الصَفِّ طُلّابٌ». وهنا «في الصَفِّ» خبرٌ مُقدَّم، و«طُلّابٌ» مُبتدأٌ مُؤخَّر.

        ثانيًا: الجُملةُ الفِعليّة
        تبدأ بفِعلٍ ماضٍ أو مُضارعٍ أو أمر، ويتلوها فاعلٌ مرفوع، ثم مفعولٌ به منصوبٌ إن كان الفِعلُ مُتعدّيًا. مثال: «كَتَبَ الطالِبُ الدَرسَ في الكُرّاسَةِ».
        والفاعلُ قد يكون اسمًا ظاهرًا، أو ضميرًا مُتّصلًا، أو مُستترًا. وفي «نَكتُبُ» الفاعلُ ضميرٌ مُستترٌ تقديرُه «نحن».
        وهُناك أفعالٌ لا تحتاجُ مفعولًا، تُسمّى الأفعالَ اللازِمة، مثل: «جَلَسَ الرَجُلُ»، و«نامَ الطِفلُ».

        ثالثًا: علاماتُ الإعراب
        الرَفعُ علامتُه الضَمّة، أو الواوُ في جمعِ المُذكّرِ السالم، أو الألِفُ في المُثنّى.
        والنَصبُ علامتُه الفَتحة، أو الياءُ في المُثنّى وجمعِ المُذكّرِ السالم، أو الكَسرةُ في جمعِ المُؤنّثِ السالم.
        والجَرُّ علامتُه الكَسرة، أو الياءُ في المُثنّى وجمعِ المُذكّرِ السالم، أو الفَتحةُ في الممنوعِ من الصَرف.

        رابعًا: ملاحظاتٌ عمليّة
        الكِتابةُ الصحيحةُ تحتاجُ إلى تدقيقٍ في الهَمزات، خاصّةً هَمزةَ القَطع وهَمزةَ الوَصل. اكتب «إن شاء الله» بهَمزةِ كَسر، ولا تكتبها بألِف.
        والأرقامُ تُكتَبُ في العَرَبيّة من اليسار إلى اليمين داخل النصِّ العربيّ، مثل: 2026 و 1447 و 3.14، وهذا يُسمّى الاتجاهَ المُزدوَج.
        والكلمةُ الأجنبيّةُ مثل PDF أو Compose تُكتَبُ كما هي، والقارئُ يقرأها في سياقها من غير ارتباك.
        والتشكيلُ يُوضَعُ عندَ اللُبس فقط، لا على كلِّ حرف؛ فكثرةُ التشكيلِ تُبطئُ القارئَ وتُشوّشُ العين.

        خامسًا: تدريبٌ سريع
        أعرب: «يَقرَأُ الطالِبُ الكِتابَ بِهُدوءٍ». الفِعلُ «يَقرَأُ» مرفوعٌ لأنّه مُضارعٌ لم يتّصل به ناصبٌ ولا جازم، و«الطالِبُ» فاعلٌ مرفوعٌ بالضَمّة، و«الكِتابَ» مفعولٌ به منصوبٌ بالفَتحة، و«بِهُدوءٍ» جارٌ ومجرورٌ مُتعلّقٌ بالفِعل.
        وأعرب: «المُعلِّمُ في الفَصلِ». «المُعلِّمُ» مُبتدأٌ مرفوع، و«في الفَصلِ» خبرٌ شبهُ جُملةٍ في محلِّ رفع.
        وأعرب: «كانَ الجَوُّ باردًا». «كانَ» فِعلٌ ماضٍ ناقص، و«الجَوُّ» اسمُها مرفوع، و«باردًا» خبرها منصوب.

        سادسًا: خُلاصة
        من عَرَفَ الجُملةَ عَرَفَ الإعراب، ومن عَرَفَ الإعرابَ عَرَفَ المعنى. ابدأ بالجُملةِ القصيرةِ الواضحة، ثم انتقل إلى الطويلةِ المُتشابكة، ولا تَخفْ من الخطأِ في التَدريبِ فهو طريقُ الصَواب.
    """.trimIndent()
}
