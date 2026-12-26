package com.lukeneedham.apphub.domain

/** What a step of a demo does, as the log of the UI test names it. A kind this app does not know is [Unknown] and is drawn as a plain step. */
enum class DemoStepKind {
    Tap, LongPress, Type, Clear, Scroll, Swipe, Back, Assert, System, Note, Unknown;

    companion object {
        fun of(name: String?): DemoStepKind = when (name?.trim()?.lowercase()) {
            "tap" -> Tap
            "longpress" -> LongPress
            "type" -> Type
            "clear" -> Clear
            "scroll" -> Scroll
            "swipe" -> Swipe
            "back" -> Back
            "assert" -> Assert
            "system" -> System
            "note" -> Note
            else -> Unknown
        }
    }
}

/** A rectangle in fractions (0 to 1) of the picture, which is the whole display of the recording. */
data class DemoBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** One step of a demo: [caption] is in force from [startMillis] up to [endMillis] (the next step's start). [bounds] is the component it is about, if any. */
data class DemoStep(
    val startMillis: Long,
    val endMillis: Long,
    val kind: DemoStepKind,
    val caption: String,
    val tag: String? = null,
    val bounds: DemoBounds? = null,
)

/**
 * The timeline CI writes next to a clip (`docs/ui-tests.md`, *The timeline of a clip*, in ci-workflows): the steps in order, with times from the first
 * frame of the clip. AppHub draws the captions and the highlights itself from the position of the player.
 */
data class DemoTimeline(
    val test: String,
    val title: String,
    val videoWidth: Int?,
    val videoHeight: Int?,
    val durationMillis: Long?,
    val steps: List<DemoStep>,
) {
    /**
     * The index of the step in force at [positionMillis]: the one whose start..end contains it (a step starts at its start and ends before its end; the
     * last one also includes its end, so the clip's last frame still shows it). None before the first step, nor in a gap.
     */
    fun indexAt(positionMillis: Long): Int? {
        if (steps.isEmpty() || positionMillis < steps.first().startMillis) return null
        // The last step whose start is not after the position
        var low = 0
        var high = steps.lastIndex
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (steps[mid].startMillis <= positionMillis) low = mid else high = mid - 1
        }
        val step = steps[low]
        val inForce = positionMillis < step.endMillis || (low == steps.lastIndex && positionMillis == step.endMillis)
        return low.takeIf { inForce }
    }

    fun stepAt(positionMillis: Long): DemoStep? = indexAt(positionMillis)?.let { steps[it] }

    /** The bounds to highlight at [positionMillis]: those of the step in force, for [highlightMillis] after its start and never past its end. Null when it has none. */
    fun highlightAt(positionMillis: Long): DemoBounds? {
        val step = stepAt(positionMillis) ?: return null
        val bounds = step.bounds ?: return null
        val shownUntil = minOf(step.endMillis, step.startMillis + highlightMillis)
        return bounds.takeIf { positionMillis < shownUntil }
    }

    companion object {
        /** How long a component stays highlighted after the action is taken. */
        const val highlightMillis = 1_200L
    }
}
