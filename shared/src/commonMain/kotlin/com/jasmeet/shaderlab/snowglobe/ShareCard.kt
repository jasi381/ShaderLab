package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

internal class CardSharer(
    /** What the button does here: phones share, desktop saves a file. */
    val label: String,
    val share: suspend (image: ImageBitmap, fileName: String, text: String) -> Unit,
)

@Composable
internal expect fun rememberCardSharer(): CardSharer
