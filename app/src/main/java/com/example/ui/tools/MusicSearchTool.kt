package com.example.ui.tools

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.ToolboxPreferences
import com.example.util.PermissionsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private data class SongMatch(
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String?
)

@SuppressLint("MissingPermission")
@Composable
fun MusicSearchTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasMic = PermissionsHelper.hasMicrophone(context)

    var listening by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready to listen") }
    var match by remember { mutableStateOf<SongMatch?>(null) }

    fun recordAndIdentify() {
        if (!hasMic) {
            status = "Microphone permission is required."
            return
        }
        if (prefs.musicApiKey.isBlank()) {
            status = "No API key configured. Open Music Search settings in the main app to enter your AudD API key."
            return
        }
        listening = true
        match = null
        status = "Listening for 5 seconds…"

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val sampleRate = 16000
                    val minBuf = AudioRecord.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(3200)
                    val recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        minBuf * 2
                    )
                    val pcm = ByteArrayOutputStream()
                    val buf = ByteArray(minBuf)
                    recorder.startRecording()
                    val startMs = System.currentTimeMillis()
                    while (System.currentTimeMillis() - startMs < 5000L) {
                        val read = recorder.read(buf, 0, buf.size)
                        if (read > 0) pcm.write(buf, 0, read)
                    }
                    recorder.stop()
                    recorder.release()

                    val wavBytes = wrapPcmAsWav(pcm.toByteArray(), sampleRate, 1, 16)
                    val endpoint = prefs.musicHost.ifBlank { "https://api.audd.io/" }
                    val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                        .addFormDataPart("api_token", prefs.musicApiKey.trim())
                        .addFormDataPart("return", "apple_music,spotify")
                        .addFormDataPart(
                            "file",
                            "clip.wav",
                            wavBytes.toRequestBody("audio/wav".toMediaType())
                        )
                        .build()
                    val req = Request.Builder().url(endpoint).post(body).build()
                    OkHttpClient().newCall(req).execute().use { resp ->
                        val raw = resp.body?.string() ?: error("Empty API response")
                        val json = JSONObject(raw)
                        val statusStr = json.optString("status")
                        if (statusStr == "error") {
                            val errMsg = json.optJSONObject("error")?.optString("error_message") ?: "API error"
                            error(errMsg)
                        }
                        val resObj = json.optJSONObject("result")
                        if (resObj == null) {
                            null
                        } else {
                            val artUrl = resObj.optJSONObject("spotify")
                                ?.optJSONObject("album")
                                ?.optJSONArray("images")
                                ?.optJSONObject(0)
                                ?.optString("url")
                            SongMatch(
                                title = resObj.optString("title", "Unknown"),
                                artist = resObj.optString("artist", "Unknown"),
                                album = resObj.optString("album").takeIf { it.isNotBlank() },
                                artworkUrl = artUrl
                            )
                        }
                    }
                }
            }
            listening = false
            result.onSuccess { song ->
                if (song != null) {
                    match = song
                    status = "Match found"
                } else {
                    status = "No matching song found. Try closer to the speaker."
                }
            }.onFailure { err ->
                status = "Recognition failed: ${err.message}"
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!hasMic) {
            Text(
                "Microphone permission is required to sample surrounding music.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { PermissionsHelper.openAppDetailsSettings(context) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Grant Microphone Permission") }
            return@Column
        }

        if (prefs.musicApiKey.isBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "External API Key Required\nAndroid has no built-in music fingerprinting API. Add your AudD API key in Settings → Tools → Music Search. No fake results are ever shown.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = { recordAndIdentify() },
            enabled = !listening && prefs.musicApiKey.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            if (listening) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Listening…")
            } else {
                Icon(if (prefs.musicApiKey.isBlank()) Icons.Rounded.Mic else Icons.Rounded.GraphicEq, null)
                Spacer(Modifier.width(8.dp))
                Text("Identify Music")
            }
        }

        match?.let { song ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    if (!song.artworkUrl.isNullOrBlank()) {
                        Image(
                            painter = rememberAsyncImagePainter(song.artworkUrl),
                            contentDescription = "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column {
                        Text(song.title, style = MaterialTheme.typography.titleMedium)
                        Text(song.artist, style = MaterialTheme.typography.bodyMedium)
                        song.album?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray())
        putInt(36 + pcm.size)
        put("WAVE".toByteArray())
        put("fmt ".toByteArray())
        putInt(16)
        putShort(1.toShort()) // PCM
        putShort(channels.toShort())
        putInt(sampleRate)
        putInt(byteRate)
        putShort((channels * bitsPerSample / 8).toShort())
        putShort(bitsPerSample.toShort())
        put("data".toByteArray())
        putInt(pcm.size)
    }.array()
    return header + pcm
}
