package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.ui.screens.ProfileBadgeEmblem
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage

/**
 * Granular permissions assigned to an Admin by the Room Owner.
 */
data class AdminPermissions(
  val canMute: Boolean = true,
  val canUnmute: Boolean = true,
  val canManageSeats: Boolean = true,
  val canKickUsers: Boolean = false
)

/**
 * Representation of a room participant
 */
data class PartyParticipant(
  val userId: String,
  val username: String,
  val avatarUri: String? = null,
  val avatarRes: Int? = null,
  val frameId: String? = null,
  val frameUrl: String? = null,
  val level: Int = 1,
  val gender: String = "Male",
  val country: String = "Bangladesh",
  val countryFlag: String = "🇧🇩",
  val isHost: Boolean = false,
  val isAdmin: Boolean = false,
  val adminPermissions: AdminPermissions = AdminPermissions(),
  val isMutedOnSeat: Boolean = false,
  val seatNumber: Int? = null,
  val isOnline: Boolean = true,
  val vipLevel: Int = 0,
  val isVipEnabled: Boolean = true,
  val isVipHidden: Boolean = false
)

/**
 * Custom Upward Arrow with a horizontal base bar beneath it,
 * perfectly matching the "Keep" button icon in the user's reference design.
 */
@Composable
fun KeepUploadIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color.White
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeWidth = 3.2.dp.toPx()

    // Base horizontal bar at bottom
    drawLine(
      color = tint,
      start = Offset(w * 0.20f, h * 0.80f),
      end = Offset(w * 0.80f, h * 0.80f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round
    )

    // Vertical arrow stem
    drawLine(
      color = tint,
      start = Offset(w * 0.50f, h * 0.68f),
      end = Offset(w * 0.50f, h * 0.20f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round
    )

    // Left wing
    drawLine(
      color = tint,
      start = Offset(w * 0.25f, h * 0.44f),
      end = Offset(w * 0.50f, h * 0.18f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round
    )

    // Right wing
    drawLine(
      color = tint,
      start = Offset(w * 0.75f, h * 0.44f),
      end = Offset(w * 0.50f, h * 0.18f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round
    )
  }
}

/**
 * High-tech sci-fi glassmorphism button matching the exact styling
 * of the user's reference image for "Keep" and "Exit".
 */
@Composable
fun SciFiKeepExitButton(
  text: String,
  isKeep: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.94f else 1f,
    label = "scifi_btn_scale"
  )

  Box(
    modifier = modifier
      .scale(scale)
      .width(280.dp)
      .height(68.dp)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
  ) {
    // 1. Right Glass Body (Pill Container)
    Box(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .fillMaxWidth(0.88f)
        .height(58.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(
          Brush.horizontalGradient(
            listOf(
              Color(0xF21A0033),
              Color(0xF2100428),
              Color(0xF2090B26)
            )
          )
        )
        .border(
          width = 1.8.dp,
          brush = Brush.linearGradient(
            listOf(
              Color(0xFF00E5FF),
              Color(0xFF00B0FF),
              Color(0xFF9C27B0),
              Color(0xFFFF007F)
            )
          ),
          shape = RoundedCornerShape(18.dp)
        )
    ) {
      // Top right 3 slanted glowing neon slashes: ///
      Canvas(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 9.dp, end = 26.dp)
          .size(24.dp, 10.dp)
      ) {
        val stroke = 2.4.dp.toPx()
        val colors = listOf(Color(0xFFFF4081), Color(0xFFBA68C8), Color(0xFF00E5FF))
        for (i in 0..2) {
          val x = i * 7.dp.toPx()
          drawLine(
            color = colors[i],
            start = Offset(x + 4.dp.toPx(), 0f),
            end = Offset(x, 8.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
          )
        }
      }

      // Glowing pink accent LED dot on right
      Box(
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .padding(end = 10.dp)
          .size(8.dp)
          .clip(CircleShape)
          .background(Color(0xFFFF4081))
          .border(1.dp, Color(0xFFFF80AB), CircleShape)
      )

      // Centered Text Label ("Keep" or "Exit")
      Text(
        text = text,
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
          .align(Alignment.Center)
          .padding(start = 16.dp)
      )
    }

    // 2. Left Rotated Diamond Badge (Rhombus with Rounded Corners)
    Box(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .size(64.dp),
      contentAlignment = Alignment.Center
    ) {
      // Rotated diamond card
      Box(
        modifier = Modifier
          .size(48.dp)
          .rotate(45f)
          .shadow(
            elevation = 12.dp,
            shape = RoundedCornerShape(14.dp),
            spotColor = if (isKeep) Color(0xFF00E5FF) else Color(0xFFFF007F)
          )
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.linearGradient(
              listOf(
                Color(0xFFD500F9),
                Color(0xFF304FFE),
                Color(0xFF00E5FF)
              )
            )
          )
          .border(
            width = 1.8.dp,
            brush = Brush.sweepGradient(
              listOf(
                Color(0xFFFF007F),
                Color(0xFF00E5FF),
                Color(0xFF00E5FF),
                Color(0xFFFF007F),
                Color(0xFFFF007F)
              )
            ),
            shape = RoundedCornerShape(14.dp)
          )
      )

      // Upright Icon inside (NOT rotated)
      Box(
        modifier = Modifier.size(64.dp),
        contentAlignment = Alignment.Center
      ) {
        if (isKeep) {
          KeepUploadIcon(
            modifier = Modifier.size(26.dp),
            tint = Color.White
          )
        } else {
          Icon(
            imageVector = Icons.Filled.PowerSettingsNew,
            contentDescription = "Exit",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
        }
      }
    }
  }
}

/**
 * Top-Level Exit Confirmation Dialog used by BOTH Audio Party Rooms and Video Live Rooms.
 * Displays the two futuristic neon buttons: "Keep" and "Exit", exactly matching the reference design.
 */
@Composable
fun RoomKeepExitDialog(
  onKeep: () -> Unit,
  onExit: () -> Unit,
  onDismiss: () -> Unit = onKeep
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Box(
        modifier = Modifier
          .padding(horizontal = 24.dp)
          .clip(RoundedCornerShape(26.dp))
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0xF018022E),
                Color(0xF00D0422),
                Color(0xF0070116)
              )
            )
          )
          .border(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
              listOf(
                Color(0xFF00E5FF).copy(alpha = 0.5f),
                Color(0xFFFF007F).copy(alpha = 0.5f)
              )
            ),
            shape = RoundedCornerShape(26.dp)
          )
          .padding(horizontal = 20.dp, vertical = 26.dp)
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
          // 1. Keep Button (Top)
          SciFiKeepExitButton(
            text = "Keep",
            isKeep = true,
            onClick = onKeep
          )

          // 2. Exit Button (Bottom)
          SciFiKeepExitButton(
            text = "Exit",
            isKeep = false,
            onClick = onExit
          )
        }
      }
    }
  }
}

/**
 * 3. DYNAMIC USER PROFILE CARD DIALOG (With Cover Photo, Real Saved Profile Info,
 *    Status Counters, CP & Agency Boxes, Social Actions, and Leave Seat option)
 * Opened when another user's or own profile picture, username/ID, or seat is tapped on the Live Board.
 */
@Composable
fun PartyUserProfileDialog(
  targetUser: PartyParticipant,
  currentUserId: String,
  isViewerOwner: Boolean,
  viewerAdminPermissions: AdminPermissions?,
  onDismiss: () -> Unit,
  onSendMessage: ((PartyParticipant) -> Unit)? = null,
  onSendGift: ((PartyParticipant) -> Unit)? = null,
  onMuteParticipant: ((PartyParticipant, Boolean) -> Unit)? = null,
  onRemoveFromSeat: ((PartyParticipant) -> Unit)? = null,
  onKickParticipant: ((PartyParticipant) -> Unit)? = null,
  onToggleAdmin: ((PartyParticipant) -> Unit)? = null,
  onUpdateAdminPermissions: ((PartyParticipant, AdminPermissions) -> Unit)? = null,
  onOpenFullProfile: ((PartyParticipant) -> Unit)? = null
) {
  PartyUserProfileBottomSheet(
    targetUser = targetUser,
    currentUserId = currentUserId,
    isViewerOwner = isViewerOwner,
    viewerAdminPermissions = viewerAdminPermissions,
    onDismiss = onDismiss,
    onSendMessage = onSendMessage,
    onSendGift = onSendGift,
    onMuteParticipant = onMuteParticipant,
    onRemoveFromSeat = onRemoveFromSeat,
    onKickParticipant = onKickParticipant,
    onToggleAdmin = onToggleAdmin,
    onUpdateAdminPermissions = onUpdateAdminPermissions,
    onOpenFullProfile = onOpenFullProfile
  )
}

@Composable
fun PopupCpAndAgencyRow(
  profile: UserFullProfile,
  avatarUriOverride: String?,
  isSelf: Boolean,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    // 1. CP Box (Left Box with Double Rose Heart Frame and CP Logo in middle)
    Box(
      modifier = Modifier
        .weight(1.45f)
        .height(84.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
        .border(1.5.dp, Color(0xFFFF4081), RoundedCornerShape(16.dp))
        .padding(6.dp)
        .testTag("profile_popup_cp_box"),
      contentAlignment = Alignment.Center
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Left Heart Frame: Profile User Avatar
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(0xFFFFD700))
              .padding(1.5.dp)
              .clip(CircleShape)
          ) {
            if (!avatarUriOverride.isNullOrBlank()) {
              AsyncImage(
                model = avatarUriOverride,
                contentDescription = profile.username,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              Image(
                painter = painterResource(id = R.drawable.img_streamer_girl),
                contentDescription = profile.username,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = if (isSelf) "You" else "User",
            color = Color(0xFFD81B60),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }

        // Center CP Logo
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color(0xFFFF0055),
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = "CP",
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            style = TextStyle(
              brush = Brush.linearGradient(
                listOf(Color(0xFFFF0055), Color(0xFF7C4DFF), Color(0xFF00E5FF))
              )
            )
          )
        }

        // Right Heart Frame: Partner Avatar or Plus Icon
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(if (profile.isCpConnected) Color(0xFFFFD700) else Color(0xFFFFEBEE))
              .border(1.2.dp, Color(0xFFFF4081), CircleShape)
              .padding(1.5.dp)
              .clip(CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (profile.isCpConnected && !profile.cpPartnerAvatarUri.isNullOrBlank()) {
              AsyncImage(
                model = profile.cpPartnerAvatarUri,
                contentDescription = profile.cpPartnerName ?: "CP Partner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else if (profile.isCpConnected) {
              Image(
                painter = painterResource(id = R.drawable.img_guitarist),
                contentDescription = profile.cpPartnerName ?: "CP Partner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "CP Partner",
                tint = Color(0xFFFF007F),
                modifier = Modifier.size(18.dp)
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = if (profile.isCpConnected) (profile.cpPartnerName?.take(8) ?: "CP") else "Connect",
            color = Color(0xFFD81B60),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }
      }
    }

    // 2. Agency Box (Right Box next to CP box)
    Box(
      modifier = Modifier
        .weight(1f)
        .height(84.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
        .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(16.dp))
        .padding(6.dp)
        .testTag("profile_popup_agency_box"),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF))
              )
            )
            .border(1.dp, Color(0xFFFFD700), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          if (!profile.agencyLogoUri.isNullOrBlank()) {
            AsyncImage(
              model = profile.agencyLogoUri,
              contentDescription = "Agency Logo",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
          } else {
            Icon(
              imageVector = if (profile.isAgencyOwner) Icons.Filled.WorkspacePremium else Icons.Filled.Shield,
              contentDescription = null,
              tint = Color(0xFFFFD700),
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
          text = if (profile.isAgencyJoined || profile.isAgencyOwner) {
            profile.agencyName?.ifBlank { "Official Agency" } ?: "Official Agency"
          } else if (isSelf) {
            "Join Agency"
          } else {
            "No Agency"
          },
          color = Color(0xFF140026),
          fontSize = 10.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Text(
          text = if (profile.isAgencyOwner) "Agency Owner" else if (profile.isAgencyJoined) "Host Official" else "Member",
          color = Color(0xFF7C4DFF),
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1
        )
      }
    }
  }
}

@Composable
private fun PopupActionOptionItem(
  icon: ImageVector,
  label: String,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = modifier
      .shadow(
        elevation = 4.dp,
        shape = RoundedCornerShape(14.dp),
        spotColor = accentColor
      )
      .clip(RoundedCornerShape(14.dp))
      .background(
        Brush.verticalGradient(
          listOf(
            Color(0xFF240644),
            Color(0xFF150229),
            Color(0xFF0C001A)
          )
        )
      )
      .border(
        width = 1.2.dp,
        brush = Brush.verticalGradient(
          listOf(accentColor, accentColor.copy(alpha = 0.45f))
        ),
        shape = RoundedCornerShape(14.dp)
      )
      .clickable(onClick = onClick)
      .padding(vertical = 7.dp, horizontal = 3.dp)
  ) {
    Box(
      modifier = Modifier
        .size(26.dp)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            listOf(accentColor.copy(alpha = 0.35f), accentColor.copy(alpha = 0.12f))
          )
        )
        .border(0.8.dp, accentColor.copy(alpha = 0.7f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = accentColor,
        modifier = Modifier.size(14.dp)
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = label,
      color = Color.White,
      fontSize = 10.sp,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center
    )
  }
}
