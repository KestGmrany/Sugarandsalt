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

import kotlin.math.sqrt

object SegmentPath {

    const val BAND_WIDTH = 40f
    private const val MAX_RINGS = 4
    private const val OUTWARD_OFFSET = 4.5f

    class Geometry(
        val vertices: FloatArray,
        val ranges: IntArray,
        val maxLength: Float,
        val lineLength: Float,
        val highlightWidth: Float,
    )

    fun build(
        contours: List<FloatArray>,
        bitmapWidth: Float,
        bitmapHeight: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): Geometry? {
        if (bitmapWidth <= 0f || bitmapHeight <= 0f || viewWidth <= 0f || viewHeight <= 0f) return null
        val scaleX = viewWidth / bitmapWidth
        val scaleY = viewHeight / bitmapHeight
        val candidates = ArrayList<Pair<FloatArray, Float>>(contours.size)
        val epsilon = 1.6f / scaleX.coerceAtLeast(0.0001f)
        for (contour in contours) {
            if (contour.size / 2 < 4) continue
            val simplified = simplify(contour, epsilon)
            val resampled = resample(simplified)
            val total = perimeter(resampled, scaleX, scaleY)
            if (total >= 24f) candidates.add(resampled to total)
        }
        if (candidates.isEmpty()) return null
        candidates.sortByDescending { it.second }
        val selected = if (candidates.size > MAX_RINGS) candidates.subList(0, MAX_RINGS) else candidates
        val maxLength = selected.maxOf { it.second }
        val half = BAND_WIDTH * 0.5f
        val result = ArrayList<Float>(8192)
        val ranges = ArrayList<Int>(selected.size)
        for ((contour, total) in selected) {
            val before = result.size
            appendRing(result, contour, total, scaleX, scaleY, half, viewWidth, viewHeight)
            val added = (result.size - before) / 5
            if (added > 0) ranges.add(added)
        }
        if (result.isEmpty()) return null
        val lineLength = 734.238f * viewWidth / (1600f * maxLength)
        return Geometry(
            vertices = result.toFloatArray(),
            ranges = ranges.toIntArray(),
            maxLength = maxLength,
            lineLength = lineLength,
            highlightWidth = 4f,
        )
    }

    private fun simplify(points: FloatArray, epsilon: Float): FloatArray {
        val count = points.size / 2
        if (count < 5) return points
        val closedCount = count + 1
        val closed = FloatArray(closedCount * 2)
        for (i in 0 until count) {
            closed[i * 2] = points[i * 2]
            closed[i * 2 + 1] = points[i * 2 + 1]
        }
        closed[count * 2] = points[0]
        closed[count * 2 + 1] = points[1]
        val keep = BooleanArray(closedCount)
        keep[0] = true
        keep[closedCount - 1] = true
        simplifyRange(closed, 0, closedCount - 1, epsilon, keep)
        val result = ArrayList<Float>(count * 2)
        for (i in 0 until closedCount - 1) {
            if (keep[i]) {
                result.add(closed[i * 2])
                result.add(closed[i * 2 + 1])
            }
        }
        return result.toFloatArray()
    }

    private fun simplifyRange(
        points: FloatArray,
        start: Int,
        end: Int,
        epsilon: Float,
        keep: BooleanArray,
    ) {
        if (end <= start + 1) return
        val x1 = points[start * 2]
        val y1 = points[start * 2 + 1]
        val x2 = points[end * 2]
        val y2 = points[end * 2 + 1]
        val dx = x2 - x1
        val dy = y2 - y1
        val length = sqrt(dx * dx + dy * dy)
        var maxDistance = 0f
        var index = -1
        for (i in start + 1 until end) {
            val px = points[i * 2]
            val py = points[i * 2 + 1]
            val distance = if (length < 1e-6f) {
                sqrt((px - x1) * (px - x1) + (py - y1) * (py - y1))
            } else {
                kotlin.math.abs((px - x1) * dy - (py - y1) * dx) / length
            }
            if (distance > maxDistance) {
                maxDistance = distance
                index = i
            }
        }
        if (maxDistance > epsilon && index > 0) {
            keep[index] = true
            simplifyRange(points, start, index, epsilon, keep)
            simplifyRange(points, index, end, epsilon, keep)
        }
    }

    private fun resample(points: FloatArray): FloatArray {
        val count = points.size / 2
        if (count < 3) return points
        val result = ArrayList<Float>(count * 4 * 2)
        for (i in 0 until count) {
            val previous = (i - 1 + count) % count
            val next = (i + 1) % count
            val afterNext = (i + 2) % count
            val p0x = points[previous * 2]
            val p0y = points[previous * 2 + 1]
            val p1x = points[i * 2]
            val p1y = points[i * 2 + 1]
            val p2x = points[next * 2]
            val p2y = points[next * 2 + 1]
            val p3x = points[afterNext * 2]
            val p3y = points[afterNext * 2 + 1]
            val steps = if (i == count - 1) 5 else 4
            for (s in 0 until steps) {
                val t = s / 4f
                val t2 = t * t
                val t3 = t2 * t
                val x = 0.5f * (
                    2f * p1x +
                        (-p0x + p2x) * t +
                        (2f * p0x - 5f * p1x + 4f * p2x - p3x) * t2 +
                        (-p0x + 3f * p1x - 3f * p2x + p3x) * t3
                    )
                val y = 0.5f * (
                    2f * p1y +
                        (-p0y + p2y) * t +
                        (2f * p0y - 5f * p1y + 4f * p2y - p3y) * t2 +
                        (-p0y + 3f * p1y - 3f * p2y + p3y) * t3
                    )
                result.add(x)
                result.add(y)
            }
        }
        return result.toFloatArray()
    }

    private fun perimeter(points: FloatArray, scaleX: Float, scaleY: Float): Float {
        val count = points.size / 2
        if (count < 3) return 0f
        var total = 0f
        for (i in 0 until count) {
            val next = (i + 1) % count
            val dx = (points[next * 2] - points[i * 2]) * scaleX
            val dy = (points[next * 2 + 1] - points[i * 2 + 1]) * scaleY
            total += sqrt(dx * dx + dy * dy)
        }
        return total
    }

    private fun appendRing(
        target: ArrayList<Float>,
        contour: FloatArray,
        total: Float,
        scaleX: Float,
        scaleY: Float,
        half: Float,
        viewWidth: Float,
        viewHeight: Float,
    ) {
        val count = contour.size / 2
        val xs = FloatArray(count)
        val ys = FloatArray(count)
        for (i in 0 until count) {
            xs[i] = contour[i * 2] * scaleX
            ys[i] = contour[i * 2 + 1] * scaleY
        }
        var area = 0f
        for (i in 0 until count) {
            val next = (i + 1) % count
            area += xs[i] * ys[next] - xs[next] * ys[i]
        }
        val sign = if (area > 0f) 1f else -1f
        val normalX = FloatArray(count)
        val normalY = FloatArray(count)
        for (i in 0 until count) {
            val previous = (i - 1 + count) % count
            val next = (i + 1) % count
            var sumX = 0f
            var sumY = 0f
            val previousDx = xs[i] - xs[previous]
            val previousDy = ys[i] - ys[previous]
            val previousLength = sqrt(previousDx * previousDx + previousDy * previousDy)
            if (previousLength > 0.0001f) {
                sumX += previousDy / previousLength
                sumY += -previousDx / previousLength
            }
            val nextDx = xs[next] - xs[i]
            val nextDy = ys[next] - ys[i]
            val nextLength = sqrt(nextDx * nextDx + nextDy * nextDy)
            if (nextLength > 0.0001f) {
                sumX += nextDy / nextLength
                sumY += -nextDx / nextLength
            }
            val length = sqrt(sumX * sumX + sumY * sumY)
            if (length > 0.0001f) {
                normalX[i] = sumX / length * sign
                normalY[i] = sumY / length * sign
            }
        }
        var accumulated = 0f
        val vertices = FloatArray(count * 6 * 5)
        var emitted = 0
        for (i in 0 until count) {
            val next = (i + 1) % count
            val dx = xs[next] - xs[i]
            val dy = ys[next] - ys[i]
            val segment = sqrt(dx * dx + dy * dy)
            val u0 = accumulated / total
            val u1 = (accumulated + segment) / total
            accumulated += segment
            val centerX = xs[i] + normalX[i] * OUTWARD_OFFSET
            val centerY = ys[i] + normalY[i] * OUTWARD_OFFSET
            val nextCenterX = xs[next] + normalX[next] * OUTWARD_OFFSET
            val nextCenterY = ys[next] + normalY[next] * OUTWARD_OFFSET
            val startE1X = centerX - normalX[i] * half
            val startE1Y = centerY - normalY[i] * half
            val startE2X = centerX + normalX[i] * half
            val startE2Y = centerY + normalY[i] * half
            val e1p2x = nextCenterX - normalX[next] * half
            val e1p2y = nextCenterY - normalY[next] * half
            val e2p2x = nextCenterX + normalX[next] * half
            val e2p2y = nextCenterY + normalY[next] * half
            emitted = writeVertex(vertices, emitted, startE2X, startE2Y, 0f, u0, viewWidth, viewHeight)
            emitted = writeVertex(vertices, emitted, startE1X, startE1Y, 1f, u0, viewWidth, viewHeight)
            emitted = writeVertex(vertices, emitted, e1p2x, e1p2y, 1f, u1, viewWidth, viewHeight)
            emitted = writeVertex(vertices, emitted, e2p2x, e2p2y, 0f, u1, viewWidth, viewHeight)
            emitted = writeVertex(vertices, emitted, startE2X, startE2Y, 0f, u0, viewWidth, viewHeight)
            emitted = writeVertex(vertices, emitted, e1p2x, e1p2y, 1f, u1, viewWidth, viewHeight)
        }
        for (index in 0 until emitted) {
            target.add(vertices[index])
        }
    }

    private fun writeVertex(
        target: FloatArray,
        offset: Int,
        x: Float,
        y: Float,
        u: Float,
        v: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): Int {
        var index = offset
        target[index++] = (x / viewWidth - 0.5f) * 2f
        target[index++] = (0.5f - y / viewHeight) * 2f
        target[index++] = 0f
        target[index++] = u
        target[index++] = v
        return index
    }
}
