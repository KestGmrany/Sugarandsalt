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

package westgerani.kestgmrany.sugarandsalt.ui.segment

import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object SegmentOutline {

    fun contours(alpha: ByteArray, width: Int, height: Int, threshold: Int = 127): List<FloatArray> {
        if (width < 3 || height < 3) return emptyList()
        val segments = ArrayList<FloatArray>(1024)
        val nodes = HashMap<Long, ArrayList<Int>>(2048)

        fun key(x: Float, y: Float): Long {
            val ix = (x * 2f).roundToInt()
            val iy = (y * 2f).roundToInt()
            return (ix.toLong() shl 32) or (iy.toLong() and 0xFFFFFFFFL)
        }

        fun add(x1: Float, y1: Float, x2: Float, y2: Float) {
            val index = segments.size
            segments.add(floatArrayOf(x1, y1, x2, y2))
            nodes.getOrPut(key(x1, y1)) { ArrayList(2) }.add(index)
            nodes.getOrPut(key(x2, y2)) { ArrayList(2) }.add(index)
        }

        fun inside(x: Int, y: Int): Boolean =
            x >= 0 && y >= 0 && x < width && y < height &&
                (alpha[y * width + x].toInt() and 0xFF) > threshold

        for (y in -1 until height) {
            for (x in -1 until width) {
                val a = inside(x, y)
                val b = inside(x + 1, y)
                val c = inside(x + 1, y + 1)
                val d = inside(x, y + 1)
                val code = (if (a) 8 else 0) or (if (b) 4 else 0) or (if (c) 2 else 0) or (if (d) 1 else 0)
                if (code == 0 || code == 15) continue
                val topX = x + 0.5f
                val topY = y.toFloat()
                val rightX = (x + 1).toFloat()
                val rightY = y + 0.5f
                val bottomX = x + 0.5f
                val bottomY = (y + 1).toFloat()
                val leftX = x.toFloat()
                val leftY = y + 0.5f
                when (code) {
                    1 -> add(leftX, leftY, bottomX, bottomY)
                    2 -> add(bottomX, bottomY, rightX, rightY)
                    3 -> add(leftX, leftY, rightX, rightY)
                    4 -> add(rightX, rightY, topX, topY)
                    5 -> {
                        add(leftX, leftY, topX, topY)
                        add(rightX, rightY, bottomX, bottomY)
                    }
                    6 -> add(bottomX, bottomY, topX, topY)
                    7 -> add(leftX, leftY, topX, topY)
                    8 -> add(topX, topY, leftX, leftY)
                    9 -> add(topX, topY, bottomX, bottomY)
                    10 -> {
                        add(topX, topY, rightX, rightY)
                        add(bottomX, bottomY, leftX, leftY)
                    }
                    11 -> add(rightX, rightY, topX, topY)
                    12 -> add(rightX, rightY, leftX, leftY)
                    13 -> add(bottomX, bottomY, rightX, rightY)
                    14 -> add(bottomX, bottomY, leftX, leftY)
                }
            }
        }
        if (segments.isEmpty()) return emptyList()

        val used = BooleanArray(segments.size)
        val rings = ArrayList<FloatArray>()
        for (index in segments.indices) {
            if (used[index]) continue
            used[index] = true
            val first = segments[index]
            val startX = first[0]
            val startY = first[1]
            var currentX = first[2]
            var currentY = first[3]
            val ring = ArrayList<Float>(256)
            ring.add(startX)
            ring.add(startY)
            ring.add(currentX)
            ring.add(currentY)
            var closed = false
            var guard = 0
            while (guard++ < 300000) {
                val candidates = nodes[key(currentX, currentY)]
                var next = -1
                if (candidates != null) {
                    for (candidate in candidates) {
                        if (!used[candidate]) {
                            next = candidate
                            break
                        }
                    }
                }
                if (next < 0) break
                used[next] = true
                val segment = segments[next]
                if (key(segment[0], segment[1]) == key(currentX, currentY)) {
                    currentX = segment[2]
                    currentY = segment[3]
                } else {
                    currentX = segment[0]
                    currentY = segment[1]
                }
                ring.add(currentX)
                ring.add(currentY)
                if (key(currentX, currentY) == key(startX, startY)) {
                    closed = true
                    break
                }
            }
            if (closed && ring.size >= 12) rings.add(ring.toFloatArray())
        }
        return rings
    }

    fun normalize(rings: List<FloatArray>, scaleX: Float, scaleY: Float, minSize: Float): List<FloatArray> {
        val result = ArrayList<FloatArray>(rings.size)
        for (ring in rings) {
            val count = ring.size / 2
            if (count < 3) continue
            var left = Float.MAX_VALUE
            var top = Float.MAX_VALUE
            var right = -Float.MAX_VALUE
            var bottom = -Float.MAX_VALUE
            for (i in 0 until count) {
                val x = ring[i * 2] * scaleX
                val y = ring[i * 2 + 1] * scaleY
                left = min(left, x)
                top = min(top, y)
                right = max(right, x)
                bottom = max(bottom, y)
            }
            if (right - left < minSize || bottom - top < minSize) continue
            val straightened = FloatArray(count * 2)
            for (i in 0 until count) {
                straightened[i * 2] = ring[i * 2] * scaleX
                straightened[i * 2 + 1] = ring[i * 2 + 1] * scaleY
            }
            val simplified = decimate(smooth(straightened, 2), 2.5f)
            if (simplified.size / 2 >= 8) result.add(simplified)
        }
        return filterOuter(result)
    }

    fun filterOuter(rings: List<FloatArray>): List<FloatArray> {
        if (rings.size <= 1) return rings
        val result = ArrayList<FloatArray>(rings.size)
        for (index in rings.indices) {
            val ring = rings[index]
            val count = ring.size / 2
            if (count < 3) continue
            var centerX = 0f
            var centerY = 0f
            for (i in 0 until count) {
                centerX += ring[i * 2]
                centerY += ring[i * 2 + 1]
            }
            centerX /= count
            centerY /= count
            var contained = false
            for (other in rings.indices) {
                if (other == index) continue
                if (contains(rings[other], centerX, centerY)) {
                    contained = true
                    break
                }
            }
            if (!contained) result.add(ring)
        }
        return if (result.isEmpty()) rings else result
    }

    private fun contains(polygon: FloatArray, x: Float, y: Float): Boolean {
        val count = polygon.size / 2
        if (count < 3) return false
        var inside = false
        var previous = count - 1
        for (i in 0 until count) {
            val xi = polygon[i * 2]
            val yi = polygon[i * 2 + 1]
            val xj = polygon[previous * 2]
            val yj = polygon[previous * 2 + 1]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                inside = !inside
            }
            previous = i
        }
        return inside
    }

    fun bounds(alpha: ByteArray, width: Int, height: Int, threshold: Int = 127): RectF? {
        var left = width
        var top = height
        var right = -1
        var bottom = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if ((alpha[row + x].toInt() and 0xFF) > threshold) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < left || bottom < top) return null
        return RectF(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
    }

    fun smooth(points: FloatArray, iterations: Int): FloatArray {
        val count = points.size / 2
        if (count < 3) return points
        var source = points
        repeat(iterations) {
            val target = FloatArray(source.size)
            for (i in 0 until count) {
                val previous = (i - 1 + count) % count
                val next = (i + 1) % count
                target[i * 2] = (source[previous * 2] + source[i * 2] * 2f + source[next * 2]) * 0.25f
                target[i * 2 + 1] = (source[previous * 2 + 1] + source[i * 2 + 1] * 2f + source[next * 2 + 1]) * 0.25f
            }
            source = target
        }
        return source
    }

    fun decimate(points: FloatArray, minDistance: Float): FloatArray {
        val count = points.size / 2
        if (count < 3) return points
        val result = ArrayList<Float>(points.size)
        var lastX = points[0]
        var lastY = points[1]
        result.add(lastX)
        result.add(lastY)
        for (i in 1 until count) {
            val x = points[i * 2]
            val y = points[i * 2 + 1]
            val dx = x - lastX
            val dy = y - lastY
            if (dx * dx + dy * dy >= minDistance * minDistance) {
                result.add(x)
                result.add(y)
                lastX = x
                lastY = y
            }
        }
        val firstX = result[0]
        val firstY = result[1]
        val tailX = result[result.size - 2]
        val tailY = result[result.size - 1]
        if (result.size >= 4 && abs(tailX - firstX) < 0.001f && abs(tailY - firstY) < 0.001f) {
            result.removeAt(result.size - 1)
            result.removeAt(result.size - 1)
        }
        return result.toFloatArray()
    }

    fun perimeter(points: FloatArray): Float {
        val count = points.size / 2
        if (count < 2) return 0f
        var total = 0f
        for (i in 0 until count) {
            val next = (i + 1) % count
            val dx = points[next * 2] - points[i * 2]
            val dy = points[next * 2 + 1] - points[i * 2 + 1]
            total += sqrt(dx * dx + dy * dy)
        }
        return total
    }
}
