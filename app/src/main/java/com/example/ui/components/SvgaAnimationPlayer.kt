package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.InflaterInputStream
import java.util.zip.ZipInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin SVGA 2.0 (zlib Protobuf) & SVGA 1.x (ZIP + movie.spec) parser and renderer.
 * Avoids third-party JitPack dependencies and supports transparent Compose Canvas overlays.
 */
object SvgaCodec {

  private const val MAX_MOVIE_BYTES = 24 * 1024 * 1024
  private const val MAX_INFLATED_BYTES = 48 * 1024 * 1024

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val movieCache = object : LruCache<String, SvgaMovie>(12) {}

  fun isSvgaMediaSource(uriOrPath: String?): Boolean {
    if (uriOrPath.isNullOrBlank()) return false
    val trimmed = uriOrPath.trim()
    if (trimmed.startsWith("data:application/svga", ignoreCase = true)) return true
    val withoutQuery = trimmed.substringBefore('?').substringBefore('#')
    val decoded = try {
      URLDecoder.decode(withoutQuery, "UTF-8")
    } catch (_: Throwable) {
      withoutQuery
    }
    if (decoded.trimEnd().endsWith(".svga", ignoreCase = true)) return true
    if (withoutQuery.trimEnd().endsWith(".svga", ignoreCase = true)) return true
    return false
  }

  fun isSvgaFileBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 4) return false
    // 1. SVGA 1.x ZIP archive containing movie.spec
    if (bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
      return try {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
          var entry = zis.nextEntry
          while (entry != null) {
            if (entry.name.equals("movie.spec", ignoreCase = true) ||
              entry.name.endsWith("/movie.spec", ignoreCase = true)
            ) {
              return true
            }
            entry = zis.nextEntry
          }
          false
        }
      } catch (_: Throwable) {
        false
      }
    }
    // 2. SVGA 2.0 zlib stream containing MovieEntity protobuf
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    if (b0 == 0x78 && (b1 == 0x01 || b1 == 0x5E || b1 == 0x9C || b1 == 0xDA)) {
      return try {
        InflaterInputStream(ByteArrayInputStream(bytes)).use { inf ->
          val probe = ByteArray(512)
          val read = inf.read(probe)
          if (read <= 2) return false
          looksLikeMovieProtobuf(probe, read)
        }
      } catch (_: Throwable) {
        false
      }
    }
    return false
  }

  private fun looksLikeMovieProtobuf(data: ByteArray, length: Int): Boolean {
    var pos = 0
    var validFields = 0
    while (pos < length) {
      val (tag, nextPos) = readVarint(data, pos, length) ?: break
      pos = nextPos
      val fieldNumber = (tag ushr 3).toInt()
      val wireType = (tag and 0x07).toInt()
      if (fieldNumber !in 1..5 || wireType != 2) return false
      val (len, lenPos) = readVarint(data, pos, length) ?: break
      pos = lenPos
      if (len < 0 || len > MAX_INFLATED_BYTES) return false
      validFields++
      if (fieldNumber == 2 || fieldNumber == 3 || fieldNumber == 4) return true
      val advance = len.toInt()
      if (pos + advance >= length) break
      pos += advance
    }
    return validFields > 0
  }

  fun loadMovieFromBytes(bytes: ByteArray, cacheKey: String? = null): SvgaMovie? {
    if (bytes.isEmpty() || bytes.size > MAX_MOVIE_BYTES) return null
    if (!cacheKey.isNullOrBlank()) {
      movieCache.get(cacheKey)?.let { return it }
    }
    val movie = try {
      if (bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
        parseZipSvga1x(bytes)
      } else {
        val inflated = inflateZlibBytes(bytes)
        if (inflated != null) {
          parseProtobufSvga2(inflated)
        } else {
          // Fallback in case raw un-compressed MovieEntity protobuf was passed
          parseProtobufSvga2(bytes)
        }
      }
    } catch (_: Throwable) {
      null
    }
    if (movie != null && !cacheKey.isNullOrBlank()) {
      movieCache.put(cacheKey, movie)
    }
    return movie
  }

  fun loadMovie(context: Context, source: String): SvgaMovie? {
    val clean = source.trim()
    if (clean.isBlank()) return null
    movieCache.get(clean)?.let { return it }

    val bytes = resolveSourceBytes(context, clean) ?: return null
    return loadMovieFromBytes(bytes, cacheKey = clean)
  }

  private const val SVGA_WEB_PLACEHOLDER_DATA_URI =
    "data:image/svg+xml;utf8,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 128 128'%3E%3Cdefs%3E%3ClinearGradient id='g' x1='0' y1='0' x2='1' y2='1'%3E%3Cstop offset='0%25' stop-color='%23FF007F'/%3E%3Cstop offset='50%25' stop-color='%237C4DFF'/%3E%3Cstop offset='100%25' stop-color='%2300E5FF'/%3E%3C/linearGradient%3E%3C/defs%3E%3Crect width='128' height='128' rx='24' fill='%2312062B'/%3E%3Crect x='6' y='6' width='116' height='116' rx='20' fill='none' stroke='url(%23g)' stroke-width='4'/%3E%3Ctext x='64' y='72' text-anchor='middle' font-family='sans-serif' font-weight='900' font-size='26' fill='%23FFFFFF'%3ESVGA%3C/text%3E%3C/svg%3E"

  private val previewScope = kotlinx.coroutines.CoroutineScope(
    kotlinx.coroutines.SupervisorJob() + Dispatchers.IO
  )

  fun resolveCachedOrLocalSvgaPreviewFile(context: Context, svgaSource: String): String {
    val clean = svgaSource.trim()
    if (clean.isBlank() || !isSvgaMediaSource(clean)) return clean
    return try {
      val hash = sha256Hex(clean).take(24)
      val outDir = File(context.filesDir, "svga_previews").apply { mkdirs() }
      val outFile = File(outDir, "preview_$hash.png")
      if (outFile.exists() && outFile.length() > 128L) {
        return "file://${outFile.absolutePath}"
      }
      if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        previewScope.launch {
          resolveOrExtractSvgaPreviewFile(context.applicationContext ?: context, clean)
        }
        return SVGA_WEB_PLACEHOLDER_DATA_URI
      }
      resolveOrExtractSvgaPreviewFile(context, clean) ?: SVGA_WEB_PLACEHOLDER_DATA_URI
    } catch (_: Throwable) {
      SVGA_WEB_PLACEHOLDER_DATA_URI
    }
  }

  fun resolveOrExtractSvgaPreviewFile(context: Context, svgaSource: String): String? {
    val clean = svgaSource.trim()
    if (clean.isBlank() || !isSvgaMediaSource(clean)) return null
    return try {
      val hash = sha256Hex(clean).take(24)
      val outDir = File(context.filesDir, "svga_previews").apply { mkdirs() }
      val outFile = File(outDir, "preview_$hash.png")
      if (outFile.exists() && outFile.length() > 128L) {
        return "file://${outFile.absolutePath}"
      }
      val movie = loadMovie(context, clean) ?: return null
      val previewBitmap = renderPreviewBitmap(movie, 256) ?: return null
      FileOutputStream(outFile).use { fos ->
        previewBitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
        fos.flush()
      }
      if (outFile.exists() && outFile.length() > 0L) {
        "file://${outFile.absolutePath}"
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  fun renderPreviewBitmap(movie: SvgaMovie, targetSizePx: Int = 256): Bitmap? {
    val vw = movie.viewBoxWidth.coerceAtLeast(1f)
    val vh = movie.viewBoxHeight.coerceAtLeast(1f)
    val scale = min(targetSizePx.toFloat() / vw, targetSizePx.toFloat() / vh)
    val outW = (vw * scale).toInt().coerceIn(32, targetSizePx)
    val outH = (vh * scale).toInt().coerceIn(32, targetSizePx)
    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val bestFrameIndex = findMostVisibleFrameIndex(movie)
    drawSvgaFrame(
      canvas = canvas,
      width = outW.toFloat(),
      height = outH.toFloat(),
      movie = movie,
      frameIndex = bestFrameIndex,
      contentScale = ContentScale.Fit
    )
    return bmp
  }

  private fun findMostVisibleFrameIndex(movie: SvgaMovie): Int {
    val total = movie.frames.coerceAtLeast(1)
    var bestIdx = 0
    var bestScore = -1f
    val step = max(1, total / 20)
    var idx = 0
    while (idx < total) {
      var score = 0f
      for (sprite in movie.sprites) {
        if (sprite.imageKey.endsWith(".matte", ignoreCase = true)) continue
        val frame = sprite.frames.getOrNull(idx) ?: continue
        if (frame.alpha > 0.05f) {
          score += frame.alpha
        }
      }
      if (score > bestScore) {
        bestScore = score
        bestIdx = idx
      }
      idx += step
    }
    return bestIdx
  }

  private fun resolveSourceBytes(context: Context, source: String): ByteArray? {
    return try {
      when {
        source.startsWith("data:", ignoreCase = true) -> {
          val comma = source.indexOf(',')
          if (comma > 0) {
            Base64.decode(source.substring(comma + 1), Base64.DEFAULT)
          } else {
            null
          }
        }
        source.startsWith("http://", ignoreCase = true) || source.startsWith("https://", ignoreCase = true) -> {
          val cacheDir = File(context.cacheDir, "svga_cache").apply { mkdirs() }
          val cacheFile = File(cacheDir, "${sha256Hex(source)}.svga")
          if (cacheFile.exists() && cacheFile.length() > 8L) {
            return cacheFile.readBytes()
          }
          val req = Request.Builder().url(source).build()
          val downloaded = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val bytes = resp.body?.bytes() ?: return null
            if (bytes.size > MAX_MOVIE_BYTES) return null
            bytes
          }
          try {
            FileOutputStream(cacheFile).use { it.write(downloaded) }
          } catch (_: Throwable) {}
          downloaded
        }
        source.startsWith("file:///android_asset/", ignoreCase = true) -> {
          val assetPath = source.removePrefix("file:///android_asset/").trimStart('/')
          context.assets.open(assetPath).use { it.readBytes() }
        }
        source.startsWith("file://", ignoreCase = true) -> {
          val path = Uri.parse(source).path ?: return null
          val f = File(path)
          if (f.exists()) f.readBytes() else null
        }
        source.startsWith("content://", ignoreCase = true) -> {
          context.contentResolver.openInputStream(Uri.parse(source))?.use { it.readBytes() }
        }
        source.startsWith("/") -> {
          val f = File(source)
          if (f.exists()) f.readBytes() else null
        }
        else -> {
          context.assets.open(source.trimStart('/')).use { it.readBytes() }
        }
      }
    } catch (_: Throwable) {
      null
    }
  }

  private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun inflateZlibBytes(compressed: ByteArray): ByteArray? {
    return try {
      InflaterInputStream(ByteArrayInputStream(compressed)).use { inf ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
          val r = inf.read(buf)
          if (r <= 0) break
          total += r
          if (total > MAX_INFLATED_BYTES) return null
          out.write(buf, 0, r)
        }
        out.toByteArray()
      }
    } catch (_: Throwable) {
      null
    }
  }

  // -------------------------------------------------------------------------
  // SVGA 2.0 PROTOBUF DECODER
  // -------------------------------------------------------------------------
  private fun parseProtobufSvga2(data: ByteArray): SvgaMovie? {
    var viewBoxWidth = 0f
    var viewBoxHeight = 0f
    var fps = 20
    var frames = 0
    val images = LinkedHashMap<String, Bitmap>()
    val sprites = ArrayList<SvgaSprite>()

    var pos = 0
    val end = data.size
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val fieldNumber = (tag ushr 3).toInt()
      val wireType = (tag and 0x07).toInt()
      when (fieldNumber) {
        1 -> {
          // version string
          if (wireType == 2) {
            val (len, lPos) = readVarint(data, pos, end) ?: break
            pos = (lPos + len.toInt()).coerceAtMost(end)
          } else {
            pos = skipField(data, pos, end, wireType)
          }
        }
        2 -> {
          // MovieParams
          if (wireType == 2) {
            val (len, lPos) = readVarint(data, pos, end) ?: break
            val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
            val params = parseMovieParams(data, lPos, msgEnd)
            viewBoxWidth = params.first
            viewBoxHeight = params.second
            fps = params.third
            frames = params.fourth
            pos = msgEnd
          } else {
            pos = skipField(data, pos, end, wireType)
          }
        }
        3 -> {
          // map<string, bytes> images entry
          if (wireType == 2) {
            val (len, lPos) = readVarint(data, pos, end) ?: break
            val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
            parseImageEntry(data, lPos, msgEnd)?.let { (k, bmp) ->
              images[k] = bmp
            }
            pos = msgEnd
          } else {
            pos = skipField(data, pos, end, wireType)
          }
        }
        4 -> {
          // repeated SpriteEntity sprites
          if (wireType == 2) {
            val (len, lPos) = readVarint(data, pos, end) ?: break
            val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
            parseSpriteEntity(data, lPos, msgEnd)?.let { sprites.add(it) }
            pos = msgEnd
          } else {
            pos = skipField(data, pos, end, wireType)
          }
        }
        else -> {
          pos = skipField(data, pos, end, wireType)
        }
      }
    }

    val resolvedFrames = if (frames > 0) frames else sprites.maxOfOrNull { it.frames.size } ?: 0
    if (resolvedFrames <= 0) return null
    val resolvedW = if (viewBoxWidth > 0f) viewBoxWidth else 512f
    val resolvedH = if (viewBoxHeight > 0f) viewBoxHeight else 512f
    val resolvedFps = fps.coerceIn(1, 120)
    return SvgaMovie(
      viewBoxWidth = resolvedW,
      viewBoxHeight = resolvedH,
      fps = resolvedFps,
      frames = resolvedFrames,
      images = images,
      sprites = sprites
    )
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

  private fun parseMovieParams(data: ByteArray, start: Int, end: Int): Quad<Float, Float, Int, Int> {
    var w = 0f
    var h = 0f
    var fps = 20
    var frames = 0
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      when {
        field == 1 && wire == 5 -> { w = readFloatLE(data, pos); pos += 4 }
        field == 2 && wire == 5 -> { h = readFloatLE(data, pos); pos += 4 }
        field == 3 && wire == 0 -> {
          val (v, nPos) = readVarint(data, pos, end) ?: break
          fps = v.toInt(); pos = nPos
        }
        field == 4 && wire == 0 -> {
          val (v, nPos) = readVarint(data, pos, end) ?: break
          frames = v.toInt(); pos = nPos
        }
        else -> pos = skipField(data, pos, end, wire)
      }
    }
    return Quad(w, h, fps, frames)
  }

  private fun parseImageEntry(data: ByteArray, start: Int, end: Int): Pair<String, Bitmap>? {
    var key = ""
    var imgBytes: ByteArray? = null
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 2) {
        val (len, lPos) = readVarint(data, pos, end) ?: break
        val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
        if (field == 1) {
          key = String(data, lPos, msgEnd - lPos, Charsets.UTF_8)
        } else if (field == 2) {
          imgBytes = data.copyOfRange(lPos, msgEnd)
        }
        pos = msgEnd
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    if (key.isBlank() || imgBytes == null || imgBytes.isEmpty()) return null
    val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size) ?: return null
    return key to bmp
  }

  private fun parseSpriteEntity(data: ByteArray, start: Int, end: Int): SvgaSprite? {
    var imageKey = ""
    var matteKey = ""
    val frames = ArrayList<SvgaFrame>()
    var previousShapes: List<SvgaShape> = emptyList()

    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      when {
        field == 1 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          imageKey = String(data, lPos, msgEnd - lPos, Charsets.UTF_8)
          pos = msgEnd
        }
        field == 2 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val frame = parseFrameEntity(data, lPos, msgEnd, previousShapes)
          if (frame.shapes.isNotEmpty()) {
            previousShapes = frame.shapes
          }
          frames.add(frame)
          pos = msgEnd
        }
        field == 3 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          matteKey = String(data, lPos, msgEnd - lPos, Charsets.UTF_8)
          pos = msgEnd
        }
        else -> pos = skipField(data, pos, end, wire)
      }
    }
    return SvgaSprite(imageKey = imageKey, matteKey = matteKey, frames = frames)
  }

  private fun parseFrameEntity(
    data: ByteArray,
    start: Int,
    end: Int,
    previousShapes: List<SvgaShape>
  ): SvgaFrame {
    var alpha = 0f
    var layoutX = 0f
    var layoutY = 0f
    var layoutW = 0f
    var layoutH = 0f
    var a = 1f
    var b = 0f
    var c = 0f
    var d = 1f
    var tx = 0f
    var ty = 0f
    var clipPathStr = ""
    val shapes = ArrayList<SvgaShape>()

    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      when {
        field == 1 && wire == 5 -> { alpha = readFloatLE(data, pos); pos += 4 }
        field == 2 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val layout = parseLayout(data, lPos, msgEnd)
          layoutX = layout.first; layoutY = layout.second; layoutW = layout.third; layoutH = layout.fourth
          pos = msgEnd
        }
        field == 3 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val tr = parseTransform(data, lPos, msgEnd)
          a = tr[0]; b = tr[1]; c = tr[2]; d = tr[3]; tx = tr[4]; ty = tr[5]
          pos = msgEnd
        }
        field == 4 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          clipPathStr = String(data, lPos, msgEnd - lPos, Charsets.UTF_8)
          pos = msgEnd
        }
        field == 5 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val shape = parseShapeEntity(data, lPos, msgEnd)
          if (shape.isKeep) {
            shapes.addAll(previousShapes)
          } else {
            shapes.add(shape)
          }
          pos = msgEnd
        }
        else -> pos = skipField(data, pos, end, wire)
      }
    }

    val matrix = Matrix().apply {
      setValues(
        floatArrayOf(
          a, c, tx,
          b, d, ty,
          0f, 0f, 1f
        )
      )
    }
    val clipPath = if (clipPathStr.isNotBlank()) SvgPathParser.parse(clipPathStr) else null

    return SvgaFrame(
      alpha = alpha.coerceIn(0f, 1f),
      layoutWidth = layoutW,
      layoutHeight = layoutH,
      layoutX = layoutX,
      layoutY = layoutY,
      transform = matrix,
      clipPath = clipPath,
      shapes = shapes
    )
  }

  private fun parseLayout(data: ByteArray, start: Int, end: Int): Quad<Float, Float, Float, Float> {
    var x = 0f; var y = 0f; var w = 0f; var h = 0f
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 5) {
        when (field) {
          1 -> x = readFloatLE(data, pos)
          2 -> y = readFloatLE(data, pos)
          3 -> w = readFloatLE(data, pos)
          4 -> h = readFloatLE(data, pos)
        }
        pos += 4
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    return Quad(x, y, w, h)
  }

  private fun parseTransform(data: ByteArray, start: Int, end: Int): FloatArray {
    val tr = floatArrayOf(1f, 0f, 0f, 1f, 0f, 0f)
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 5 && field in 1..6) {
        tr[field - 1] = readFloatLE(data, pos)
        pos += 4
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    return tr
  }

  private fun parseShapeEntity(data: ByteArray, start: Int, end: Int): SvgaShape {
    var type = 0
    val path = Path()
    var style: SvgaShapeStyle? = null
    var transform: Matrix? = null

    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      when {
        field == 1 && wire == 0 -> {
          val (v, nPos) = readVarint(data, pos, end) ?: break
          type = v.toInt(); pos = nPos
        }
        field == 2 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val dStr = parseShapeArgsD(data, lPos, msgEnd)
          if (dStr.isNotBlank()) {
            path.set(SvgPathParser.parse(dStr))
          }
          pos = msgEnd
        }
        field == 3 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          parseRectArgs(data, lPos, msgEnd, path)
          pos = msgEnd
        }
        field == 4 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          parseEllipseArgs(data, lPos, msgEnd, path)
          pos = msgEnd
        }
        field == 10 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          style = parseShapeStyle(data, lPos, msgEnd)
          pos = msgEnd
        }
        field == 11 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          val tr = parseTransform(data, lPos, msgEnd)
          transform = Matrix().apply {
            setValues(floatArrayOf(tr[0], tr[2], tr[4], tr[1], tr[3], tr[5], 0f, 0f, 1f))
          }
          pos = msgEnd
        }
        else -> pos = skipField(data, pos, end, wire)
      }
    }
    return SvgaShape(
      isKeep = type == 3,
      path = path,
      style = style,
      transform = transform
    )
  }

  private fun parseShapeArgsD(data: ByteArray, start: Int, end: Int): String {
    var d = ""
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (field == 1 && wire == 2) {
        val (len, lPos) = readVarint(data, pos, end) ?: break
        val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
        d = String(data, lPos, msgEnd - lPos, Charsets.UTF_8)
        pos = msgEnd
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    return d
  }

  private fun parseRectArgs(data: ByteArray, start: Int, end: Int, outPath: Path) {
    var x = 0f; var y = 0f; var w = 0f; var h = 0f; var cr = 0f
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 5 && field in 1..5) {
        when (field) {
          1 -> x = readFloatLE(data, pos)
          2 -> y = readFloatLE(data, pos)
          3 -> w = readFloatLE(data, pos)
          4 -> h = readFloatLE(data, pos)
          5 -> cr = readFloatLE(data, pos)
        }
        pos += 4
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    outPath.addRoundRect(RectF(x, y, x + w, y + h), cr, cr, Path.Direction.CW)
  }

  private fun parseEllipseArgs(data: ByteArray, start: Int, end: Int, outPath: Path) {
    var x = 0f; var y = 0f; var rx = 0f; var ry = 0f
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 5 && field in 1..4) {
        when (field) {
          1 -> x = readFloatLE(data, pos)
          2 -> y = readFloatLE(data, pos)
          3 -> rx = readFloatLE(data, pos)
          4 -> ry = readFloatLE(data, pos)
        }
        pos += 4
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    outPath.addOval(RectF(x - rx, y - ry, x + rx, y + ry), Path.Direction.CW)
  }

  private fun parseShapeStyle(data: ByteArray, start: Int, end: Int): SvgaShapeStyle {
    var fillColor: Int? = null
    var strokeColor: Int? = null
    var strokeWidth = 0f
    var lineCap = Paint.Cap.BUTT
    var lineJoin = Paint.Join.MITER
    var miterLimit = 0f
    var dash1 = 0f
    var dash2 = 0f
    var dash3 = 0f

    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      when {
        field == 1 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          fillColor = parseRgbaColor(data, lPos, msgEnd)
          pos = msgEnd
        }
        field == 2 && wire == 2 -> {
          val (len, lPos) = readVarint(data, pos, end) ?: break
          val msgEnd = (lPos + len.toInt()).coerceAtMost(end)
          strokeColor = parseRgbaColor(data, lPos, msgEnd)
          pos = msgEnd
        }
        field == 3 && wire == 5 -> { strokeWidth = readFloatLE(data, pos); pos += 4 }
        field == 4 && wire == 0 -> {
          val (v, nPos) = readVarint(data, pos, end) ?: break
          lineCap = when (v.toInt()) {
            1 -> Paint.Cap.ROUND
            2 -> Paint.Cap.SQUARE
            else -> Paint.Cap.BUTT
          }
          pos = nPos
        }
        field == 5 && wire == 0 -> {
          val (v, nPos) = readVarint(data, pos, end) ?: break
          lineJoin = when (v.toInt()) {
            1 -> Paint.Join.ROUND
            2 -> Paint.Join.BEVEL
            else -> Paint.Join.MITER
          }
          pos = nPos
        }
        field == 6 && wire == 5 -> { miterLimit = readFloatLE(data, pos); pos += 4 }
        field == 7 && wire == 5 -> { dash1 = readFloatLE(data, pos); pos += 4 }
        field == 8 && wire == 5 -> { dash2 = readFloatLE(data, pos); pos += 4 }
        field == 9 && wire == 5 -> { dash3 = readFloatLE(data, pos); pos += 4 }
        else -> pos = skipField(data, pos, end, wire)
      }
    }

    val dash = if (dash1 > 0f || dash2 > 0f) {
      floatArrayOf(dash1.coerceAtLeast(1f), dash2.coerceAtLeast(0.5f))
    } else null

    return SvgaShapeStyle(
      fillColor = fillColor,
      strokeColor = strokeColor,
      strokeWidth = strokeWidth,
      lineCap = lineCap,
      lineJoin = lineJoin,
      miterLimit = miterLimit,
      dash = dash,
      dashPhase = dash3
    )
  }

  private fun parseRgbaColor(data: ByteArray, start: Int, end: Int): Int {
    var r = 0f; var g = 0f; var b = 0f; var a = 0f
    var pos = start
    while (pos < end) {
      val (tag, nextPos) = readVarint(data, pos, end) ?: break
      pos = nextPos
      val field = (tag ushr 3).toInt()
      val wire = (tag and 0x07).toInt()
      if (wire == 5 && field in 1..4) {
        when (field) {
          1 -> r = readFloatLE(data, pos)
          2 -> g = readFloatLE(data, pos)
          3 -> b = readFloatLE(data, pos)
          4 -> a = readFloatLE(data, pos)
        }
        pos += 4
      } else {
        pos = skipField(data, pos, end, wire)
      }
    }
    return android.graphics.Color.argb(
      (a * 255f).toInt().coerceIn(0, 255),
      (r * 255f).toInt().coerceIn(0, 255),
      (g * 255f).toInt().coerceIn(0, 255),
      (b * 255f).toInt().coerceIn(0, 255)
    )
  }

  // -------------------------------------------------------------------------
  // SVGA 1.x ZIP (movie.spec + PNG entries)
  // -------------------------------------------------------------------------
  private fun parseZipSvga1x(bytes: ByteArray): SvgaMovie? {
    var specJson: JSONObject? = null
    val rawImages = LinkedHashMap<String, ByteArray>()

    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        if (!entry.isDirectory) {
          val entryBytes = zis.readBytes()
          val cleanName = entry.name.substringAfterLast('/')
          if (cleanName.equals("movie.spec", ignoreCase = true)) {
            specJson = try {
              JSONObject(String(entryBytes, Charsets.UTF_8))
            } catch (_: Throwable) {
              null
            }
          } else if (cleanName.isNotBlank()) {
            val baseKey = cleanName.substringBeforeLast('.')
            rawImages[cleanName] = entryBytes
            rawImages[baseKey] = entryBytes
          }
        }
        entry = zis.nextEntry
      }
    }

    val spec = specJson ?: return null
    val movieObj = spec.optJSONObject("movie") ?: return null
    val viewBox = movieObj.optJSONObject("viewBox")
    val viewBoxW = viewBox?.optDouble("width", 512.0)?.toFloat() ?: 512f
    val viewBoxH = viewBox?.optDouble("height", 512.0)?.toFloat() ?: 512f
    val fps = movieObj.optInt("fps", 20).coerceIn(1, 120)
    val totalFrames = movieObj.optInt("frames", 0)

    val images = LinkedHashMap<String, Bitmap>()
    rawImages.forEach { (k, imgData) ->
      BitmapFactory.decodeByteArray(imgData, 0, imgData.size)?.let { bmp ->
        images[k] = bmp
      }
    }

    val sprites = ArrayList<SvgaSprite>()
    val spritesArr = spec.optJSONArray("sprites")
    if (spritesArr != null) {
      for (i in 0 until spritesArr.length()) {
        val spObj = spritesArr.optJSONObject(i) ?: continue
        val imageKey = spObj.optString("imageKey", "")
        val matteKey = spObj.optString("matteKey", "")
        val framesArr = spObj.optJSONArray("frames")
        val framesList = ArrayList<SvgaFrame>()
        if (framesArr != null) {
          for (j in 0 until framesArr.length()) {
            val fObj = framesArr.optJSONObject(j) ?: continue
            val alpha = fObj.optDouble("alpha", 0.0).toFloat().coerceIn(0f, 1f)
            val lay = fObj.optJSONObject("layout")
            val lx = lay?.optDouble("x", 0.0)?.toFloat() ?: 0f
            val ly = lay?.optDouble("y", 0.0)?.toFloat() ?: 0f
            val lw = lay?.optDouble("width", 0.0)?.toFloat() ?: 0f
            val lh = lay?.optDouble("height", 0.0)?.toFloat() ?: 0f
            val tr = fObj.optJSONObject("transform")
            val a = tr?.optDouble("a", 1.0)?.toFloat() ?: 1f
            val b = tr?.optDouble("b", 0.0)?.toFloat() ?: 0f
            val c = tr?.optDouble("c", 0.0)?.toFloat() ?: 0f
            val d = tr?.optDouble("d", 1.0)?.toFloat() ?: 1f
            val tx = tr?.optDouble("tx", 0.0)?.toFloat() ?: 0f
            val ty = tr?.optDouble("ty", 0.0)?.toFloat() ?: 0f
            val clipPathStr = fObj.optString("clipPath", "")
            val mat = Matrix().apply {
              setValues(floatArrayOf(a, c, tx, b, d, ty, 0f, 0f, 1f))
            }
            framesList.add(
              SvgaFrame(
                alpha = alpha,
                layoutWidth = lw,
                layoutHeight = lh,
                layoutX = lx,
                layoutY = ly,
                transform = mat,
                clipPath = if (clipPathStr.isNotBlank()) SvgPathParser.parse(clipPathStr) else null,
                shapes = emptyList()
              )
            )
          }
        }
        sprites.add(SvgaSprite(imageKey = imageKey, matteKey = matteKey, frames = framesList))
      }
    }

    val resolvedFrames = if (totalFrames > 0) totalFrames else sprites.maxOfOrNull { it.frames.size } ?: 0
    if (resolvedFrames <= 0) return null
    return SvgaMovie(
      viewBoxWidth = if (viewBoxW > 0f) viewBoxW else 512f,
      viewBoxHeight = if (viewBoxH > 0f) viewBoxH else 512f,
      fps = fps,
      frames = resolvedFrames,
      images = images,
      sprites = sprites
    )
  }

  private fun readVarint(data: ByteArray, start: Int, end: Int): Pair<Long, Int>? {
    var result = 0L
    var shift = 0
    var pos = start
    while (pos < end && shift < 64) {
      val b = data[pos++].toInt() and 0xFF
      result = result or ((b and 0x7F).toLong() shl shift)
      if ((b and 0x80) == 0) {
        return result to pos
      }
      shift += 7
    }
    return null
  }

  private fun readFloatLE(data: ByteArray, pos: Int): Float {
    if (pos + 4 > data.size) return 0f
    val bits = (data[pos].toInt() and 0xFF) or
      ((data[pos + 1].toInt() and 0xFF) shl 8) or
      ((data[pos + 2].toInt() and 0xFF) shl 16) or
      ((data[pos + 3].toInt() and 0xFF) shl 24)
    return java.lang.Float.intBitsToFloat(bits)
  }

  private fun skipField(data: ByteArray, pos: Int, end: Int, wireType: Int): Int {
    return when (wireType) {
      0 -> readVarint(data, pos, end)?.second ?: end
      1 -> (pos + 8).coerceAtMost(end)
      2 -> {
        val (len, lPos) = readVarint(data, pos, end) ?: return end
        (lPos + len.toInt()).coerceAtMost(end)
      }
      5 -> (pos + 4).coerceAtMost(end)
      else -> end
    }
  }
}

data class SvgaMovie(
  val viewBoxWidth: Float,
  val viewBoxHeight: Float,
  val fps: Int,
  val frames: Int,
  val images: Map<String, Bitmap>,
  val sprites: List<SvgaSprite>
)

data class SvgaSprite(
  val imageKey: String,
  val matteKey: String,
  val frames: List<SvgaFrame>
)

data class SvgaFrame(
  val alpha: Float,
  val layoutWidth: Float,
  val layoutHeight: Float,
  val layoutX: Float,
  val layoutY: Float,
  val transform: Matrix,
  val clipPath: Path?,
  val shapes: List<SvgaShape>
)

data class SvgaShapeStyle(
  val fillColor: Int?,
  val strokeColor: Int?,
  val strokeWidth: Float,
  val lineCap: Paint.Cap,
  val lineJoin: Paint.Join,
  val miterLimit: Float,
  val dash: FloatArray?,
  val dashPhase: Float
)

data class SvgaShape(
  val isKeep: Boolean,
  val path: Path,
  val style: SvgaShapeStyle?,
  val transform: Matrix?
)

/**
 * Lightweight SVG path parser for SVGA `ShapeArgs.d` & `FrameEntity.clipPath`.
 */
private object SvgPathParser {
  fun parse(d: String): Path {
    val path = Path()
    val tokens = tokenize(d)
    if (tokens.isEmpty()) return path

    var idx = 0
    var curX = 0f
    var curY = 0f
    var startX = 0f
    var startY = 0f
    var lastCtrlX = 0f
    var lastCtrlY = 0f
    var lastCmd = ' '

    fun nextFloat(): Float {
      return if (idx < tokens.size) tokens[idx++].toFloatOrNull() ?: 0f else 0f
    }

    fun hasNumber(): Boolean {
      if (idx >= tokens.size) return false
      val t = tokens[idx]
      return t.isNotEmpty() && (t[0].isDigit() || t[0] == '-' || t[0] == '+' || t[0] == '.')
    }

    while (idx < tokens.size) {
      val token = tokens[idx]
      val cmd = if (token.length == 1 && token[0].isLetter()) {
        idx++
        token[0]
      } else {
        when (lastCmd) {
          'M' -> 'L'
          'm' -> 'l'
          else -> lastCmd
        }
      }
      when (cmd) {
        'M', 'm' -> {
          val x = nextFloat() + if (cmd == 'm') curX else 0f
          val y = nextFloat() + if (cmd == 'm') curY else 0f
          path.moveTo(x, y)
          curX = x; curY = y; startX = x; startY = y
          lastCtrlX = curX; lastCtrlY = curY
          lastCmd = if (cmd == 'm') 'l' else 'L'
        }
        'L', 'l' -> {
          do {
            val x = nextFloat() + if (cmd == 'l') curX else 0f
            val y = nextFloat() + if (cmd == 'l') curY else 0f
            path.lineTo(x, y)
            curX = x; curY = y
          } while (hasNumber())
          lastCtrlX = curX; lastCtrlY = curY
          lastCmd = cmd
        }
        'H', 'h' -> {
          do {
            val x = nextFloat() + if (cmd == 'h') curX else 0f
            path.lineTo(x, curY)
            curX = x
          } while (hasNumber())
          lastCtrlX = curX; lastCtrlY = curY
          lastCmd = cmd
        }
        'V', 'v' -> {
          do {
            val y = nextFloat() + if (cmd == 'v') curY else 0f
            path.lineTo(curX, y)
            curY = y
          } while (hasNumber())
          lastCtrlX = curX; lastCtrlY = curY
          lastCmd = cmd
        }
        'C', 'c' -> {
          do {
            val relX = if (cmd == 'c') curX else 0f
            val relY = if (cmd == 'c') curY else 0f
            val x1 = nextFloat() + relX
            val y1 = nextFloat() + relY
            val x2 = nextFloat() + relX
            val y2 = nextFloat() + relY
            val x = nextFloat() + relX
            val y = nextFloat() + relY
            path.cubicTo(x1, y1, x2, y2, x, y)
            lastCtrlX = x2; lastCtrlY = y2
            curX = x; curY = y
          } while (hasNumber())
          lastCmd = cmd
        }
        'S', 's' -> {
          do {
            val relX = if (cmd == 's') curX else 0f
            val relY = if (cmd == 's') curY else 0f
            val x1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2f * curX - lastCtrlX else curX
            val y1 = if (lastCmd in charArrayOf('C', 'c', 'S', 's')) 2f * curY - lastCtrlY else curY
            val x2 = nextFloat() + relX
            val y2 = nextFloat() + relY
            val x = nextFloat() + relX
            val y = nextFloat() + relY
            path.cubicTo(x1, y1, x2, y2, x, y)
            lastCtrlX = x2; lastCtrlY = y2
            curX = x; curY = y
          } while (hasNumber())
          lastCmd = cmd
        }
        'Q', 'q' -> {
          do {
            val relX = if (cmd == 'q') curX else 0f
            val relY = if (cmd == 'q') curY else 0f
            val x1 = nextFloat() + relX
            val y1 = nextFloat() + relY
            val x = nextFloat() + relX
            val y = nextFloat() + relY
            path.quadTo(x1, y1, x, y)
            lastCtrlX = x1; lastCtrlY = y1
            curX = x; curY = y
          } while (hasNumber())
          lastCmd = cmd
        }
        'T', 't' -> {
          do {
            val relX = if (cmd == 't') curX else 0f
            val relY = if (cmd == 't') curY else 0f
            val x1 = if (lastCmd in charArrayOf('Q', 'q', 'T', 't')) 2f * curX - lastCtrlX else curX
            val y1 = if (lastCmd in charArrayOf('Q', 'q', 'T', 't')) 2f * curY - lastCtrlY else curY
            val x = nextFloat() + relX
            val y = nextFloat() + relY
            path.quadTo(x1, y1, x, y)
            lastCtrlX = x1; lastCtrlY = y1
            curX = x; curY = y
          } while (hasNumber())
          lastCmd = cmd
        }
        'A', 'a' -> {
          do {
            val relX = if (cmd == 'a') curX else 0f
            val relY = if (cmd == 'a') curY else 0f
            val rx = nextFloat()
            val ry = nextFloat()
            val xAxisRotation = nextFloat()
            val largeArc = nextFloat() != 0f
            val sweep = nextFloat() != 0f
            val x = nextFloat() + relX
            val y = nextFloat() + relY
            drawArc(path, curX, curY, x, y, rx, ry, xAxisRotation, largeArc, sweep)
            curX = x; curY = y
            lastCtrlX = curX; lastCtrlY = curY
          } while (hasNumber())
          lastCmd = cmd
        }
        'Z', 'z' -> {
          path.close()
          curX = startX; curY = startY
          lastCtrlX = curX; lastCtrlY = curY
          lastCmd = cmd
        }
        else -> {
          idx++
        }
      }
    }
    return path
  }

  private fun tokenize(d: String): List<String> {
    val result = ArrayList<String>()
    var i = 0
    val n = d.length
    while (i < n) {
      val ch = d[i]
      when {
        ch.isWhitespace() || ch == ',' -> i++
        ch.isLetter() -> {
          result.add(ch.toString())
          i++
        }
        else -> {
          val start = i
          if (ch == '-' || ch == '+') i++
          var seenDot = false
          while (i < n) {
            val c = d[i]
            if (c.isDigit()) {
              i++
            } else if (c == '.' && !seenDot) {
              seenDot = true
              i++
            } else if ((c == 'e' || c == 'E') && i + 1 < n) {
              i++
              if (i < n && (d[i] == '+' || d[i] == '-')) i++
            } else {
              break
            }
          }
          if (i > start) {
            result.add(d.substring(start, i))
          } else {
            i++
          }
        }
      }
    }
    return result
  }

  private fun drawArc(
    path: Path,
    x0: Float,
    y0: Float,
    x: Float,
    y: Float,
    rxIn: Float,
    ryIn: Float,
    thetaDeg: Float,
    largeArcFlag: Boolean,
    sweepFlag: Boolean
  ) {
    if (x0 == x && y0 == y) return
    if (rxIn == 0f || ryIn == 0f) {
      path.lineTo(x, y)
      return
    }
    var rx = abs(rxIn).toDouble()
    var ry = abs(ryIn).toDouble()
    val theta = thetaDeg * PI / 180.0
    val cosTheta = cos(theta)
    val sinTheta = sin(theta)
    val dx = (x0 - x) / 2.0
    val dy = (y0 - y) / 2.0
    val x1p = cosTheta * dx + sinTheta * dy
    val y1p = -sinTheta * dx + cosTheta * dy
    val rxSq = rx * rx
    val rySq = ry * ry
    val x1pSq = x1p * x1p
    val y1pSq = y1p * y1p
    val lambda = x1pSq / rxSq + y1pSq / rySq
    if (lambda > 1.0) {
      val s = sqrt(lambda)
      rx *= s
      ry *= s
    }
    val rx2 = rx * rx
    val ry2 = ry * ry
    val num = max(0.0, rx2 * ry2 - rx2 * y1pSq - ry2 * x1pSq)
    val den = rx2 * y1pSq + ry2 * x1pSq
    if (den == 0.0) {
      path.lineTo(x, y)
      return
    }
    val coef = (if (largeArcFlag != sweepFlag) 1.0 else -1.0) * sqrt(num / den)
    val cxp = coef * (rx * y1p / ry)
    val cyp = coef * (-ry * x1p / rx)
    val cx = cosTheta * cxp - sinTheta * cyp + (x0 + x) / 2.0
    val cy = sinTheta * cxp + cosTheta * cyp + (y0 + y) / 2.0

    fun angle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
      val dot = ux * vx + uy * vy
      val len = sqrt(ux * ux + uy * uy) * sqrt(vx * vx + vy * vy)
      if (len == 0.0) return 0.0
      val sign = if (ux * vy - uy * vx < 0) -1.0 else 1.0
      return sign * acos((dot / len).coerceIn(-1.0, 1.0))
    }

    val ux = (x1p - cxp) / rx
    val uy = (y1p - cyp) / ry
    val vx = (-x1p - cxp) / rx
    val vy = (-y1p - cyp) / ry
    val startAngle = angle(1.0, 0.0, ux, uy)
    var sweepAngle = angle(ux, uy, vx, vy)
    if (!sweepFlag && sweepAngle > 0) sweepAngle -= 2.0 * PI
    if (sweepFlag && sweepAngle < 0) sweepAngle += 2.0 * PI

    val segments = ceil(abs(sweepAngle) / (PI / 2.0)).toInt().coerceAtLeast(1)
    val delta = sweepAngle / segments
    var t = startAngle
    var curX = x0.toDouble()
    var curY = y0.toDouble()
    for (s in 0 until segments) {
      val t2 = t + delta
      val alpha = sin(delta) * (sqrt(4.0 + 3.0 * Math.pow(kotlin.math.tan(delta / 2.0), 2.0)) - 1.0) / 3.0
      val p1x = cos(t) - alpha * sin(t)
      val p1y = sin(t) + alpha * cos(t)
      val p2x = cos(t2) + alpha * sin(t2)
      val p2y = sin(t2) - alpha * cos(t2)
      val epX = cx + rx * (cosTheta * cos(t2) - sinTheta * sin(t2))
      val epY = cy + ry * (sinTheta * cos(t2) + cosTheta * sin(t2))
      val cp1X = curX + (rx * (cosTheta * p1x - sinTheta * p1y) - (curX - cx))
      val cp1Y = curY + (ry * (sinTheta * p1x + cosTheta * p1y) - (curY - cy))
      val cp2X = cx + rx * (cosTheta * p2x - sinTheta * p2y)
      val cp2Y = cy + ry * (sinTheta * p2x + cosTheta * p2y)
      path.cubicTo(
        cp1X.toFloat(), cp1Y.toFloat(),
        cp2X.toFloat(), cp2Y.toFloat(),
        epX.toFloat(), epY.toFloat()
      )
      curX = epX
      curY = epY
      t = t2
    }
  }
}

private class SvgaDrawScratch {
  val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
  val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
  }
  val renderMatrix = Matrix()
  val viewBoxMatrix = Matrix()
  val shapeMatrix = Matrix()
}

private val svgaScratchLocal = object : ThreadLocal<SvgaDrawScratch>() {
  override fun initialValue(): SvgaDrawScratch = SvgaDrawScratch()
}

private fun drawSvgaFrame(
  canvas: android.graphics.Canvas,
  width: Float,
  height: Float,
  movie: SvgaMovie,
  frameIndex: Int,
  contentScale: ContentScale
) {
  if (width <= 0f || height <= 0f || movie.frames <= 0) return
  val scratch = svgaScratchLocal.get() ?: SvgaDrawScratch()
  val idx = frameIndex.coerceIn(0, movie.frames - 1)

  val vw = movie.viewBoxWidth.coerceAtLeast(1f)
  val vh = movie.viewBoxHeight.coerceAtLeast(1f)
  val scaleX = width / vw
  val scaleY = height / vh
  val (sx, sy) = when (contentScale) {
    ContentScale.Crop -> {
      val s = max(scaleX, scaleY)
      s to s
    }
    ContentScale.FillBounds -> scaleX to scaleY
    else -> {
      val s = min(scaleX, scaleY)
      s to s
    }
  }
  val dx = (width - vw * sx) / 2f
  val dy = (height - vh * sy) / 2f

  scratch.viewBoxMatrix.reset()
  scratch.viewBoxMatrix.setScale(sx, sy)
  scratch.viewBoxMatrix.postTranslate(dx, dy)

  val matteSprites = HashMap<String, SvgaSprite>()
  for (sprite in movie.sprites) {
    if (sprite.imageKey.endsWith(".matte", ignoreCase = true)) {
      matteSprites[sprite.imageKey] = sprite
    }
  }

  for (sprite in movie.sprites) {
    if (sprite.imageKey.endsWith(".matte", ignoreCase = true)) continue
    val frame = sprite.frames.getOrNull(idx) ?: continue
    if (frame.alpha <= 0.001f) continue

    val matteSprite = if (sprite.matteKey.isNotBlank()) matteSprites[sprite.matteKey] else null
    val matteFrame = matteSprite?.frames?.getOrNull(idx)
    val useMatteLayer = matteSprite != null && matteFrame != null && matteFrame.alpha > 0.001f

    val layerSave = if (useMatteLayer) {
      canvas.saveLayer(0f, 0f, width, height, null)
    } else {
      canvas.save()
    }

    drawSpriteFrame(canvas, scratch, movie, sprite.imageKey, frame)

    if (useMatteLayer && matteFrame != null && matteSprite != null) {
      val maskSave = canvas.saveLayer(0f, 0f, width, height, scratch.maskPaint)
      drawSpriteFrame(canvas, scratch, movie, matteSprite.imageKey, matteFrame)
      canvas.restoreToCount(maskSave)
    }

    canvas.restoreToCount(layerSave)
  }
}

private fun drawSpriteFrame(
  canvas: android.graphics.Canvas,
  scratch: SvgaDrawScratch,
  movie: SvgaMovie,
  imageKey: String,
  frame: SvgaFrame
) {
  scratch.renderMatrix.set(frame.transform)
  scratch.renderMatrix.postConcat(scratch.viewBoxMatrix)

  canvas.save()
  canvas.concat(scratch.renderMatrix)

  if (frame.clipPath != null) {
    canvas.clipPath(frame.clipPath)
  }

  val bmp = if (imageKey.isNotBlank()) movie.images[imageKey] else null
  if (bmp != null && !bmp.isRecycled) {
    scratch.bitmapPaint.alpha = (frame.alpha * 255f).toInt().coerceIn(0, 255)
    canvas.drawBitmap(bmp, 0f, 0f, scratch.bitmapPaint)
  }

  for (shape in frame.shapes) {
    if (shape.path.isEmpty) continue
    val style = shape.style
    canvas.save()
    if (shape.transform != null) {
      scratch.shapeMatrix.set(shape.transform)
      canvas.concat(scratch.shapeMatrix)
    }
    if (style?.fillColor != null) {
      val baseAlpha = android.graphics.Color.alpha(style.fillColor)
      val combinedAlpha = ((baseAlpha / 255f) * frame.alpha * 255f).toInt().coerceIn(0, 255)
      if (combinedAlpha > 0) {
        scratch.shapePaint.reset()
        scratch.shapePaint.isAntiAlias = true
        scratch.shapePaint.style = Paint.Style.FILL
        scratch.shapePaint.color = (style.fillColor and 0x00FFFFFF) or (combinedAlpha shl 24)
        canvas.drawPath(shape.path, scratch.shapePaint)
      }
    }
    if (style?.strokeColor != null && style.strokeWidth > 0f) {
      val baseAlpha = android.graphics.Color.alpha(style.strokeColor)
      val combinedAlpha = ((baseAlpha / 255f) * frame.alpha * 255f).toInt().coerceIn(0, 255)
      if (combinedAlpha > 0) {
        scratch.shapePaint.reset()
        scratch.shapePaint.isAntiAlias = true
        scratch.shapePaint.style = Paint.Style.STROKE
        scratch.shapePaint.color = (style.strokeColor and 0x00FFFFFF) or (combinedAlpha shl 24)
        scratch.shapePaint.strokeWidth = style.strokeWidth
        scratch.shapePaint.strokeCap = style.lineCap
        scratch.shapePaint.strokeJoin = style.lineJoin
        if (style.miterLimit > 0f) scratch.shapePaint.strokeMiter = style.miterLimit
        if (style.dash != null) {
          scratch.shapePaint.pathEffect = DashPathEffect(style.dash, style.dashPhase)
        }
        canvas.drawPath(shape.path, scratch.shapePaint)
      }
    }
    canvas.restore()
  }

  canvas.restore()
}

/**
 * Pure Jetpack Compose Canvas SVGA animation player.
 * Transparent background by default, safe under Robolectric tests, and supports infinite or fixed loops.
 */
@Composable
fun SvgaAnimationPlayer(
  source: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit,
  loops: Int = Int.MAX_VALUE,
  onFinished: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val latestOnFinished by rememberUpdatedState(onFinished)

  var movie by remember(source) { mutableStateOf<SvgaMovie?>(null) }
  var loadCompleted by remember(source) { mutableStateOf(false) }
  var currentFrame by remember(source) { mutableIntStateOf(0) }

  LaunchedEffect(source, isRobolectric) {
    currentFrame = 0
    loadCompleted = false
    movie = if (isRobolectric) {
      SvgaCodec.loadMovie(context, source)
    } else {
      withContext(Dispatchers.IO) {
        SvgaCodec.loadMovie(context, source)
      }
    }
    loadCompleted = true
  }

  LaunchedEffect(movie, loadCompleted, loops, isRobolectric) {
    if (!loadCompleted) return@LaunchedEffect
    val active = movie
    if (active == null || active.frames <= 0) {
      if (loops != Int.MAX_VALUE) {
        latestOnFinished?.invoke()
      }
      return@LaunchedEffect
    }
    if (isRobolectric) {
      currentFrame = 0
      if (loops != Int.MAX_VALUE) {
        delay(80L)
        latestOnFinished?.invoke()
      }
      return@LaunchedEffect
    }
    val frameMs = (1000L / active.fps.coerceIn(1, 60)).coerceAtLeast(16L)
    var loopCount = 0
    while (loopCount < loops) {
      for (f in 0 until active.frames) {
        currentFrame = f
        delay(frameMs)
      }
      if (loops != Int.MAX_VALUE) {
        loopCount++
      }
    }
    latestOnFinished?.invoke()
  }

  val semanticModifier = if (!contentDescription.isNullOrBlank()) {
    modifier.semantics { this.contentDescription = contentDescription }
  } else {
    modifier
  }

  val loadedMovie = movie
  if (loadedMovie == null) {
    Box(modifier = semanticModifier)
  } else {
    Canvas(modifier = semanticModifier.fillMaxSize()) {
      drawIntoCanvas { canvas ->
        drawSvgaFrame(
          canvas = canvas.nativeCanvas,
          width = size.width,
          height = size.height,
          movie = loadedMovie,
          frameIndex = currentFrame,
          contentScale = contentScale
        )
      }
    }
  }
}
