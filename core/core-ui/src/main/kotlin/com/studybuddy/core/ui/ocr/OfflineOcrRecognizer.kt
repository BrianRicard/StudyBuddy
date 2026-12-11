package com.studybuddy.core.ui.ocr

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * 100% on-device Latin text recognition helper powered by bundled Google ML Kit.
 *
 * Works completely offline across English, French, and German (including diacritics)
 * and preserves block/stanza spacing for poems and spelling sheets.
 */
object OfflineOcrRecognizer {

    private const val OCR_CACHE_DIR = "ocr"

    /**
     * Creates a temporary FileProvider content URI in the app's cache directory for
     * launching the system camera via `ActivityResultContracts.TakePicture`.
     */
    fun createTempScanImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, OCR_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    /**
     * Runs offline ML Kit Latin OCR on the image at [imageUri] and returns extracted text
     * with lines and stanza/block breaks preserved.
     */
    suspend fun recognizeTextFromUri(
        context: Context,
        imageUri: Uri,
    ): Result<String> = withContext(Dispatchers.Default) {
        val inputImage = runCatching {
            InputImage.fromFilePath(context, imageUri)
        }.getOrElse { error ->
            return@withContext Result.failure(error)
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            suspendCancellableCoroutine { continuation ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val structuredText = visionText.textBlocks
                            .joinToString("\n\n") { block ->
                                block.lines.joinToString("\n") { line -> line.text }
                            }
                            .ifBlank { visionText.text }
                        if (continuation.isActive) {
                            continuation.resume(Result.success(structuredText))
                        }
                    }
                    .addOnFailureListener { exception ->
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(exception))
                        }
                    }
            }
        } finally {
            recognizer.close()
        }
    }
}
