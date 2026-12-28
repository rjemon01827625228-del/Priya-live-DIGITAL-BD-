package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.CpConnectionStorage
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage

@Composable
fun CpConnectionDialog(
  currentUserId: String,
  onDismiss: () -> Unit,
  onInviteSent: () -> Unit
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var searchedUsers by remember {
    mutableStateOf(UserProfileStorage.getSearchableUsers(context, "").filter { it.userId != currentUserId })
  }
  var selectedTargetUser by remember { mutableStateOf<UserFullProfile?>(null) }
  var isProcessing by remember { mutableStateOf(false) }

  val myDiamondBalance = remember(isProcessing) {
    UserProfileStorage.getDiamondBalance(context, currentUserId)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF140824),
        border = BorderStroke(
          1.5.dp,
          Brush.linearGradient(
            listOf(Color(0xFFFF4081), Color(0xFFE040FB), Color(0xFF00E5FF))
          )
        ),
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .heightIn(max = 580.dp)
          .testTag("cp_connection_dialog")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
        ) {
          // Header Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF4081),
                modifier = Modifier.size(24.dp)
              )
              Text(
                text = "CP Connection",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif
              )
            }

            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(32.dp)
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f))
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Wallet Diamond Balance Pill
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF26103A),
            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(Icons.Filled.Diamond, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                Text(
                  text = "Your Diamond Balance:",
                  color = Color(0xFFB39DDB),
                  fontSize = 12.sp
                )
              }

              Text(
                text = "$myDiamondBalance 💎",
                color = Color(0xFF00E5FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Search Field
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { query ->
              searchQuery = query
              searchedUsers = UserProfileStorage.getSearchableUsers(context, query)
                .filter { it.userId != currentUserId }
            },
            placeholder = {
              Text("Search user by PID or Name...", color = Color.Gray, fontSize = 13.sp)
            },
            leadingIcon = {
              Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color(0xFFFF4081))
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = {
                  searchQuery = ""
                  searchedUsers = UserProfileStorage.getSearchableUsers(context, "")
                    .filter { it.userId != currentUserId }
                }) {
                  Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.Gray)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color(0xFFFF4081),
              unfocusedBorderColor = Color(0xFF381A54),
              focusedContainerColor = Color(0xFF1E0E30),
              unfocusedContainerColor = Color(0xFF1E0E30),
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cp_user_search_field")
          )

          Spacer(modifier = Modifier.height(12.dp))

          // List of Search Results
          if (searchedUsers.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "No registered users found matching '$searchQuery'",
                color = Color.Gray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              contentPadding = PaddingValues(vertical = 4.dp)
            ) {
              items(searchedUsers, key = { it.userId }) { user ->
                val hasPending = remember(user.userId, isProcessing) {
                  CpConnectionStorage.hasPendingInviteBetween(context, currentUserId, user.userId)
                }

                UserSearchResultCard(
                  user = user,
                  hasPendingInvite = hasPending,
                  onInviteClick = {
                    selectedTargetUser = user
                  }
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = "• Proposing a CP partner requires exactly 100,000 Diamonds.\n• Delivered directly to partner's inbox for Accept/Decline.",
            color = Color(0xFF9E8DB3),
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
          )
        }
      }
    }
  }

  // Confirmation Dialog before charging 100,000 Diamonds
  selectedTargetUser?.let { target ->
    Dialog(
      onDismissRequest = { if (!isProcessing) selectedTargetUser = null },
      properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
      CenteredModalDialogContainer(onDismiss = { if (!isProcessing) selectedTargetUser = null }) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFF1A0A2E),
          border = BorderStroke(1.5.dp, Color(0xFFFF4081)),
          modifier = Modifier
            .fillMaxWidth(0.88f)
            .padding(16.dp)
            .testTag("cp_invite_confirm_dialog")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = null,
              tint = Color(0xFFFF4081),
              modifier = Modifier.size(38.dp)
            )

            Text(
              text = "Send CP Proposal?",
              color = Color.White,
              fontSize = 18.sp,
              fontWeight = FontWeight.Black,
              fontFamily = FontFamily.Serif
            )

            Text(
              text = "Sending a romantic CP Invitation to ${target.username} (PID: ${target.userId}) costs 100,000 Diamonds.",
              color = Color(0xFFD1C4E9),
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
              lineHeight = 18.sp
            )

            // Balance Details
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xFF26103A),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Current Balance:", color = Color.Gray, fontSize = 12.sp)
                  Text("$myDiamondBalance 💎", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("CP Proposal Fee:", color = Color.Gray, fontSize = 12.sp)
                  Text("-100,000 💎", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                val remaining = (myDiamondBalance - 100_000L).coerceAtLeast(0L)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Remaining Balance:", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  Text("$remaining 💎", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
              }
            }

            if (myDiamondBalance < 100_000L) {
              Text(
                text = "⚠️ Insufficient Diamonds! Please top up your wallet first.",
                color = Color(0xFFFF5252),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = { selectedTargetUser = null },
                enabled = !isProcessing,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.Gray)
              ) {
                Text("Cancel", color = Color.White)
              }

              Button(
                onClick = {
                  isProcessing = true
                  val result = CpConnectionStorage.sendCpInvite(
                    context = context,
                    senderUserId = currentUserId,
                    targetUserId = target.userId
                  )

                  isProcessing = false
                  result.fold(
                    onSuccess = {
                      Toast.makeText(context, "CP Proposal sent to ${target.username}!", Toast.LENGTH_SHORT).show()
                      selectedTargetUser = null
                      onInviteSent()
                    },
                    onFailure = { error ->
                      Toast.makeText(context, error.message ?: "Failed to send proposal", Toast.LENGTH_LONG).show()
                      selectedTargetUser = null
                    }
                  )
                },
                enabled = !isProcessing && myDiamondBalance >= 100_000L,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(0xFFFF4081),
                  disabledContainerColor = Color(0xFF4A2538)
                )
              ) {
                if (isProcessing) {
                  PriyaButtonLoadingContent(
                    isLoading = true,
                    text = "Confirm 💎",
                    loadingText = "Sending...",
                    fontSize = 13
                  )
                } else {
                  Text("Confirm 💎", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UserSearchResultCard(
  user: UserFullProfile,
  hasPendingInvite: Boolean,
  onInviteClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color(0xFF1B0B2E),
    border = BorderStroke(1.dp, Color(0xFF381A54)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        // User Real Avatar
        Box(
          modifier = Modifier
            .size(46.dp)
            .border(2.dp, Color(0xFFFFD700), CircleShape)
            .clip(CircleShape)
            .background(Color(0xFF26103A))
        ) {
          if (!user.profileImageUri.isNullOrBlank()) {
            AsyncImage(
              model = user.profileImageUri,
              contentDescription = user.username,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
          } else {
            Image(
              painter = painterResource(id = R.drawable.img_streamer_girl),
              contentDescription = user.username,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = user.username,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          Text(
            text = "PID: ${user.userId} • ${user.countryFlag}",
            color = Color(0xFFB39DDB),
            fontSize = 11.sp
          )

          if (user.isCpConnected) {
            Text(
              text = "Already in CP with ${user.cpPartnerName ?: "Partner"}",
              color = Color(0xFFFF80AB),
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      // Action Button
      when {
        user.isCpConnected -> {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF3A1A28)
          ) {
            Text(
              text = "In CP",
              color = Color.Gray,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
        hasPendingInvite -> {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF2A1C3E)
          ) {
            Text(
              text = "Pending...",
              color = Color(0xFFFFD700),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
        else -> {
          Button(
            onClick = onInviteClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4081)),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
          ) {
            Text("Invite 💎", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
