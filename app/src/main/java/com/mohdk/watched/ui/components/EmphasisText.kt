package com.mohdk.watched.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.mohdk.watched.ui.theme.InstrumentSerif

/**
 * Renders [text] with [emphasize] (the first match, case-insensitive) drawn in
 * Instrument Serif italic while the rest keeps the base Space Grotesk style. This is
 * the mixed-typography look: most of the line in the sans, one key word in the serif.
 *
 * If [emphasize] is blank or not found, the whole string renders plain.
 */
@Composable
fun EmphasisText(
    text: String,
    emphasize: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    Text(
        text = emphasisAnnotated(text, emphasize),
        modifier = modifier,
        style = style,
        color = color,
    )
}

/** The annotated string used by [EmphasisText], exposed for callers that need it inline. */
fun emphasisAnnotated(text: String, emphasize: String): AnnotatedString {
    val start = if (emphasize.isBlank()) -1 else text.indexOf(emphasize, ignoreCase = true)
    if (start < 0) return AnnotatedString(text)
    val end = start + emphasize.length
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(fontFamily = InstrumentSerif, fontStyle = FontStyle.Italic)) {
            append(text.substring(start, end))
        }
        append(text.substring(end))
    }
}
