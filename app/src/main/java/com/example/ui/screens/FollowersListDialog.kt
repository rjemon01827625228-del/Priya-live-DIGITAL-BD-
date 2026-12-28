package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared 4-button glossy neon stat row using the exact user-provided button images:
 * 0 = Friend, 1 = Follow, 2 = Followers, 3 = Visitors
 */
@Composable
fun NeonProfileStatsRow(
  friendCount: String,
  followCount: String,
  followersCount: String,
  visitorsCount: String,
  selectedTab: Int? = null,
  onTabClick: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val items = listOf(
    Triple(0, R.drawable.btn_stat_friend, "Friend" to friendCount),
    Triple(1, R.drawable.btn_stat_follow, "Follow" to followCount),
    Triple(2, R.drawable.btn_stat_followers, "Followers" to followersCount),
    Triple(3, R.drawable.btn_stat_visitors, "Visitors" to visitorsCount)
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    items.forEach { (tabIdx, drawableRes, labelAndCount) ->
      val (label, count) = labelAndCount
      val isSelected = selectedTab == tabIdx
      val visualAlpha = if (selectedTab == null || isSelected) 1f else 0.62f
      val visualScale = if (isSelected) 1.04f else 1f
      val tag = "profile_stat_${label.lowercase(Locale.US)}"

      BoxWithConstraints(
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .aspectRatio(360f / 194f)
          .scale(visualScale)
          .alpha(visualAlpha)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onTabClick(tabIdx) }
          .semantics { contentDescription = "$label: $count" }
          .testTag(tag),
        contentAlignment = Alignment.Center
      ) {
        val dynamicFontSize = (maxHeight.value * 0.34f).coerceIn(12f, 22f).sp
        val topPadding = maxHeight * 0.08f
        Image(
          painter = painterResource(id = drawableRes),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = maxHeight * 0.42f, start = 4.dp, end = 4.dp)
            .align(Alignment.TopCenter),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = count,
            style = TextStyle(
              color = Color.White,
              fontSize = dynamicFontSize,
              fontWeight = FontWeight.ExtraBold,
              shadow = Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(0f, 2f),
                blurRadius = 4f
              )
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

private data class DetailedSocialEntry(
  val serialNumber: Int,
  val userId: String,
  val profile: UserFullProfile,
  val visitedAtMs: Long? = null
)

internal fun formatRelativeVisitTime(visitedAtMs: Long): String {
  if (visitedAtMs <= 0L) return "Recent visit"
  val diffMs = (System.currentTimeMillis() - visitedAtMs).coerceAtLeast(0L)
  val diffMin = diffMs / 60_000L
  return when {
    diffMin < 1L -> "Just now"
    diffMin < 60L -> "${diffMin}m ago"
    diffMin < 1440L -> "${diffMin / 60L}h ago"
    else -> SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(visitedAtMs))
  }
}

/**
 * Compatibility wrapper: renders the full-screen Friends / Follow / Followers / Visitors page
 * (no popup card, no search bar) so every call site opens a true full-screen page.
 */
@Composable
fun FollowersListDialog(
  initialTab: Int = 0, // 0: Friend, 1: Follow, 2: Followers, 3: Visitors
  currentUserId: String,
  onDismiss: () -> Unit,
  onCountsChanged: () -> Unit = {},
  onOpenUserProfile: (String) -> Unit = {}
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = androidx.compose.ui.window.DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    com.example.ui.components.ConfigureFullScreenDialogWindow()
    FollowersListFullScreen(
      onBack = {
        onCountsChanged()
        onDismiss()
      },
      onOpenUserProfile = onOpenUserProfile,
      initialTab = initialTab,
      targetUserId = currentUserId,
      onCountsChanged = onCountsChanged
    )
  }
}

@Composable
internal fun SerialSocialUserCard(
  serialNumber: Int,
  userId: String,
  profile: UserFullProfile,
  visitedAtMs: Long? = null,
  isSelf: Boolean,
  isFollowing: Boolean,
  onOpenProfile: () -> Unit,
  onToggleFollow: () -> Unit
) {
  val displayName = profile.username.ifBlank { "User_$userId" }
  val displayPid = profile.displayUserId.ifBlank { profile.userId.ifBlank { userId } }
  val flag = profile.countryFlag.ifBlank { "🇧🇩" }
  val country = profile.country.ifBlank { "Bangladesh" }
  val levelText = profile.levelBadge.ifBlank { "Lv.${profile.userLevel}" }
  val isFemale = profile.gender.equals("Female", ignoreCase = true)
  val genderSymbol = if (isFemale) "♀" else "♂"
  val genderColor = if (isFemale) Color(0xFFFF4081) else Color(0xFF00E5FF)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF1C0D36),
    border = BorderStroke(1.dp, Color(0x44B026FF)),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenProfile)
      .testTag("social_user_row_$userId")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Serial Number Badge (#1, #2, #3...)
      Box(
        modifier = Modifier
          .width(34.dp)
          .height(26.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(
            Brush.horizontalGradient(
              listOf(Color(0xFF7C3AED), Color(0xFFDB2777))
            )
          ),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "#$serialNumber",
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      // Avatar
      if (!profile.profileImageUri.isNullOrBlank()) {
        AsyncImage(
          model = profile.profileImageUri,
          contentDescription = displayName,
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0xFFFF26B9), CircleShape),
          contentScale = ContentScale.Crop
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.img_profile_max),
          contentDescription = displayName,
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0xFFFF26B9), CircleShape),
          contentScale = ContentScale.Crop
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Full User Details Column with compact inline + / ✓ right beside the name
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = displayName,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          if (!isSelf) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(22.dp)
                .clip(CircleShape)
                .background(
                  if (isFollowing) Color(0xFF00E676) else Color(0xFFFF26B9)
                )
                .border(
                  width = 1.dp,
                  color = Color.White.copy(alpha = 0.85f),
                  shape = CircleShape
                )
                .clickable(onClick = onToggleFollow)
                .semantics {
                  contentDescription = if (isFollowing) "Following $displayName" else "Follow $displayName"
                }
                .testTag("follow_toggle_btn_$userId"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                contentDescription = null,
                tint = if (isFollowing) Color(0xFF032312) else Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }
        Text(
          text = "PID: $displayPid",
          color = Color(0xFF00E5FF),
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(
            text = "$flag $country",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          Text(
            text = levelText,
            color = Color(0xFFFDE047),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
          Text(
            text = genderSymbol,
            color = genderColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }
        if (visitedAtMs != null) {
          Text(
            text = "Visited: ${formatRelativeVisitTime(visitedAtMs)}",
            color = Color(0xFFFF79B0),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
          )
        }
      }
    }
  }
}
