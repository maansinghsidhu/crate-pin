package io.appfactory.cratepin.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.cratepin.platform.ImageBitmapUtils
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Jetpack CameraX Preview + throttled ImageAnalysis stream for live QR & OCR capture.
 * Calls [onCameraUnavailable] cleanly if the device/emulator lacks camera hardware.
 */
@Composable
fun CameraScannerView(
    torchEnabled: Boolean,
    isPaused: Boolean,
    onFrameBitmap: suspend (Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPaused by rememberUpdatedState(isPaused)
    val latestOnFrame by rememberUpdatedState(onFrameBitmap)
    val latestOnUnavailable by rememberUpdatedState(onCameraUnavailable)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val isProcessing = remember { AtomicBoolean(false) }
    val lastProcessedMs = remember { AtomicLong(0L) }

    val previewView =
        remember {
            PreviewView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

    LaunchedEffect(boundCamera, torchEnabled) {
        val future = runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }.getOrNull()
        future?.addListener(
            { runCatching { future.get() } },
            ContextCompat.getMainExecutor(context),
        )
    }

    DisposableEffect(lifecycleOwner) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val isDisposed = AtomicBoolean(false)
        val config =
            CameraFrameConfig(
                isPaused = { latestPaused },
                onFrame = latestOnFrame,
                isProcessing = isProcessing,
                lastProcessedMs = lastProcessedMs,
            )
        var providerRef: ProcessCameraProvider? = null
        bindCameraLifecycle(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            executor = analysisExecutor,
            isDisposed = isDisposed,
            config = config,
            onProviderReady = { providerRef = it },
            onCameraBound = { boundCamera = it },
            onCameraUnavailable = latestOnUnavailable,
        )
        onDispose {
            isDisposed.set(true)
            runCatching { providerRef?.unbindAll() }
            boundCamera = null
            analysisExecutor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Suppress("LongParameterList")
private fun bindCameraLifecycle(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    executor: ExecutorService,
    isDisposed: AtomicBoolean,
    config: CameraFrameConfig,
    onProviderReady: (ProcessCameraProvider) -> Unit,
    onCameraBound: (Camera) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    val providerFuture = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
    if (providerFuture == null) {
        onCameraUnavailable()
        return
    }
    providerFuture.addListener(
        {
            try {
                val provider = providerFuture.get()
                if (isDisposed.get() || executor.isShutdown) {
                    runCatching { provider.unbindAll() }
                } else {
                    onProviderReady(provider)
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val analysis =
                        ImageAnalysis
                            .Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .apply {
                                setAnalyzer(executor) { imageProxy ->
                                    handleCameraFrame(imageProxy, config)
                                }
                            }
                    provider.unbindAll()
                    onCameraBound(
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis,
                        ),
                    )
                }
            } catch (_: ExecutionException) {
                onCameraUnavailable()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                onCameraUnavailable()
            } catch (_: IllegalStateException) {
                onCameraUnavailable()
            } catch (_: IllegalArgumentException) {
                onCameraUnavailable()
            } catch (_: RuntimeException) {
                onCameraUnavailable()
            }
        },
        ContextCompat.getMainExecutor(context),
    )
}

private fun handleCameraFrame(imageProxy: ImageProxy, config: CameraFrameConfig) {
    val now = System.currentTimeMillis()
    if (config.isPaused() ||
        config.isProcessing.get() ||
        now - config.lastProcessedMs.get() < FRAME_INTERVAL_MS
    ) {
        imageProxy.close()
        return
    }
    val bitmap =
        try {
            ImageBitmapUtils.imageProxyToBitmap(imageProxy)
        } catch (_: RuntimeException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } finally {
            imageProxy.close()
        } ?: return

    if (config.isProcessing.compareAndSet(false, true)) {
        config.lastProcessedMs.set(now)
        try {
            kotlinx.coroutines.runBlocking { config.onFrame(bitmap) }
        } catch (_: RuntimeException) {
            // Skip failed frame safely
        } catch (_: OutOfMemoryError) {
            // Skip frame under memory pressure
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
            config.isProcessing.set(false)
        }
    } else if (!bitmap.isRecycled) {
        bitmap.recycle()
    }
}

private data class CameraFrameConfig(
    val isPaused: () -> Boolean,
    val onFrame: suspend (Bitmap) -> Unit,
    val isProcessing: AtomicBoolean,
    val lastProcessedMs: AtomicLong,
)

private const val FRAME_INTERVAL_MS = 650L
