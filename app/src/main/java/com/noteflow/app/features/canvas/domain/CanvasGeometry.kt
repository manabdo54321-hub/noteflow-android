package com.noteflow.app.features.canvas.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/** نقطة في إحداثيات اللوحة (world) أو الشاشة (screen). */
data class CanvasPoint(val x: Float, val y: Float)

/** مستطيل كارت على اللوحة. */
data class CanvasRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    fun contains(point: CanvasPoint): Boolean =
        point.x >= x && point.x <= right && point.y >= y && point.y <= bottom

    fun topCenter() = CanvasPoint(centerX, y)
    fun bottomCenter() = CanvasPoint(centerX, bottom)
    fun leftCenter() = CanvasPoint(x, centerY)
    fun rightCenter() = CanvasPoint(right, centerY)
}

/** كارت على اللوحة بمعرّفه وترتيب رسمه. */
data class CanvasNode(
    val id: Long,
    val rect: CanvasRect,
    val zIndex: Int = 0
)

/**
 * حالة العرض: مقياس الزووم وإزاحة اللوحة.
 * العالم (world) هو إحداثيات الكروت، والشاشة (screen) هي اللي بنرسم عليها.
 */
data class CanvasViewport(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {

    fun zoomedBy(factor: Float, focus: CanvasPoint = CanvasPoint(0f, 0f)): CanvasViewport {
        if (scale <= 0f || factor <= 0f) return this
        val target = (scale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        val worldX = (focus.x - offsetX) / scale
        val worldY = (focus.y - offsetY) / scale
        return CanvasViewport(
            scale = target,
            offsetX = focus.x - worldX * target,
            offsetY = focus.y - worldY * target
        )
    }

    fun pannedBy(dx: Float, dy: Float): CanvasViewport =
        copy(offsetX = offsetX + dx, offsetY = offsetY + dy)

    fun toWorld(point: CanvasPoint): CanvasPoint =
        CanvasPoint((point.x - offsetX) / scale, (point.y - offsetY) / scale)

    fun toScreen(point: CanvasPoint): CanvasPoint =
        CanvasPoint(point.x * scale + offsetX, point.y * scale + offsetY)

    companion object {
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 3f
    }
}

/** حسابات اللوحة: الالتقاط، الحدود، ونقاط توصيل الخطوط. كلها دوال نقية. */
object CanvasGeometry {

    const val GRID = 24f

    fun snap(value: Float, grid: Float = GRID): Float =
        if (grid <= 0f) value else (value / grid).roundToInt() * grid

    /** بيرجّع الكارت الأعلى اللي النقطة جواه، أو null. */
    fun hitTest(nodes: List<CanvasNode>, point: CanvasPoint): CanvasNode? =
        nodes.sortedBy { it.zIndex }.lastOrNull { it.rect.contains(point) }

    /** بيحدد النقطتين اللي الخط بيوصل بينهم على حدود الكارتين. */
    fun anchors(from: CanvasRect, to: CanvasRect): Pair<CanvasPoint, CanvasPoint> {
        val dx = to.centerX - from.centerX
        val dy = to.centerY - from.centerY
        return if (abs(dx) >= abs(dy)) {
            if (dx >= 0f) from.rightCenter() to to.leftCenter()
            else from.leftCenter() to to.rightCenter()
        } else {
            if (dy >= 0f) from.bottomCenter() to to.topCenter()
            else from.topCenter() to to.bottomCenter()
        }
    }

    /**
     * نقطة تحكم للخط المنحني (Bezier).
     * بندفع النقطة في اتجاه المحور الأطول بنسبة من المسافة، فالخط يبان «خرطوم» ناعم
     * زي خرائط الروابط، مش خط مستقيم جاف.
     */
    fun controlPoint(a: CanvasPoint, b: CanvasPoint): CanvasPoint {
        val midX = (a.x + b.x) / 2f
        val midY = (a.y + b.y) / 2f
        val bend = 0.35f
        return if (abs(b.x - a.x) >= abs(b.y - a.y)) {
            CanvasPoint(midX, midY + (b.y - a.y) * bend * 0.2f)
        } else {
            CanvasPoint(midX + (b.x - a.x) * bend * 0.2f, midY)
        }
    }

    /** خطوط المساعدة اللي بتظهر وقت السحب عند موضع الالتقاط. */
    fun snapGuides(rect: CanvasRect, grid: Float = GRID): Pair<Float, Float> =
        snap(rect.x, grid) to snap(rect.y, grid)

    /** هل الكارت ملتصق بالشبكة فعلًا؟ (بنعرض مؤشر الالتقاط لما يكون لأ). */
    fun isSnapped(rect: CanvasRect, grid: Float = GRID): Boolean =
        abs(rect.x - snap(rect.x, grid)) < 0.5f && abs(rect.y - snap(rect.y, grid)) < 0.5f

    /** بيزح الكارت، مع snap اختياري على الشبكة. */
    fun movedBy(rect: CanvasRect, dx: Float, dy: Float, snapToGrid: Boolean = true): CanvasRect {
        val nx = rect.x + dx
        val ny = rect.y + dy
        return rect.copy(
            x = if (snapToGrid) snap(nx) else nx,
            y = if (snapToGrid) snap(ny) else ny
        )
    }

    /** حد أدنى لمقاس الكارت عشان يفضل قابل للمس. */
    fun resized(rect: CanvasRect, width: Float, height: Float): CanvasRect =
        rect.copy(
            width = width.coerceAtLeast(MIN_SIZE),
            height = height.coerceAtLeast(MIN_SIZE)
        )

    const val MIN_SIZE = 120f
}
