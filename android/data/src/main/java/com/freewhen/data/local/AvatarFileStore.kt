package com.freewhen.data.local

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AvatarFileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val avatarDir: File
        get() = File(context.filesDir, "avatars").also { it.mkdirs() }

    fun profileFile(): File = File(avatarDir, "profile.jpg")

    fun copyFromUri(sourceUri: String): String {
        val uri = Uri.parse(sourceUri)
        val target = profileFile()
        when (uri.scheme?.lowercase()) {
            "http", "https" -> downloadHttp(uri.toString(), target)
            else -> {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IOException(com.freewhen.core.either.ErrorCodes.AVATAR_SAVE_FAILED)
            }
        }
        if (!target.exists() || target.length() == 0L) {
            throw IOException(com.freewhen.core.either.ErrorCodes.AVATAR_SAVE_FAILED)
        }
        return target.absolutePath
    }

    private fun downloadHttp(url: String, target: File) {
        val connection = java.net.URI.create(url).toURL().openConnection().apply {
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        connection.getInputStream().use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }

    fun deleteAll() {
        avatarDir.listFiles()?.forEach { it.delete() }
    }
}
