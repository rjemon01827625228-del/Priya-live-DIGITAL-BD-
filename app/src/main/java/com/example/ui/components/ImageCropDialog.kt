package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.GlassGlowTokens
import com.example.ui.util.CropAspectRatio
import com.example.ui.util.ImageCropUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * State holder for launching and managing the interactive image crop flow.
 */
class ImageCropState {
  var pendingUri by mutableStateOf<Uri?>(null)
  var currentAspectRatio by mutableStateOf(CropAspectRatio.SQUARE)
  var isCircleGuide by mutableStateOf(false)
  var title by mutableStateOf("Crop & Adjust")
  var onCroppedCallback by mutableStateOf<((Uri) -> Unit)?>(null)

  val isVisible: Boolean get() = pendingUri != null

  fun launchCrop(
    uri: Uri,
    aspectRatio: CropAspectRatio = CropAspectRatio.SQUARE,
    isCircleOverlay: Boolean = false,
    cropTitle: String = "Crop & Adjust",
    onCropped: (Uri) -> Unit
  ) {
    pendingUri = uri
    currentAspectRatio = aspectRatio
    isCircleGuide = isCircleOverlay
    title = cropTitle
    onCroppedCallback = onCropped
  }

  fun dismiss() {
    pendingUri = null
    onCroppedCallback = null
  }
}

@Composable
fun rememberImageCropState(): ImageCropState {
  return remember { ImageCropState() }
}

/**
 * Interactive Image Crop & Zoom Screen Dialog for ER Live.
 *
 * Features:
 * - Pinch-to-zoom (1x - 5x)
 * - 1-finger / 2-finger pan & drag
 * - Double-tap to toggle zoom
 * - Zoom slider with +/- buttons and real-time zoom percentage
 * - 90-degree rotate button
 * - Center & Reset position button
 * - Multiple aspect ratio chips (1:1, 4:3, 16:9, 9:16)
 * - Dimmed backdrop mask with Rule-of-Thirds grid and glowing neon corners
 * - Optional circular avatar guideline for profile photos
 * - High-resolution crop processing preserving image clarity
 */
@Composable
fun ImageCropDialog(
  sourceUri: Uri,
  initialAspectRatio: CropAspectRatio = CropAspectRatio.SQUARE,
  isCircleOverlay: Boolean = false,
  title: String = "Crop & Adjust",
  onDismiss: () -> Unit,
  onCropSuccess: (Uri) -> Unit
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val coroutineScope = rememberCoroutineScope()

  var loadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isLoadingBitmap by remember { mutableStateOf(true) }
  var isCropping by remember { mutableStateOf(false) }

  var activeAspectRatio by remember { mutableStateOf(initialAspectRatio) }
  var zoomScale by remember { mutableFloatStateOf(1.0f) }
  var panOffsetX by remember { mutableFloatStateOf(0f) }
  var panOffsetY by remember { mutableFloatStateOf(0f) }
  var rotationDegrees by remember { mutableIntStateOf(0) }

  // Load the source bitmap asynchronously with EXIF correction
  LaunchedEffect(sourceUri) {
    isLoadingBitmap = true
    withContext(Dispatchers.IO) {
      val bmp = ImageCropUtils.loadBitmapWithExif(context, sourceUri)
      withContext(Dispatchers.Main) {
        loadedBitmap = bmp
        isLoadingBitmap = false
      }
    }
  }

  Dialog(
    onDismissRequest = {
      if (!isCropping) onDismiss()
    },
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    BackHandler(enabled = !isCropping) {
      onDismiss()
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF090014))
        .statusBarsPadding()
        .navigationBarsPadding()
    ) {
      Column(
        modifier = Modifier.fillMaxSize()
      ) {
        // ---------------------------------------------------------------------
        // 1. TOP HEADER (Cancel, Title, Confirm Button)
        // ---------------------------------------------------------------------
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(Color(0xE6100224))
            .border(
              width = 1.dp,
              brush = Brush.verticalGradient(
                listOf(Color(0x5500E5FF), Color.Transparent)
              ),
              shape = RectangleShape
            )
            .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          // Cancel Button
          IconButton(
            onClick = onDismiss,
            enabled = !isCropping,
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(Color(0x22FFFFFF))
              .testTag("crop_cancel_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Cancel",
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
          }

          // Header Title
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = title,
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Pinch to zoom • Drag to position",
              color = Color(0xFF00E5FF),
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Medium
            )
          }

          // Confirm / Apply Button
          Button(
            onClick = {
              val bmp = loadedBitmap
              if (bmp != null && !isCropping) {
                isCropping = true
                coroutineScope.launch {
                  val cropped = withContext(Dispatchers.IO) {
                    // Coordinates calculated in the gesture view
                    ImageCropUtils.executeCrop(
                      sourceBitmap = bmp,
                      userRotationDegrees = rotationDegrees,
                      cropRectInScreen = RectF(
                        lastCropLeft,
                        lastCropTop,
                        lastCropRight,
                        lastCropBottom
                      ),
                      containerWidth = lastContainerW,
                      containerHeight = lastContainerH,
                      zoomScale = zoomScale,
                      panOffsetX = panOffsetX,
                      panOffsetY = panOffsetY
                    )?.let { croppedBmp ->
                      ImageCropUtils.saveCroppedBitmapToCache(context, croppedBmp)
                    }
                  }

                  isCropping = false
                  if (cropped != null) {
                    onCropSuccess(Uri.fromFile(cropped))
                  } else {
                    Toast.makeText(context, "Could not crop image. Please try again.", Toast.LENGTH_SHORT).show()
                  }
                }
              }
            },
            enabled = loadedBitmap != null && !isCropping,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF00E5FF), Color(0xFFBD00FF))
                )
              )
              .shadow(8.dp, RoundedCornerShape(18.dp), spotColor = Color(0xFF00E5FF))
              .testTag("crop_confirm_button")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Apply",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
        }

        // ---------------------------------------------------------------------
        // 2. INTERACTIVE CROP CANVAS VIEWPORT
        // ---------------------------------------------------------------------
        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(Color.Black)
            .testTag("crop_interactive_viewport"),
          contentAlignment = Alignment.Center
        ) {
          val containerW = with(density) { maxWidth.toPx() }
          val containerH = with(density) { maxHeight.toPx() }

          // Record container size for cropping math
          lastContainerW = containerW
          lastContainerH = containerH

          // Calculate crop window dimensions based on active aspect ratio
          val maxCropW = containerW * 0.88f
          val maxCropH = containerH * 0.80f

          val (cropW, cropH) = when (activeAspectRatio) {
            CropAspectRatio.SQUARE -> {
              val side = minOf(maxCropW, maxCropH)
              side to side
            }
            CropAspectRatio.ROOM_4_3 -> {
              val w = maxCropW
              val h = (w / (4f / 3f)).coerceAtMost(maxCropH)
              val finalW = h * (4f / 3f)
              finalW to h
            }
            CropAspectRatio.COVER_16_9 -> {
              val w = maxCropW
              val h = (w / (16f / 9f)).coerceAtMost(maxCropH)
              val finalW = h * (16f / 9f)
              finalW to h
            }
            CropAspectRatio.WALLPAPER_9_16 -> {
              val h = maxCropH
              val w = (h * (9f / 16f)).coerceAtMost(maxCropW)
              val finalH = w / (9f / 16f)
              w to finalH
            }
            CropAspectRatio.FREE -> {
              (containerW * 0.82f) to (containerH * 0.70f)
            }
          }

          val cropLeft = (containerW - cropW) / 2f
          val cropTop = (containerH - cropH) / 2f
          val cropRight = cropLeft + cropW
          val cropBottom = cropTop + cropH

          lastCropLeft = cropLeft
          lastCropTop = cropTop
          lastCropRight = cropRight
          lastCropBottom = cropBottom

          if (isLoadingBitmap) {
            com.example.ui.components.PriyaBrandedLoader(
              loaderSize = com.example.ui.components.PriyaLoaderSize.COMPACT,
              label = "Loading image..."
            )
          } else {
            val bmp = loadedBitmap
            if (bmp != null) {
              // 2A. IMAGE LAYER WITH GESTURES
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .pointerInput(bmp) {
                    detectTransformGestures { _, pan, zoom, _ ->
                      zoomScale = (zoomScale * zoom).coerceIn(1.0f, 5.0f)
                      panOffsetX += pan.x
                      panOffsetY += pan.y
                    }
                  }
                  .pointerInput(bmp) {
                    detectTapGestures(
                      onDoubleTap = {
                        // Double tap toggles 1.0x <-> 2.0x
                        if (zoomScale > 1.2f) {
                          zoomScale = 1.0f
                          panOffsetX = 0f
                          panOffsetY = 0f
                        } else {
                          zoomScale = 2.0f
                        }
                      }
                    )
                  },
                contentAlignment = Alignment.Center
              ) {
                // Sizing bitmap so base covers crop box
                val bmpW = if (rotationDegrees % 180 == 0) bmp.width.toFloat() else bmp.height.toFloat()
                val bmpH = if (rotationDegrees % 180 == 0) bmp.height.toFloat() else bmp.width.toFloat()
                val baseScale = maxOf(cropW / bmpW, cropH / bmpH)
                val displayW = (bmpW * baseScale * zoomScale).roundToInt()
                val displayH = (bmpH * baseScale * zoomScale).roundToInt()

                androidx.compose.foundation.Image(
                  bitmap = bmp.asImageBitmap(),
                  contentDescription = "Crop Preview",
                  modifier = Modifier
                    .size(
                      width = with(density) { (bmp.width.toFloat() * baseScale * zoomScale).toDp() },
                      height = with(density) { (bmp.height.toFloat() * baseScale * zoomScale).toDp() }
                    )
                    .graphicsLayer {
                      rotationZ = rotationDegrees.toFloat()
                      translationX = panOffsetX
                      translationY = panOffsetY
                    }
                )
              }

              // 2B. CROP MASK & RULE-OF-THIRDS OVERLAY
              Canvas(
                modifier = Modifier.fillMaxSize()
              ) {
                // Dimmed translucent outer mask (outside crop rect)
                // Top rectangle
                drawRect(
                  color = Color(0xD9000000),
                  topLeft = Offset(0f, 0f),
                  size = Size(size.width, cropTop)
                )
                // Bottom rectangle
                drawRect(
                  color = Color(0xD9000000),
                  topLeft = Offset(0f, cropBottom),
                  size = Size(size.width, size.height - cropBottom)
                )
                // Left rectangle
                drawRect(
                  color = Color(0xD9000000),
                  topLeft = Offset(0f, cropTop),
                  size = Size(cropLeft, cropH)
                )
                // Right rectangle
                drawRect(
                  color = Color(0xD9000000),
                  topLeft = Offset(cropRight, cropTop),
                  size = Size(size.width - cropRight, cropH)
                )

                // Crisp crop box outline
                drawRect(
                  color = Color(0xFF00E5FF),
                  topLeft = Offset(cropLeft, cropTop),
                  size = Size(cropW, cropH),
                  style = Stroke(width = 1.6.dp.toPx())
                )

                // Rule-of-Thirds Grid Lines
                val thirdW = cropW / 3f
                val thirdH = cropH / 3f

                // Vertical grid lines
                drawLine(
                  color = Color.White.copy(alpha = 0.35f),
                  start = Offset(cropLeft + thirdW, cropTop),
                  end = Offset(cropLeft + thirdW, cropBottom),
                  strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                  color = Color.White.copy(alpha = 0.35f),
                  start = Offset(cropLeft + thirdW * 2f, cropTop),
                  end = Offset(cropLeft + thirdW * 2f, cropBottom),
                  strokeWidth = 0.8.dp.toPx()
                )

                // Horizontal grid lines
                drawLine(
                  color = Color.White.copy(alpha = 0.35f),
                  start = Offset(cropLeft, cropTop + thirdH),
                  end = Offset(cropRight, cropTop + thirdH),
                  strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                  color = Color.White.copy(alpha = 0.35f),
                  start = Offset(cropLeft, cropTop + thirdH * 2f),
                  end = Offset(cropRight, cropTop + thirdH * 2f),
                  strokeWidth = 0.8.dp.toPx()
                )

                // Optional Avatar Circle Guideline (when Square crop is active)
                if (isCircleOverlay && activeAspectRatio == CropAspectRatio.SQUARE) {
                  drawCircle(
                    color = Color(0x80E040FB),
                    radius = (cropW / 2f) - 2.dp.toPx(),
                    center = Offset(cropLeft + cropW / 2f, cropTop + cropH / 2f),
                    style = Stroke(
                      width = 1.2.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                    )
                  )
                }

                // 4 Corner Brackets (L-shaped aesthetic handles)
                val handleLen = 22.dp.toPx()
                val handleThick = 3.5.dp.toPx()
                val handleColor = Color.White

                // Top-Left corner
                drawLine(handleColor, Offset(cropLeft - 1.dp.toPx(), cropTop), Offset(cropLeft + handleLen, cropTop), handleThick)
                drawLine(handleColor, Offset(cropLeft, cropTop - 1.dp.toPx()), Offset(cropLeft, cropTop + handleLen), handleThick)

                // Top-Right corner
                drawLine(handleColor, Offset(cropRight + 1.dp.toPx(), cropTop), Offset(cropRight - handleLen, cropTop), handleThick)
                drawLine(handleColor, Offset(cropRight, cropTop - 1.dp.toPx()), Offset(cropRight, cropTop + handleLen), handleThick)

                // Bottom-Left corner
                drawLine(handleColor, Offset(cropLeft - 1.dp.toPx(), cropBottom), Offset(cropLeft + handleLen, cropBottom), handleThick)
                drawLine(handleColor, Offset(cropLeft, cropBottom + 1.dp.toPx()), Offset(cropLeft, cropBottom - handleLen), handleThick)

                // Bottom-Right corner
                drawLine(handleColor, Offset(cropRight + 1.dp.toPx(), cropBottom), Offset(cropRight - handleLen, cropBottom), handleThick)
                drawLine(handleColor, Offset(cropRight, cropBottom + 1.dp.toPx()), Offset(cropRight, cropBottom - handleLen), handleThick)
              }
            }
          }
        }

        // ---------------------------------------------------------------------
        // 3. BOTTOM CONTROL DOCK (Aspect Ratio Chips, Zoom Slider, Rotate, Reset)
        // ---------------------------------------------------------------------
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = Color(0xF50E0220),
          border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.verticalGradient(
              listOf(Color(0x55BD00FF), Color.Transparent)
            )
          )
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp)
          ) {
            // 3A. Aspect Ratio Selector Chips
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically
            ) {
              CropAspectRatio.values().forEach { aspect ->
                val isSelected = activeAspectRatio == aspect
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      if (isSelected) Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF)))
                      else Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x11FFFFFF)))
                    )
                    .border(
                      width = 1.dp,
                      color = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.15f),
                      shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                      activeAspectRatio = aspect
                      // Reset pan on aspect ratio switch
                      panOffsetX = 0f
                      panOffsetY = 0f
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("crop_aspect_${aspect.name.lowercase()}"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = aspect.label,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3B. Zoom Slider with Quick Step Buttons
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Zoom Out Button
              IconButton(
                onClick = {
                  zoomScale = (zoomScale - 0.25f).coerceAtLeast(1.0f)
                },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Remove,
                  contentDescription = "Zoom Out",
                  tint = Color(0xFF00E5FF),
                  modifier = Modifier.size(18.dp)
                )
              }

              // Interactive Slider
              Slider(
                value = zoomScale,
                onValueChange = { zoomScale = it },
                valueRange = 1.0f..4.0f,
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 4.dp),
                colors = SliderDefaults.colors(
                  thumbColor = Color(0xFF00E5FF),
                  activeTrackColor = Color(0xFFBD00FF),
                  inactiveTrackColor = Color(0x33FFFFFF)
                )
              )

              // Zoom In Button
              IconButton(
                onClick = {
                  zoomScale = (zoomScale + 0.25f).coerceAtMost(4.0f)
                },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "Zoom In",
                  tint = Color(0xFF00E5FF),
                  modifier = Modifier.size(18.dp)
                )
              }

              // Percentage Label
              Box(
                modifier = Modifier
                  .width(44.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0x3300E5FF))
                  .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "${(zoomScale * 100).toInt()}%",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3C. Quick Actions: Rotate 90 & Reset Center
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Rotate 90 Button
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0x22FFFFFF))
                  .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                  .clickable {
                    rotationDegrees = (rotationDegrees + 90) % 360
                    panOffsetX = 0f
                    panOffsetY = 0f
                  }
                  .padding(horizontal = 14.dp, vertical = 6.dp)
                  .testTag("crop_rotate_button"),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Filled.RotateRight,
                  contentDescription = "Rotate",
                  tint = Color(0xFFFFD700),
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Rotate 90°",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }

              Spacer(modifier = Modifier.width(16.dp))

              // Reset Button
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0x22FFFFFF))
                  .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                  .clickable {
                    zoomScale = 1.0f
                    panOffsetX = 0f
                    panOffsetY = 0f
                    rotationDegrees = 0
                  }
                  .padding(horizontal = 14.dp, vertical = 6.dp)
                  .testTag("crop_reset_button"),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Filled.FilterCenterFocus,
                  contentDescription = "Center",
                  tint = Color(0xFF00E5FF),
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Reset",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }
      }

      // Cropping Progress Modal Overlay
      if (isCropping) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000)),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1B0336),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF))
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              PriyaBrandedLoader(
                loaderSize = PriyaLoaderSize.BUTTON,
                label = null,
                showLogo = false
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text("Applying crop...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

// Temporary calculation variables held during composition
private var lastCropLeft = 0f
private var lastCropTop = 0f
private var lastCropRight = 0f
private var lastCropBottom = 0f
private var lastContainerW = 0f
private var lastContainerH = 0f
