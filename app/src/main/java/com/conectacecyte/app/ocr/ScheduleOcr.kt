package com.conectacecyte.app.ocr

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Resultado crudo del OCR: palabras con posición + líneas de texto (para título, grupo, periodo). */
data class OcrResult(val elements: List<OcrElement>, val lines: List<String>)

object ScheduleOcr {

    suspend fun recognize(bitmap: Bitmap): OcrResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).awaitTask()
            val lines = text.textBlocks.flatMap { it.lines }
            val elements = lines.flatMap { it.elements }.mapNotNull { e ->
                e.boundingBox?.let {
                    OcrElement(
                        text = e.text,
                        left = it.left.toFloat(),
                        top = it.top.toFloat(),
                        right = it.right.toFloat(),
                        bottom = it.bottom.toFloat()
                    )
                }
            }
            return OcrResult(elements, lines.map { it.text })
        } finally {
            recognizer.close()
        }
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
