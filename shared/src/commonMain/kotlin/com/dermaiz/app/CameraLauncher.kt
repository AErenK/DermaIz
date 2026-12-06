package com.dermaiz.app

import androidx.compose.runtime.Composable

@Composable
expect fun rememberCameraLauncher(onImageCaptured: (ByteArray?) -> Unit): () -> Unit
