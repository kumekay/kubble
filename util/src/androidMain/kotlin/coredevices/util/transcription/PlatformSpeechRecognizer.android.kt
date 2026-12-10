package coredevices.util.transcription

import android.content.Context
import co.touchlab.kermit.Logger
import coredevices.util.models.ModelDownloadStatus
import coredevices.util.models.inProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform
import java.io.File

/** On-device recognition with GigaAM v4 (Russian and English) through transcribe.cpp. */
actual class PlatformSpeechRecognizer {
    private val logger = Logger.withTag("PlatformSpeechRecognizer")
    private val context: Context get() = KoinPlatform.getKoin().get()
    private val model by lazy { GigaAmModel(context.filesDir.resolve("gigaam")) }
    private val cpuSupported by lazy {
        try {
            cpuInfoSupportsGigaAm(File("/proc/cpuinfo").readText())
        } catch (e: Exception) {
            logger.w(e) { "Cannot read /proc/cpuinfo" }
            false
        }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineMutex = Mutex()
    private var handle = 0L
    private val _downloadStatus = MutableStateFlow<ModelDownloadStatus>(ModelDownloadStatus.Idle)

    actual suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) { cpuSupported }

    actual suspend fun isAuthorized(): Boolean = true

    actual val supportedLanguageTags: StateFlow<List<String>> = MutableStateFlow(GIGAAM_LANGUAGES)

    actual suspend fun modelAvailability(languageTag: String?): SpeechModelAvailability = when {
        !isAvailable() -> SpeechModelAvailability.Unsupported
        languageTag != null && !GIGAAM_LANGUAGES.coversLanguage(languageTag) -> SpeechModelAvailability.Unsupported
        model.file.exists() -> SpeechModelAvailability.Installed
        _downloadStatus.value.inProgress -> SpeechModelAvailability.Downloading
        else -> SpeechModelAvailability.NotDownloaded
    }

    actual val downloadStatus: StateFlow<ModelDownloadStatus> = _downloadStatus.asStateFlow()

    actual fun downloadModel(languageTag: String?): Boolean {
        if (!cpuSupported || _downloadStatus.value.inProgress) return false
        _downloadStatus.value = ModelDownloadStatus.Downloading(GIGAAM_MODEL_NAME)
        scope.launch {
            _downloadStatus.value = try {
                model.download { _downloadStatus.value = ModelDownloadStatus.Downloading(GIGAAM_MODEL_NAME, it) }
                logger.i { "GigaAM model downloaded" }
                ModelDownloadStatus.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(e) { "GigaAM model download failed" }
                ModelDownloadStatus.Failed(GIGAAM_MODEL_NAME, e.message ?: "Download failed")
            }
        }
        return true
    }

    actual fun releaseUnusedModels(languageTag: String?) = Unit

    actual suspend fun transcribe(pcm: ByteArray, sampleRate: Int, languageTag: String?): String {
        if (!model.file.exists()) {
            throw TranscriptionException.TranscriptionRequiresDownload("GigaAM model not downloaded", GIGAAM_MODEL_NAME)
        }
        require(sampleRate == GIGAAM_SAMPLE_RATE) { "GigaAM needs $GIGAAM_SAMPLE_RATE Hz audio, got $sampleRate Hz" }
        val samples = pcm16ToFloat(pcm)
        return engineMutex.withLock {
            withContext(Dispatchers.IO) {
                if (handle == 0L) {
                    System.loadLibrary("gigaam")
                    handle = GigaAmNative.open(model.file.path, THREADS)
                }
                GigaAmNative.run(handle, samples).decodeToString().trim()
            }
        }
    }

    private companion object {
        const val GIGAAM_MODEL_NAME = "gigaam-v4"

        // Phones usually have four fast cores. The slow cores make the work slower.
        const val THREADS = 4
    }
}
