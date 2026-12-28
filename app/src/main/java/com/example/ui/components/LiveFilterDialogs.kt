package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.SocialUser
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.screens.LiveStreamItem
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright

data class CountryItem(
  val code: String,
  val name: String,
  val flagEmoji: String,
  val activeStreams: Int
)

/**
 * 45+ Countries for the "All Countries" filter
 */
val AllCountriesList = listOf(
  CountryItem("ALL", "All Countries", "🌐", 1250),
  CountryItem("BD", "Bangladesh", "🇧🇩", 342),
  CountryItem("IN", "India", "🇮🇳", 420),
  CountryItem("PK", "Pakistan", "🇵🇰", 188),
  CountryItem("SA", "Saudi Arabia", "🇸🇦", 215),
  CountryItem("AE", "United Arab Emirates", "🇦🇪", 194),
  CountryItem("US", "United States", "🇺🇸", 310),
  CountryItem("GB", "United Kingdom", "🇬🇧", 165),
  CountryItem("CA", "Canada", "🇨🇦", 98),
  CountryItem("MY", "Malaysia", "🇲🇾", 145),
  CountryItem("ID", "Indonesia", "🇮🇩", 280),
  CountryItem("SG", "Singapore", "🇸🇬", 86),
  CountryItem("TR", "Turkey", "🇹🇷", 205),
  CountryItem("EG", "Egypt", "🇪🇬", 130),
  CountryItem("QA", "Qatar", "🇶🇦", 94),
  CountryItem("KW", "Kuwait", "🇰🇼", 92),
  CountryItem("OM", "Oman", "🇴🇲", 64),
  CountryItem("BH", "Bahrain", "🇧🇭", 58),
  CountryItem("NP", "Nepal", "🇳🇵", 72),
  CountryItem("LK", "Sri Lanka", "🇱🇰", 65),
  CountryItem("PH", "Philippines", "🇵🇭", 195),
  CountryItem("TH", "Thailand", "🇹🇭", 155),
  CountryItem("VN", "Vietnam", "🇻🇳", 140),
  CountryItem("JP", "Japan", "🇯🇵", 230),
  CountryItem("KR", "South Korea", "🇰🇷", 210),
  CountryItem("BR", "Brazil", "🇧🇷", 270),
  CountryItem("DE", "Germany", "🇩🇪", 125),
  CountryItem("FR", "France", "🇫🇷", 118),
  CountryItem("IT", "Italy", "🇮🇹", 102),
  CountryItem("ES", "Spain", "🇪🇸", 120),
  CountryItem("AU", "Australia", "🇦🇺", 95),
  CountryItem("RU", "Russia", "🇷🇺", 160),
  CountryItem("MX", "Mexico", "🇲🇽", 148),
  CountryItem("AR", "Argentina", "🇦🇷", 88),
  CountryItem("ZA", "South Africa", "🇿🇦", 74),
  CountryItem("NG", "Nigeria", "🇳🇬", 110),
  CountryItem("MA", "Morocco", "🇲🇦", 89),
  CountryItem("IQ", "Iraq", "🇮🇶", 82),
  CountryItem("JO", "Jordan", "🇯🇴", 58),
  CountryItem("LB", "Lebanon", "🇱🇧", 52),
  CountryItem("PT", "Portugal", "🇵🇹", 49),
  CountryItem("NL", "Netherlands", "🇳🇱", 68),
  CountryItem("SE", "Sweden", "🇸🇪", 44),
  CountryItem("CH", "Switzerland", "🇨🇭", 46),
  CountryItem("NZ", "New Zealand", "🇳🇿", 38),
  CountryItem("CO", "Colombia", "🇨🇴", 62),
  CountryItem("AF", "Afghanistan", "🇦🇫", 45),
  CountryItem("AM", "Armenia", "🇦🇲", 36),
  CountryItem("AZ", "Azerbaijan", "🇦🇿", 48),
  CountryItem("BT", "Bhutan", "🇧🇹", 29),
  CountryItem("BN", "Brunei", "🇧🇳", 34),
  CountryItem("KH", "Cambodia", "🇰🇭", 68),
  CountryItem("CN", "China", "🇨🇳", 320),
  CountryItem("CY", "Cyprus", "🇨🇾", 32),
  CountryItem("TL-E", "East Timor", "🇹🇱", 24),
  CountryItem("GE", "Georgia", "🇬🇪", 41),
  CountryItem("IR", "Iran", "🇮🇷", 92),
  CountryItem("IL", "Israel", "🇮🇱", 64),
  CountryItem("KZ", "Kazakhstan", "🇰🇿", 76),
  CountryItem("KG", "Kyrgyzstan", "🇰🇬", 42),
  CountryItem("LA", "Laos", "🇱🇦", 37),
  CountryItem("MV", "Maldives", "🇲🇻", 51),
  CountryItem("MN", "Mongolia", "🇲🇳", 40),
  CountryItem("MM", "Myanmar", "🇲🇲", 88),
  CountryItem("KP", "North Korea", "🇰🇵", 12),
  CountryItem("PS", "Palestine", "🇵🇸", 56),
  CountryItem("SY", "Syria", "🇸🇾", 44),
  CountryItem("TJ", "Tajikistan", "🇹🇯", 39),
  CountryItem("TL", "Timor-Leste", "🇹🇱", 24),
  CountryItem("TM", "Turkmenistan", "🇹🇲", 33),
  CountryItem("UZ", "Uzbekistan", "🇺🇿", 85),
  CountryItem("YE", "Yemen", "🇾🇪", 49)
)

/**
 * Resolves a CountryItem accurately from a country name, ISO-2 code, or flag fallback.
 * Avoids `.take(2)` bugs ("India" -> "IN", "Pakistan" -> "PK", "Bangladesh" -> "BD" safely).
 */
fun resolveCountryItem(
  countryOrCode: String?,
  flagFallback: String? = null
): CountryItem {
  val raw = countryOrCode?.trim().orEmpty()
  val upper = raw.uppercase()
  val lower = raw.lowercase()
  val aliasCode = when {
    lower.isBlank() -> null
    lower == "bd" || lower.contains("bangladesh") -> "BD"
    lower == "in" || lower.contains("india") -> "IN"
    lower == "pk" || lower.contains("pakistan") -> "PK"
    lower == "sa" || lower.contains("saudi") -> "SA"
    lower == "ae" || lower == "uae" || lower.contains("emirates") -> "AE"
    lower == "us" || lower == "usa" || lower.contains("united states") -> "US"
    lower == "gb" || lower == "uk" || lower.contains("united kingdom") -> "GB"
    else -> null
  }
  val matched = AllCountriesList.firstOrNull { item ->
    item.code != "ALL" && (
      (aliasCode != null && item.code.equals(aliasCode, ignoreCase = true)) ||
        item.code.equals(upper, ignoreCase = true) ||
        item.name.equals(raw, ignoreCase = true) ||
        (raw.length >= 3 && item.name.contains(raw, ignoreCase = true))
      )
  }
  if (matched != null) return matched

  val cleanFallback = flagFallback?.trim().orEmpty()
  val fallbackByFlag = if (cleanFallback.isNotBlank() && !cleanFallback.all { it.isLetterOrDigit() }) {
    AllCountriesList.firstOrNull { it.code != "ALL" && it.flagEmoji == cleanFallback }
  } else null
  if (fallbackByFlag != null) return fallbackByFlag

  return AllCountriesList.firstOrNull { it.code == "BD" } ?: CountryItem("BD", "Bangladesh", "🇧🇩", 0)
}

/**
 * All Countries Selection Modal (45+ Countries with live search)
 */
@Composable
fun CountryFilterDialog(
  selectedCountryCode: String,
  onCountrySelected: (CountryItem) -> Unit,
  onDismiss: () -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }

  val filteredCountries = remember(searchQuery) {
    if (searchQuery.isBlank()) {
      AllCountriesList
    } else {
      AllCountriesList.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
          it.code.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .fillMaxHeight(0.82f)
          .clip(RoundedCornerShape(20.dp))
          .border(
            width = 1.6.dp,
            brush = Brush.verticalGradient(
              listOf(NeonCyan, Color(0xFF9D00FF), NeonPink)
            ),
            shape = RoundedCornerShape(20.dp)
          ),
        color = Color(0xFF0E001F)
      ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp)
      ) {
        // Dialog Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Public,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "SELECT COUNTRY / REGION",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
              )
              Text(
                text = "45+ Countries Available",
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Input inside country dialog
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              "Search Country (e.g. Bangladesh, USA, India)",
              color = Color(0xFF9C8BB5),
              fontSize = 12.sp
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(18.dp)
            )
          },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = Color(0xFF4A148C),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF190033),
            unfocusedContainerColor = Color(0xFF190033)
          ),
          shape = RoundedCornerShape(12.dp),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("country_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Country List
        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(filteredCountries, key = { it.code }) { country ->
            val isSelected = country.code == selectedCountryCode

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (isSelected) {
                    Brush.horizontalGradient(
                      listOf(Color(0xFF6A0080), Color(0xFF38006B))
                    )
                  } else {
                    Brush.horizontalGradient(
                      listOf(Color(0xFF1A0030), Color(0xFF120024))
                    )
                  }
                )
                .border(
                  width = 1.dp,
                  color = if (isSelected) NeonCyan else Color(0x33B388FF),
                  shape = RoundedCornerShape(12.dp)
                )
                .clickable {
                  onCountrySelected(country)
                  onDismiss()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("country_item_${country.code}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF280A48))
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = country.code,
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = country.name,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                  )
                  Text(
                    text = "${country.activeStreams} Live Rooms",
                    color = if (isSelected) NeonCyan else Color(0xFFB388FF),
                    fontSize = 10.5.sp
                  )
                }
              }

              if (isSelected) {
                Box(
                  modifier = Modifier
                    .size(22.dp)
                    .background(NeonCyan, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = Color(0xFF0A0017),
                    modifier = Modifier.size(14.dp)
                  )
                }
              }
            }
          }
        }
      }
    }
    }
  }
}

/**
 * Search Live Streams by Host Name or Host ID Dialog
 */
@Composable
fun LiveSearchDialog(
  availableStreams: List<LiveStreamItem>,
  onStreamSelected: (LiveStreamItem) -> Unit,
  onDismiss: () -> Unit,
  onUserSelected: ((UserFullProfile) -> Unit)? = null,
  availablePartyRooms: List<SavedAudioRoom> = emptyList(),
  onPartyRoomSelected: ((SavedAudioRoom) -> Unit)? = null
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var isSearchingUsers by remember { mutableStateOf(false) }
  var matchedUsers by remember { mutableStateOf<List<UserFullProfile>>(emptyList()) }
  var searchAttempted by remember { mutableStateOf(false) }
  var selectedProfileUserId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(searchQuery) {
    val cleanQuery = searchQuery.trim()
    val digitsOnly = cleanQuery.filter { it.isDigit() }
    val localMatches = UserProfileStorage.getSearchableUsers(context, cleanQuery)
    if (cleanQuery.length < 2) {
      matchedUsers = localMatches.take(15)
      searchAttempted = false
      isSearchingUsers = false
      return@LaunchedEffect
    }

    isSearchingUsers = true
    searchAttempted = true
    kotlinx.coroutines.delay(180L)

    var rtdbHits: List<UserFullProfile> = emptyList()
    var firestorePidHit: UserFullProfile? = null

    com.example.firebase.FirebaseServiceBridge.searchUsersInRtdb(context, cleanQuery, limit = 25) { hits ->
      rtdbHits = hits
      val combined = (listOfNotNull(firestorePidHit) + hits + localMatches)
        .distinctBy { it.userId }
      matchedUsers = combined
      if (digitsOnly.isEmpty() || digitsOnly != cleanQuery) {
        isSearchingUsers = false
      }
    }

    if (digitsOnly.isNotEmpty() && digitsOnly == cleanQuery) {
      UserProfileStorage.fetchUserProfileFromFirestore(context, digitsOnly) { fetched ->
        val isRealProfile = fetched.username != "User_${fetched.userId}" ||
          fetched.authId.isNotBlank() ||
          fetched.coinBalance > 0L
        if (isRealProfile || localMatches.any { it.userId == fetched.userId }) {
          firestorePidHit = fetched
        }
        val combined = (listOfNotNull(firestorePidHit) + rtdbHits + localMatches)
          .distinctBy { it.userId }
        matchedUsers = combined
        isSearchingUsers = false
      }
    }
  }

  val searchResults = remember(searchQuery, availableStreams) {
    val q = searchQuery.trim()
    if (q.isBlank()) {
      availableStreams
    } else {
      availableStreams.filter {
        it.streamerName.contains(q, ignoreCase = true) ||
          it.id.contains(q, ignoreCase = true) ||
          (it.rawRoom?.hostUserId?.contains(q, ignoreCase = true) == true) ||
          (it.rawRoom?.roomTitle?.contains(q, ignoreCase = true) == true)
      }
    }
  }

  val partyResults = remember(searchQuery, availablePartyRooms) {
    val q = searchQuery.trim()
    if (q.isBlank()) {
      availablePartyRooms
    } else {
      availablePartyRooms.filter {
        it.title.contains(q, ignoreCase = true) ||
          it.creatorUserName.contains(q, ignoreCase = true) ||
          it.creatorUserId.contains(q, ignoreCase = true) ||
          it.id.contains(q, ignoreCase = true)
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .fillMaxHeight(0.82f)
          .clip(RoundedCornerShape(20.dp))
          .border(
            width = 1.6.dp,
            brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPinkBright)),
            shape = RoundedCornerShape(20.dp)
          ),
        color = Color(0xFF0C001C)
      ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "SEARCH BY PID & ROOMS",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Black
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Input
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              "Enter PID (e.g. 5827419), Username, or Room",
              color = Color(0xFF9C8BB5),
              fontSize = 12.sp
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = NeonCyan
            )
          },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = Color(0xFF370068),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF17002C),
            unfocusedContainerColor = Color(0xFF17002C)
          ),
          shape = RoundedCornerShape(12.dp),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("host_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isSearchingUsers) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            PriyaBrandedLoader(
              loaderSize = PriyaLoaderSize.BUTTON,
              label = null,
              showLogo = false
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Searching users & rooms...",
              color = Color(0xFF80D8FF),
              fontSize = 12.sp
            )
          }
        }

        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (matchedUsers.isNotEmpty()) {
            item(key = "header_matched_users") {
              Text(
                text = "USERS (${matchedUsers.size})",
                color = Color(0xFF69F0AE),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              )
            }
            items(matchedUsers, key = { "user_${it.userId}" }) { profile ->
              val userPid = profile.displayUserId.ifBlank { profile.userId }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xFF170033))
                  .border(1.2.dp, Brush.horizontalGradient(listOf(NeonCyan, Color(0xFFBD00FF))), RoundedCornerShape(14.dp))
                  .clickable {
                    if (onUserSelected != null) {
                      onUserSelected.invoke(profile)
                      onDismiss()
                    } else {
                      selectedProfileUserId = profile.userId
                    }
                  }
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(Brush.sweepGradient(listOf(NeonCyan, NeonPinkBright, NeonCyan)))
                      .padding(2.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF26003E)),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = profile.username.take(1).ifBlank { "U" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = profile.username.ifBlank { "User" },
                      color = Color.White,
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "PID: $userPid  •  ${profile.levelBadge}",
                      color = NeonCyan,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                    Text(
                      text = "${profile.countryFlag} ${profile.country.ifBlank { "Global" }}".trim(),
                      color = Color(0xFFB39DDB),
                      fontSize = 10.sp
                    )
                  }
                }

                IconButton(
                  onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("User PID", userPid)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "PID $userPid copied", Toast.LENGTH_SHORT).show()
                  }
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy PID",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          } else if (searchAttempted && !isSearchingUsers) {
            item(key = "no_users_found") {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0x22FF1744))
                  .border(1.dp, Color(0x66FF1744), RoundedCornerShape(12.dp))
                  .padding(10.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "No matching user found for \"${searchQuery.trim()}\"",
                  color = Color(0xFFFF8A80),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }

          if (partyResults.isNotEmpty()) {
            item(key = "header_party_rooms") {
              Text(
                text = "PARTY ROOMS (${partyResults.size})",
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 4.dp)
              )
            }
            items(partyResults, key = { "party_${it.id}" }) { partyRoom ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF130536))
                  .border(1.dp, Color(0x5500E5FF), RoundedCornerShape(12.dp))
                  .clickable {
                    onPartyRoomSelected?.invoke(partyRoom)
                    onDismiss()
                  }
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = partyRoom.title.ifBlank { "Chat Party Room" },
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "Host: ${partyRoom.creatorUserName.ifBlank { "Host" }} • PID: ${partyRoom.creatorUserId}",
                    color = NeonCyan,
                    fontSize = 11.sp
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF00B0FF), Color(0xFF7C4DFF))))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                  Text(
                    text = "Join",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          if (searchResults.isNotEmpty() || availableStreams.isNotEmpty()) {
            item(key = "header_live_rooms") {
              Text(
                text = "LIVE ROOMS (${searchResults.size})",
                color = Color(0xFFB388FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 4.dp)
              )
            }
            items(searchResults, key = { it.id }) { stream ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF1A0033))
                  .border(1.dp, Color(0x33FF007F), RoundedCornerShape(12.dp))
                  .clickable {
                    onStreamSelected(stream)
                    onDismiss()
                  }
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(
                        Brush.sweepGradient(listOf(NeonCyan, NeonPink, NeonCyan))
                      )
                      .padding(2.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF26003E)),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = stream.streamerName.take(1),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }

                  Spacer(modifier = Modifier.width(10.dp))

                  Column {
                    Text(
                      text = stream.streamerName,
                      color = Color.White,
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "Host ID: ${stream.rawRoom?.hostUserId ?: stream.id}  •  ${stream.heartCount} Likes",
                      color = NeonCyan,
                      fontSize = 11.sp
                    )
                  }
                }

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFF9D00FF)))
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                  Text(
                    text = "Watch",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }
    }
  }

  selectedProfileUserId?.let { targetUid ->
    com.example.ui.screens.UserProfileDetailScreen(
      targetUserId = targetUid,
      allowEdit = false,
      onBack = { selectedProfileUserId = null }
    )
  }
}

/**
 * Superstar Ranking / Rewards Medal Dialog
 * Opens when tapping the Medal/Trophy icon beside the search bar.
 */
@Composable
fun SuperstarRankingDialog(
  onDismiss: () -> Unit
) {
  var selectedTab by remember { mutableStateOf("Daily") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .fillMaxHeight(0.86f)
          .clip(RoundedCornerShape(22.dp))
          .border(
            width = 1.8.dp,
            brush = Brush.verticalGradient(listOf(NeonGold, Color(0xFFFF007F), Color(0xFF7000FF))),
            shape = RoundedCornerShape(22.dp)
          ),
        color = Color(0xFF0F0022)
      ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = NeonGold,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "SUPERSTAR RANKINGS",
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
              )
              Text(
                text = "Leaderboard & Honor Rewards",
                color = NeonGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Time Period Tabs: Daily, Weekly, Monthly
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1E0038))
            .padding(4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          listOf("Daily", "Weekly", "Monthly").forEach { tab ->
            val isSelected = selectedTab == tab
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (isSelected) {
                    Brush.horizontalGradient(
                      listOf(Color(0xFFFF9100), Color(0xFFFF007F))
                    )
                  } else {
                    Brush.horizontalGradient(
                      listOf(Color.Transparent, Color.Transparent)
                    )
                  }
                )
                .clickable { selectedTab = tab }
                .padding(vertical = 7.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = tab,
                color = if (isSelected) Color.White else Color(0xFFB388FF),
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Owner-configured Medal / Top Gifter / GPG Ranking Banner
        val context = LocalContext.current
        val medalBanner = remember {
          com.example.ui.storage.DynamicBannerStorage
            .getBannersForSlot(context, com.example.ui.storage.BannerSlot.MEDAL_RANKING)
            .firstOrNull()
        }
        if (medalBanner != null && medalBanner.imageUri.isNotBlank()) {
          coil.compose.AsyncImage(
            model = medalBanner.imageUri,
            contentDescription = medalBanner.title,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(86.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.dp, NeonGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
          )
          Spacer(modifier = Modifier.height(10.dp))
        }

        // Real Active Broadcasters Ranking
        val activeRooms = remember {
          com.example.ui.storage.LiveRoomStorage.getActiveRooms(context)
            .sortedByDescending { it.heartScore }
        }

        if (activeRooms.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = NeonGold,
                modifier = Modifier.size(44.dp)
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "No Active Rankings Yet",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Start a live broadcast to appear on the leaderboard.",
                color = Color(0xFFB39DDB),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            items(activeRooms.mapIndexed { idx, r -> Triple(idx + 1, r.hostName, "${r.heartScore} Beans") }) { (rank, name, beans) ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFF190030))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "#$rank",
                    color = Color(0xFFE040FB),
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    modifier = Modifier.width(28.dp)
                  )

                  Spacer(modifier = Modifier.width(6.dp))

                  Column {
                    Text(
                      text = name,
                      color = Color.White,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = beans,
                      color = NeonGold,
                      fontSize = 10.5.sp
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
    }
  }
}
