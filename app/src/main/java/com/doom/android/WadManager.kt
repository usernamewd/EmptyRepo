package com.doom.android

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manages the DOOM1.WAD shareware file.
 *
 * The DOOM shareware WAD (Episode 1: Knee-Deep in the Dead) is freely
 * distributable. We download it from the Internet Archive on first run.
 *
 * Mirror list — tried in order until one succeeds:
 *   1. idgames archive mirror
 *   2. Internet Archive
 *   3. Another IA item
 */
object WadManager {

    private const val TAG = "WadManager"
    private const val WAD_FILENAME = "doom1.wad"

    // Expected size for DOOM 1.9 shareware WAD (bytes)
    private const val WAD_MIN_SIZE = 4_000_000L

    private val MIRRORS = listOf(
        "https://archive.org/download/doom-wads/doom1.wad",
        "https://archive.org/download/2020_03_22_DOOM/doom1.wad",
        "https://archive.org/download/DoomsharewareEpisode/doom1.wad",
        "https://www.gamefront.com/files/doom/doom1wad/download"
    )

    // ---------------------------------------------------------------

    /** Returns the WAD [File] (in app files dir). May not exist yet. */
    fun wadFile(context: Context): File =
        File(context.filesDir, WAD_FILENAME)

    /** True if WAD is already present and has a plausible size. */
    fun isWadReady(context: Context): Boolean {
        val f = wadFile(context)
        return f.exists() && f.length() >= WAD_MIN_SIZE
    }

    /**
     * Downloads the WAD from the first reachable mirror.
     *
     * @param context   Android context (for filesDir).
     * @param onProgress  Callback with 0–100 progress percentage.
     * @return  The WAD [File] on success, throws on failure.
     */
    suspend fun downloadWad(
        context: Context,
        onProgress: (Int) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {

        val dest = wadFile(context)
        val tmp  = File(context.filesDir, "$WAD_FILENAME.tmp")

        for (mirror in MIRRORS) {
            Log.i(TAG, "Trying mirror: $mirror")
            try {
                val conn = URL(mirror).openConnection() as HttpURLConnection
                conn.connectTimeout = 15_000
                conn.readTimeout    = 30_000
                conn.requestMethod  = "GET"
                conn.connect()

                if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                    Log.w(TAG, "HTTP ${conn.responseCode} from $mirror")
                    conn.disconnect()
                    continue
                }

                val total = conn.contentLengthLong
                var downloaded = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buf = ByteArray(8 * 1024)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            output.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) {
                                onProgress(((downloaded * 100) / total).toInt())
                            }
                        }
                    }
                }
                conn.disconnect()

                if (tmp.length() >= WAD_MIN_SIZE) {
                    tmp.renameTo(dest)
                    Log.i(TAG, "WAD downloaded successfully (${dest.length()} bytes)")
                    onProgress(100)
                    return@withContext dest
                } else {
                    Log.w(TAG, "Downloaded file too small (${tmp.length()}), trying next mirror")
                    tmp.delete()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Mirror $mirror failed: ${e.message}")
                tmp.delete()
            }
        }

        throw RuntimeException(
            "Failed to download DOOM WAD from all mirrors. " +
            "Please place doom1.wad in the app's files directory manually."
        )
    }
}
