package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.util.CropAspectRatio
import kotlinx.coroutines.launch


/**
 * 2. Create Audio Party Room Dialog (Shown on first time room creation)
 * - Allows picking room cover image from Gallery
 * - Allows entering Room Name & Country
 * - Automatically saves so user never has to re-enter!
 */
/**
 * 2. Create Audio Party Room Dialog (Shown on first time room creation)
 * - Allows picking room cover image (avatar for room card outside & header inside)
 * - Allows picking room background image (fullscreen inside wallpaper)
 * - Allows entering Room Name & Country
 * - Automatically saves so user never has to re-enter!
 */
@Composable
fun CreateAudioPartyRoomDialog(
  onDismiss: () -> Unit,
  onCreateRoom: (title: String, coverUri: Uri?, backgroundUri: Uri?, country: String, flagEmoji: String) -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val activeUid = remember { UserProfileStorage.getActiveUserId(context) }
  val activeUser = remember(activeUid) { UserProfileStorage.getUserProfile(context, activeUid) }
  val resolvedCountry = remember(activeUser.country, activeUser.countryFlag) {
    resolveCountryItem(activeUser.country.ifBlank { "Bangladesh" }, activeUser.countryFlag)
  }

  var isCreating by remember { mutableStateOf(false) }
  var roomTitle by remember { mutableStateOf("") }
  var roomDescription by remember { mutableStateOf("") }
  var selectedTag by remember { mutableStateOf("Chat") }
  var selectedCoverUri by remember { mutableStateOf<Uri?>(null) }
  var selectedBackgroundUri by remember { mutableStateOf<Uri?>(null) }
  var missingCoverError by remember { mutableStateOf(false) }
  var missingNameError by remember { mutableStateOf(false) }
  var warningMessage by remember { mutableStateOf<String?>(null) }

  // Load Owner-panel uploaded party room skins (remains empty until uploaded from Owner Panel)
  val allDynamicBanners by DynamicBannerStorage.bannersFlow.collectAsState()
  val deletedDynamicIds by DynamicBannerStorage.deletedBannerIdsFlow.collectAsState()
  val panelRoomSkins = remember(allDynamicBanners, deletedDynamicIds) {
    DynamicBannerStorage.getBannersForSlot(context, BannerSlot.PARTY_ROOM_SKIN)
      .filter { it.imageUri.isNotBlank() }
      .take(3)
  }

  val cropState = rememberImageCropState()

  val coverGalleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      // Immediately preview the picked picture so the user sees it right away
      selectedCoverUri = uri
      missingCoverError = false
      if (!missingNameError) warningMessage = null
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.ROOM_4_3,
        isCircleOverlay = false,
        cropTitle = "Crop Room Cover"
      ) { croppedUri ->
        selectedCoverUri = croppedUri
        missingCoverError = false
        if (!missingNameError) warningMessage = null
      }
    }
  }

  val coverPreviewBitmap = remember(selectedCoverUri) {
    selectedCoverUri?.let { uri ->
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream)
        }
      }.getOrNull()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    ConfigureFullScreenDialogWindow()
    BackHandler { onDismiss() }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF03010D))
        .testTag("party_setup_fullscreen_root")
    ) {
      val screenW = maxWidth
      val screenH = maxHeight

      // Exact full-screen edge-to-edge user-provided design (zero side gaps)
      Image(
        painter = painterResource(id = R.drawable.bg_party_setup_fullscreen),
        contentDescription = "Create Party Room",
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize()
      )

      // 1. TOP-LEFT COVER IMAGE PICKER SLOT
      Box(
        modifier = Modifier
          .offset(x = screenW * 0.065f, y = screenH * 0.025f)
          .width(screenW * 0.354f)
          .height(screenH * 0.180f)
          .clip(RoundedCornerShape(18.dp))
          .then(
            if (missingCoverError) {
              Modifier.border(2.5.dp, Color(0xFFFF1744), RoundedCornerShape(18.dp))
            } else {
              Modifier
            }
          )
          .clickable(enabled = !isCreating) {
            coverGalleryLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
          .testTag("party_setup_cover_picker"),
        contentAlignment = Alignment.Center
      ) {
        if (coverPreviewBitmap != null) {
          Image(
            bitmap = coverPreviewBitmap.asImageBitmap(),
            contentDescription = "Selected Party Cover",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .padding(3.dp)
              .clip(RoundedCornerShape(16.dp))
          )
        } else if (selectedCoverUri != null) {
          AsyncImage(
            model = selectedCoverUri,
            contentDescription = "Selected Party Cover",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .padding(3.dp)
              .clip(RoundedCornerShape(16.dp))
          )
        }
      }

      // 2. TOP-RIGHT ROOM NAME INPUT ("Enter your room n...")
      Box(
        modifier = Modifier
          .offset(x = screenW * 0.463f, y = screenH * 0.066f)
          .width(screenW * 0.473f)
          .height(screenH * 0.070f)
          .padding(5.dp)
          .clip(RoundedCornerShape(14.dp))
          .then(
            if (missingNameError) {
              Modifier.border(2.2.dp, Color(0xFFFF1744), RoundedCornerShape(14.dp))
            } else {
              Modifier
            }
          )
          .then(
            if (roomTitle.isNotEmpty()) {
              Modifier.background(
                Brush.verticalGradient(listOf(Color(0xFF361AB6), Color(0xFF190DA0)))
              )
            } else {
              Modifier
            }
          ),
        contentAlignment = Alignment.CenterStart
      ) {
        BasicTextField(
          value = roomTitle,
          onValueChange = {
            if (it.length <= 40) {
              roomTitle = it
              if (it.isNotBlank()) {
                missingNameError = false
                if (!missingCoverError) warningMessage = null
              }
            }
          },
          singleLine = true,
          textStyle = TextStyle(
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
          ),
          cursorBrush = SolidColor(Color(0xFF00E5FF)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("party_setup_room_name_input")
        )
      }

      // 3. MIDDLE-TOP ROOM DESCRIPTION / CAPTION INPUT ("Type Comment...")
      Box(
        modifier = Modifier
          .offset(x = screenW * 0.061f, y = screenH * 0.265f)
          .width(screenW * 0.875f)
          .height(screenH * 0.111f)
          .padding(6.dp)
          .clip(RoundedCornerShape(18.dp))
          .then(
            if (roomDescription.isNotEmpty()) {
              Modifier.background(
                Brush.verticalGradient(
                  listOf(Color(0xFF7B1ED2), Color(0xFF2E048A), Color(0xFF5406AE))
                )
              )
            } else {
              Modifier
            }
          ),
        contentAlignment = Alignment.TopStart
      ) {
        BasicTextField(
          value = roomDescription,
          onValueChange = { if (it.length <= 160) roomDescription = it },
          singleLine = false,
          maxLines = 4,
          textStyle = TextStyle(
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
          ),
          cursorBrush = SolidColor(Color(0xFF00E5FF)),
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("party_setup_description_input")
        )
      }

      // 4. ROOM TAGS (2 rows x 3 pills matching exact positions)
      val tagSpecs = listOf(
        Triple("Chat", 0.047f to 0.456f, 0.292f to 0.054f),
        Triple("Music", 0.365f to 0.456f, 0.281f to 0.054f),
        Triple("Be Friends", 0.672f to 0.456f, 0.278f to 0.054f),
        Triple("Romantic Poetry", 0.047f to 0.520f, 0.292f to 0.054f),
        Triple("Together", 0.365f to 0.520f, 0.281f to 0.054f),
        Triple("Sing", 0.672f to 0.520f, 0.278f to 0.054f)
      )
      tagSpecs.forEach { (tagLabel, posFrac, sizeFrac) ->
        val isSelected = selectedTag == tagLabel
        Box(
          modifier = Modifier
            .offset(x = screenW * posFrac.first, y = screenH * posFrac.second)
            .width(screenW * sizeFrac.first)
            .height(screenH * sizeFrac.second)
            .clip(RoundedCornerShape(999.dp))
            .then(
              if (isSelected) {
                Modifier.border(2.2.dp, Color(0xFF00E5FF), RoundedCornerShape(999.dp))
              } else {
                Modifier
              }
            )
            .semantics { contentDescription = tagLabel }
            .clickable(enabled = !isCreating) { selectedTag = tagLabel }
            .testTag("party_setup_tag_${tagLabel.lowercase().replace(" ", "_")}")
        )
      }

      // 5. ROOM SKIN 3 SLOTS (Empty by default; shows uploaded Owner Panel skins when present)
      val skinSlotsX = listOf(0.045f to 0.289f, 0.360f to 0.284f, 0.672f to 0.285f)
      skinSlotsX.forEachIndexed { index, (xF, wF) ->
        val panelSkin = panelRoomSkins.getOrNull(index)
        val isSkinSelected = panelSkin != null && selectedBackgroundUri?.toString() == panelSkin.imageUri
        Box(
          modifier = Modifier
            .offset(x = screenW * xF, y = screenH * 0.654f)
            .width(screenW * wF)
            .height(screenH * 0.184f)
            .clip(RoundedCornerShape(18.dp))
            .then(
              if (isSkinSelected) {
                Modifier.border(2.5.dp, Color(0xFF00E5FF), RoundedCornerShape(18.dp))
              } else {
                Modifier
              }
            )
            .then(
              if (panelSkin != null) {
                Modifier.clickable(enabled = !isCreating) {
                  val targetUri = Uri.parse(panelSkin.imageUri)
                  selectedBackgroundUri = if (selectedBackgroundUri == targetUri) null else targetUri
                }
              } else {
                Modifier
              }
            )
            .testTag("party_setup_skin_slot_$index")
        ) {
          if (panelSkin != null) {
            AsyncImage(
              model = panelSkin.imageUri,
              contentDescription = panelSkin.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(RoundedCornerShape(15.dp))
            )
          }
        }
      }

      // Inline validation warning banner above GO PARTY button
      warningMessage?.let { msg ->
        Box(
          modifier = Modifier
            .offset(x = screenW * 0.08f, y = screenH * 0.842f)
            .width(screenW * 0.84f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xDD4A0419))
            .border(1.2.dp, Color(0xFFFF1744), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("party_setup_warning_banner"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = msg,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
          )
        }
      }

      // 6. BOTTOM "GO PARTY" CENTERED PILL BUTTON (Strictly requires picture & name)
      Box(
        modifier = Modifier
          .offset(x = screenW * 0.242f, y = screenH * 0.888f)
          .width(screenW * 0.516f)
          .height(screenH * 0.074f)
          .clip(RoundedCornerShape(999.dp))
          .clickable(enabled = !isCreating) {
            val trimmedTitle = roomTitle.trim()
            val hasCover = selectedCoverUri != null
            val hasName = trimmedTitle.isNotEmpty()
            if (!hasCover || !hasName) {
              missingCoverError = !hasCover
              missingNameError = !hasName
              val msg = when {
                !hasCover && !hasName -> "Please add a room picture and enter a room name!"
                !hasCover -> "Please select a room picture first!"
                else -> "Please enter a room name!"
              }
              warningMessage = msg
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
              return@clickable
            }
            missingCoverError = false
            missingNameError = false
            warningMessage = null
            coroutineScope.launch {
              isCreating = true
              try {
                val caption = roomDescription.trim()
                val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
                val coverStr = selectedCoverUri?.let { uri ->
                  com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                    context = context,
                    sourceUri = uri,
                    storagePath = "room_covers/$uploadUid/${activeUid}_${System.currentTimeMillis()}.jpg",
                    maxDim = 320
                  )
                }
                val bgStr = selectedBackgroundUri?.let { uri ->
                  val raw = uri.toString()
                  if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
                    raw
                  } else {
                    com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                      context = context,
                      sourceUri = uri,
                      storagePath = "room_covers/$uploadUid/${activeUid}_wall_${System.currentTimeMillis()}.jpg",
                      maxDim = 360
                    )
                  }
                }
                val countryName = resolvedCountry.name
                val flag = resolvedCountry.flagEmoji
                UserRoomStorage.saveRoom(
                  context = context,
                  title = trimmedTitle,
                  coverUriString = coverStr,
                  country = countryName,
                  flagEmoji = flag,
                  creatorUserId = activeUid,
                  creatorUserName = activeUser.username,
                  roomTag = selectedTag,
                  roomSkinId = if (bgStr != null) "skin_custom" else "skin_sunset_beach",
                  customSkinUriString = bgStr
                )
                val savedRoomId = UserRoomStorage.getSavedRoom(context).id
                LiveRoomEffectPrefs.saveRoomNotice(context, savedRoomId, caption)
                onCreateRoom(
                  trimmedTitle,
                  coverStr?.let { Uri.parse(it) },
                  bgStr?.let { Uri.parse(it) },
                  countryName,
                  flag
                )
                onDismiss()
              } finally {
                isCreating = false
              }
            }
          }
          .testTag("btn_confirm_create_party_room"),
        contentAlignment = Alignment.Center
      ) {
        if (isCreating) {
          CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.5.dp,
            modifier = Modifier
              .width(24.dp)
              .height(24.dp)
          )
        }
      }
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

/**
 * 4. Active Audio Party Room Dialog
 * - Includes Room Title, Cover, Settings Option ⚙️ to change info from Gallery!
 * - 8 Mic seats with soundwaves & guest interaction
 * - Chat stream & reactions
 */
@Composable
fun AudioPartyActiveRoomDialog(
  room: SavedAudioRoom,
  onDismiss: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(Unit) { detectTapGestures { } }
  ) {
    PartyBoardRoom(
      room = room,
      onDismiss = onDismiss,
      modifier = Modifier.fillMaxSize()
    )
  }
}
