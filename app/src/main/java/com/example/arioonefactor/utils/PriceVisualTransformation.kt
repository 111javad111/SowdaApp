package com.example.arioonefactor.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class PriceVisualTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {

        val original = text.text

        if (original.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val formatted = original
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()

        val offsetMapping = object : OffsetMapping {

            override fun originalToTransformed(offset: Int): Int {
                val commasBefore = (offset.coerceAtLeast(1) - 1) / 3
                return offset + commasBefore
            }

            override fun transformedToOriginal(offset: Int): Int {
                val commasBefore = offset / 4
                return offset - commasBefore
            }
        }

        return TransformedText(
            AnnotatedString(formatted),
            offsetMapping
        )
    }
}
