package com.venom.shahid.app.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.venom.shahid.app.data.local.DownloadDao
import com.venom.shahid.app.data.local.DownloadItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

class MediaDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun downloadImage(sourceUrl: String, fileName: String = "venom_${System.currentTimeMillis()}.png") {
        scope.launch {
            val rowId = downloadDao.insert(
                DownloadItemEntity(
                    fileName = fileName,
                    sourceUrl = sourceUrl,
                    progress = 5,
                    status = "IN_PROGRESS"
                )
            )
            try {
                val bytes: ByteArray = if (sourceUrl.startsWith("data:image")) {
                    val base64Part = sourceUrl.substringAfter("base64,", "")
                    downloadDao.updateStatus(rowId, 45, "IN_PROGRESS")
                    Base64.decode(base64Part, Base64.DEFAULT)
                } else {
                    val request = Request.Builder().url(sourceUrl).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("HTTP ${response.code}: ${response.message}")
                        }
                        val body = response.body ?: throw IllegalStateException("Empty image response")
                        val total = body.contentLength()
                        val input: InputStream = body.byteStream()
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var copied = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                            copied += read
                            if (total > 0) {
                                val pct = ((copied * 85) / total).toInt().coerceIn(10, 90)
                                downloadDao.updateStatus(rowId, pct, "IN_PROGRESS")
                            }
                        }
                        out.toByteArray()
                    }
                }

                val savedUri = saveToGalleryOrDownloads(fileName, bytes)
                downloadDao.updateStatus(rowId, 100, "COMPLETED", savedUri = savedUri)
            } catch (e: Exception) {
                downloadDao.updateStatus(
                    id = rowId,
                    progress = 0,
                    status = "FAILED",
                    error = e.message ?: "Download failed"
                )
            }
        }
    }

    private fun saveToGalleryOrDownloads(fileName: String, bytes: ByteArray): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Venom")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                ByteArrayInputStream(bytes).copyTo(out)
            } ?: throw IllegalStateException("Unable to open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Venom"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        }
    }
}
