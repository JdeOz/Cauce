package com.tioben08.cue.data.qr

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.tioben08.cue.domain.qr.QrScanner
import com.tioben08.cue.domain.qr.ScanResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Impl Android del [QrScanner]. CameraX + ML Kit Barcode (bundled, offline).
 *
 * ADR-020 (librería) + Constitución II (la interface en `domain/` no conoce
 * CameraX/ML Kit; este wrapper es la única clase que los importa).
 *
 * Flujo de vida: cada llamada a [observe] devuelve un Flow nuevo. Al
 * suscribirse, hace bind de cámara + ImageAnalysis al ProcessLifecycle.
 * Al cancelar la coroutine collector (back, completed, finish), unbind manual
 * libera la cámara.
 */
@Singleton
class MlKitQrScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) : QrScanner {

    private val analyzerExecutor = Executors.newSingleThreadExecutor()

    @SuppressLint("UnsafeOptInUsageError")
    override fun observe(): Flow<ScanResult> = callbackFlow {
        val cameraProvider = try {
            awaitCameraProvider()
        } catch (e: Exception) {
            Log.e(TAG, "ProcessCameraProvider.getInstance falló", e)
            trySend(ScanResult.Error(ScanResult.ErrorCause.CAMERA_UNAVAILABLE))
            close()
            return@callbackFlow
        }

        val scanner = BarcodeScanning.getClient()

        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(analyzerExecutor, ::analyze) }

        try {
            withContext(Dispatchers.Main) {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    ProcessLifecycleOwner.get(),
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    analysis,
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "bindToLifecycle SecurityException — permiso CAMERA revocado", e)
            trySend(ScanResult.Error(ScanResult.ErrorCause.PERMISSION_DENIED))
            close()
            return@callbackFlow
        } catch (e: Exception) {
            Log.e(TAG, "bindToLifecycle falló", e)
            trySend(ScanResult.Error(ScanResult.ErrorCause.CAMERA_UNAVAILABLE))
            close()
            return@callbackFlow
        }

        // Closure que el analyzer usa para empujar resultados al Flow.
        currentEmitter = { result -> trySend(result) }

        awaitClose {
            currentEmitter = null
            try {
                analysis.clearAnalyzer()
                runCatching {
                    // unbind debe ir en main thread
                    cameraProvider.unbindAll()
                }
                scanner.close()
            } catch (e: Exception) {
                Log.w(TAG, "Limpieza del scanner falló", e)
            }
        }
    }.flowOn(Dispatchers.IO)

    // Truco: el analyzer corre en su propio executor, no en el scope del Flow.
    // Usamos esta lambda transitoria para puentear las emisiones.
    @Volatile private var currentEmitter: ((ScanResult) -> Unit)? = null

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        BarcodeScanning.getClient()
            .process(input)
            .addOnSuccessListener { barcodes ->
                barcodes.forEach { barcode ->
                    if (barcode.format == Barcode.FORMAT_QR_CODE) {
                        barcode.rawValue?.let { payload ->
                            currentEmitter?.invoke(ScanResult.Ok(payload))
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.d(TAG, "Frame decode failed (recuperable)", e)
                currentEmitter?.invoke(ScanResult.Error(ScanResult.ErrorCause.DECODE_FAILED))
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private suspend fun awaitCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener(
                {
                    try {
                        cont.resume(future.get())
                    } catch (e: Throwable) {
                        cont.resumeWithException(e)
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        }

    private companion object {
        const val TAG = "MlKitQrScanner"
    }
}
