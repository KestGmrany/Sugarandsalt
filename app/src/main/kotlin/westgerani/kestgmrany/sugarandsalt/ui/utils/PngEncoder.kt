/*
 * Copyright 2026 KestGmrany
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package westgerani.kestgmrany.sugarandsalt.ui.utils

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * A small PNG encoder used instead of [Bitmap.compress] so the deflate level can be tuned.
 *
 * [Bitmap.compress] always uses zlib's default level 6, which costs about 0.5 s for a 19 MP
 * image. Level 1 produces a payload roughly 30% larger but encodes about three times faster,
 * which is what makes the "result size" readable right away. Both the size shown on the details
 * tab and the file written by the gallery save use this encoder, so the number always matches
 * the saved file.
 *
 * Only 8-bit RGBA (colour type 6) images are produced; rows use filter type 0.
 */
object PngEncoder {

    /** zlib level used for the IDAT stream. 1 is the quickest setting that still compresses. */
    const val DEFAULT_LEVEL = 1

    private val SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    /**
     * Byte count of the PNG this encoder would produce, without keeping the bytes.
     * Still runs the full encode: deflate output size is not predictable up front.
     */
    fun byteCount(bitmap: Bitmap, level: Int = DEFAULT_LEVEL): Long {
        val out = CountingOutputStream()
        encode(bitmap, out, level)
        return out.count
    }

    /** Encodes [bitmap] as an 8-bit RGBA PNG. */
    fun encode(bitmap: Bitmap, level: Int = DEFAULT_LEVEL): ByteArray {
        val out = ByteArrayOutputStream(bitmap.width * bitmap.height / 4)
        encode(bitmap, out, level)
        return out.toByteArray()
    }

    private fun encode(bitmap: Bitmap, out: java.io.OutputStream, level: Int) {
        val width = bitmap.width
        val height = bitmap.height
        val rowBytes = width * 4
        out.write(SIGNATURE)

        val header = ByteArrayOutputStream(13)
        writeInt(header, width)
        writeInt(header, height)
        header.write(8) // bit depth
        header.write(6) // colour type: truecolour with alpha
        header.write(0) // compression method
        header.write(0) // filter method
        header.write(0) // interlace method
        writeChunk(out, "IHDR", header.toByteArray())

        val deflater = Deflater(level)
        val idat = ByteArrayOutputStream(rowBytes * 4)
        val row = ByteArray(rowBytes + 1) // leading filter byte 0
        val pixels = IntArray(width)
        val compressed = ByteArray(64 * 1024)
        try {
            for (y in 0 until height) {
                bitmap.getPixels(pixels, 0, width, 0, y, width, 1)
                row[0] = 0
                var o = 1
                for (x in 0 until width) {
                    val px = pixels[x]
                    row[o++] = (px ushr 16).toByte() // R
                    row[o++] = (px ushr 8).toByte()  // G
                    row[o++] = px.toByte()           // B
                    row[o++] = (px ushr 24).toByte() // A
                }
                deflater.setInput(row)
                while (!deflater.needsInput()) {
                    val n = deflater.deflate(compressed)
                    if (n <= 0) break
                    idat.write(compressed, 0, n)
                }
            }
            deflater.finish()
            while (!deflater.finished()) {
                val n = deflater.deflate(compressed)
                if (n <= 0) break
                idat.write(compressed, 0, n)
            }
        } finally {
            deflater.end()
        }
        writeChunk(out, "IDAT", idat.toByteArray())
        writeChunk(out, "IEND", ByteArray(0))
    }

    private fun writeChunk(out: java.io.OutputStream, type: String, data: ByteArray) {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        val length = ByteArrayOutputStream(4)
        writeInt(length, data.size)
        out.write(length.toByteArray())
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        val crcBytes = ByteArrayOutputStream(4)
        writeInt(crcBytes, crc.value.toInt())
        out.write(crcBytes.toByteArray())
    }

    private fun writeInt(out: ByteArrayOutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private class CountingOutputStream : java.io.OutputStream() {
        var count = 0L
        override fun write(b: Int) {
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            count += len
        }
    }
}
