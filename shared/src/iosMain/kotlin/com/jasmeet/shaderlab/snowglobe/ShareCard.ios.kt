package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIImage
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberCardSharer(): CardSharer {
    val host = LocalUIViewController.current
    return remember(host) {
        CardSharer("Share") { image, _, text ->
            val photo = UIImage(data = image.toPng().toNSData())
            val sheet = UIActivityViewController(activityItems = listOf(photo, text), applicationActivities = null)
            // iPad shows the sheet as a popover and crashes without an anchor
            sheet.popoverPresentationController?.let { popover ->
                popover.sourceView = host.view
                popover.sourceRect = host.view.bounds.useContents { CGRectMake(size.width / 2, size.height - 80, 1.0, 1.0) }
            }
            host.presentViewController(sheet, animated = true, completion = null)
        }
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
