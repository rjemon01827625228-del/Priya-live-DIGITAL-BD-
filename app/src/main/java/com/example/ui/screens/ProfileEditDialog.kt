package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.AvatarFrameOverlay
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.getFrameDrawableRes
import com.example.ui.components.rememberImageCropState
import com.example.ui.components.resolveInnerAvatarScale
import com.example.ui.storage.LocalImageStorage
import com.example.ui.util.CropAspectRatio

data class CountryOption(val name: String, val flag: String)

val countryList = listOf(
  CountryOption("Bangladesh", "🇧🇩"),
  CountryOption("United States", "🇺🇸"),
  CountryOption("United Kingdom", "🇬🇧"),
  CountryOption("India", "🇮🇳"),
  CountryOption("Pakistan", "🇵🇰"),
  CountryOption("United Arab Emirates", "🇦🇪"),
  CountryOption("Saudi Arabia", "🇸🇦"),
  CountryOption("Canada", "🇨🇦"),
  CountryOption("Malaysia", "🇲🇾")
)

/**
 * Full-screen Edit Profile Page (No half-screen popup / modal).
 * Supports cover photo, profile avatar photo with crop, username, country, gender, age, and bio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditFullScreen(
  currentProfile: UserProfileData,
  onSave: (newName: String, newCountry: String, newFlag: String, newBio: String, newImageUri: String?, newBgUri: String?, newGender: String, newAge: Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var isSaving by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf(currentProfile.username) }
  var bio by remember { mutableStateOf(currentProfile.bio) }
  var selectedImageUri by remember { mutableStateOf(currentProfile.profileImageUri) }
  var selectedBgUri by remember { mutableStateOf(currentProfile.backgroundImageUri) }
  var selectedGender by remember {
    mutableStateOf(if (currentProfile.genderAge.contains("♀") || currentProfile.gender.equals("Female", true)) "Female" else "Male")
  }
  var selectedAge by remember {
    mutableIntStateOf(currentProfile.genderAge.filter { it.isDigit() }.toIntOrNull() ?: currentProfile.age.coerceAtLeast(18))
  }

  var selectedCountry by remember {
    mutableStateOf(
      countryList.find { it.flag == currentProfile.countryText } ?: countryList[0]
    )
  }
  var countryDropdownExpanded by remember { mutableStateOf(false) }

  val cropState = rememberImageCropState()

  // 1. Avatar photo picker launcher
  val avatarPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = true,
        cropTitle = "Crop Profile Avatar"
      ) { croppedUri ->
        val localFile = LocalImageStorage.saveUriLocally(
          context = context,
          sourceUri = croppedUri,
          imageType = LocalImageStorage.ImageType.PROFILE,
          identifier = currentProfile.userId
        )
        selectedImageUri = if (localFile != null) "file://${localFile.absolutePath}" else croppedUri.toString()
      }
    }
  }

  // 2. Cover/Background photo picker launcher
  val coverPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.COVER_16_9,
        isCircleOverlay = false,
        cropTitle = "Crop Cover Photo"
      ) { croppedUri ->
        val localFile = LocalImageStorage.saveUriLocally(
          context = context,
          sourceUri = croppedUri,
          imageType = LocalImageStorage.ImageType.ROOM_COVER,
          identifier = "bg_${currentProfile.userId}"
        )
        selectedBgUri = if (localFile != null) "file://${localFile.absolutePath}" else croppedUri.toString()
      }
    }
  }

  Surface(
    modifier = modifier
      .fillMaxSize()
      .testTag("full_screen_edit_profile"),
    color = Color(0xFF090014)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
    ) {
      // -----------------------------------------------------------------------
      // Top Navigation App Bar
      // -----------------------------------------------------------------------
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("edit_profile_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = Color.White
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Edit Profile",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
        }

        // Save Header Button
        IconButton(
          enabled = !isSaving,
          onClick = {
            coroutineScope.launch {
              isSaving = true
              try {
                val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
                val resolvedImg = selectedImageUri?.takeIf { it.isNotBlank() }?.let { raw ->
                  com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                    context = context,
                    sourceUri = Uri.parse(raw),
                    storagePath = "avatars/$uploadUid/${currentProfile.userId}_${System.currentTimeMillis()}.jpg",
                    maxDim = 320
                  )
                }
                val resolvedBg = selectedBgUri?.takeIf { it.isNotBlank() }?.let { raw ->
                  com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                    context = context,
                    sourceUri = Uri.parse(raw),
                    storagePath = "covers/$uploadUid/${currentProfile.userId}_${System.currentTimeMillis()}.jpg",
                    maxDim = 360
                  )
                }
                onSave(
                  name.trim().ifBlank { currentProfile.username },
                  selectedCountry.name,
                  selectedCountry.flag,
                  bio.trim(),
                  resolvedImg,
                  resolvedBg,
                  selectedGender,
                  selectedAge
                )
              } finally {
                isSaving = false
              }
            }
          },
          modifier = Modifier.testTag("edit_profile_header_save_button")
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Save",
            tint = Color(0xFF00E5FF),
            modifier = Modifier.size(24.dp)
          )
        }
      }

      // -----------------------------------------------------------------------
      // Scrollable Editing Content
      // -----------------------------------------------------------------------
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(bottom = 24.dp)
      ) {
        // 1. Cover Photo & Avatar Header Banner
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
        ) {
          // Cover Photo Container
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(170.dp)
              .clickable {
                coverPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
          ) {
            val resolvedCoverModel = LocalImageStorage.resolveImageModel(
              context = context,
              candidateUri = selectedBgUri,
              imageType = LocalImageStorage.ImageType.ROOM_COVER,
              entityId = "bg_${currentProfile.userId}",
              defaultFallbackRes = R.drawable.bg_party_scenic
            )
            AsyncImage(
              model = resolvedCoverModel,
              contentDescription = "Cover Photo",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
              error = painterResource(id = R.drawable.bg_party_scenic),
              fallback = painterResource(id = R.drawable.bg_party_scenic)
            )

            // Dim overlay
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
            )

            // Change Cover Badge
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.7f))
                .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = null,
                  tint = Color(0xFF00E5FF),
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Change Cover",
                  color = Color.White,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }

          // Avatar Photo overlapping Cover Photo with unclipped frame overlay
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .clickable {
                avatarPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
            contentAlignment = Alignment.Center
          ) {
            AvatarFrameOverlay(
              size = 86.dp,
              frame = currentProfile.equippedFrame,
              frameId = currentProfile.equippedFrame?.id,
              profileImageUri = selectedImageUri,
              avatarRes = currentProfile.avatarRes,
              showDefaultBorder = true,
              defaultBorderColor = Color(0xFF00E5FF),
              defaultBorderWidth = 2.5.dp
            )

            val innerEditBoxSize = 86.dp * resolveInnerAvatarScale(
              currentProfile.equippedFrame,
              getFrameDrawableRes(currentProfile.equippedFrame?.id)
            )
            Box(
              modifier = Modifier
                .size(innerEditBoxSize)
                .align(Alignment.Center)
            ) {
              // Camera Badge Overlay anchored on inner avatar edge
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(Color(0xFFFF007F))
                  .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = "Change Avatar",
                  tint = Color.White,
                  modifier = Modifier.size(15.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "Tap cover or avatar to change pictures",
          color = Color(0xFF80DEEA),
          fontSize = 11.5.sp,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Form Fields Container
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Field 1: User Name
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("User Name", color = Color(0xFFCE93D8)) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_name_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0xFF7C4DFF),
              cursorColor = Color(0xFF00E5FF)
            )
          )

          // Field 2: Country Dropdown Selector
          ExposedDropdownMenuBox(
            expanded = countryDropdownExpanded,
            onExpandedChange = { countryDropdownExpanded = !countryDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
          ) {
            OutlinedTextField(
              value = "${selectedCountry.flag}  ${selectedCountry.name}",
              onValueChange = {},
              readOnly = true,
              label = { Text("Country / Region", color = Color(0xFFCE93D8)) },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
              modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("edit_profile_country_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color(0xFF7C4DFF)
              )
            )

            ExposedDropdownMenu(
              expanded = countryDropdownExpanded,
              onDismissRequest = { countryDropdownExpanded = false },
              modifier = Modifier.background(Color(0xFF1D0338))
            ) {
              countryList.forEach { option ->
                DropdownMenuItem(
                  text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(text = option.flag, fontSize = 18.sp)
                      Spacer(modifier = Modifier.width(10.dp))
                      Text(text = option.name, color = Color.White, fontSize = 14.sp)
                    }
                  },
                  onClick = {
                    selectedCountry = option
                    countryDropdownExpanded = false
                  }
                )
              }
            }
          }

          // Field 3: Gender & Age Selector Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Gender Selector
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Gender",
                color = Color(0xFFCE93D8),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 6.dp)
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                // Male Chip
                val isMale = selectedGender.equals("Male", true)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isMale) Color(0xFF0055B3) else Color(0xFF140228))
                    .border(
                      1.4.dp,
                      if (isMale) Color(0xFF00E5FF) else Color(0xFF7C4DFF).copy(alpha = 0.5f),
                      RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedGender = "Male" },
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "♂ Male",
                    color = if (isMale) Color.White else Color(0xFFB0BEC5),
                    fontWeight = if (isMale) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 13.sp
                  )
                }

                // Female Chip
                val isFemale = selectedGender.equals("Female", true)
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isFemale) Color(0xFFB30055) else Color(0xFF140228))
                    .border(
                      1.4.dp,
                      if (isFemale) Color(0xFFFF007F) else Color(0xFF7C4DFF).copy(alpha = 0.5f),
                      RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedGender = "Female" },
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "♀ Female",
                    color = if (isFemale) Color.White else Color(0xFFB0BEC5),
                    fontWeight = if (isFemale) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 13.sp
                  )
                }
              }
            }

            // Age Field
            Column(modifier = Modifier.width(100.dp)) {
              Text(
                text = "Age",
                color = Color(0xFFCE93D8),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 6.dp)
              )
              OutlinedTextField(
                value = selectedAge.toString(),
                onValueChange = {
                  val num = it.filter { ch -> ch.isDigit() }.toIntOrNull()
                  if (num != null) selectedAge = num.coerceIn(18, 99)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color.White,
                  unfocusedTextColor = Color.White,
                  focusedBorderColor = Color(0xFF00E5FF),
                  unfocusedBorderColor = Color(0xFF7C4DFF),
                  cursorColor = Color(0xFF00E5FF)
                )
              )
            }
          }

          // Field 4: Bio Field
          OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Bio / Status", color = Color(0xFFCE93D8)) },
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_bio_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0xFF7C4DFF),
              cursorColor = Color(0xFF00E5FF)
            )
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Save Changes Primary Button
          Button(
            enabled = !isSaving,
            onClick = {
              coroutineScope.launch {
                isSaving = true
                try {
                  val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
                  val resolvedImg = selectedImageUri?.takeIf { it.isNotBlank() }?.let { raw ->
                    com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                      context = context,
                      sourceUri = Uri.parse(raw),
                      storagePath = "avatars/$uploadUid/${currentProfile.userId}_${System.currentTimeMillis()}.jpg",
                      maxDim = 320
                    )
                  }
                  val resolvedBg = selectedBgUri?.takeIf { it.isNotBlank() }?.let { raw ->
                    com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                      context = context,
                      sourceUri = Uri.parse(raw),
                      storagePath = "covers/$uploadUid/${currentProfile.userId}_${System.currentTimeMillis()}.jpg",
                      maxDim = 360
                    )
                  }
                  onSave(
                    name.trim().ifBlank { currentProfile.username },
                    selectedCountry.name,
                    selectedCountry.flag,
                    bio.trim(),
                    resolvedImg,
                    resolvedBg,
                    selectedGender,
                    selectedAge
                  )
                } finally {
                  isSaving = false
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("save_profile_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(
                  Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFF7C4DFF), Color(0xFF00E5FF)))
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "SAVE PROFILE CHANGES",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
              )
            }
          }

          // Cancel Button
          Button(
            onClick = onBack,
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
            shape = RoundedCornerShape(14.dp)
          ) {
            Text("Cancel", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
          }
        }
      }
    }
  }

  // Visual Image Cropper Dialog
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
