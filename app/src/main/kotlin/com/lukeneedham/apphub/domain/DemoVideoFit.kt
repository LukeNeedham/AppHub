package com.lukeneedham.apphub.domain

/** Where the picture of a video lands in a box of its own shape or bigger (fitted, centred): the numbers a highlight needs to sit on the picture. */
object DemoVideoFit {
    /** A rectangle in pixels. */
    data class Rect(val left: Float, val top: Float, val width: Float, val height: Float)

    /** The picture of [aspectRatio] (width over height) fitted inside a box of [boxWidth] by [boxHeight]. */
    fun picture(boxWidth: Float, boxHeight: Float, aspectRatio: Float): Rect {
        if (boxWidth <= 0f || boxHeight <= 0f || aspectRatio <= 0f) return Rect(0f, 0f, boxWidth.coerceAtLeast(0f), boxHeight.coerceAtLeast(0f))
        val width = minOf(boxWidth, boxHeight * aspectRatio)
        val height = width / aspectRatio
        return Rect((boxWidth - width) / 2f, (boxHeight - height) / 2f, width, height)
    }

    /** The [bounds] (fractions of the picture) as pixels inside the box, given the [picture] rectangle. */
    fun place(bounds: DemoBounds, picture: Rect): Rect = Rect(
        left = picture.left + bounds.left * picture.width,
        top = picture.top + bounds.top * picture.height,
        width = (bounds.right - bounds.left) * picture.width,
        height = (bounds.bottom - bounds.top) * picture.height,
    )
}
