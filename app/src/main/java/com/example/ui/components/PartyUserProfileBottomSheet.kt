package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.erlive.app.R
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage

/**
 * Voice Room & Live Room User Profile Modal Bottom Sheet.
 * Built strictly according to the provided HTML/CSS design:
 * - Half-screen curved bottom sheet with linear-gradient(#3B0066, #20003B, #120024)
 * - Top-left and top-right 40px rounded corners with purple glow
 * - Floating circular avatar protruding over the curved top edge
 * - Username (MR MAX), RID with one-tap copy button & toast
 * - Pure vector Badges Row: Level (Green Leaf), Country (Bangladesh Flag), Gender (Female/Male symbol)
 * - Dedicated "Leave Seat" button when tapping on own ID / sitting on a seat
 * - 3-column Stats Container: Friends, Following, Followers in translucent stat-cards
 * - 4-column Action Buttons Row: Glowing circular Gift, Message, Follow, and Mention buttons
 */
@Composable
fun PartyUserProfileBottomSheet(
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
  val context = LocalContext.current
  val isSelf = targetUser.userId == currentUserId

  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val badgesUpdateSignal by UserProfileStorage.badgesUpdateNotifier.collectAsState()

  var fullProfile by remember(targetUser.userId) {
    mutableStateOf(UserProfileStorage.getProfileForUser(context, targetUser.userId))
  }

  val equippedFrame = remember(targetUser.userId, fullProfile.equippedFrameId, targetUser.frameId, profileSyncSignal) {
    StoreCenterStorage.getEquippedFrame(context, targetUser.userId)
      ?: resolveStoreFrame(context, targetUser.frameId ?: fullProfile.equippedFrameId, targetUser.frameUrl)
  }

  val assignedBadges = remember(targetUser.userId, fullProfile.assignedBadgeIds, badgesUpdateSignal, profileSyncSignal) {
    UserProfileStorage.getAssignedBadges(context, targetUser.userId)
  }

  LaunchedEffect(targetUser.userId, profileSyncSignal) {
    fullProfile = UserProfileStorage.getProfileForUser(context, targetUser.userId)
  }

  LaunchedEffect(targetUser.userId) {
    SocialAgencyStorage.refreshTargetFollowCountsFromRtdb(context, targetUser.userId)
    UserProfileStorage.fetchUserProfileFromFirestore(context, targetUser.userId) { fetched ->
      fullProfile = fetched
    }
  }

  androidx.compose.runtime.DisposableEffect(targetUser.userId) {
    val reg = UserProfileStorage.observeUserProfileFromFirestore(context, targetUser.userId) { updated ->
      fullProfile = updated
    }
    onDispose {
      reg?.remove()
    }
  }

  val followSignal by SocialAgencyStorage.followUpdateSignal.collectAsState()
  var isFollowing by remember(currentUserId, targetUser.userId, followSignal) {
    mutableStateOf(SocialAgencyStorage.isFollowing(context, currentUserId, targetUser.userId))
  }

  val canMute = isViewerOwner || (viewerAdminPermissions?.canMute == true)
  val canManageSeats = isViewerOwner || (viewerAdminPermissions?.canManageSeats == true)
  val canKick = isViewerOwner || (viewerAdminPermissions?.canKickUsers == true)

  val hasSyncedProfile = fullProfile.username.isNotBlank() && fullProfile.username != "User_${targetUser.userId}"
  val resolvedUsername = when {
    hasSyncedProfile -> fullProfile.username
    targetUser.username.isNotBlank() -> targetUser.username
    else -> "User_${targetUser.userId}"
  }
  val resolvedAvatarUri = fullProfile.profileImageUri?.ifBlank { null }
    ?: targetUser.avatarUri?.ifBlank { null }
  val resolvedGender = when {
    hasSyncedProfile && fullProfile.gender.isNotBlank() -> fullProfile.gender
    targetUser.gender.isNotBlank() -> targetUser.gender
    fullProfile.gender.isNotBlank() -> fullProfile.gender
    else -> "Male"
  }
  val resolvedCountry = when {
    hasSyncedProfile && fullProfile.country.isNotBlank() -> fullProfile.country
    targetUser.country.isNotBlank() -> targetUser.country
    fullProfile.country.isNotBlank() -> fullProfile.country
    else -> "Bangladesh"
  }
  val resolvedCountryFlag = when {
    hasSyncedProfile && fullProfile.countryFlag.isNotBlank() -> fullProfile.countryFlag
    targetUser.countryFlag.isNotBlank() -> targetUser.countryFlag
    fullProfile.countryFlag.isNotBlank() -> fullProfile.countryFlag
    else -> "🇧🇩"
  }
  val resolvedLevel = when {
    hasSyncedProfile && fullProfile.userLevel > 0 -> fullProfile.userLevel
    targetUser.level > 0 -> targetUser.level
    fullProfile.userLevel > 0 -> fullProfile.userLevel
    else -> UserProfileStorage.getUserLevel(context, targetUser.userId).coerceAtLeast(1)
  }
  val resolvedVipLevel = maxOf(fullProfile.vipLevel, targetUser.vipLevel)
  val resolvedVipEnabled = if (hasSyncedProfile) fullProfile.isVipEnabled else targetUser.isVipEnabled
  val resolvedVipHidden = if (hasSyncedProfile) fullProfile.isVipHidden else targetUser.isVipHidden

  val hasLiveSocialCounts = SocialAgencyStorage.hasFollowStateChanges(targetUser.userId)
  val friendCountDisplay = remember(fullProfile, targetUser.userId, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFriendsCount(context, targetUser.userId)
    val stored = fullProfile.friendCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }
  val followCountDisplay = remember(fullProfile, targetUser.userId, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFollowingCount(context, targetUser.userId)
    val stored = fullProfile.followCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }
  val followersCountDisplay = remember(fullProfile, targetUser.userId, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFollowersCount(context, targetUser.userId)
    val stored = fullProfile.followersCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    BackHandler { onDismiss() }

    // Outer dimmed clickable backdrop
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.65f))
        .clickable(onClick = onDismiss),
      contentAlignment = Alignment.BottomCenter
    ) {
      // Full-Width Half-Screen Bottom Sheet Container with protruding Avatar at top (zero side gap)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { /* consume background click */ }
          .testTag("voice_room_user_profile_modal")
      ) {
        // Exact User-Provided Neon Panel Body flush edge-to-edge at bottom
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp) // Protruding avatar offset
        ) {
          // Exact glossy purple neon panel artwork (contains built-in glowing X button at top-right)
          Image(
            painter = painterResource(id = R.drawable.bg_room_profile_panel),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
          )

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .navigationBarsPadding()
              .padding(top = 56.dp, bottom = 26.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {

          // USERNAME: 2xl font-black tracking-wide text-white (clickable to open full view-only profile)
          Text(
            text = resolvedUsername,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .clickable(enabled = onOpenFullProfile != null) {
                val syncedParticipant = targetUser.copy(
                  username = resolvedUsername,
                  avatarUri = resolvedAvatarUri,
                  level = resolvedLevel,
                  gender = resolvedGender,
                  country = resolvedCountry,
                  countryFlag = resolvedCountryFlag
                )
                onDismiss()
                onOpenFullProfile?.invoke(syncedParticipant)
              }
              .testTag("modal_username")
          )

          Spacer(modifier = Modifier.height(4.dp))

          // PID DISPLAY WITH COPY BUTTON
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
              .then(
                if (fullProfile.isGoldenId) {
                  Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2B1C02))
                    .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(10.dp))
                } else Modifier
              )
              .clickable {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = ClipData.newPlainText("PID", fullProfile.displayUserId)
                clipboard?.setPrimaryClip(clip)
                Toast.makeText(context, "PID copied to clipboard: ${fullProfile.displayUserId}", Toast.LENGTH_SHORT).show()
              }
              .padding(horizontal = 8.dp, vertical = 2.dp)
              .testTag("modal_rid_container")
          ) {
            if (fullProfile.isGoldenId) {
              Text(text = "👑 ", fontSize = 11.sp)
            }
            Text(
              text = "PID: ${fullProfile.displayUserId}",
              color = if (fullProfile.isGoldenId) Color(0xFFFFD700) else Color(0xFFD8B4FE), // text-purple-200
              fontSize = 12.sp,
              fontWeight = if (fullProfile.isGoldenId) FontWeight.Black else FontWeight.Medium,
              fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copy PID",
              tint = if (fullProfile.isGoldenId) Color(0xFFFFD700) else Color(0xFFD8B4FE),
              modifier = Modifier.size(14.dp)
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // BADGES ROW (Unified Level + Gender + Country exact buttons)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("modal_badges_row")
          ) {
            ProfileLevelBadge(
              level = resolvedLevel,
              height = 26.dp
            )
            ProfileGenderButton(
              gender = resolvedGender,
              size = 26.dp
            )
            ProfileCountryButton(
              country = resolvedCountry,
              flagEmoji = resolvedCountryFlag,
              height = 26.dp
            )
          }

          // DEDICATED SECOND ROW: SVIP Badge + Official Tags (Only when non-empty)
          if ((resolvedVipLevel in 1..10 && resolvedVipEnabled && !resolvedVipHidden) || assignedBadges.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              SvipCrestBadgeIcon(
                userId = fullProfile.userId,
                profile = fullProfile,
                size = 26.dp
              )
              ProfileSvipAndTagsRow(
                vipLevel = resolvedVipLevel,
                isVipEnabled = resolvedVipEnabled,
                isVipHidden = resolvedVipHidden,
                assignedBadges = assignedBadges
              )
            }
          }

          if (resolvedVipLevel in 1..10 && resolvedVipEnabled && !resolvedVipHidden) {
            Spacer(modifier = Modifier.height(8.dp))
            SvipProfileCardStrip(
              userId = fullProfile.userId,
              profile = fullProfile
            )
          }

          // HOST / ADMIN ONLY SEAT REMOVAL PILL (Self-user sees Leave Seat directly in the action bar instead of Follow)
          if (!isSelf && targetUser.seatNumber != null && canManageSeats) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = Color(0xFFD80040),
              border = BorderStroke(1.dp, Color(0xFFFF6B8B).copy(alpha = 0.85f)),
              shadowElevation = 8.dp,
              modifier = Modifier
                .clickable {
                  onRemoveFromSeat?.invoke(targetUser)
                  onDismiss()
                  Toast.makeText(context, "$resolvedUsername removed from seat", Toast.LENGTH_SHORT).show()
                }
                .testTag("btn_leave_seat")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
              ) {
                Image(
                  painter = painterResource(id = R.drawable.btn_room_profile_leave),
                  contentDescription = "Remove from Seat",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Remove from Seat",
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // STATS CONTAINER (3 COLUMNS: Friends, Following, Followers)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("modal_stats_container"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            StatCard(
              icon = Icons.Filled.People,
              count = friendCountDisplay,
              label = "Friends",
              modifier = Modifier.weight(1f)
            )
            StatCard(
              icon = Icons.Filled.PersonAdd,
              count = followCountDisplay,
              label = "Following",
              modifier = Modifier.weight(1f)
            )
            StatCard(
              icon = Icons.Filled.Visibility,
              count = followersCountDisplay,
              label = "Followers",
              modifier = Modifier.weight(1f)
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          // EXACT USER-PROVIDED GLOSSY GOLD-RIMMED ACTION BUTTONS
          // - Viewing another user: Gift | Inbox | Follow | Mention
          // - Viewing self profile: Follow is REMOVED; Leave Seat occupies that slot when seated
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 2.dp, vertical = 4.dp)
              .testTag("modal_action_buttons_row"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // 1. Gift Button (Exact user-provided magenta gift PNG)
            ImageActionButtonItem(
              drawableRes = R.drawable.btn_room_profile_gift,
              label = "Gift",
              testTag = "btn_profile_gift",
              onClick = {
                onSendGift?.invoke(targetUser)
                onDismiss()
                Toast.makeText(context, "Gift action triggered!", Toast.LENGTH_SHORT).show()
              }
            )

            // 2. Inbox / Message Button (Exact user-provided blue chat bubble PNG)
            ImageActionButtonItem(
              drawableRes = R.drawable.btn_room_profile_inbox,
              label = "Inbox",
              testTag = "btn_profile_message",
              onClick = {
                onSendMessage?.invoke(targetUser)
                onDismiss()
                Toast.makeText(context, "Message action triggered!", Toast.LENGTH_SHORT).show()
              }
            )

            // 3. Conditional Center-Right Action Slot:
            // - Other User -> Follow / Following (Exact user-provided purple user+ PNG)
            // - Self User (when seated) -> Leave Seat (Exact user-provided red exit arrow PNG)
            // - Self User (not seated) -> Follow is completely omitted
            if (!isSelf) {
              ImageActionButtonItem(
                drawableRes = R.drawable.btn_room_profile_follow,
                label = if (isFollowing) "Following" else "Follow",
                testTag = "btn_profile_follow",
                isActiveToggle = isFollowing,
                onClick = {
                  if (isFollowing) {
                    SocialAgencyStorage.unfollowUser(context, currentUserId, targetUser.userId)
                    isFollowing = false
                    Toast.makeText(context, "Unfollowed $resolvedUsername", Toast.LENGTH_SHORT).show()
                  } else {
                    SocialAgencyStorage.followUser(context, currentUserId, targetUser.userId)
                    isFollowing = true
                    Toast.makeText(context, "Followed $resolvedUsername!", Toast.LENGTH_SHORT).show()
                  }
                }
              )
            } else if (targetUser.seatNumber != null) {
              ImageActionButtonItem(
                drawableRes = R.drawable.btn_room_profile_leave,
                label = "Leave Seat",
                testTag = "btn_leave_seat",
                onClick = {
                  onRemoveFromSeat?.invoke(targetUser)
                  onDismiss()
                  Toast.makeText(context, "সিট থেকে নেমে গেছেন", Toast.LENGTH_SHORT).show()
                }
              )
            }

            // 4. Mention Button (Exact user-provided green @ PNG)
            ImageActionButtonItem(
              drawableRes = R.drawable.btn_room_profile_mention,
              label = "Mention",
              testTag = "btn_profile_mention",
              onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Mention", "@$resolvedUsername"))
                Toast.makeText(context, "Mention @$resolvedUsername copied to chat!", Toast.LENGTH_SHORT).show()
                onDismiss()
              }
            )
          }

          // Optional Host / Admin Controls (Only visible to Room Host / Admin when viewing other user)
          if (!isSelf && (canMute || canKick || canManageSeats)) {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              if (canMute && targetUser.seatNumber != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFF1E0038),
                  border = BorderStroke(1.dp, Color(0xFF9C27B0)),
                  modifier = Modifier
                    .weight(1f)
                    .clickable {
                      onMuteParticipant?.invoke(targetUser, !targetUser.isMutedOnSeat)
                      onDismiss()
                    }
                ) {
                  Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = if (targetUser.isMutedOnSeat) Icons.Filled.MicOff else Icons.Filled.Mic,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = if (targetUser.isMutedOnSeat) "Unmute Mic" else "Mute Mic",
                      color = Color.White,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }

              if (canKick) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFF280010),
                  border = BorderStroke(1.dp, Color(0xFFD80040)),
                  modifier = Modifier
                    .weight(1f)
                    .clickable {
                      onKickParticipant?.invoke(targetUser)
                      onDismiss()
                    }
                ) {
                  Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PersonRemove,
                      contentDescription = null,
                      tint = Color(0xFFFF5252),
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Kick from Room",
                      color = Color(0xFFFF5252),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          }
        }

          // Invisible accessible 48.dp+ close hotspot aligned directly over the panel's built-in glowing X button
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(top = 2.dp, end = 8.dp)
              .size(48.dp)
              .clip(CircleShape)
              .semantics { contentDescription = "Close" }
              .clickable(onClick = onDismiss)
              .testTag("btn_close_profile_modal")
          )
        }

        // FLOATING AVATAR (Positioned centrally at top border without clipping outer frame layer)
        Box(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .clickable(enabled = onOpenFullProfile != null) {
              val syncedParticipant = targetUser.copy(
                username = resolvedUsername,
                avatarUri = resolvedAvatarUri,
                level = resolvedLevel,
                gender = resolvedGender,
                country = resolvedCountry,
                countryFlag = resolvedCountryFlag
              )
              onDismiss()
              onOpenFullProfile?.invoke(syncedParticipant)
            }
            .testTag("modal_floating_avatar"),
          contentAlignment = Alignment.Center
        ) {
          AvatarFrameOverlay(
            size = 94.dp,
            frame = equippedFrame,
            frameId = equippedFrame?.id ?: targetUser.frameId ?: fullProfile.equippedFrameId,
            frameUrl = equippedFrame?.imageUrl ?: targetUser.frameUrl,
            profileImageUri = resolvedAvatarUri,
            avatarRes = targetUser.avatarRes ?: R.drawable.img_streamer_girl,
            showDefaultBorder = true,
            defaultBorderColor = Color.White.copy(alpha = 0.85f),
            defaultBorderWidth = 3.dp
          )
        }
      }
    }
  }
}

// ----------------------------------------------------------------------------
// STATS CARD COMPONENT (Matching .stat-card CSS)
// ----------------------------------------------------------------------------
@Composable
private fun StatCard(
  icon: ImageVector,
  count: String,
  label: String,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.05f),
    border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.4f)),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color(0xFFD8B4FE), // text-purple-200
          modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = count,
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 18.sp,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = label,
        color = Color(0xFFD8B4FE).copy(alpha = 0.7f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

// ----------------------------------------------------------------------------
// EXACT USER-PROVIDED GLOSSY GOLD-RIMMED ACTION BUTTON COMPONENT
// ----------------------------------------------------------------------------
@Composable
private fun ImageActionButtonItem(
  drawableRes: Int,
  label: String,
  testTag: String,
  isActiveToggle: Boolean = false,
  onClick: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(if (isPressed) 0.90f else 1f, label = "action_btn_scale")

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .scale(pressScale)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .padding(horizontal = 2.dp)
      .testTag(testTag)
  ) {
    Box(
      modifier = Modifier.size(56.dp),
      contentAlignment = Alignment.Center
    ) {
      Image(
        painter = painterResource(id = drawableRes),
        contentDescription = label,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .alpha(if (isActiveToggle) 0.78f else 1f)
      )
      if (isActiveToggle) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(18.dp)
            .clip(CircleShape)
            .background(Color(0xFF10B981))
            .border(1.5.dp, Color.White, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp)
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(5.dp))
    Text(
      text = label,
      color = Color(0xFFF3E8FF),
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis
    )
  }
}

// Shared badges are rendered via ProfileLevelBadge, ProfileGenderButton, ProfileCountryButton in ProfileBadgesRow.kt
