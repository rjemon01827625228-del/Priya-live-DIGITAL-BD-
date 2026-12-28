package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.FeedPost
import com.example.ui.storage.LocalFeedStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import com.example.ui.util.CropAspectRatio
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCreateDialog(
  onDismiss: () -> Unit,
  onActionComplete: (String) -> Unit,
  initialType: String = "Post"
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val normalizedInitial = when (initialType) {
    "Video", "Caption", "Post" -> initialType
    else -> "Post"
  }
  var postText by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf(normalizedInitial) }
  var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
  var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

  val cropState = rememberImageCropState()
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var isPublishing by remember { mutableStateOf(false) }

  // Zero-permission Android Photo Picker for selecting photos with crop
  val galleryImageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = false,
        cropTitle = "Crop Feed Post Photo"
      ) { croppedUri ->
        selectedPhotoUri = croppedUri
      }
    }
  }

  // Zero-permission Android Video Picker
  val galleryVideoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      selectedVideoUri = uri
    }
  }

  val bottomSafePadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 12.dp)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF140129),
    scrimColor = Color(0x99000000),
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .imePadding()
        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomSafePadding),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Share to Community",
          color = Color.White,
          fontSize = 18.sp,
          fontWeight = FontWeight.Black
        )
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFF260144))
            .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 3 Category Mode Selector Tiles: Post, Video, Caption
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        CreateActionTile(
          title = "Post",
          subtitle = "Photo + Text",
          icon = Icons.Filled.AddPhotoAlternate,
          color = NeonCyan,
          isSelected = selectedType == "Post",
          modifier = Modifier.weight(1f).testTag("create_type_post"),
          onClick = { selectedType = "Post" }
        )
        CreateActionTile(
          title = "Video",
          subtitle = "Upload Clip",
          icon = Icons.Filled.Videocam,
          color = NeonPinkBright,
          isSelected = selectedType == "Video",
          modifier = Modifier.weight(1f).testTag("create_type_video"),
          onClick = { selectedType = "Video" }
        )
        CreateActionTile(
          title = "Caption",
          subtitle = "Status Only",
          icon = Icons.Filled.FormatQuote,
          color = NeonGold,
          isSelected = selectedType == "Caption",
          modifier = Modifier.weight(1f).testTag("create_type_caption"),
          onClick = { selectedType = "Caption" }
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Caption / Text Input field
      OutlinedTextField(
        value = postText,
        onValueChange = { postText = it },
        placeholder = {
          Text(
            text = when (selectedType) {
              "Video" -> "Write a title or caption for your video..."
              "Caption" -> "Write your status, thought, or quote..."
              else -> "Write a caption for your post..."
            },
            color = Color.White.copy(alpha = 0.5f)
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(104.dp)
          .testTag("input_post_text"),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
          focusedBorderColor = NeonCyan,
          unfocusedBorderColor = NeonPink.copy(alpha = 0.6f),
          focusedContainerColor = Color(0xFF1E013A),
          unfocusedContainerColor = Color(0xFF190130)
        )
      )

      if (selectedType == "Post") {
        Spacer(modifier = Modifier.height(12.dp))
        if (selectedPhotoUri != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(14.dp))
              .border(1.5.dp, NeonCyan, RoundedCornerShape(14.dp))
          ) {
            AsyncImage(
              model = selectedPhotoUri,
              contentDescription = "Selected Photo",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
            IconButton(
              onClick = { selectedPhotoUri = null },
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xCC000000))
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .border(1.2.dp, Color(0x6600E5FF), RoundedCornerShape(14.dp))
              .background(Color(0xFF190033))
              .clickable {
                galleryImageLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .padding(vertical = 12.dp, horizontal = 14.dp)
              .testTag("btn_pick_post_photo"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Filled.AddPhotoAlternate,
                contentDescription = "Pick Photo from Gallery",
                tint = NeonCyan,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Add Photo from Gallery",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      } else if (selectedType == "Video") {
        Spacer(modifier = Modifier.height(12.dp))
        if (selectedVideoUri != null) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .border(1.5.dp, NeonPinkBright, RoundedCornerShape(14.dp))
              .background(Color(0xFF21013B))
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NeonPinkBright, modifier = Modifier.size(22.dp))
              Text(
                text = selectedVideoUri?.lastPathSegment ?: "Selected Video Ready",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            IconButton(
              onClick = { selectedVideoUri = null },
              modifier = Modifier.size(28.dp)
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Remove video", tint = Color.White, modifier = Modifier.size(16.dp))
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .border(1.2.dp, NeonPinkBright.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
              .background(Color(0xFF1F0138))
              .clickable {
                galleryVideoLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
              }
              .padding(vertical = 12.dp, horizontal = 14.dp)
              .testTag("btn_pick_post_video"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Filled.VideoLibrary,
                contentDescription = "Pick Video from Gallery",
                tint = NeonPinkBright,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Select Video from Gallery",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Submit Button
      Button(
        onClick = {
          if (isPublishing) return@Button
          if (selectedType == "Caption" && postText.isBlank()) {
            Toast.makeText(context, "Write a caption first!", Toast.LENGTH_SHORT).show()
            return@Button
          }
          if (selectedType == "Video" && selectedVideoUri == null && postText.isBlank()) {
            Toast.makeText(context, "Select a video or add a caption!", Toast.LENGTH_SHORT).show()
            return@Button
          }
          if (selectedType == "Post" && selectedPhotoUri == null && postText.isBlank()) {
            Toast.makeText(context, "Add a photo or text first!", Toast.LENGTH_SHORT).show()
            return@Button
          }

          isPublishing = true
          coroutineScope.launch {
            val activeUserId = UserProfileStorage.getActiveUserId(context)
            val userProf = UserProfileStorage.getProfileForUser(context, activeUserId)
            var savedMediaUriString: String? = null

            when (selectedType) {
              "Post" -> {
                val pickedPhoto = selectedPhotoUri
                if (pickedPhoto != null) {
                  val localFile = LocalImageStorage.saveUriLocally(
                    context = context,
                    sourceUri = pickedPhoto,
                    imageType = LocalImageStorage.ImageType.ROOM_COVER,
                    identifier = "feed_${System.currentTimeMillis()}"
                  )
                  savedMediaUriString = if (localFile != null) {
                    "file://${localFile.absolutePath}"
                  } else {
                    pickedPhoto.toString()
                  }
                }
              }
              "Video" -> {
                val pickedVid = selectedVideoUri
                if (pickedVid != null) {
                  savedMediaUriString = DynamicBannerStorage.copyUriToInternalStorage(
                    context = context,
                    uriString = pickedVid.toString(),
                    prefix = "feed_video"
                  )
                }
              }
              else -> {
                savedMediaUriString = null
              }
            }

            val newPost = FeedPost(
              postId = "post_${System.currentTimeMillis()}",
              authorId = activeUserId,
              authorName = userProf.username.ifBlank { "User" },
              authorAvatarUri = userProf.profileImageUri,
              authorLevel = userProf.userLevel.coerceAtLeast(1),
              caption = postText.trim(),
              mediaUri = savedMediaUriString,
              postType = selectedType,
              timestamp = System.currentTimeMillis(),
              likeCount = 0,
              commentCount = 0
            )

            LocalFeedStorage.createPost(context, newPost) { success ->
              isPublishing = false
              if (success) {
                onActionComplete("$selectedType published!")
                onDismiss()
              } else {
                onActionComplete("Failed to publish $selectedType.")
              }
            }
          }
        },
        enabled = !isPublishing,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("btn_publish_post"),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = PaddingValues(0.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(
              1.5.dp,
              Brush.horizontalGradient(listOf(NeonCyan, NeonPinkBright)),
              RoundedCornerShape(24.dp)
            )
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFF0091FF), Color(0xFFFF007F))
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isPublishing) {
            PriyaButtonLoadingContent(
              isLoading = true,
              text = "Publish $selectedType",
              loadingText = "Publishing...",
              fontSize = 14
            )
          } else {
            Text(
              text = "Publish $selectedType",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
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
private fun CreateActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  color: Color,
  isSelected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .border(
        width = if (isSelected) 2.dp else 1.dp,
        color = if (isSelected) color else color.copy(alpha = 0.4f),
        shape = RoundedCornerShape(12.dp)
      )
      .background(
        if (isSelected) color.copy(alpha = 0.25f) else Color(0xFF1D0136)
      )
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp, horizontal = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = color,
        modifier = Modifier.size(22.dp)
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = subtitle,
        color = Color.White.copy(alpha = 0.65f),
        fontSize = 9.5.sp
      )
    }
  }
}
