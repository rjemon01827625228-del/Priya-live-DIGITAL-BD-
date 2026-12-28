package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.LevelSystem
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.SocialUser
import com.example.ui.storage.UserProfileStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dedicated Full-Screen Agency Invitation Page opened by tapping the "+" button in PopupCpAndAgencyRow.
 *
 * Requirements:
 * 1. Title: "Invite to Agency"
 * 2. Search bar at top.
 * 3. Search action for finding a user by their exact ER Live User ID.
 * 4. Results area displaying matching user's real profile picture, display name, and user ID.
 * 5. "Invite" button beside the matching user.
 * 6. Clear display of required invitation cost: 100,000 diamonds.
 * 7. User's available diamond balance.
 * 8. Loading, empty, error, and confirmation states.
 * 9. Strict balance check: cannot send if < 100,000 diamonds.
 * 10. Confirmation modal before deducting diamonds.
 * 11. Atomic diamond deduction and creation of invitation in recipient's Messages section.
 */
@Composable
fun AgencyInviteFullScreen(
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val keyboardController = LocalSoftwareKeyboardController.current

  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val currentProfile = remember { UserProfileStorage.getProfile(context) }
  var diamondBalance by remember { mutableLongStateOf(UserProfileStorage.getDiamondBalance(context, activeUserId)) }

  // Target Agency info: if owner use their agency, if host use their host agency, otherwise use default official agency
  val allAgencies = remember { SocialAgencyStorage.getAllLocalAgencies(context) }
  val ownedAgency = allAgencies.find { it.ownerPid == activeUserId || it.ownerUid == activeUserId }
  val activeAgencyId = (ownedAgency?.agencyId ?: currentProfile.hostAgencyId.ifBlank { currentProfile.agencyId }).ifBlank { "889922" }
  val activeAgencyName = (ownedAgency?.agencyName ?: currentProfile.agencyName).takeUnless { it.isNullOrBlank() } ?: "Official ER Agency"
  val activeAgencyLogo = ownedAgency?.logoUrl ?: currentProfile.agencyLogoUri

  var searchQuery by remember { mutableStateOf("") }
  var isSearching by remember { mutableStateOf(false) }
  var searchResultUser by remember { mutableStateOf<SocialUser?>(null) }
  var hasSearched by remember { mutableStateOf(false) }
  var searchErrorMessage by remember { mutableStateOf<String?>(null) }

  // Confirmation Dialog State
  var userToConfirmInvite by remember { mutableStateOf<SocialUser?>(null) }
  var isProcessingPayment by remember { mutableStateOf(false) }
  var insufficientDiamondsNotice by remember { mutableStateOf<String?>(null) }
  var inviteSuccessMessage by remember { mutableStateOf<String?>(null) }

  val INVITATION_COST_DIAMONDS = 100_000L

  fun performSearch() {
    keyboardController?.hide()
    val cleanId = searchQuery.trim()
    hasSearched = true
    searchErrorMessage = null
    searchResultUser = null

    if (cleanId.isBlank()) {
      searchErrorMessage = "Please enter an exact Priya Live User ID"
      return
    }

    if (cleanId == activeUserId || cleanId == currentProfile.userId) {
      searchErrorMessage = "You cannot invite your own account to an agency"
      return
    }

    isSearching = true
    coroutineScope.launch {
      delay(150) // Micro feedback for smooth UI
      val found = SocialAgencyStorage.searchUserExactId(context, cleanId)
      isSearching = false
      if (found != null) {
        // Check if user is already in this agency
        val currentHosts = SocialAgencyStorage.getAgencyHosts(context, activeAgencyId)
        val isAlreadyHost = currentHosts.any { it.hostId == found.id }

        // Check if an invitation is already pending
        val pendingInvites = SocialAgencyStorage.getAgencyInvitationsForUser(context, found.id)
        val hasPending = pendingInvites.any { it.agencyId == activeAgencyId && it.status == "PENDING" }

        when {
          isAlreadyHost -> {
            searchErrorMessage = "User ID ${found.id} is already a member of $activeAgencyName"
          }
          hasPending -> {
            searchErrorMessage = "An invitation is already pending for User ID ${found.id}"
          }
          else -> {
            searchResultUser = found
          }
        }
      } else {
        searchErrorMessage = "No user found with ID '$cleanId'. Please verify the User ID."
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0E0424), Color(0xFF060112), Color(0xFF02000A))
        )
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      // 1. TOP APP BAR
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("agency_invite_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }

        Text(
          text = "Invite to Agency",
          color = Color.White,
          fontSize = 19.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f)
        )
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // 2. DIAMOND BALANCE & INVITATION COST CARD
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xFF1B0A38),
          border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(
              listOf(Color(0xFF00E5FF), Color(0xFFD500F9), Color(0xFFFFD700))
            )
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Your Available Balance",
                  color = Color.White.copy(alpha = 0.7f),
                  fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = "Diamonds",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(20.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${LevelSystem.formatCoins(diamondBalance)} Diamonds",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.testTag("user_available_diamonds")
                  )
                }
              }

              // Target Agency Tag
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF28114E),
                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.End
                ) {
                  Text(
                    text = activeAgencyName.take(16),
                    color = Color(0xFFFFD700),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                  )
                  Text(
                    text = "ID: $activeAgencyId",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 9.sp
                  )
                }
              }
            }

            // Fixed Cost Display Banner
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xFF0E0322),
              border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Official Invitation Fee:",
                  color = Color(0xFFFFE082),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = "Diamonds",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "100,000 Diamonds",
                    color = Color(0xFFFFD700),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                  )
                }
              }
            }
          }
        }

        // 3. SEARCH BAR BY EXACT USER ID
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Search User by Exact Priya Live User ID",
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = {
                searchQuery = it
                hasSearched = false
                searchErrorMessage = null
              },
              placeholder = {
                Text("e.g. 1, 2, 3", color = Color.White.copy(alpha = 0.4f), fontSize = 13.sp)
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = "Search",
                  tint = Color(0xFF00E5FF)
                )
              },
              trailingIcon = {
                if (searchQuery.isNotBlank()) {
                  IconButton(onClick = {
                    searchQuery = ""
                    searchResultUser = null
                    hasSearched = false
                    searchErrorMessage = null
                  }) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.6f))
                  }
                }
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Search
              ),
              keyboardActions = KeyboardActions(
                onSearch = { performSearch() }
              ),
              shape = RoundedCornerShape(16.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color(0xFF381B68),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF15042A),
                unfocusedContainerColor = Color(0xFF15042A)
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("agency_invite_search_input")
            )

            Button(
              onClick = { performSearch() },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
              modifier = Modifier
                .height(56.dp)
                .testTag("agency_invite_search_button")
            ) {
              if (isSearching) {
                com.example.ui.components.PriyaButtonLoadingContent(
                  isLoading = true,
                  text = "Search",
                  loadingText = "",
                  textColor = Color.Black,
                  fontSize = 13
                )
              } else {
                Text("Search", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
              }
            }
          }
        }

        // 4. SEARCH RESULTS AREA
        if (isSearching) {
          com.example.ui.components.PriyaSectionLoadingState(
            label = "Searching user...",
            modifier = Modifier.height(140.dp)
          )
        } else {
          val foundUser = searchResultUser
          val errMessage = searchErrorMessage
          if (foundUser != null) {
            val user = foundUser

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1A0935),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("agency_invite_result_card")
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                // User Real Profile Picture
                Box(
                  modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color(0xFFFFD700), CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Image(
                    painter = painterResource(id = user.avatarRes),
                    contentDescription = user.username,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = user.username,
                      color = Color.White,
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = user.flag, fontSize = 14.sp)
                  }

                  Spacer(modifier = Modifier.height(2.dp))

                  Text(
                    text = "PID: ${user.id}",
                    color = Color(0xFFFFD700),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                  )

                  Text(
                    text = "${user.vipStatus} • ${user.level}",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp
                  )
                }

                // Action "Invite" Button
                Button(
                  onClick = {
                    if (diamondBalance < INVITATION_COST_DIAMONDS) {
                      insufficientDiamondsNotice = "Insufficient Diamonds! You need 100,000 diamonds to send an agency invitation. Your balance is ${LevelSystem.formatCoins(diamondBalance)} diamonds."
                    } else {
                      userToConfirmInvite = user
                    }
                  },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                  modifier = Modifier.testTag("agency_invite_user_action_button")
                ) {
                  Text("Invite", color = Color(0xFF140228), fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                }
              }

              // Fee Breakdown Notice
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0F0320),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Requires 100,000 💎 deduction on confirmation",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 10.5.sp
                  )
                  Text(
                    text = "Role: Host",
                    color = Color(0xFF00E5FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
          } else if (hasSearched && errMessage != null) {
          // Error / Empty Result State
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF23072E),
            border = BorderStroke(1.2.dp, Color(0xFFFF1744).copy(alpha = 0.6f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("agency_invite_error_card")
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error",
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = errMessage,
                color = Color(0xFFFFCDD2),
                fontSize = 13.sp,
                lineHeight = 18.sp
              )
            }
          }
        } else {
          // Pre-Search Instructions
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF140428),
            border = BorderStroke(1.dp, Color(0xFF381B68)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(36.dp)
              )
              Text(
                text = "Official Agency Host Invitation",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Enter a valid Priya Live User ID above to invite an official live host. The recipient will receive an actionable notification in their Messages section.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp
              )
            }
          }
        }
        }
      }
    }

    // 5. INSUFFICIENT DIAMONDS DIALOG
    val insufficientMsg = insufficientDiamondsNotice
    if (insufficientMsg != null) {
      Dialog(
        onDismissRequest = { insufficientDiamondsNotice = null },
        properties = DialogProperties(usePlatformDefaultWidth = false)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable { insufficientDiamondsNotice = null },
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1D0935),
            border = BorderStroke(1.6.dp, Color(0xFFFF1744)),
            modifier = Modifier
              .fillMaxWidth(0.88f)
              .clickable(enabled = false) {}
              .testTag("insufficient_diamonds_dialog")
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Warning",
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(44.dp)
              )

              Text(
                text = "Insufficient Diamonds",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )

              Text(
                text = insufficientMsg,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
              )

              Button(
                onClick = { insufficientDiamondsNotice = null },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    // 6. CONFIRMATION & PAYMENT DIALOG (100,000 Diamonds)
    val confirmTarget = userToConfirmInvite
    if (confirmTarget != null) {
      val targetUser = confirmTarget
      Dialog(
        onDismissRequest = {
          if (!isProcessingPayment) userToConfirmInvite = null
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f)),
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1B0733),
            border = BorderStroke(
              1.8.dp,
              Brush.linearGradient(
                listOf(Color(0xFFFFD700), Color(0xFF00E5FF))
              )
            ),
            modifier = Modifier
              .fillMaxWidth(0.9f)
              .testTag("agency_invite_confirmation_dialog")
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Text(
                text = "Confirm Agency Invitation",
                color = Color(0xFFFFD700),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
              )

              // Recipient Real Profile Picture Preview
              Box(
                modifier = Modifier
                  .size(64.dp)
                  .clip(CircleShape)
                  .border(2.5.dp, Color(0xFFFFD700), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Image(
                  painter = painterResource(id = targetUser.avatarRes),
                  contentDescription = targetUser.username,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }

              Text(
                text = targetUser.username,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )

              Text(
                text = "User ID: ${targetUser.id}",
                color = Color(0xFF00E5FF),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
              )

              // Transaction Summary
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF100220),
                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text("Target Agency:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(activeAgencyName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text("Required Role:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text("Host", color = Color(0xFFFFD700), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text("Invitation Cost:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text("💎 100,000", color = Color(0xFF00E5FF), fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text("Balance After:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text("💎 ${LevelSystem.formatCoins(diamondBalance - INVITATION_COST_DIAMONDS)}", color = Color(0xFFFFE082), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              // Buttons
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Button(
                  onClick = { userToConfirmInvite = null },
                  enabled = !isProcessingPayment,
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                  modifier = Modifier.weight(1f)
                ) {
                  Text("Cancel", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                  onClick = {
                    if (isProcessingPayment) return@Button
                    isProcessingPayment = true

                    coroutineScope.launch {
                      // Atomic deduction on trusted backend / local transaction
                      val deducted = UserProfileStorage.deductDiamonds(context, INVITATION_COST_DIAMONDS, activeUserId)
                      if (!deducted) {
                        isProcessingPayment = false
                        userToConfirmInvite = null
                        insufficientDiamondsNotice = "Transaction failed! Insufficient diamonds balance."
                        return@launch
                      }

                      // Update local state
                      diamondBalance = UserProfileStorage.getDiamondBalance(context, activeUserId)

                      // Send official invitation to recipient's messages section
                      val sent = SocialAgencyStorage.sendPaidAgencyInvitation(
                        context = context,
                        agencyId = activeAgencyId,
                        agencyName = activeAgencyName,
                        agencyLogoUrl = activeAgencyLogo,
                        inviterUid = activeUserId,
                        inviterName = currentProfile.username,
                        inviterAvatarUrl = currentProfile.profileImageUri,
                        inviterAvatarRes = R.drawable.img_profile_max,
                        targetUserId = targetUser.id,
                        diamondCost = INVITATION_COST_DIAMONDS
                      )

                      isProcessingPayment = false
                      val invitedName = targetUser.username
                      userToConfirmInvite = null

                      if (sent) {
                        inviteSuccessMessage = "Invitation successfully sent to $invitedName! 100,000 diamonds deducted."
                        searchResultUser = null
                        hasSearched = false
                        searchQuery = ""
                      } else {
                        // Rollback if already pending or failed
                        UserProfileStorage.addDiamonds(context, INVITATION_COST_DIAMONDS, activeUserId)
                        diamondBalance = UserProfileStorage.getDiamondBalance(context, activeUserId)
                        insufficientDiamondsNotice = "Invitation failed: An invitation is already pending for this user. 100,000 diamonds refunded."
                      }
                    }
                  },
                  enabled = !isProcessingPayment,
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                  modifier = Modifier
                    .weight(1.3f)
                    .testTag("confirm_and_pay_invitation_button")
                ) {
                  if (isProcessingPayment) {
                    com.example.ui.components.PriyaButtonLoadingContent(
                      isLoading = true,
                      text = "Confirm & Pay 💎",
                      loadingText = "Processing...",
                      textColor = Color.Black,
                      fontSize = 12
                    )
                  } else {
                    Text("Confirm & Pay 💎", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                  }
                }
              }
            }
          }
        }
      }
    }

    // 7. SUCCESS BANNER OVERLAY
    if (inviteSuccessMessage != null) {
      Dialog(
        onDismissRequest = { inviteSuccessMessage = null },
        properties = DialogProperties(usePlatformDefaultWidth = false)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable { inviteSuccessMessage = null },
          contentAlignment = Alignment.Center
        ) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0F2B1D),
            border = BorderStroke(1.6.dp, Color(0xFF00E676)),
            modifier = Modifier
              .fillMaxWidth(0.88f)
              .clickable(enabled = false) {}
              .testTag("agency_invite_success_dialog")
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Success",
                tint = Color(0xFF00E676),
                modifier = Modifier.size(46.dp)
              )

              Text(
                text = "Invitation Sent!",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )

              Text(
                text = inviteSuccessMessage.orEmpty(),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
              )

              Button(
                onClick = { inviteSuccessMessage = null },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text("Done", color = Color.Black, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}
