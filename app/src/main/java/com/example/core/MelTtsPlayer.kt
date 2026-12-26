package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

private const val TTS_TAG = "MelTtsPlayer"
private const val TTS_MODEL_ID = "gemini-3.1-flash-tts-preview"
private const val TTS_TIMEOUT_MS = 28_000L
private const val MAX_TTS_CHARS = 1600
private const val DEFAULT_PCM_SAMPLE_RATE = 24_000

sealed interface MelTtsState {
    data object Idle : MelTtsState
    data class Synthesizing(val targetKey: String, val voiceName: String) : MelTtsState
    data class Playing(val targetKey: String, val voiceName: String) : MelTtsState
}

class MelTtsPlayer(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow<MelTtsState>(MelTtsState.Idle)
    val state: StateFlow<MelTtsState> = _state.asStateFlow()

    private var activeJob: Job? = null
    private val activeAudioTrack = AtomicReference<AudioTrack?>(null)
    private val activeMediaPlayer = AtomicReference<MediaPlayer?>(null)
    private val activeTempFile = AtomicReference<File?>(null)

    fun speak(
        targetKey: String,
        rawText: String,
        voice: MelVoiceOption,
        onError: (String) -> Unit
    ) {
        val current = _state.value
        val sameTargetActive = (current is MelTtsState.Synthesizing && current.targetKey == targetKey) ||
            (current is MelTtsState.Playing && current.targetKey == targetKey)
        if (sameTargetActive) {
            stop()
            return
        }

        val cleanedText = prepareTextForSpeech(rawText)
        if (cleanedText.isBlank()) {
            onError("Tidak ada teks yang bisa dibacakan.")
            return
        }

        stop()

        _state.value = MelTtsState.Synthesizing(targetKey = targetKey, voiceName = voice.displayName)

        activeJob = scope.launch {
            try {
                val audioPayload = withContext(Dispatchers.IO) {
                    synthesizeWithGemini(cleanedText, voice)
                }

                if (audioPayload == null || audioPayload.bytes.isEmpty()) {
                    _state.value = MelTtsState.Idle
                    onError("Model suara belum mengembalikan audio. Silakan coba lagi.")
                    return@launch
                }

                _state.value = MelTtsState.Playing(targetKey = targetKey, voiceName = voice.displayName)

                withContext(Dispatchers.IO) {
                    playAudioPayload(audioPayload)
                }

                _state.value = MelTtsState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.w(TTS_TAG, "Gemini TTS timed out", e)
                _state.value = MelTtsState.Idle
                onError("Pembuatan suara terlalu lama. Periksa koneksi internet dan coba lagi.")
            } catch (e: QuotaExceededException) {
                Log.w(TTS_TAG, "Gemini TTS quota exceeded", e)
                _state.value = MelTtsState.Idle
                onError("Kuota suara Gemini Flash TTS sedang penuh. Coba beberapa saat lagi.")
            } catch (e: RequestTimeoutException) {
                Log.w(TTS_TAG, "Gemini TTS request timeout", e)
                _state.value = MelTtsState.Idle
                onError("Koneksi ke layanan suara terputus. Silakan coba lagi.")
            } catch (e: ServerException) {
                Log.w(TTS_TAG, "Gemini TTS server error: ${e.message}", e)
                _state.value = MelTtsState.Idle
                val detail = e.message.orEmpty().lowercase()
                val message = when {
                    "quota" in detail || "429" in detail || "resource_exhausted" in detail ->
                        "Batas permintaan suara gratis sementara tercapai. Tunggu sebentar lalu coba lagi."
                    "app check" in detail ->
                        "Verifikasi keamanan aplikasi sedang berlangsung. Coba lagi sebentar."
                    else ->
                        "Layanan Gemini TTS sedang sibuk. Silakan coba beberapa saat lagi."
                }
                onError(message)
            } catch (e: Exception) {
                Log.e(TTS_TAG, "Gemini TTS playback failed", e)
                _state.value = MelTtsState.Idle
                onError("Gagal memutar suara Gemini TTS. Periksa koneksi lalu coba lagi.")
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        releaseHardwarePlayers()
        _state.value = MelTtsState.Idle
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun releaseHardwarePlayers() {
        activeAudioTrack.getAndSet(null)?.let { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                }
                track.stop()
            }
            runCatching { track.release() }
        }
        activeMediaPlayer.getAndSet(null)?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        activeTempFile.getAndSet(null)?.let { file ->
            runCatching { if (file.exists()) file.delete() }
        }
    }

    private data class AudioPayload(
        val bytes: ByteArray,
        val mimeType: String
    )

    @OptIn(PublicPreviewAPI::class)
    private suspend fun synthesizeWithGemini(
        textToRead: String,
        voice: MelVoiceOption
    ): AudioPayload? = withTimeout(TTS_TIMEOUT_MS) {
        val model = Firebase.ai.generativeModel(
            modelName = TTS_MODEL_ID,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voice.geminiVoiceName))
            }
        )

        val promptContent = content {
            text(
                "Bacakan teks Bahasa Indonesia berikut dengan intonasi alami, hangat, jelas, dan kecepatan nyaman:\n$textToRead"
            )
        }

        val response = model.generateContent(promptContent)
        val audioPart = response.candidates
            .asSequence()
            .flatMap { it.content.parts.asSequence() }
            .filterIsInstance<InlineDataPart>()
            .firstOrNull { part ->
                val mime = part.mimeType.lowercase()
                mime.startsWith("audio/") || mime.contains("pcm") || mime.contains("l16")
            }

        audioPart?.let {
            AudioPayload(bytes = it.inlineData, mimeType = it.mimeType)
        }
    }

    private suspend fun playAudioPayload(payload: AudioPayload) {
        val mime = payload.mimeType.lowercase()
        val looksLikeWav = payload.bytes.size >= 12 &&
            payload.bytes[0] == 'R'.code.toByte() &&
            payload.bytes[1] == 'I'.code.toByte() &&
            payload.bytes[2] == 'F'.code.toByte() &&
            payload.bytes[3] == 'F'.code.toByte()
        val isRawPcm = !looksLikeWav && (mime.contains("l16") || mime.contains("pcm"))

        if (isRawPcm) {
            val sampleRate = parseSampleRate(mime)
            playRawPcm16Mono(payload.bytes, sampleRate)
        } else {
            val ext = when {
                looksLikeWav || mime.contains("wav") -> "wav"
                mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
                mime.contains("ogg") -> "ogg"
                mime.contains("aac") -> "aac"
                mime.contains("mp4") || mime.contains("m4a") -> "m4a"
                else -> "wav"
            }
            val bytesToWrite = if (looksLikeWav || ext != "wav") {
                payload.bytes
            } else {
                wrapPcmAsWav(payload.bytes, parseSampleRate(mime))
            }
            playEncodedFile(bytesToWrite, ext)
        }
    }

    private suspend fun playRawPcm16Mono(pcmBytes: ByteArray, sampleRate: Int) {
        val evenLength = pcmBytes.size and 1.inv()
        if (evenLength <= 0) return

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack.getAndSet(audioTrack)?.let { prev ->
            runCatching { prev.stop() }
            runCatching { prev.release() }
        }

        try {
            audioTrack.play()
            var offset = 0
            val chunkSize = minBuf
            while (offset < evenLength && kotlinx.coroutines.currentCoroutineContext().isActive) {
                val count = minOf(chunkSize, evenLength - offset)
                val written = audioTrack.write(pcmBytes, offset, count, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
                offset += written
            }
            if (kotlinx.coroutines.currentCoroutineContext().isActive) {
                val totalFrames = evenLength / 2
                val playbackDurationMs = (totalFrames * 1000L) / sampleRate.coerceAtLeast(8000)
                val startedAt = System.currentTimeMillis()
                while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                    val head = runCatching { audioTrack.playbackHeadPosition }.getOrDefault(totalFrames)
                    if (head >= totalFrames - 256) break
                    if (System.currentTimeMillis() - startedAt > playbackDurationMs + 800L) break
                    kotlinx.coroutines.delay(45L)
                }
            }
        } finally {
            if (activeAudioTrack.compareAndSet(audioTrack, null)) {
                runCatching {
                    audioTrack.pause()
                    audioTrack.flush()
                    audioTrack.stop()
                }
                runCatching { audioTrack.release() }
            }
        }
    }

    private suspend fun playEncodedFile(bytes: ByteArray, extension: String) {
        val tempFile = File.createTempFile("mel_tts_", ".$extension", context.cacheDir)
        tempFile.writeBytes(bytes)
        activeTempFile.getAndSet(tempFile)?.let { prev ->
            runCatching { if (prev.exists()) prev.delete() }
        }

        try {
            suspendCancellableCoroutine<Unit> { cont ->
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    setOnPreparedListener { mp ->
                        if (cont.isActive) {
                            mp.start()
                        } else {
                            runCatching { mp.release() }
                        }
                    }
                    setOnCompletionListener { mp ->
                        if (activeMediaPlayer.compareAndSet(mp, null)) {
                            runCatching { mp.release() }
                        }
                        if (cont.isActive) cont.resume(Unit)
                    }
                    setOnErrorListener { mp, _, _ ->
                        if (activeMediaPlayer.compareAndSet(mp, null)) {
                            runCatching { mp.release() }
                        }
                        if (cont.isActive) cont.resume(Unit)
                        true
                    }
                }
                activeMediaPlayer.getAndSet(player)?.let { prev ->
                    runCatching { prev.stop() }
                    runCatching { prev.release() }
                }
                cont.invokeOnCancellation {
                    if (activeMediaPlayer.compareAndSet(player, null)) {
                        runCatching {
                            if (player.isPlaying) player.stop()
                            player.release()
                        }
                    }
                }
                player.prepareAsync()
            }
        } finally {
            if (activeTempFile.compareAndSet(tempFile, null)) {
                runCatching { if (tempFile.exists()) tempFile.delete() }
            }
        }
    }

    private fun parseSampleRate(mimeType: String): Int {
        val match = Regex("rate=(\\d+)").find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000)
            ?: DEFAULT_PCM_SAMPLE_RATE
    }

    private fun wrapPcmAsWav(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val out = ByteArray(44 + pcmData.size)

        fun writeIntLE(offset: Int, value: Int) {
            out[offset] = (value and 0xff).toByte()
            out[offset + 1] = ((value shr 8) and 0xff).toByte()
            out[offset + 2] = ((value shr 16) and 0xff).toByte()
            out[offset + 3] = ((value shr 24) and 0xff).toByte()
        }

        fun writeShortLE(offset: Int, value: Int) {
            out[offset] = (value and 0xff).toByte()
            out[offset + 1] = ((value shr 8) and 0xff).toByte()
        }

        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(out, 0)
        writeIntLE(4, totalDataLen)
        "WAVEfmt ".toByteArray(Charsets.US_ASCII).copyInto(out, 8)
        writeIntLE(16, 16)
        writeShortLE(20, 1)
        writeShortLE(22, channels)
        writeIntLE(24, sampleRate)
        writeIntLE(28, byteRate)
        writeShortLE(32, blockAlign)
        writeShortLE(34, bitsPerSample)
        "data".toByteArray(Charsets.US_ASCII).copyInto(out, 36)
        writeIntLE(40, pcmData.size)
        pcmData.copyInto(out, 44)
        return out
    }

    private fun prepareTextForSpeech(raw: String): String {
        val stripped = raw
            .replace(Regex("```[\\s\\S]*?```"), " (bagian kode) ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("<mel_steps>[\\s\\S]*?</mel_steps>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("!\\[([^\\]]*)\\]\\([^)]*\\)"), "$1")
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("[*_~>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (stripped.length > MAX_TTS_CHARS) {
            val cut = stripped.take(MAX_TTS_CHARS)
            val lastStop = cut.lastIndexOfAny(charArrayOf('.', '!', '?'))
            if (lastStop > MAX_TTS_CHARS / 2) cut.take(lastStop + 1) else "$cut."
        } else {
            stripped
        }
    }
}
