package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpTextPrimary

data class QrCodeMatrix(
  val size: Int,
  val modules: BooleanArray,
) {
  fun get(row: Int, col: Int): Boolean = modules[row * size + col]
}

object QrCodeEncoder {

  private val expTable = IntArray(512)
  private val logTable = IntArray(256)

  init {
    var x = 1
    for (i in 0 until 255) {
      expTable[i] = x
      expTable[i + 255] = x
      logTable[x] = i
      x = x shl 1
      if ((x and 0x100) != 0) x = x xor 0x11D
    }
  }

  private fun gfMul(a: Int, b: Int): Int =
    if (a == 0 || b == 0) 0 else expTable[logTable[a] + logTable[b]]

  private fun rsGenerator(ecCount: Int): IntArray {
    var poly = intArrayOf(1)
    for (i in 0 until ecCount) {
      val next = IntArray(poly.size + 1)
      val root = expTable[i]
      for (j in poly.indices) {
        next[j] = next[j] xor poly[j]
        next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
      }
      poly = next
    }
    return poly
  }

  private fun rsComputeEc(data: IntArray, ecCount: Int): IntArray {
    val gen = rsGenerator(ecCount)
    val work = IntArray(data.size + ecCount)
    data.copyInto(work)
    for (i in data.indices) {
      val factor = work[i]
      if (factor != 0) {
        for (j in gen.indices) {
          work[i + j] = work[i + j] xor gfMul(gen[j], factor)
        }
      }
    }
    return work.copyOfRange(data.size, work.size)
  }

  private data class VersionSpec(
    val version: Int,
    val dataCodewords: Int,
    val blocks: Int,
    val blockDataCodewords: Int,
    val blockEcCodewords: Int,
  )

  // Error Correction Level M specifications for Versions 1..5 (up to 84 UTF-8 bytes)
  private val versionSpecsM =
    listOf(
      VersionSpec(version = 1, dataCodewords = 16, blocks = 1, blockDataCodewords = 16, blockEcCodewords = 10),
      VersionSpec(version = 2, dataCodewords = 28, blocks = 1, blockDataCodewords = 28, blockEcCodewords = 16),
      VersionSpec(version = 3, dataCodewords = 44, blocks = 1, blockDataCodewords = 44, blockEcCodewords = 26),
      VersionSpec(version = 4, dataCodewords = 64, blocks = 2, blockDataCodewords = 32, blockEcCodewords = 18),
      VersionSpec(version = 5, dataCodewords = 86, blocks = 2, blockDataCodewords = 43, blockEcCodewords = 24),
    )

  fun encode(content: String): QrCodeMatrix {
    val bytes = content.toByteArray(Charsets.UTF_8)
    // Byte mode: 4 bits mode + 8 bits length + 8*N data + up to 4 bits terminator <= dataCodewords * 8
    val neededBits = 4 + 8 + bytes.size * 8
    val spec =
      versionSpecsM.firstOrNull { neededBits <= it.dataCodewords * 8 }
        ?: versionSpecsM.last()

    val bitBuffer = ArrayList<Int>(spec.dataCodewords * 8)
    fun appendBits(value: Int, count: Int) {
      for (i in count - 1 downTo 0) {
        bitBuffer.add((value ushr i) and 1)
      }
    }

    // Mode 0100 (Byte)
    appendBits(0b0100, 4)
    appendBits(bytes.size, 8)
    for (b in bytes) {
      appendBits(b.toInt() and 0xFF, 8)
    }

    val totalDataBits = spec.dataCodewords * 8
    val terminatorLen = minOf(4, totalDataBits - bitBuffer.size)
    repeat(terminatorLen) { bitBuffer.add(0) }
    while (bitBuffer.size % 8 != 0) bitBuffer.add(0)

    var padByte = 0xEC
    while (bitBuffer.size < totalDataBits) {
      appendBits(padByte, 8)
      padByte = if (padByte == 0xEC) 0x11 else 0xEC
    }

    val dataBytes = IntArray(spec.dataCodewords) { idx ->
      var v = 0
      for (bit in 0 until 8) {
        v = (v shl 1) or bitBuffer[idx * 8 + bit]
      }
      v
    }

    val dataBlocks = Array(spec.blocks) { blockIdx ->
      val start = blockIdx * spec.blockDataCodewords
      dataBytes.copyOfRange(start, start + spec.blockDataCodewords)
    }
    val ecBlocks = Array(spec.blocks) { blockIdx ->
      rsComputeEc(dataBlocks[blockIdx], spec.blockEcCodewords)
    }

    val finalCodewords = ArrayList<Int>(spec.dataCodewords + spec.blocks * spec.blockEcCodewords)
    for (i in 0 until spec.blockDataCodewords) {
      for (b in 0 until spec.blocks) {
        finalCodewords.add(dataBlocks[b][i])
      }
    }
    for (i in 0 until spec.blockEcCodewords) {
      for (b in 0 until spec.blocks) {
        finalCodewords.add(ecBlocks[b][i])
      }
    }

    val size = 17 + 4 * spec.version
    val baseModules = BooleanArray(size * size)
    val isFunction = BooleanArray(size * size)

    fun setFunctionModule(row: Int, col: Int, dark: Boolean) {
      if (row in 0 until size && col in 0 until size) {
        val idx = row * size + col
        baseModules[idx] = dark
        isFunction[idx] = true
      }
    }

    fun drawFinder(topRow: Int, leftCol: Int) {
      for (dr in -1..7) {
        for (dc in -1..7) {
          val r = topRow + dr
          val c = leftCol + dc
          if (r in 0 until size && c in 0 until size) {
            val dark =
              dr in 0..6 &&
                dc in 0..6 &&
                (dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4))
            setFunctionModule(r, c, dark)
          }
        }
      }
    }

    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)

    if (spec.version >= 2) {
      val center = size - 7
      for (dr in -2..2) {
        for (dc in -2..2) {
          val dark = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
          setFunctionModule(center + dr, center + dc, dark)
        }
      }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
      val dark = (i % 2 == 0)
      setFunctionModule(6, i, dark)
      setFunctionModule(i, 6, dark)
    }

    // Dark module + reserve format info areas
    setFunctionModule(size - 8, 8, true)
    for (i in 0..8) {
      if (!isFunction[8 * size + i]) isFunction[8 * size + i] = true
      if (!isFunction[i * size + 8]) isFunction[i * size + 8] = true
    }
    for (i in size - 8 until size) {
      isFunction[8 * size + i] = true
    }
    for (i in size - 7 until size) {
      isFunction[i * size + 8] = true
    }

    // Place data + EC bits in zig-zag order
    val allBits = BooleanArray(finalCodewords.size * 8)
    for (i in finalCodewords.indices) {
      val cw = finalCodewords[i]
      for (b in 0 until 8) {
        allBits[i * 8 + b] = ((cw ushr (7 - b)) and 1) != 0
      }
    }

    var bitIdx = 0
    var upward = true
    var col = size - 1
    while (col > 0) {
      if (col == 6) col--
      for (step in 0 until size) {
        val row = if (upward) size - 1 - step else step
        for (dc in 0..1) {
          val c = col - dc
          val idx = row * size + c
          if (!isFunction[idx]) {
            baseModules[idx] = bitIdx < allBits.size && allBits[bitIdx++]
          }
        }
      }
      upward = !upward
      col -= 2
    }

    var bestMask = 0
    var bestPenalty = Int.MAX_VALUE
    var bestModules = baseModules

    for (mask in 0 until 8) {
      val candidate = baseModules.copyOf()
      for (r in 0 until size) {
        for (c in 0 until size) {
          val idx = r * size + c
          if (!isFunction[idx] && shouldInvert(mask, r, c)) {
            candidate[idx] = !candidate[idx]
          }
        }
      }
      writeFormatBits(candidate, size, mask)
      val penalty = computePenalty(candidate, size)
      if (penalty < bestPenalty) {
        bestPenalty = penalty
        bestMask = mask
        bestModules = candidate
      }
    }

    // Ensure format bits match bestMask
    writeFormatBits(bestModules, size, bestMask)
    return QrCodeMatrix(size = size, modules = bestModules)
  }

  private fun shouldInvert(mask: Int, r: Int, c: Int): Boolean =
    when (mask) {
      0 -> (r + c) % 2 == 0
      1 -> r % 2 == 0
      2 -> c % 3 == 0
      3 -> (r + c) % 3 == 0
      4 -> ((r / 2) + (c / 3)) % 2 == 0
      5 -> (r * c) % 2 + (r * c) % 3 == 0
      6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
      7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
      else -> false
    }

  private fun writeFormatBits(modules: BooleanArray, size: Int, mask: Int) {
    // Error correction level M = 0b00
    val data5 = mask and 0b111
    var rem = data5 shl 10
    for (bit in 14 downTo 10) {
      if (((rem ushr bit) and 1) != 0) {
        rem = rem xor (0x537 shl (bit - 10))
      }
    }
    val format = ((data5 shl 10) or rem) xor 0x5412

    fun bit(pos: Int): Boolean = ((format ushr pos) and 1) != 0

    // Top-left horizontal & vertical
    for (i in 0..5) modules[8 * size + i] = bit(14 - i)
    modules[8 * size + 7] = bit(8)
    modules[8 * size + 8] = bit(7)
    modules[7 * size + 8] = bit(6)
    for (i in 0..5) modules[(5 - i) * size + 8] = bit(i)

    // Bottom-left vertical & Top-right horizontal
    for (i in 0..6) modules[(size - 1 - i) * size + 8] = bit(14 - i)
    for (i in 0..7) modules[8 * size + (size - 8 + i)] = bit(7 - i)
  }

  private fun computePenalty(modules: BooleanArray, size: Int): Int {
    var penalty = 0
    // Rule 1: 5+ consecutive same-color modules
    for (r in 0 until size) {
      var runColor = modules[r * size]
      var runLen = 1
      for (c in 1 until size) {
        val curr = modules[r * size + c]
        if (curr == runColor) {
          runLen++
          if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
        } else {
          runColor = curr
          runLen = 1
        }
      }
    }
    for (c in 0 until size) {
      var runColor = modules[c]
      var runLen = 1
      for (r in 1 until size) {
        val curr = modules[r * size + c]
        if (curr == runColor) {
          runLen++
          if (runLen == 5) penalty += 3 else if (runLen > 5) penalty += 1
        } else {
          runColor = curr
          runLen = 1
        }
      }
    }
    // Rule 2: 2x2 blocks
    for (r in 0 until size - 1) {
      for (c in 0 until size - 1) {
        val v = modules[r * size + c]
        if (
          v == modules[r * size + c + 1] &&
            v == modules[(r + 1) * size + c] &&
            v == modules[(r + 1) * size + c + 1]
        ) {
          penalty += 3
        }
      }
    }
    // Rule 4: dark ratio balance
    var darkCount = 0
    for (m in modules) if (m) darkCount++
    val percent = (darkCount * 100) / modules.size
    val diff = kotlin.math.abs(percent - 50)
    penalty += (diff / 5) * 10
    return penalty
  }
}

@Composable
fun QrCodeCard(
  content: String,
  modifier: Modifier = Modifier,
  qrSize: Dp = 188.dp,
  moduleColor: Color = PnpTextPrimary,
) {
  val matrix = remember(content) { QrCodeEncoder.encode(content) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = PnpCardWhite,
    border = BorderStroke(1.dp, PnpGreenBorder),
    shadowElevation = 2.dp,
    modifier = modifier.testTag("usdt_qr_code"),
  ) {
    Box(
      modifier = Modifier.padding(14.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(qrSize)) {
        val quietModules = 2
        val totalModules = matrix.size + quietModules * 2
        val cellSize = size.width / totalModules.toFloat()

        drawRect(color = Color.White, size = size)

        for (r in 0 until matrix.size) {
          for (c in 0 until matrix.size) {
            if (matrix.get(r, c)) {
              drawRect(
                color = moduleColor,
                topLeft = Offset(
                  x = (c + quietModules) * cellSize,
                  y = (r + quietModules) * cellSize,
                ),
                size = Size(width = cellSize + 0.4f, height = cellSize + 0.4f),
              )
            }
          }
        }
      }
    }
  }
}
