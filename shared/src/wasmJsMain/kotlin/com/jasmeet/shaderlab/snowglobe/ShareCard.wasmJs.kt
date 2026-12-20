@file:OptIn(ExperimentalWasmJsInterop::class)

package com.jasmeet.shaderlab.snowglobe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.io.encoding.Base64
import kotlin.js.ExperimentalWasmJsInterop

@Composable
internal actual fun rememberCardSharer(): CardSharer = remember {
    CardSharer("Share") { image, fileName, text -> shareOrDownload(Base64.encode(image.toPng()), fileName, text) }
}

// browsers that can't share files (Firefox, some desktops) download the image instead
private fun shareOrDownload(png: String, fileName: String, text: String): Unit = js(
    """{
    const bytes = Uint8Array.from(atob(png), c => c.charCodeAt(0));
    const file = new File([bytes], fileName, { type: 'image/png' });
    const download = () => {
        const a = document.createElement('a');
        a.href = URL.createObjectURL(file);
        a.download = fileName;
        a.click();
        setTimeout(() => URL.revokeObjectURL(a.href), 10000);
    };
    const data = { files: [file], text: text };
    if (navigator.canShare && navigator.canShare(data)) {
        navigator.share(data).catch(e => { if (e.name !== 'AbortError') download(); });
    } else {
        download();
    }
}""",
)
