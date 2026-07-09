package io.xtinct.fvbr1ck.photos

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream

/**
 * Read all bytes from a [Uri] the user picked via the photo picker. Uses
 * [Context.getContentResolver] — no broad storage permission required on
 * Android 13+ thanks to the scoped photo picker.
 */
object PhotoReader {
    fun readBytes(context: Context, uri: Uri, maxBytes: Int = 2_000_000): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val n = stream.read(buffer)
                    if (n <= 0) break
                    if (total + n > maxBytes) {
                        buf.write(buffer, 0, maxBytes - total)
                        break
                    }
                    buf.write(buffer, 0, n)
                    total += n
                }
                buf.toByteArray()
            }
        } catch (e: Exception) {
            null
        }
    }
}
