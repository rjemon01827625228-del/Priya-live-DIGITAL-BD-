package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.AgencyInviteMessage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.UserProfileStorage

/**
 * Dedicated Invitation Details Page displayed when recipient opens an agency invite from Messages.
 *
 * Requirements:
 * - Inviter's real profile picture, display name, and user ID.
 * - Target agency's real picture and agency ID.
 * - Invitation details and required role ("Host").
 * - Clear "Accept" and "Decline" actions.
 * - Accept: adds recipient to the agency, updates Agency Box, marks accepted.
 * - Decline: marks declined, does not add recipient.
 */
@Composable
fun AgencyInviteDetailFullScreen(
  inviteId: String,
  onBack: () -> Unit,
  onInvitationHandled: () -> Unit = {}
) {
  val context = LocalContext.current
  var invite by remember {
    mutableStateOf(
      SocialAgencyStorage.getInvitationById(context, inviteId) ?: AgencyInviteMessage(
        inviteId = inviteId,
        agencyId = "889922",
        agencyName = "Official ER Agency",
        ownerName = "Agency Owner",
        targetUserId = UserProfileStorage.getActiveUserId(context),
        ownerId = "1",
        requiredRole = "Host"
      )
    )
  }

  var isActionTaken by remember { mutableStateOf(invite.status != "PENDING") }
  var actionStatusText by remember { mutableStateOf(invite.status) }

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
      // Top Navigation Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("agency_invite_detail_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }

        Text(
          text = "Agency Invitation Details",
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
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // 1. INVITER PROFILE CARD
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFF1B0736),
          border = BorderStroke(1.5.dp, Color(0xFFD500F9)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = "INVITED BY",
              color = Color(0xFFD500F9),
              fontSize = 11.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 1.sp
            )

            // Inviter Real Profile Picture
            Box(
              modifier = Modifier
                .size(70.dp)
                .clip(CircleShape)
                .border(2.5.dp, Color(0xFFFFD700), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              if (!invite.ownerAvatarUrl.isNullOrBlank()) {
                AsyncImage(
                  model = invite.ownerAvatarUrl,
                  contentDescription = invite.ownerName,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              } else {
                Image(
                  painter = painterResource(id = invite.ownerAvatarRes),
                  contentDescription = invite.ownerName,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
            }

            Text(
              text = invite.ownerName,
              color = Color.White,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold
            )

            if (invite.ownerId.isNotBlank()) {
              Text(
                text = "PID: ${invite.ownerId}",
                color = Color(0xFFFFD700),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }

        // 2. TARGET AGENCY CARD
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFF152C4E),
          border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = "TARGET AGENCY",
              color = Color(0xFF00E5FF),
              fontSize = 11.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 1.sp
            )

            // Agency Real Picture
            Box(
              modifier = Modifier
                .size(70.dp)
                .clip(CircleShape)
                .border(2.5.dp, Color(0xFFFFD700), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              if (!invite.agencyLogoUrl.isNullOrBlank()) {
                AsyncImage(
                  model = invite.agencyLogoUrl,
                  contentDescription = invite.agencyName,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_profile_max),
                  contentDescription = invite.agencyName,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
            }

            Text(
              text = invite.agencyName,
              color = Color.White,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold
            )

            Text(
              text = "Agency ID: ${invite.agencyId}",
              color = Color(0xFFFFE699),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        // 3. INVITATION SPECS (Required Role & Verification)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF130328),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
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
              Text("Offered Role:", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF28114E),
                border = BorderStroke(1.dp, Color(0xFFFFD700))
              ) {
                Text(
                  text = invite.requiredRole,
                  color = Color(0xFFFFD700),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Invitation Status:", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
              Text(
                text = actionStatusText,
                color = when (actionStatusText) {
                  "ACCEPTED" -> Color(0xFF00E676)
                  "REJECTED" -> Color(0xFFFF5252)
                  else -> Color(0xFF00E5FF)
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("Invitation Fee:", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
              Text(
                text = "💎 100,000 (Pre-paid by Inviter)",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }

        // 4. ACTION BUTTONS: ACCEPT OR DECLINE
        if (actionStatusText == "PENDING" && !isActionTaken) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            OutlinedButton(
              onClick = {
                val ok = SocialAgencyStorage.respondToInvitation(context, invite.inviteId, accept = false)
                if (ok) {
                  isActionTaken = true
                  actionStatusText = "REJECTED"
                  Toast.makeText(context, "Invitation declined", Toast.LENGTH_SHORT).show()
                  onInvitationHandled()
                }
              },
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.5.dp, Color(0xFFFF5252)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("agency_invite_decline_button")
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Decline", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Button(
              onClick = {
                val ok = SocialAgencyStorage.respondToInvitation(context, invite.inviteId, accept = true)
                if (ok) {
                  isActionTaken = true
                  actionStatusText = "ACCEPTED"
                  Toast.makeText(context, "🎉 You have joined ${invite.agencyName} as Host!", Toast.LENGTH_LONG).show()
                  onInvitationHandled()
                }
              },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
              modifier = Modifier
                .weight(1.3f)
                .height(52.dp)
                .testTag("agency_invite_accept_button")
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Accept Invitation", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
          }
        } else {
          // Status Completed Banner
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (actionStatusText == "ACCEPTED") Color(0xFF0F301F) else Color(0xFF330B17),
            border = BorderStroke(
              1.2.dp,
              if (actionStatusText == "ACCEPTED") Color(0xFF00E676) else Color(0xFFFF5252)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = if (actionStatusText == "ACCEPTED") "✓ You are now a Host in ${invite.agencyName}" else "Invitation Declined",
                color = if (actionStatusText == "ACCEPTED") Color(0xFF00E676) else Color(0xFFFF8A80),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
              )
              Text(
                text = if (actionStatusText == "ACCEPTED") "Your Agency Box has been updated to reflect your new agency membership and Host role." else "No changes have been made to your account.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
              )
            }
          }
        }
      }
    }
  }
}
