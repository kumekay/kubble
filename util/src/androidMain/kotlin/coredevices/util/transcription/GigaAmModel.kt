package coredevices.util.transcription

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

internal const val GIGAAM_SAMPLE_RATE = 16000
internal val GIGAAM_LANGUAGES = listOf("ru", "en")

/** libgigaam.so is built for these CPU features (see gigaam-native/build-so.sh). */
private val REQUIRED_CPU_FEATURES = listOf("asimddp", "fphp", "asimdhp", "i8mm")

/** True if every core in [cpuinfo] (the text of /proc/cpuinfo) has the features libgigaam.so needs. */
internal fun cpuInfoSupportsGigaAm(cpuinfo: String): Boolean {
    val features = cpuinfo.lineSequence()
        .filter { it.startsWith("Features") }
        .map { it.substringAfter(':').trim().split(' ').toSet() }
        .toList()
    return features.isNotEmpty() && features.all { it.containsAll(REQUIRED_CPU_FEATURES) }
}

/** Little-endian PCM_16BIT samples as floats in -1..1. */
internal fun pcm16ToFloat(pcm: ByteArray): FloatArray {
    val shorts = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    return FloatArray(shorts.remaining()) { shorts.get(it) / 32768f }
}

internal object GigaAmNative {
    external fun open(path: String, threads: Int): Long
    external fun run(handle: Long, samples: FloatArray): ByteArray
}

/** The GigaAM v4 model file in the private storage of the app. */
internal class GigaAmModel(folder: File) {
    val file = File(folder, "gigaam-v4-e2e-rnnt-Q8_0.gguf")
    private val part = File(folder, "${file.name}.part")

    /** Downloads the model. Continues from the place where the last download stopped. */
    suspend fun download(progress: (Float) -> Unit) {
        file.parentFile?.mkdirs()
        val have = part.length()
        if (have < SIZE) {
            val connection = URL(MODEL_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Range", "bytes=$have-")
            try {
                val continues = connection.responseCode == HttpURLConnection.HTTP_PARTIAL
                var done = if (continues) have else 0
                connection.inputStream.use { input ->
                    FileOutputStream(part, continues).use { output ->
                        val buffer = ByteArray(1 shl 16)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            done += count
                            progress(done.toFloat() / SIZE)
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
        }
        if (sha256(part) != SHA256) {
            part.delete()
            throw IOException("The GigaAM model file is damaged. Download it again.")
        }
        if (!part.renameTo(file)) throw IOException("Cannot move the GigaAM model to $file")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val MODEL_URL = "https://huggingface.co/handy-computer/gigaam-v4-e2e-rnnt-gguf/resolve/" +
            "442d9ac7b0e71f6db48ad8021600a51bf48509c8/gigaam-v4-e2e-rnnt-Q8_0.gguf"
        const val SIZE = 255_076_352L
        const val SHA256 = "debd6179b9948beba5c60c0944285e577f732610dd50dee1233884e4b46e3e29"
    }
}
