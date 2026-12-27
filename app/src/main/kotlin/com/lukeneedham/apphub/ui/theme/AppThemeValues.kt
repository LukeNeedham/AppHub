package com.lukeneedham.apphub.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * What the theme holds, in groups: the [colors] and the [typefaces]. The theme has no text styles or shapes (`docs/app-conventions.md` in
 * ci-workflows, *Theme*). Read with `AppTheme.current`; [AppTheme] hands Material components their own scheme built from the colours.
 */
@Immutable
data class AppThemeValues(
    val colors: Colors,
    val typefaces: Typefaces,
) {
    /**
     * Every colour the app uses, read as `AppTheme.current.colors`. A colour is named for what it is used for, never for a Material slot
     * (`docs/app-conventions.md` in ci-workflows, *Theme*).
     */
    @Immutable
    data class Colors(
        /** Behind every page. */
        val background: Color,
        /** Cards and sheets sitting on the [background]. */
        val card: Color,
        /** Outlines of cards and buttons, and dividers. */
        val border: Color,
        val text: Text,
        val accent: Accent,
        /** An APK is ready and you can act on it (Ready, Update ready). Purple. See docs/status-colors.md. */
        val action: Color,
        val status: Status,
        val demo: Demo,
    ) {
        @Immutable
        data class Text(
            val primary: Color,
            val secondary: Color,
        )

        @Immutable
        data class Accent(
            /** The brand colour (cardboard brown): highlights that are not an action, and filled buttons. */
            val background: Color,
            /** Text and icons on the [accent]. */
            val text: Color,
        )

        /** The overlay of a demo video, which is always on black, so it is the same in light and dark. */
        @Immutable
        data class Demo(
            /** The rectangle over the component a step is about, on the picture: drawn as a translucent fill with a border of this colour. */
            val highlight: Color,
            val caption: Caption,
        ) {
            @Immutable
            data class Caption(
                /** The text of a step. */
                val text: Color,
                /** The number of a step. */
                val number: Color,
                /** The text of the step in force. */
                val currentText: Color,
                /** The fill and the border of the step in force. */
                val currentBackground: Color,
                val currentBorder: Color,
            )
        }

        @Immutable
        data class Status(
            /** Something is running. */
            val building: Color,
            /** Done. */
            val installed: Color,
            /** What is on offer is out of date. */
            val stale: Color,
            /** Broken, and error text. */
            val failed: Color,
            /** Nothing to do. */
            val idle: Color,
        )
    }

    /**
     * Every typeface the app uses, read as `AppTheme.current.typefaces`. A typeface is named for what it is used for, without `font` or `family`
     * in the name; one typeface is one field, `body`.
     */
    @Immutable
    data class Typefaces(
        /** All text. */
        val body: FontFamily,
    )
}

internal val LocalAppTheme = staticCompositionLocalOf<AppThemeValues> { error("No AppTheme provided") }
