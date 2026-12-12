package com.flashsphere.privatednsqs.util

import android.content.Context
import android.graphics.Bitmap
import coil3.ImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.flashsphere.privatednsqs.hilt.IoDispatcher
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.io.encoding.Base64

@Singleton
class FileOperations @Inject constructor(
    private val imageLoader: ImageLoader,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun write(input: InputStream, dest: File): Boolean = withContext(ioDispatcher) {
        suspendRunCatching {
            mkdirs(dest)
            FileOutputStream(dest).use { output ->
                input.copyTo(output)
            }
            true
        }
        .onFailure { Timber.e(it) }
        .getOrDefault(false)
    }

    suspend fun write(bitmap: Bitmap, dest: File): Boolean = withContext(ioDispatcher) {
        suspendRunCatching {
            mkdirs(dest)
            dest.outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            true
        }
        .onFailure { Timber.e(it) }
        .getOrDefault(false)
    }

    suspend fun move(src: File, dest: File): Boolean = withContext(ioDispatcher) {
        suspendRunCatching {
            if (!src.exists()) return@suspendRunCatching false
            mkdirs(dest)
            Files.move(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
            true
        }
        .onFailure { Timber.e(it) }
        .getOrDefault(false)
    }

    suspend fun delete(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        delete(File(filePath))
    }

    suspend fun delete(file: File) = withContext(ioDispatcher) {
        suspendRunCatching {
            Files.deleteIfExists(file.toPath())
        }
    }

    private suspend fun mkdirs(dest: File) = withContext(ioDispatcher) {
        dest.parentFile?.let {
            if (!it.exists()) {
                it.mkdirs()
            }
        }
    }

    suspend fun toBase64(file: File): String? = withContext(ioDispatcher) {
        if (file.exists() && file.isFile) {
            Base64.encode(file.readBytes())
        } else {
            null
        }
    }

    suspend fun toBitmap(context: Context, file: File, targetSizePx: Int): Bitmap? {
        val filePath = file.absolutePathIfExists ?: return null
        if (targetSizePx <= 0) return null

        Timber.d("Loading image at %s with target size = %d", filePath, targetSizePx)
        val request = ImageRequest.Builder(context)
            .data(file)
            .scale(Scale.FIT)
            .size(targetSizePx) // limit to whatever size we need
            .precision(Precision.INEXACT) // do not upscale if is smaller size
            // due to Precision.INEXACT, don't want a larger bitmap returned if it was already in memory
            .memoryCacheKeyExtra("size", targetSizePx.toString())
            .build()

        return when (val result = imageLoader.execute(request)) {
            is SuccessResult -> result.image.toBitmap()
            is ErrorResult -> {
                Timber.e(result.throwable, "Failed to load image from %s", filePath)
                null
            }
        }
    }

    suspend fun base64DecodeToFile(base64Encoded: String, dest: File) = withContext(ioDispatcher) {
        val bytes = Base64.decode(base64Encoded)
        dest.writeBytes(bytes)
    }
}

val Context.iconsDir: File
    get() = File(this.filesDir, "icons")

val File.absolutePathIfExists: String?
    get() = if (exists() && isFile) {
        absolutePath
    } else {
        null
    }
