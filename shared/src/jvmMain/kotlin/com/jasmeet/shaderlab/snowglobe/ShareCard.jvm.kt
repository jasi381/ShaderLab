package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
internal actual fun rememberCardSharer(): CardSharer = remember {
    CardSharer("Save image") { image, fileName, _ ->
        val dialog = FileDialog(null as Frame?, "Save postcard", FileDialog.SAVE)
        dialog.file = fileName
        dialog.isVisible = true // waits here until the dialog closes
        dialog.file?.let { name ->
            val file = File(dialog.directory, name)
            (if (file.extension.isEmpty()) File("$file.png") else file).writeBytes(image.toPng())
        }
    }
}
