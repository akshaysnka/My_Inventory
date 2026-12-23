package com.myinventory.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException

class FileTooLargeException(val limit: Int) : Exception("File is larger than $limit bytes")

/** Reads and writes user-picked documents (Storage Access Framework URIs) as UTF-8 text. */
object Files {
    suspend fun write(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        // "wt" truncates. Plain "w" can leave old bytes at the end when overwriting a longer file.
        val out = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri, "w")
            ?: throw FileNotFoundException("Couldn't open $uri for writing")
        out.use { it.write(bytes) }
    }

    suspend fun read(context: Context, uri: Uri, maxBytes: Int): String = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw FileNotFoundException("Couldn't open $uri")
        val bytes = input.use { stream ->
            // Manual loop: InputStream.readNBytes needs Android 13, the app supports Android 8+.
            val out = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            while (true) {
                val n = stream.read(chunk)
                if (n < 0) break
                out.write(chunk, 0, n)
                if (out.size() > maxBytes) throw FileTooLargeException(maxBytes)
            }
            out.toByteArray()
        }
        String(bytes, Charsets.UTF_8).removePrefix("﻿")
    }

    fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
