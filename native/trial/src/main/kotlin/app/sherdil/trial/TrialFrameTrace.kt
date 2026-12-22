package app.sherdil.trial

import android.util.Log
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

internal class TrialFrameTrace(private val directory: File, private val scene: String) {
    private val build = "${BuildConfig.TRIAL_BUILD_ID}-${BuildConfig.BUILD_TYPE}"
    private val times = LongArray(4096)
    private var last = 0L

    private fun slot(sequence: Long) = ((sequence - 1) % times.size).toInt()

    fun record(sequence: Long, frameTimeNanos: Long) {
        times[slot(sequence)] = frameTimeNanos
        last = sequence
    }

    // Called after frame delivery stops. Only the writer uses the ring from here on.
    fun export() {
        thread(name = "trial-frame-export") {
            val target = File(directory, "frames-$scene.csv")
            try {
                val pending = File.createTempFile("frames-", ".tmp", directory)
                try {
                    val first = maxOf(1L, last - times.size + 1)
                    pending.bufferedWriter().use { out ->
                        out.write("build,scene,sequence,frameTimeNanos\n")
                        for (sequence in first..last) {
                            out.write("$build,$scene,$sequence,${times[slot(sequence)]}\n")
                        }
                    }
                    if (!pending.renameTo(target)) throw IOException("Could not publish ${target.name}")
                    Log.i("SherdilTrial", "trace exported file=${target.name} build=$build first=$first last=$last")
                } finally {
                    pending.delete()
                }
            } catch (failure: IOException) {
                Log.e("SherdilTrial", "trace export failed file=${target.name}", failure)
            }
        }
    }
}
