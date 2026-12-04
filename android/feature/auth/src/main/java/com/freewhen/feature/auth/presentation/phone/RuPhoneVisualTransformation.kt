package com.freewhen.feature.auth.presentation.phone

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle

/**
 * Маска `(---) --- -- --`: пустые места — серые прочерки,
 * введённые цифры — обычным цветом. Префикс +7 снаружи поля.
 */
internal class RuPhoneVisualTransformation(
    private val digitColor: Color,
    private val placeholderColor: Color,
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }.take(DIGIT_COUNT)
        val annotated = buildAnnotatedString {
            MASK.forEachIndexed { index, ch ->
                val digitSlot = DIGIT_SLOT_INDEX[index]
                if (digitSlot >= 0) {
                    if (digitSlot < digits.length) {
                        withStyle(SpanStyle(color = digitColor)) {
                            append(digits[digitSlot])
                        }
                    } else {
                        withStyle(SpanStyle(color = placeholderColor)) {
                            append(PLACEHOLDER)
                        }
                    }
                } else {
                    withStyle(SpanStyle(color = placeholderColor)) {
                        append(ch)
                    }
                }
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val o = offset.coerceIn(0, digits.length)
                return if (o >= DIGIT_COUNT) {
                    MASK.length
                } else {
                    DIGIT_SLOTS[o]
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                val t = offset.coerceIn(0, MASK.length)
                var count = 0
                for (slot in DIGIT_SLOTS) {
                    if (slot >= t) break
                    count++
                }
                return count.coerceIn(0, digits.length)
            }
        }
        return TransformedText(annotated, offsetMapping)
    }

    private companion object {
        const val DIGIT_COUNT = 10
        const val PLACEHOLDER = '–'
        /** Шаблон: (---) --- -- -- → позиции цифр 1,2,3,6,7,8,10,11,13,14 */
        const val MASK = "(---) --- -- --"
        val DIGIT_SLOTS = intArrayOf(1, 2, 3, 6, 7, 8, 10, 11, 13, 14)
        val DIGIT_SLOT_INDEX: IntArray = IntArray(MASK.length) { -1 }.also { map ->
            DIGIT_SLOTS.forEachIndexed { digitIndex, maskIndex ->
                map[maskIndex] = digitIndex
            }
        }
    }
}
