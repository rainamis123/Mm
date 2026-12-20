package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Shares the actual installed MyKit APK securely through Android FileProvider
 * and the native system Sharesheet without exposing private directories or using
 * hardcoded paths.
 */
object ApkShareHelper {

    const val SHARE_MESSAGE =
        "Check out MyKit — an all-in-one floating utility toolbox for Android!"
    private const val APK_MIME = "application/vnd.android.package-archive"

    suspend fun shareInstalledApk(context: Context) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val appInfo = context.applicationInfo
                val sourcePath = appInfo.sourceDir
                    ?: throw IllegalStateException("Installed APK path is unavailable on this device.")
                val sourceFile = File(sourcePath)
                if (!sourceFile.exists() || !sourceFile.canRead()) {
                    throw IllegalStateException("Unable to read the installed MyKit APK file.")
                }

                val hasSplitApks = !appInfo.splitSourceDirs.isNullOrEmpty()
                val apkDir = File(context.cacheDir, "apk").apply { mkdirs() }
                val safeVersion = BuildConfig.VERSION_NAME.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val destFile = File(apkDir, "MyKit-v$safeVersion.apk")

                // Remove any older cached APK copies so cache stays small
                apkDir.listFiles()?.forEach { f ->
                    if (f != destFile) runCatching { f.delete() }
                }

                if (!destFile.exists() || destFile.length() != sourceFile.length()) {
                    FileInputStream(sourceFile).use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                }

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    destFile
                )
                Pair(uri, hasSplitApks)
            }
        }

        result.onSuccess { (uri, hasSplitApks) ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = APK_MIME
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "MyKit APK")
                putExtra(Intent.EXTRA_TEXT, SHARE_MESSAGE)
                clipData = ClipData.newRawUri("MyKit.apk", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (hasSplitApks) {
                Toast.makeText(
                    context,
                    "Note: This install uses split APKs; sharing the base MyKit APK.",
                    Toast.LENGTH_LONG
                ).show()
            }

            val chooser = Intent.createChooser(shareIntent, "Share MyKit APK").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooser)
            }.onFailure {
                Toast.makeText(
                    context,
                    "No compatible sharing app found on this device.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }.onFailure { err ->
            Toast.makeText(
                context,
                err.message ?: "Could not prepare MyKit APK for sharing.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
