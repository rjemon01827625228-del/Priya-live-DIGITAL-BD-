package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.rememberImageCropState
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.util.CropAspectRatio
import kotlinx.coroutines.launch

enum class GoLiveDualMode {
  LIVE,
  VIDEO_PARTY
}

enum class CameraBeautyPreset(val title: String, val overlayColors: List<Color>) {
  NONE("Original", emptyList()),
  NATURAL("Natural", listOf(Color(0x22FFE4E1), Color(0x11FFB6C1))),
  ROSY("Rosy Glow", listOf(Color(0x33FF69B4), Color(0x18FF1493))),
  WARM("Warm Tone", listOf(Color(0x28FFA726), Color(0x15FF7043))),
  CYBER("Cyber Cool", listOf(Color(0x2500E5FF), Color(0x187C4DFF)))
}

/**
 * Full-Screen Go Live Setup Screen matching Image 4 exactly:
 * - Full-screen live camera background
 * - Top glossy capsule bar (`bg_go_live_top_bar`) with cover picker & editable title
 * - Centered beauty wand button (`ic_go_live_beauty_wand`) opening filter controls
 * - Centered `Go Live` capsule launch button (`btn_go_live_capsule`)
 */
@Composable
fun GoLiveDualModeFullScreen(
  onBack: () -> Unit,
  onGoLiveSingle: (LiveStreamItem) -> Unit,
  @Suppress("UNUSED_PARAMETER") onGoLiveParty: (DynamicAudioPartyRoom) -> Unit = {},
  @Suppress("UNUSED_PARAMETER") initialMode: GoLiveDualMode = GoLiveDualMode.LIVE
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val activeUserProfile = remember { UserProfileStorage.getProfileForUser(context, activeUserId) }

  var streamTitle by remember { mutableStateOf("") }
  var coverUri by remember { mutableStateOf<Uri?>(null) }

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var selectedBeautyPreset by remember { mutableStateOf(CameraBeautyPreset.NATURAL) }
  var beautyIntensity by remember { mutableFloatStateOf(0.65f) }
  var showBeautyPanel by remember { mutableStateOf(false) }

  val cropState = rememberImageCropState()
  val coverPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = false,
        cropTitle = "Crop Live Cover"
      ) { croppedUri ->
        coverUri = croppedUri
      }
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val granted = permissions[Manifest.permission.CAMERA] == true
    hasCameraPermission = granted
    if (!granted) {
      Toast.makeText(context, "Camera permission needed for live stream", Toast.LENGTH_SHORT).show()
    }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      cameraPermissionLauncher.launch(
        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
      )
    }
  }

  BackHandler {
    if (showBeautyPanel) {
      showBeautyPanel = false
    } else {
      onBack()
    }
  }

  fun launchLiveStream() {
    coroutineScope.launch {
      val finalTitle = streamTitle.trim().ifBlank {
        activeUserProfile.username.ifBlank { "Priya Live" }
      }
      val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
      val resolvedCover = if (coverUri != null) {
        com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
          context = context,
          sourceUri = coverUri!!,
          storagePath = "room_covers/$uploadUid/${activeUserId}_${System.currentTimeMillis()}.jpg",
          maxDim = 320
        )
      } else {
        activeUserProfile.profileImageUri
      }
      val resolvedCountry = com.example.ui.components.resolveCountryItem(
        activeUserProfile.country,
        activeUserProfile.countryFlag
      )
      val newLiveRoom = ActiveLiveRoom(
        roomId = "live_${activeUserId}_${System.currentTimeMillis()}",
        hostUserId = activeUserId,
        hostName = finalTitle,
        hostAvatarUri = resolvedCover,
        hostAvatarRes = R.drawable.img_priya_live_logo,
        roomTitle = finalTitle,
        coverUri = resolvedCover,
        countryCode = resolvedCountry.code,
        countryName = activeUserProfile.country.ifBlank { resolvedCountry.name },
        flagEmoji = resolvedCountry.flagEmoji,
        category = "Explore",
        startTimeMs = System.currentTimeMillis(),
        viewerCount = 1,
        heartScore = 0L,
        hostRtcUid = com.example.agora.AgoraRtcUidMapper.resolveParticipantRtcUid(context, activeUserId) ?: 0
      )
      LiveRoomStorage.saveOrUpdateRoom(context, newLiveRoom)
      onGoLiveSingle(
        LiveStreamItem(
          id = newLiveRoom.roomId,
          streamerName = newLiveRoom.hostName,
          heartCount = "0",
          imageRes = newLiveRoom.hostAvatarRes,
          isLive = true,
          countryCode = newLiveRoom.countryCode,
          countryFlag = newLiveRoom.flagEmoji,
          category = newLiveRoom.category,
          heartScoreNum = 0L,
          rawRoom = newLiveRoom,
          coverUri = newLiveRoom.coverUri
        )
      )
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .testTag("go_live_fullscreen_root")
  ) {
    // Full-screen Camera Preview
    if (hasCameraPermission) {
      CameraPreviewSurface(
        lensFacing = CameraSelector.LENS_FACING_FRONT,
        beautyPreset = selectedBeautyPreset,
        beautyIntensity = beautyIntensity,
        modifier = Modifier
          .fillMaxSize()
          .testTag("single_live_camera_surface_container")
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xFF0A0618))
          .testTag("single_live_camera_surface_container")
      )
    }

    // Top Capsule Bar matching Image 4
    BoxWithConstraints(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 8.dp, vertical = 10.dp)
        .widthIn(max = 520.dp)
        .aspectRatio(804f / 192f)
        .testTag("go_live_top_bar")
    ) {
      val barW = maxWidth
      val barH = maxHeight

      Image(
        painter = painterResource(id = R.drawable.bg_go_live_top_bar),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize()
      )

      // Left Cover Photo Square Picker (x: 0.036..0.282, y: 0.135..0.865)
      Box(
        modifier = Modifier
          .offset(x = barW * 0.036f, y = barH * 0.135f)
          .width(barW * 0.246f)
          .height(barH * 0.730f)
          .clip(RoundedCornerShape(14.dp))
          .clickable {
            coverPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
          .semantics {
            contentDescription = "Upload live room cover photo"
            role = Role.Button
          }
          .testTag("single_live_avatar_box"),
        contentAlignment = Alignment.Center
      ) {
        if (coverUri != null) {
          AsyncImage(
            model = coverUri,
            contentDescription = "Selected Cover Image",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        }
      }

      // Right Title Text Input ("new text" area: x: 0.325..0.935, y: 0.18..0.82)
      Box(
        modifier = Modifier
          .offset(x = barW * 0.325f, y = barH * 0.18f)
          .width(barW * 0.61f)
          .height(barH * 0.64f)
          .clip(RoundedCornerShape(14.dp))
          .then(
            if (streamTitle.isNotEmpty()) {
              Modifier.background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF200584), Color(0xFF100E8E), Color(0xFF0138AA))
                )
              )
            } else {
              Modifier
            }
          )
          .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
      ) {
        BasicTextField(
          value = streamTitle,
          onValueChange = { if (it.length <= 36) streamTitle = it },
          singleLine = true,
          textStyle = TextStyle(
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
          ),
          cursorBrush = SolidColor(Color(0xFF00E5FF)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("single_live_name_field")
        )
      }
    }

    // Beauty Control Sheet above the Beauty Orb
    AnimatedVisibility(
      visible = showBeautyPanel,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(start = 16.dp, end = 16.dp, bottom = 184.dp)
    ) {
      LiveBeautyControlSheet(
        selectedPreset = selectedBeautyPreset,
        intensity = beautyIntensity,
        onSelectPreset = { selectedBeautyPreset = it },
        onIntensityChange = { beautyIntensity = it },
        onClose = { showBeautyPanel = false }
      )
    }

    // Bottom Controls matching Image 4: Centered Beauty Orb + Centered Go Live Capsule
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      val wandInteraction = remember { MutableInteractionSource() }
      val wandPressed by wandInteraction.collectIsPressedAsState()
      val wandScale by animateFloatAsState(
        targetValue = if (wandPressed) 0.92f else 1f,
        label = "beauty_wand_scale"
      )
      Image(
        painter = painterResource(id = R.drawable.ic_go_live_beauty_wand),
        contentDescription = "Beauty Filters",
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .size(66.dp)
          .graphicsLayer {
            scaleX = wandScale
            scaleY = wandScale
          }
          .clip(CircleShape)
          .clickable(
            interactionSource = wandInteraction,
            indication = null
          ) {
            showBeautyPanel = !showBeautyPanel
          }
          .testTag("btn_sticker_beauty")
      )

      Spacer(modifier = Modifier.height(14.dp))

      val goLiveInteraction = remember { MutableInteractionSource() }
      val goLivePressed by goLiveInteraction.collectIsPressedAsState()
      val goLiveScale by animateFloatAsState(
        targetValue = if (goLivePressed) 0.95f else 1f,
        label = "go_live_btn_scale"
      )
      Image(
        painter = painterResource(id = R.drawable.btn_go_live_capsule),
        contentDescription = "Go Live",
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
          .width(228.dp)
          .aspectRatio(519f / 158f)
          .graphicsLayer {
            scaleX = goLiveScale
            scaleY = goLiveScale
          }
          .clip(RoundedCornerShape(999.dp))
          .clickable(
            interactionSource = goLiveInteraction,
            indication = null
          ) {
            launchLiveStream()
          }
          .testTag("btn_single_go_live")
      )
    }
  }

  if (cropState.isVisible) {
    cropState.pendingUri?.let { uri ->
      ImageCropDialog(
        sourceUri = uri,
        initialAspectRatio = cropState.currentAspectRatio,
        isCircleOverlay = cropState.isCircleGuide,
        title = cropState.title,
        onDismiss = { cropState.dismiss() },
        onCropSuccess = { croppedUri ->
          val cb = cropState.onCroppedCallback
          cropState.dismiss()
          cb?.invoke(croppedUri)
        }
      )
    }
  }
}

@Composable
private fun CameraPreviewSurface(
  lensFacing: Int,
  beautyPreset: CameraBeautyPreset,
  beautyIntensity: Float,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val previewView = remember {
    PreviewView(context).apply {
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
      scaleType = PreviewView.ScaleType.FILL_CENTER
    }
  }

  DisposableEffect(lensFacing, lifecycleOwner) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    var boundCameraProvider: ProcessCameraProvider? = null
    var boundPreview: Preview? = null
    val mainExecutor = ContextCompat.getMainExecutor(context)

    val listener = Runnable {
      try {
        val cameraProvider = cameraProviderFuture.get()
        boundCameraProvider = cameraProvider
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        boundPreview = preview
        val preferredSelector = CameraSelector.Builder()
          .requireLensFacing(lensFacing)
          .build()
        val fallbackLens = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
          CameraSelector.LENS_FACING_BACK
        } else {
          CameraSelector.LENS_FACING_FRONT
        }
        val fallbackSelector = CameraSelector.Builder()
          .requireLensFacing(fallbackLens)
          .build()
        val selector = when {
          cameraProvider.hasCamera(preferredSelector) -> preferredSelector
          cameraProvider.hasCamera(fallbackSelector) -> fallbackSelector
          else -> CameraSelector.DEFAULT_BACK_CAMERA
        }
        cameraProvider.unbindAll()
        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
      } catch (e: Exception) {
        Log.w("GoLivePreview", "Camera preview notice: ${e.message}")
      }
    }
    cameraProviderFuture.addListener(listener, mainExecutor)

    onDispose {
      try {
        boundPreview?.surfaceProvider = null
        boundCameraProvider?.unbindAll()
      } catch (_: Exception) {}
    }
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { previewView },
      modifier = Modifier.fillMaxSize()
    )

    if (beautyPreset != CameraBeautyPreset.NONE && beautyIntensity > 0f) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
          brush = Brush.radialGradient(
            colors = beautyPreset.overlayColors.map {
              it.copy(alpha = (it.alpha * beautyIntensity).coerceIn(0f, 0.5f))
            },
            center = center,
            radius = size.maxDimension * 0.8f
          ),
          blendMode = BlendMode.Screen
        )
      }
    }
  }
}

@Composable
private fun LiveBeautyControlSheet(
  selectedPreset: CameraBeautyPreset,
  intensity: Float,
  onSelectPreset: (CameraBeautyPreset) -> Unit,
  onIntensityChange: (Float) -> Unit,
  onClose: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(Color(0xF0180836))
      .border(
        1.5.dp,
        Brush.horizontalGradient(listOf(Color(0xFFFF00A0), Color(0xFF00E5FF))),
        RoundedCornerShape(20.dp)
      )
      .padding(16.dp)
      .testTag("go_live_beauty_sheet")
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Beauty & Filter",
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
          Icon(
            Icons.Filled.Close,
            contentDescription = "Close Beauty Filter",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        CameraBeautyPreset.entries.forEach { preset ->
          val isSelected = preset == selectedPreset
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (isSelected) Color(0xFF9D00FF) else Color(0x33FFFFFF))
              .clickable { onSelectPreset(preset) }
              .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = preset.title,
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
          }
        }
      }

      if (selectedPreset != CameraBeautyPreset.NONE) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Intensity: ${(intensity * 100).toInt()}%",
          color = Color(0xFF00E5FF),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
        Slider(
          value = intensity,
          onValueChange = onIntensityChange,
          valueRange = 0.1f..1.0f,
          colors = SliderDefaults.colors(
            thumbColor = Color(0xFF00E5FF),
            activeTrackColor = Color(0xFFFF00A0)
          )
        )
      }
    }
  }
}
