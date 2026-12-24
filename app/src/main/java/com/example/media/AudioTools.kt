package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlayerState(
    val activePath: String? = null,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val errorAr: String? = null
)

/**
 * Lightweight streaming MediaPlayer controller that keeps memory usage minimal
 * and cleanly stops/releases resources when leaving the screen.
 */
class AudioPlayerController(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun playOrResume(path: String) {
        val file = File(path)
        if (!file.exists()) {
            _state.value = AudioPlayerState(activePath = path, errorAr = "الملف الصوتي غير موجود أو تم حذفه.")
            return
        }

        val current = _state.value
        if (current.activePath == path && current.isPaused && mediaPlayer != null) {
            try {
                mediaPlayer?.start()
                _state.value = current.copy(isPlaying = true, isPaused = false, errorAr = null)
                startProgressLoop()
            } catch (_: Exception) {
                releasePlayer()
                startFresh(path)
            }
            return
        }

        releasePlayer()
        startFresh(path)
    }

    private fun startFresh(path: String) {
        try {
            val player = MediaPlayer().apply {
                setDataSource(path)
                setOnPreparedListener { mp ->
                    mp.start()
                    _state.value = AudioPlayerState(
                        activePath = path,
                        isPlaying = true,
                        isPaused = false,
                        positionMs = 0,
                        durationMs = mp.duration.coerceAtLeast(0),
                        errorAr = null
                    )
                    startProgressLoop()
                }
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isPaused = false,
                        positionMs = _state.value.durationMs
                    )
                }
                setOnErrorListener { _, _, _ ->
                    progressJob?.cancel()
                    _state.value = AudioPlayerState(
                        activePath = path,
                        errorAr = "تعذر تشغيل هذا الملف الصوتي."
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            releasePlayer()
            _state.value = AudioPlayerState(activePath = path, errorAr = "تعذر تشغيل هذا الملف الصوتي.")
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            progressJob?.cancel()
            _state.value = _state.value.copy(isPlaying = false, isPaused = true, positionMs = mp.currentPosition)
        }
    }

    fun stop() {
        progressJob?.cancel()
        val mp = mediaPlayer
        if (mp != null) {
            try {
                mp.stop()
            } catch (_: Exception) {
            }
        }
        val path = _state.value.activePath
        val dur = _state.value.durationMs
        releasePlayer()
        _state.value = AudioPlayerState(activePath = path, durationMs = dur)
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        try {
            val safe = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
            mp.seekTo(safe)
            _state.value = _state.value.copy(positionMs = safe)
        } catch (_: Exception) {
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mp = mediaPlayer ?: break
                try {
                    if (mp.isPlaying) {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition.coerceAtLeast(0),
                            durationMs = mp.duration.coerceAtLeast(_state.value.durationMs)
                        )
                    } else {
                        break
                    }
                } catch (_: Exception) {
                    break
                }
                delay(200)
            }
        }
    }

    fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}

/**
 * Safe MediaRecorder wrapper recording AAC/M4A directly to app private storage.
 */
class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    fun startRecording(outputFile: File): MediaOpResult<File> {
        stopAndDiscard()
        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(96000)
            mr.setOutputFile(outputFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activeFile = outputFile
            MediaOpResult.Success(outputFile)
        } catch (_: SecurityException) {
            outputFile.delete()
            MediaOpResult.Error("يرجى منح صلاحية الميكروفون للتسجيل الصوتي.")
        } catch (_: Exception) {
            outputFile.delete()
            releaseRecorder()
            MediaOpResult.Error("تعذر بدء التسجيل الصوتي على هذا الجهاز.")
        }
    }

    fun stopRecording(): MediaOpResult<File> {
        val file = activeFile ?: return MediaOpResult.Error("لا يوجد تسجيل نشط.")
        return try {
            recorder?.stop()
            releaseRecorder()
            activeFile = null
            if (file.exists() && file.length() > 0L) {
                MediaOpResult.Success(file)
            } else {
                file.delete()
                MediaOpResult.Error("التسجيل قصير جدًا أو فارغ.")
            }
        } catch (_: Exception) {
            releaseRecorder()
            activeFile = null
            file.delete()
            MediaOpResult.Error("فشل إنهاء التسجيل الصوتي. يرجى إعادة المحاولة.")
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        releaseRecorder()
        activeFile?.delete()
        activeFile = null
    }

    private fun releaseRecorder() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}
