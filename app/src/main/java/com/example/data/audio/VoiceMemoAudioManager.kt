package com.example.data.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.VoiceMemoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class VoiceRecorderState(
    val isRecording: Boolean = false,
    val elapsedSeconds: Int = 0,
    val amplitudeNormalized: Float = 0f,
    val targetDateKey: String = ""
)

data class VoicePlaybackState(
    val playingMemoId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

class VoiceMemoAudioManager(private val scope: CoroutineScope) {

    private var mediaRecorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null
    private var activeRelativePath: String = ""
    private var recordingStartMs: Long = 0L
    private var recorderTickerJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    private var playbackTickerJob: Job? = null

    private val _recorderState = MutableStateFlow(VoiceRecorderState())
    val recorderState: StateFlow<VoiceRecorderState> = _recorderState.asStateFlow()

    private val _playbackState = MutableStateFlow(VoicePlaybackState())
    val playbackState: StateFlow<VoicePlaybackState> = _playbackState.asStateFlow()

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun startRecording(context: Context, dateKey: String): Result<Unit> {
        if (!hasAudioPermission(context)) {
            return Result.failure(SecurityException("Microphone permission required"))
        }
        stopPlayback()
        if (_recorderState.value.isRecording) {
            cancelRecording()
        }

        return runCatching {
            val dir = File(context.filesDir, MEMOS_DIR).apply { if (!exists()) mkdirs() }
            val fileName = "${dateKey}_${UUID.randomUUID().toString().take(8)}.m4a"
            val outputFile = File(dir, fileName)
            val relativePath = "$MEMOS_DIR/$fileName"

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            activeRecordingFile = outputFile
            activeRelativePath = relativePath
            recordingStartMs = System.currentTimeMillis()
            _recorderState.value = VoiceRecorderState(
                isRecording = true,
                elapsedSeconds = 0,
                amplitudeNormalized = 0.1f,
                targetDateKey = dateKey
            )

            recorderTickerJob?.cancel()
            recorderTickerJob = scope.launch {
                while (isActive && _recorderState.value.isRecording) {
                    val elapsed = ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt().coerceAtLeast(0)
                    val amp = runCatching {
                        val maxAmp = mediaRecorder?.maxAmplitude ?: 0
                        (maxAmp / 22000f).coerceIn(0.08f, 1f)
                    }.getOrDefault(0.12f)
                    _recorderState.value = _recorderState.value.copy(
                        elapsedSeconds = elapsed,
                        amplitudeNormalized = amp
                    )
                    delay(120L)
                }
            }
        }.onFailure {
            cleanupRecorder(deleteFile = true)
        }
    }

    fun stopAndSaveRecording(): VoiceMemoItem? {
        if (!_recorderState.value.isRecording) return null
        val file = activeRecordingFile
        val relative = activeRelativePath
        val duration = ((System.currentTimeMillis() - recordingStartMs) / 1000L)
            .toInt()
            .coerceAtLeast(1)

        val stoppedOk = runCatching {
            mediaRecorder?.stop()
            true
        }.getOrDefault(false)

        cleanupRecorder(deleteFile = !stoppedOk)

        if (!stoppedOk || file == null || !file.exists() || file.length() <= 0L || relative.isBlank()) {
            runCatching { file?.delete() }
            return null
        }

        val timeStampLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        return VoiceMemoItem(
            id = UUID.randomUUID().toString(),
            filePath = relative,
            durationSeconds = duration,
            title = "Voice note • $timeStampLabel",
            createdAtMillis = System.currentTimeMillis()
        )
    }

    fun cancelRecording() {
        runCatching { mediaRecorder?.stop() }
        cleanupRecorder(deleteFile = true)
    }

    fun togglePlayback(context: Context, memo: VoiceMemoItem): Boolean {
        val current = _playbackState.value
        if (current.playingMemoId == memo.id && current.isPlaying) {
            stopPlayback()
            return true
        }
        stopPlayback()
        if (_recorderState.value.isRecording) return false

        val file = resolveMemoFile(context, memo.filePath) ?: return false
        if (!file.exists() || file.length() <= 0L) return false

        return runCatching {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                }
                start()
            }
            mediaPlayer = player
            val dur = player.duration.coerceAtLeast(memo.durationSeconds * 1000).coerceAtLeast(1000)
            _playbackState.value = VoicePlaybackState(
                playingMemoId = memo.id,
                isPlaying = true,
                positionMs = 0,
                durationMs = dur
            )
            playbackTickerJob?.cancel()
            playbackTickerJob = scope.launch {
                while (isActive && _playbackState.value.isPlaying) {
                    val pos = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
                    _playbackState.value = _playbackState.value.copy(positionMs = pos)
                    delay(180L)
                }
            }
            true
        }.getOrElse {
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        _playbackState.value = VoicePlaybackState()
    }

    fun deleteMemoFile(context: Context, relativePath: String) {
        val file = resolveMemoFile(context, relativePath) ?: return
        runCatching { if (file.exists()) file.delete() }
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }

    private fun cleanupRecorder(deleteFile: Boolean) {
        recorderTickerJob?.cancel()
        recorderTickerJob = null
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        if (deleteFile) {
            runCatching { activeRecordingFile?.delete() }
        }
        activeRecordingFile = null
        activeRelativePath = ""
        _recorderState.value = VoiceRecorderState()
    }

    private fun resolveMemoFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank()) return null
        val file = File(context.filesDir, relativePath)
        val rootCanonical = runCatching { context.filesDir.canonicalPath }.getOrNull() ?: return null
        val targetCanonical = runCatching { file.canonicalPath }.getOrNull() ?: return null
        if (!targetCanonical.startsWith(rootCanonical)) return null
        return file
    }

    companion object {
        private const val MEMOS_DIR = "voice_memos"

        fun formatSeconds(seconds: Int): String {
            val s = seconds.coerceAtLeast(0)
            val m = s / 60
            val rem = s % 60
            return "%d:%02d".format(Locale.US, m, rem)
        }
    }
}
