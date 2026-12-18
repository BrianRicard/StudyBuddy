package com.studybuddy.core.ui.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** A spelling sheet needs separate table cells, unlike a poem or reading passage. */
object DicteePhotoScanner {
    private const val MAX_SIDE = 2560

    suspend fun scan(
        context: Context,
        uri: Uri,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodePage(context, uri)
            try {
                Result.success(readPage(bitmap))
            } finally {
                bitmap.recycle()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private suspend fun readPage(bitmap: Bitmap): List<String> {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { recognizer ->
            var best = DicteeScan(emptyList(), 0f)
            // The EXIF tag may be missing, or the page itself may be sideways.
            for (rotation in listOf(0, 90, 270, 180)) {
                currentCoroutineContext().ensureActive()
                val image = InputImage.fromBitmap(bitmap, rotation)
                val result = Tasks.await(recognizer.process(image)).readSheet()
                if (result.isReadable) return result.words
                if (result.score > best.score) best = result
            }
            return best.words
        }
    }

    // Bound memory before decoding a full-resolution camera image. ImageDecoder applies
    // EXIF rotation/mirroring. Older devices use the same rotation retries as untagged scans.
    private fun decodePage(
        context: Context,
        uri: Uri,
    ): Bitmap {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        }
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inSampleSize = 1
        }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        val longest = maxOf(options.outWidth, options.outHeight)
        while (longest / options.inSampleSize > MAX_SIDE) options.inSampleSize *= 2
        options.inJustDecodeBounds = false
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Unable to decode image")
    }

    private fun Text.readSheet(): DicteeScan {
        // ML Kit may group a whole column (including exercises) ahead of the next one.
        val lines = textBlocks.flatMap { it.lines }.sortedBy { it.boundingBox?.top ?: 0 }
        val rawText = lines.joinToString("\n") { line ->
            val boxes = line.elements.mapNotNull { element ->
                element.boundingBox?.let { WordBox(element.text, it.left, it.right, it.height()) }
            }
            if (boxes.size == line.elements.size && boxes.isNotEmpty()) joinCells(boxes) else line.text
        }.ifBlank { text }
        val confidence = lines.map { line ->
            if (abs(line.angle) > 45f) 0f else line.confidence
        }.average().toFloat().takeIf { it.isFinite() } ?: 0f
        return DicteeScan(DicteeOcrParser.extractWords(rawText), confidence)
    }
}
