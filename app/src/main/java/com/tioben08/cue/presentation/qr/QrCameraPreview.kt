package com.tioben08.cue.presentation.qr

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Composable que renderiza preview de cámara + decodifica QR con ML Kit.
 * Self-contained: configura ambos use cases de CameraX (Preview + ImageAnalysis)
 * y los cablea al lifecycle del composable.
 *
 * Decisión arquitectónica: el preview de cámara es 100% UI concern → vive en
 * `presentation/`. NO se abstrae como `domain/QrScanner` porque el callsite
 * siempre es un composable que necesita el `PreviewView` Android.
 *
 * @param onQrDetected callback con el payload decodificado. Puede ser llamado
 *                     múltiples veces para el mismo QR (cada frame que lo
 *                     reconoce). El consumer deduplica si le importa.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun QrCameraPreview(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Limpieza al salir del composable.
    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply {
                        setAnalyzer(executor) { imageProxy ->
                            processBarcodes(imageProxy, barcodeScanner, onQrDetected)
                        }
                    }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis,
                )
            } catch (e: Exception) {
                Log.e(TAG, "Setup CameraX falló", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            runCatching { barcodeScanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun processBarcodes(
    imageProxy: ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onQrDetected: (String) -> Unit,
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(input)
        .addOnSuccessListener { barcodes ->
            barcodes.forEach { barcode ->
                if (barcode.format == Barcode.FORMAT_QR_CODE) {
                    barcode.rawValue?.let(onQrDetected)
                }
            }
        }
        .addOnFailureListener { e ->
            Log.d(TAG, "Frame decode failed (recuperable)", e)
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

private const val TAG = "QrCameraPreview"
