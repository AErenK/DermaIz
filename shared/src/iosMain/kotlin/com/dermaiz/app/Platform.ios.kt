package com.dermaiz.app

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image
import platform.UIKit.UIDevice

class IOSPlatform : Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun ByteArray.toImageBitmap(): ImageBitmap? =
    try {
        Image.makeFromEncoded(this).toComposeImageBitmap()
    } catch (_: Exception) {
        null
    }
