package app.sherdil.game.layout

enum class LayoutClass { LANDSCAPE, SQUARE, UPRIGHT }

fun layoutClass(width: Int, height: Int): LayoutClass = layoutClass(width.toDouble(), height.toDouble())

fun layoutClass(width: Double, height: Double): LayoutClass {
    if (!width.isFinite() || !height.isFinite() || width <= 0 || height <= 0) return LayoutClass.UPRIGHT
    val aspect = width / height
    return when {
        aspect > 1.35 -> LayoutClass.LANDSCAPE
        aspect >= 0.75 -> LayoutClass.SQUARE
        else -> LayoutClass.UPRIGHT
    }
}

data class LogicalView(val width: Float, val height: Float, val layout: LayoutClass)

private const val SHORT_SIDE = 720f
private val uprightMenu = LogicalView(SHORT_SIDE, 1280f, LayoutClass.UPRIGHT)

/** Safe dimensions in pixels. Keep fractional logical units so odd windows also fill. */
fun logicalView(width: Int, height: Int): LogicalView {
    val layout = layoutClass(width, height)
    if (layout == LayoutClass.UPRIGHT) return uprightMenu
    val aspect = (width.toDouble() / height).coerceAtMost(2.4)
    return if (aspect >= 1) {
        LogicalView((SHORT_SIDE * aspect).toFloat(), SHORT_SIDE, layout)
    } else {
        LogicalView(SHORT_SIDE, (SHORT_SIDE / aspect).toFloat(), layout)
    }
}

data class SafeInsets(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0) {
    companion object {
        val NONE = SafeInsets()
    }
}

/** Keep one placement per resize. Pointer conversion also works for captured drags outside the view. */
data class PlacedView(val view: LogicalView, val scale: Float, val x: Float, val y: Float) {
    fun logicalX(pixel: Float): Float = if (scale > 0f) (pixel - x) / scale else Float.NaN
    fun logicalY(pixel: Float): Float = if (scale > 0f) (pixel - y) / scale else Float.NaN
}

private val empty = PlacedView(uprightMenu, 0f, 0f, 0f)

fun placeView(width: Int, height: Int, insets: SafeInsets = SafeInsets.NONE): PlacedView {
    val left = insets.left.coerceAtLeast(0)
    val top = insets.top.coerceAtLeast(0)
    val safeWidth = width.toLong() - left - insets.right.coerceAtLeast(0)
    val safeHeight = height.toLong() - top - insets.bottom.coerceAtLeast(0)
    if (safeWidth <= 0 || safeHeight <= 0) return empty
    val view = logicalView(safeWidth.toInt(), safeHeight.toInt())
    val scale = minOf(safeWidth / view.width, safeHeight / view.height)
    return PlacedView(
        view, scale,
        left + (safeWidth - view.width * scale) / 2,
        top + (safeHeight - view.height * scale) / 2,
    )
}
