package com.example.browser

import kotlin.math.min

/**
 * Lightweight pure-Kotlin QR Code generator (Byte mode, Error Correction Level L, Versions 1..10).
 * Zero external library dependency. Link-only sharing without cookies or credentials.
 */
object QrCodeGenerator {

    class Matrix(val size: Int, private val cells: BooleanArray) {
        fun isDark(row: Int, col: Int): Boolean = cells[row * size + col]
    }

    // Version specs for ECC Level L: [dataCodewords, ecCodewordsPerBlock, numBlocks]
    private val VERSION_SPECS = arrayOf(
        intArrayOf(0, 0, 0),       // dummy 0
        intArrayOf(19, 7, 1),      // v1 (max 17 bytes)
        intArrayOf(34, 10, 1),     // v2 (max 32 bytes)
        intArrayOf(55, 15, 1),     // v3 (max 53 bytes)
        intArrayOf(80, 20, 1),     // v4 (max 78 bytes)
        intArrayOf(108, 26, 1),    // v5 (max 106 bytes)
        intArrayOf(136, 18, 2),    // v6 (max 134 bytes)
        intArrayOf(156, 20, 2),    // v7 (max 154 bytes)
        intArrayOf(194, 24, 2),    // v8 (max 192 bytes)
        intArrayOf(232, 30, 2),    // v9 (max 230 bytes)
        intArrayOf(274, 18, 4)     // v10 (max 271 bytes)
    )

    private val ALIGNMENT_POS = arrayOf(
        intArrayOf(),
        intArrayOf(),
        intArrayOf(6, 18),
        intArrayOf(6, 22),
        intArrayOf(6, 26),
        intArrayOf(6, 30),
        intArrayOf(6, 34),
        intArrayOf(6, 22, 38),
        intArrayOf(6, 24, 42),
        intArrayOf(6, 26, 46),
        intArrayOf(6, 28, 50)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(text: String): Matrix? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) return null
        val version = (1..10).firstOrNull { v ->
            val countBits = if (v <= 9) 8 else 16
            val totalBits = 4 + countBits + bytes.size * 8
            (totalBits + 7) / 8 <= VERSION_SPECS[v][0]
        } ?: return null

        val spec = VERSION_SPECS[version]
        val totalDataCodewords = spec[0]
        val ecLen = spec[1]
        val numBlocks = spec[2]
        val size = 17 + version * 4

        // Build bit buffer
        val bits = ArrayList<Boolean>(totalDataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add(((value ushr i) and 1) != 0)
        }
        appendBits(0b0100, 4) // Byte mode
        appendBits(bytes.size, if (version <= 9) 8 else 16)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)
        val capacityBits = totalDataCodewords * 8
        appendBits(0, min(4, capacityBits - bits.size))
        while (bits.size % 8 != 0) bits.add(false)

        val data = IntArray(totalDataCodewords)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var v = 0
            for (j in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + j]) 1 else 0
            }
            data[i] = v
        }
        var pad = 0
        for (i in byteCount until totalDataCodewords) {
            data[i] = if (pad % 2 == 0) 0xEC else 0x11
            pad++
        }

        // Split blocks + compute Reed-Solomon EC codewords
        val shortBlockLen = totalDataCodewords / numBlocks
        val longBlocks = totalDataCodewords % numBlocks
        val dataBlocks = Array(numBlocks) { i ->
            val len = shortBlockLen + if (i >= numBlocks - longBlocks) 1 else 0
            IntArray(len)
        }
        var offset = 0
        for (i in 0 until numBlocks) {
            val len = dataBlocks[i].size
            System.arraycopy(data, offset, dataBlocks[i], 0, len)
            offset += len
        }
        val gen = rsGeneratorPoly(ecLen)
        val ecBlocks = Array(numBlocks) { i -> rsEncode(dataBlocks[i], gen) }

        val interleaved = ArrayList<Int>(totalDataCodewords + ecLen * numBlocks)
        val maxDataLen = dataBlocks.maxOf { it.size }
        for (c in 0 until maxDataLen) {
            for (b in 0 until numBlocks) {
                if (c < dataBlocks[b].size) interleaved.add(dataBlocks[b][c])
            }
        }
        for (c in 0 until ecLen) {
            for (b in 0 until numBlocks) interleaved.add(ecBlocks[b][c])
        }

        val modules = BooleanArray(size * size)
        val reserved = BooleanArray(size * size)
        fun setMod(r: Int, c: Int, dark: Boolean, lock: Boolean = true) {
            if (r !in 0 until size || c !in 0 until size) return
            modules[r * size + c] = dark
            if (lock) reserved[r * size + c] = true
        }

        // Finder patterns + separators
        val finders = arrayOf(0 to 0, 0 to size - 7, size - 7 to 0)
        for ((fr, fc) in finders) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = fr + dr
                    val c = fc + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                        )
                    setMod(r, c, dark, true)
                }
            }
        }

        // Alignment patterns
        val align = ALIGNMENT_POS[version]
        for (ar in align) {
            for (ac in align) {
                if (reserved[ar * size + ac]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        setMod(ar + dr, ac + dc, dark, true)
                    }
                }
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            if (!reserved[6 * size + i]) setMod(6, i, i % 2 == 0, true)
            if (!reserved[i * size + 6]) setMod(i, 6, i % 2 == 0, true)
        }

        // Dark module
        setMod(4 * version + 9, 8, true, true)

        // Reserve format info strips
        for (i in 0..8) {
            if (i != 6) {
                reserved[8 * size + i] = true
                reserved[i * size + 8] = true
            }
        }
        for (i in size - 8 until size) {
            reserved[8 * size + i] = true
            reserved[i * size + 8] = true
        }

        // Reserve version info for v7+
        if (version >= 7) {
            for (i in 0..5) {
                for (j in 0..2) {
                    reserved[i * size + (size - 11 + j)] = true
                    reserved[(size - 11 + j) * size + i] = true
                }
            }
        }

        // Place data bits in zig-zag columns
        var bitIdx = 0
        val totalStreamBits = interleaved.size * 8
        var up = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val r = if (up) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    val idx = r * size + c
                    if (!reserved[idx]) {
                        val bit = if (bitIdx < totalStreamBits) {
                            val cw = interleaved[bitIdx / 8]
                            ((cw ushr (7 - (bitIdx % 8))) and 1) != 0
                        } else false
                        // Mask pattern 0: (r + c) % 2 == 0
                        val masked = if ((r + c) % 2 == 0) !bit else bit
                        modules[idx] = masked
                        bitIdx++
                    }
                }
            }
            col -= 2
            up = !up
        }

        // Format info for ECC L (01) + Mask 0 (000) -> 0x77C4 (precomputed BCH + XOR 0x5412)
        val formatBits = 0x77C4
        for (i in 0..14) {
            val dark = ((formatBits ushr i) and 1) != 0
            // Horizontal & vertical copies
            when {
                i < 6 -> setMod(8, i, dark, true)
                i < 8 -> setMod(8, i + 1, dark, true)
                else -> setMod(14 - i, 8, dark, true)
            }
            when {
                i < 8 -> setMod(size - 1 - i, 8, dark, true)
                i < 9 -> setMod(8, size - 8, dark, true)
                else -> setMod(8, size - 15 + i, dark, true)
            }
        }

        // Version info for v7..10
        if (version >= 7) {
            val versionBits = computeVersionBits(version)
            for (i in 0 until 18) {
                val dark = ((versionBits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setMod(b, a, dark, true)
                setMod(a, b, dark, true)
            }
        }

        return Matrix(size, modules)
    }

    private fun computeVersionBits(version: Int): Int {
        var rem = version shl 12
        for (i in 17 downTo 12) {
            if ((rem ushr i) and 1 != 0) rem = rem xor (0x1F25 shl (i - 12))
        }
        return (version shl 12) or rem
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: IntArray, gen: IntArray): IntArray {
        val ecLen = gen.size - 1
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecLen) {
                    rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
                }
            }
        }
        return rem
    }
}
