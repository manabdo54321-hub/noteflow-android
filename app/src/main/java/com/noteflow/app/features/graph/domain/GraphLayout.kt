package com.noteflow.app.features.graph.domain

/** رابط في الجراف (بدون تفاصيل الرسم). */
data class GraphLink(val from: String, val to: String)

/**
 * منطق الجراف النقي: أحجام النقط، ظهور الأسماء مع الزووم، وقف المحاكاة لما تستقر،
 * وأقصر مسار بين نقطتين. كله من غير Android ولا WebView عشان يتغطى باختبارات.
 */
object GraphLayout {

    const val BASE_RADIUS = 7f
    const val RADIUS_PER_LINK = 1.8f
    const val MAX_RADIUS = 26f
    const val MAX_LINKS_FOR_SIZE = 12

    /** الزووم اللي عنده الأسماء تبدأ تظهر، والزووم اللي عنده تبقى كاملة. */
    const val LABEL_FADE_START = 0.9f
    const val LABEL_FULL_SCALE = 1.7f

    /** أقل من كده المحاكاة بتتوقف (settle) لحد ما يحصل تفاعل جديد. */
    const val SETTLE_ALPHA = 0.02f

    const val MIN_SCALE = 0.15f
    const val MAX_SCALE = 5f

    /** النقطة بتكبر مع عدد الروابط لحد حد أقصى. */
    fun nodeRadius(linkCount: Int): Float {
        val links = linkCount.coerceIn(0, MAX_LINKS_FOR_SIZE)
        return (BASE_RADIUS + links * RADIUS_PER_LINK).coerceAtMost(MAX_RADIUS)
    }

    /** شفافية الاسم حسب الزووم: 0 وهي بعيدة، 1 وهي قريبة. */
    fun labelAlpha(scale: Float): Float {
        if (scale <= LABEL_FADE_START) return 0f
        if (scale >= LABEL_FULL_SCALE) return 1f
        return (scale - LABEL_FADE_START) / (LABEL_FULL_SCALE - LABEL_FADE_START)
    }

    fun labelsVisible(scale: Float): Boolean = labelAlpha(scale) > 0.05f

    /** هل المحاكاة هديت خلاص؟ */
    fun shouldFreeze(alpha: Float): Boolean = alpha <= SETTLE_ALPHA

    fun clampScale(scale: Float): Float = scale.coerceIn(MIN_SCALE, MAX_SCALE)

    /** مفتاح موحّد للرابط مهما كان اتجاهه. */
    fun edgeKey(a: String, b: String): String =
        if (a <= b) "$a|$b" else "$b|$a"

    fun adjacency(links: List<GraphLink>): Map<String, List<String>> {
        val map = mutableMapOf<String, MutableList<String>>()
        links.forEach { link ->
            map.getOrPut(link.from) { mutableListOf() }.add(link.to)
            map.getOrPut(link.to) { mutableListOf() }.add(link.from)
        }
        return map
    }

    /**
     * أقصر مسار بين نقطتين (BFS). بيرجّع المسار من from لـ to شاملين،
     * أو قائمة فاضية لو مفيش مسار. لو from == to بيرجّع عنصر واحد.
     */
    fun shortestPath(links: List<GraphLink>, from: String, to: String): List<String> {
        if (from == to) return listOf(from)
        val adj = adjacency(links)
        if (!adj.containsKey(from) || !adj.containsKey(to)) return emptyList()

        val visited = mutableSetOf(from)
        val parent = mutableMapOf<String, String>()
        val queue = ArrayDeque<String>()
        queue.add(from)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == to) {
                val path = mutableListOf<String>()
                var node: String? = to
                while (node != null) {
                    path.add(node)
                    node = parent[node]
                }
                return path.reversed()
            }
            adj[current].orEmpty().forEach { next ->
                if (visited.add(next)) {
                    parent[next] = current
                    queue.add(next)
                }
            }
        }
        return emptyList()
    }

    /** مفاتيح الروابط اللي لازم تتضوّي لمسار معيّن. */
    fun pathEdgeKeys(path: List<String>): Set<String> {
        if (path.size < 2) return emptySet()
        return path.zipWithNext { a, b -> edgeKey(a, b) }.toSet()
    }
}
