package com.example.data.prefs

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.coroutines.resume

data class LanguageInfo(
    val code: String,
    val name: String,
    val nativeName: String
)

object TranslationEngine {

    // Bangla & English prominently placed first!
    val supportedLanguages: List<LanguageInfo> = listOf(
        LanguageInfo("en", "English", "English"),
        LanguageInfo("bn", "Bangla (Bengali)", "বাংলা"),
        LanguageInfo("hi", "Hindi", "हिन्दी"),
        LanguageInfo("ar", "Arabic", "العربية"),
        LanguageInfo("es", "Spanish", "Español"),
        LanguageInfo("fr", "French", "Français"),
        LanguageInfo("de", "German", "Deutsch"),
        LanguageInfo("pt", "Portuguese", "Português"),
        LanguageInfo("ru", "Russian", "Русский"),
        LanguageInfo("zh", "Chinese", "中文"),
        LanguageInfo("ja", "Japanese", "日本語"),
        LanguageInfo("ko", "Korean", "한국어"),
        LanguageInfo("it", "Italian", "Italiano"),
        LanguageInfo("tr", "Turkish", "Türkçe"),
        LanguageInfo("ur", "Urdu", "اردو"),
        LanguageInfo("id", "Indonesian", "Bahasa Indonesia"),
        LanguageInfo("ms", "Malay", "Bahasa Melayu"),
        LanguageInfo("th", "Thai", "ไทย"),
        LanguageInfo("vi", "Vietnamese", "Tiếng Việt"),
        LanguageInfo("fa", "Persian", "فارسی"),
        LanguageInfo("nl", "Dutch", "Nederlands"),
        LanguageInfo("pl", "Polish", "Polski")
    )

    private val httpClient = OkHttpClient()

    fun displayName(code: String): String =
        if (code == "auto") "Auto Detect"
        else supportedLanguages.firstOrNull { it.code == code }?.name ?: code.uppercase()

    suspend fun detectLanguage(text: String): String = suspendCancellableCoroutine { cont ->
        val client = LanguageIdentification.getClient()
        client.identifyLanguage(text)
            .addOnSuccessListener { lang ->
                client.close()
                if (cont.isActive) cont.resume(if (lang == "und") "en" else lang)
            }
            .addOnFailureListener {
                client.close()
                if (cont.isActive) cont.resume("en")
            }
    }

    suspend fun getDownloadedModels(): Set<String> = suspendCancellableCoroutine { cont ->
        val manager = RemoteModelManager.getInstance()
        manager.getDownloadedModels(TranslateRemoteModel::class.java)
            .addOnSuccessListener { models ->
                if (cont.isActive) cont.resume(models.map { it.language }.toSet())
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(emptySet())
            }
    }

    suspend fun downloadModel(langCode: String): Result<Unit> = suspendCancellableCoroutine { cont ->
        val mlCode = TranslateLanguage.fromLanguageTag(langCode)
        if (mlCode == null) {
            cont.resume(Result.failure(IllegalArgumentException("Language not available offline: $langCode")))
            return@suspendCancellableCoroutine
        }
        val model = TranslateRemoteModel.Builder(mlCode).build()
        val conditions = DownloadConditions.Builder().build()
        RemoteModelManager.getInstance().download(model, conditions)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    suspend fun deleteModel(langCode: String): Result<Unit> = suspendCancellableCoroutine { cont ->
        val mlCode = TranslateLanguage.fromLanguageTag(langCode)
        if (mlCode == null) {
            cont.resume(Result.success(Unit))
            return@suspendCancellableCoroutine
        }
        val model = TranslateRemoteModel.Builder(mlCode).build()
        RemoteModelManager.getInstance().deleteDownloadedModel(model)
            .addOnSuccessListener { if (cont.isActive) cont.resume(Result.success(Unit)) }
            .addOnFailureListener { e -> if (cont.isActive) cont.resume(Result.failure(e)) }
    }

    suspend fun translate(
        text: String,
        sourceCode: String,
        targetCode: String,
        preferOffline: Boolean,
        provider: String
    ): Result<Pair<String, String>> {
        if (text.isBlank()) return Result.success("" to sourceCode)
        val resolvedSource = if (sourceCode == "auto") detectLanguage(text) else sourceCode
        if (resolvedSource == targetCode) return Result.success(text to resolvedSource)

        if (!preferOffline || provider == "mymemory") {
            val online = translateOnlineMyMemory(text, resolvedSource, targetCode)
            if (online.isSuccess) return Result.success(online.getOrThrow() to resolvedSource)
            if (provider == "mymemory" && !preferOffline) return Result.failure(online.exceptionOrNull()!!)
        }

        val offline = translateOfflineMlKit(text, resolvedSource, targetCode)
        if (offline.isSuccess) return Result.success(offline.getOrThrow() to resolvedSource)

        // Fallback to online if offline model unavailable/failed
        val fallbackOnline = translateOnlineMyMemory(text, resolvedSource, targetCode)
        return fallbackOnline.map { it to resolvedSource }
    }

    private suspend fun translateOfflineMlKit(
        text: String,
        sourceCode: String,
        targetCode: String
    ): Result<String> = suspendCancellableCoroutine { cont ->
        val src = TranslateLanguage.fromLanguageTag(sourceCode)
        val dst = TranslateLanguage.fromLanguageTag(targetCode)
        if (src == null || dst == null) {
            cont.resume(Result.failure(IllegalArgumentException("Offline model unavailable for $sourceCode -> $targetCode")))
            return@suspendCancellableCoroutine
        }
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(src)
            .setTargetLanguage(dst)
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                translator.translate(text)
                    .addOnSuccessListener { out ->
                        translator.close()
                        if (cont.isActive) cont.resume(Result.success(out))
                    }
                    .addOnFailureListener { e ->
                        translator.close()
                        if (cont.isActive) cont.resume(Result.failure(e))
                    }
            }
            .addOnFailureListener { e ->
                translator.close()
                if (cont.isActive) cont.resume(Result.failure(e))
            }
    }

    private suspend fun translateOnlineMyMemory(
        text: String,
        sourceCode: String,
        targetCode: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(text.take(500), "UTF-8")
            val url = "https://api.mymemory.translated.net/get?q=$q&langpair=$sourceCode|$targetCode"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string() ?: error("Empty response")
                val obj = JSONObject(body)
                val responseData = obj.getJSONObject("responseData")
                val translated = responseData.optString("translatedText")
                if (translated.isBlank()) error("No translation returned")
                translated
            }
        }
    }
}
