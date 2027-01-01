package com.example.hooligan.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ReceiptPhotoStorage {

    fun receiptFile(filesDir: File, expenseId: String): File {
        val safeName = expenseId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(filesDir, safeName)
    }

    suspend fun saveReceiptPhoto(context: Context, expenseId: String, sourceUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val targetFile = receiptFile(context.filesDir, expenseId)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext false
                targetFile.exists() && targetFile.length() > 0L
            } catch (_: Exception) {
                false
            }
        }

    suspend fun loadReceiptBitmap(
        context: Context,
        expenseId: String,
        maxDimensionPx: Int = 1440
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = receiptFile(context.filesDir, expenseId)
        if (!file.exists() || file.length() == 0L) return@withContext null

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimensionPx ||
            bounds.outHeight / sampleSize > maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    }
}
