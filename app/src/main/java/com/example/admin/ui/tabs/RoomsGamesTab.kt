package com.example.admin.ui.tabs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.AdminPermission
import com.example.admin.model.GameConfig
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.ui.adminSwitchColors
import com.example.admin.viewmodel.AdminViewModel
import kotlin.math.roundToInt

private data class GameScreenSizePreset(val label: String, val fraction: Float)

private val GAME_SCREEN_SIZE_PRESETS = listOf(
    GameScreenSizePreset("52% Half", 0.52f),
    GameScreenSizePreset("65% Med", 0.65f),
    GameScreenSizePreset("78% Tall", 0.78f),
    GameScreenSizePreset("88% Large", 0.88f),
    GameScreenSizePreset("95% Full+", 0.95f)
)

@Composable
fun GamesManagementTab(viewModel: AdminViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val games by viewModel.gameConfigs.collectAsStateWithLifecycle()
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val dailyStats by com.example.ui.storage.DynamicGameStorage.statsFlow.collectAsStateWithLifecycle()
    val canManageGames = remember(authSession) { viewModel.hasPermission(AdminPermission.MANAGE_GAMES) }

    LaunchedEffect(Unit) {
        com.example.ui.storage.DynamicGameStorage.getGames(context)
        com.example.ui.storage.DynamicGameStorage.getDailyStats(context)
    }

    var editingGame by remember { mutableStateOf<GameConfig?>(null) }
    var creatingNewGameId by remember { mutableStateOf<String?>(null) }
    var pickedGameIconUrl by remember { mutableStateOf<String?>(null) }

    val gameIconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedGameIconUrl = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("games_management_tab"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Daily Game Stats Card (Asia/Dhaka Today)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, AdminColors.Purple.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("owner_daily_game_stats_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.BarChart,
                            contentDescription = null,
                            tint = AdminColors.Purple,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Today's Game Stats (BD)",
                            color = AdminColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AdminColors.Cyan.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = dailyStats.dateKey.ifBlank { com.example.ui.storage.DynamicGameStorage.todayDhakaDateKey() },
                            color = AdminColors.Cyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameStatChip(
                        label = "Players Today",
                        value = dailyStats.uniquePlayersCount.toString(),
                        accent = AdminColors.Purple,
                        modifier = Modifier.weight(1f).testTag("game_stat_players_today")
                    )
                    GameStatChip(
                        label = "Played (💎)",
                        value = com.example.ui.storage.VipSystem.formatCoins(dailyStats.totalWageredDiamonds),
                        accent = AdminColors.Cyan,
                        modifier = Modifier.weight(1f).testTag("game_stat_wagered_today")
                    )
                    GameStatChip(
                        label = "House Net (💎)",
                        value = com.example.ui.storage.VipSystem.formatCoins(dailyStats.houseNetDiamonds),
                        accent = if (dailyStats.houseNetDiamonds >= 0L) Color(0xFF059669) else AdminColors.CoralRed,
                        modifier = Modifier.weight(1f).testTag("game_stat_house_net_today")
                    )
                }

                Text(
                    text = "Rounds: ${dailyStats.totalRounds} • Total Payouts: 💎 ${com.example.ui.storage.VipSystem.formatCoins(dailyStats.totalWonDiamonds)}",
                    color = AdminColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        if (canManageGames) {
            Button(
                onClick = {
                    pickedGameIconUrl = null
                    creatingNewGameId = "game_custom_${System.currentTimeMillis()}"
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_custom_game_btn")
            ) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Add Game by URL", color = Color.Black, fontWeight = FontWeight.Black)
            }
        }

        val urlGames = remember(games) {
            games.filter { com.example.ui.storage.DynamicGameStorage.hasValidGameUrl(it.gameUrl) }
        }

        if (urlGames.isEmpty()) {
            EmptyRoomsBox("No games configured yet. Tap '+ Add Game by URL' above to paste your real game link (https://...).")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(urlGames, key = { it.gameId }) { game ->
                    val heightPct = (game.screenHeightFraction * 100f).roundToInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_game_card_${game.gameId}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (game.iconUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = game.iconUrl,
                                        contentDescription = game.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AdminColors.Purple.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SportsEsports,
                                            contentDescription = game.title,
                                            tint = AdminColors.Purple,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = game.title,
                                            color = AdminColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AdminColors.Cyan.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "WEB",
                                                color = AdminColors.Cyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Win: ${game.houseRtpPercent.roundToInt()}% • Size: $heightPct% • Bet: ${game.minBet}..${game.maxBet} 💎",
                                        color = AdminColors.Cyan,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = game.gameUrl,
                                        color = AdminColors.TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (canManageGames) {
                                    Switch(
                                        checked = game.isEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.saveGameConfig(game.copy(isEnabled = enabled))
                                        },
                                        colors = adminSwitchColors(),
                                        modifier = Modifier.testTag("toggle_game_${game.gameId}")
                                    )
                                }
                            }

                            if (canManageGames) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            pickedGameIconUrl = null
                                            editingGame = game
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).testTag("edit_game_btn_${game.gameId}")
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, tint = AdminColors.Purple, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit Win %, Size & URL", color = AdminColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteGameConfig(game.gameId) },
                                        modifier = Modifier.testTag("delete_game_btn_${game.gameId}")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Game", tint = AdminColors.CoralRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    creatingNewGameId?.let { newGameId ->
        val templateGame = remember(newGameId) {
            GameConfig(
                gameId = newGameId,
                title = "",
                isEnabled = true,
                houseRtpPercent = 65.0,
                minBet = 50L,
                maxBet = 100_000L,
                iconUrl = "",
                gameUrl = "",
                screenHeightFraction = 0.78f,
                isCustom = true
            )
        }
        GameConfigEditorDialog(
            initialGame = templateGame,
            isNew = true,
            pickedIconOverride = pickedGameIconUrl,
            onPickIcon = {
                gameIconPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = {
                pickedGameIconUrl = null
                creatingNewGameId = null
            },
            onSave = { updated ->
                viewModel.saveGameConfig(updated)
                pickedGameIconUrl = null
                creatingNewGameId = null
            }
        )
    }

    editingGame?.let { game ->
        GameConfigEditorDialog(
            initialGame = game,
            isNew = false,
            pickedIconOverride = pickedGameIconUrl,
            onPickIcon = {
                gameIconPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = {
                pickedGameIconUrl = null
                editingGame = null
            },
            onSave = { updated ->
                viewModel.saveGameConfig(updated)
                pickedGameIconUrl = null
                editingGame = null
            }
        )
    }
}

@Composable
private fun GameStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = AdminColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomsGamesTab(
    viewModel: AdminViewModel,
    initialSubTab: Int = 0
) {
    val rooms by viewModel.voiceRooms.collectAsStateWithLifecycle()
    val games by viewModel.gameConfigs.collectAsStateWithLifecycle()
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()

    val canManageLive = remember(authSession) { viewModel.hasPermission(AdminPermission.MANAGE_LIVE_ROOMS) }
    val canManageParty = remember(authSession) { viewModel.hasPermission(AdminPermission.MANAGE_PARTY_ROOMS) }
    val canManageOfficial = remember(authSession) { viewModel.hasPermission(AdminPermission.MANAGE_OFFICIAL_ROOMS) }
    val canManageCsOfficial = remember(authSession) { viewModel.hasPermission(AdminPermission.MANAGE_CS_OFFICIAL_ROOMS) }

    var subTab by remember { mutableIntStateOf(initialSubTab) } // 0=Live & Party, 1=Official Rooms, 2=CS Official Rooms, 3=Games
    LaunchedEffect(initialSubTab) { subTab = initialSubTab }
    var createRoomKindIsCs by remember { mutableStateOf<Boolean?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("rooms_games_tab")) {
        ScrollableTabRow(
            selectedTabIndex = subTab,
            containerColor = Color.White,
            contentColor = AdminColors.Purple,
            edgePadding = 4.dp
        ) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Live & Party (${rooms.count { it.roomKind == "LIVE_VIDEO" || it.roomKind == "PARTY" }})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Official Rooms") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("CS Official Rooms") })
            Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Game (${games.count { com.example.ui.storage.DynamicGameStorage.hasValidGameUrl(it.gameUrl) }})") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (subTab) {
            0 -> {
                val filtered = rooms.filter { it.roomKind == "LIVE_VIDEO" || it.roomKind == "PARTY" }
                if (filtered.isEmpty()) {
                    EmptyRoomsBox("No active Live Video or Party Audio sessions currently running.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.roomId }) { room ->
                            RoomManagementCard(
                                room = room,
                                canToggleLock = canManageLive || canManageParty,
                                canEditSeats = canManageParty,
                                canTerminate = canManageLive,
                                onToggleLock = { viewModel.toggleRoomLock(room.roomId) },
                                onSetSeats = { seats -> viewModel.updateRoomSeats(room.roomId, seats) },
                                onMuteSeat1 = { viewModel.toggleSeatMute(room.roomId, 1) },
                                onTerminate = { viewModel.terminateRoom(room.roomId) }
                            )
                        }
                    }
                }
            }

            1 -> {
                val officialRooms = rooms.filter { it.roomKind == "OFFICIAL_ROOM" }
                if (canManageOfficial) {
                    Button(
                        onClick = { createRoomKindIsCs = false },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple),
                        modifier = Modifier.fillMaxWidth().testTag("create_official_room_btn")
                    ) {
                        Text("+ Create Official Room", color = Color.White, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (officialRooms.isEmpty()) {
                    EmptyRoomsBox("No Official Rooms configured yet.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(officialRooms, key = { it.roomId }) { room ->
                            RoomManagementCard(
                                room = room,
                                canToggleLock = canManageOfficial,
                                canEditSeats = canManageOfficial,
                                canTerminate = canManageOfficial,
                                onToggleLock = { viewModel.toggleRoomLock(room.roomId) },
                                onSetSeats = { seats -> viewModel.updateRoomSeats(room.roomId, seats) },
                                onMuteSeat1 = { viewModel.toggleSeatMute(room.roomId, 1) },
                                onTerminate = { viewModel.terminateRoom(room.roomId) }
                            )
                        }
                    }
                }
            }

            2 -> {
                val csRooms = rooms.filter { it.roomKind == "CS_OFFICIAL_ROOM" }
                if (canManageCsOfficial) {
                    Button(
                        onClick = { createRoomKindIsCs = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink),
                        modifier = Modifier.fillMaxWidth().testTag("create_cs_official_room_btn")
                    ) {
                        Text("+ Create CS Official Support Room", color = Color.White, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (csRooms.isEmpty()) {
                    EmptyRoomsBox("No CS Official Rooms active (strictly separate from standard Official Rooms).")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(csRooms, key = { it.roomId }) { room ->
                            RoomManagementCard(
                                room = room,
                                canToggleLock = canManageCsOfficial,
                                canEditSeats = canManageCsOfficial,
                                canTerminate = canManageCsOfficial,
                                onToggleLock = { viewModel.toggleRoomLock(room.roomId) },
                                onSetSeats = { seats -> viewModel.updateRoomSeats(room.roomId, seats) },
                                onMuteSeat1 = { viewModel.toggleSeatMute(room.roomId, 1) },
                                onTerminate = { viewModel.terminateRoom(room.roomId) }
                            )
                        }
                    }
                }
            }

            3 -> {
                GamesManagementTab(viewModel = viewModel)
            }
        }
    }

    createRoomKindIsCs?.let { isCs ->
        var title by remember { mutableStateOf("") }
        var hostUid by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Bangladesh") }
        AlertDialog(
            onDismissRequest = { createRoomKindIsCs = null },
            containerColor = Color.White,
            title = { Text(if (isCs) "Create CS Official Room" else "Create Official Room", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Room Title") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = hostUid, onValueChange = { hostUid = it }, label = { Text("Host User ID / UID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, colors = adminOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && hostUid.isNotBlank()) {
                            viewModel.createOfficialOrCsRoom(title.trim(), hostUid.trim(), country.trim(), isCs)
                            createRoomKindIsCs = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright)
                ) { Text("Create Room", color = Color.Black, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { createRoomKindIsCs = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameConfigEditorDialog(
    initialGame: GameConfig,
    isNew: Boolean,
    pickedIconOverride: String?,
    onPickIcon: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (GameConfig) -> Unit
) {
    var title by remember(initialGame.gameId) { mutableStateOf(initialGame.title) }
    var gameUrl by remember(initialGame.gameId) { mutableStateOf(initialGame.gameUrl) }
    var urlError by remember(initialGame.gameId) { mutableStateOf<String?>(null) }
    var iconUrl by remember(initialGame.gameId) { mutableStateOf(initialGame.iconUrl) }
    LaunchedEffect(pickedIconOverride) {
        if (!pickedIconOverride.isNullOrBlank()) {
            iconUrl = pickedIconOverride
        }
    }
    var enabled by remember(initialGame.gameId) { mutableStateOf(initialGame.isEnabled) }
    var winPercent by remember(initialGame.gameId) { mutableFloatStateOf(initialGame.houseRtpPercent.toFloat().coerceIn(10f, 99f)) }
    var screenHeightFraction by remember(initialGame.gameId) { mutableFloatStateOf(initialGame.screenHeightFraction.coerceIn(0.45f, 0.95f)) }
    var minBet by remember(initialGame.gameId) { mutableStateOf(initialGame.minBet.toString()) }
    var maxBet by remember(initialGame.gameId) { mutableStateOf(initialGame.maxBet.toString()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("game_config_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isNew) "Add Game by URL" else "Configure ${initialGame.title}",
                    color = AdminColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Game Enabled", color = AdminColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it }, colors = adminSwitchColors())
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Game Title (Admin list only)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("game_title_input")
                    )

                    OutlinedTextField(
                        value = gameUrl,
                        onValueChange = {
                            gameUrl = it
                            urlError = null
                        },
                        label = { Text("Game Web Link / URL (https://...)") },
                        placeholder = { Text("https://your-game-server.com/game", fontSize = 11.sp) },
                        isError = urlError != null,
                        supportingText = urlError?.let { err -> { Text(err, color = AdminColors.CoralRed, fontSize = 11.sp) } },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("game_url_input")
                    )

                    OutlinedButton(
                        onClick = onPickIcon,
                        modifier = Modifier.fillMaxWidth().testTag("game_pick_icon_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (iconUrl.isBlank()) "Pick Game Icon from Gallery" else "Change Game Icon Photo",
                            color = AdminColors.Purple
                        )
                    }

                    if (iconUrl.isNotBlank()) {
                        AsyncImage(
                            model = iconUrl,
                            contentDescription = "Game Icon Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .align(Alignment.CenterHorizontally)
                        )
                    }

                    OutlinedTextField(
                        value = iconUrl,
                        onValueChange = { iconUrl = it },
                        label = { Text("Icon URL / URI (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("game_icon_url_input")
                    )

                    // Win Percentage Control
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Win Percentage", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${winPercent.roundToInt()}%", color = AdminColors.Purple, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        Slider(
                            value = winPercent,
                            onValueChange = { winPercent = it },
                            valueRange = 10f..99f,
                            colors = SliderDefaults.colors(
                                thumbColor = AdminColors.Purple,
                                activeTrackColor = AdminColors.Purple
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("game_win_percent_slider")
                        )
                    }

                    // Game UI Screen Size Control (45%..90%)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val currentPct = (screenHeightFraction * 100f).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Game UI Size", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("$currentPct% height", color = AdminColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GAME_SCREEN_SIZE_PRESETS.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val isSelected = kotlin.math.abs(screenHeightFraction - preset.fraction) < 0.025f
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { screenHeightFraction = preset.fraction },
                                            colors = adminFilterChipColors(),
                                            label = { Text(preset.label, fontSize = 10.5.sp) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("game_size_preset_${(preset.fraction * 100).roundToInt()}")
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = screenHeightFraction,
                            onValueChange = { screenHeightFraction = it },
                            valueRange = 0.45f..0.95f,
                            colors = SliderDefaults.colors(
                                thumbColor = AdminColors.Cyan,
                                activeTrackColor = AdminColors.Cyan
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("game_screen_size_slider")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minBet,
                            onValueChange = { minBet = it.filter { c -> c.isDigit() } },
                            label = { Text("Min Bet 💎") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("game_min_bet_input")
                        )
                        OutlinedTextField(
                            value = maxBet,
                            onValueChange = { maxBet = it.filter { c -> c.isDigit() } },
                            label = { Text("Max Bet 💎") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("game_max_bet_input")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!com.example.ui.storage.DynamicGameStorage.hasValidGameUrl(gameUrl)) {
                                urlError = "Enter a valid https:// or http:// game URL"
                                return@Button
                            }
                            val safeMin = minBet.toLongOrNull()?.coerceAtLeast(1L) ?: initialGame.minBet
                            val safeMax = (maxBet.toLongOrNull() ?: initialGame.maxBet).coerceAtLeast(safeMin)
                            onSave(
                                initialGame.copy(
                                    title = title.trim().ifBlank { initialGame.title.ifBlank { "Custom Game" } },
                                    isEnabled = enabled,
                                    houseRtpPercent = winPercent.roundToInt().toDouble().coerceIn(10.0, 99.0),
                                    minBet = safeMin,
                                    maxBet = safeMax,
                                    iconUrl = iconUrl.trim(),
                                    gameUrl = gameUrl.trim(),
                                    screenHeightFraction = screenHeightFraction.coerceIn(0.45f, 0.95f),
                                    isCustom = true
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                        modifier = Modifier.testTag("game_config_save_btn")
                    ) {
                        Text("Save", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRoomsBox(msg: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(msg, color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun RoomManagementCard(
    room: com.example.admin.model.VoiceRoomData,
    canToggleLock: Boolean,
    canEditSeats: Boolean,
    canTerminate: Boolean,
    onToggleLock: () -> Unit,
    onSetSeats: (Int) -> Unit,
    onMuteSeat1: () -> Unit,
    onTerminate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${room.roomTitle} (${room.roomId})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("${room.roomKind} • Host: ${room.hostName.ifBlank { room.hostUid }} • ${room.country}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                    Text("Seats: ${room.seatGridCount} • Viewers: ${room.viewerCount} • ${if (room.isLocked) "LOCKED" else "OPEN"}", color = AdminColors.Cyan, fontSize = 11.sp)
                }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (canToggleLock) {
                    OutlinedButton(onClick = onToggleLock, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(if (room.isLocked) "Unlock" else "Lock", color = AdminColors.TextPrimary, fontSize = 10.sp)
                    }
                }
                if (canEditSeats) {
                    val nextSeats = when (room.seatGridCount) {
                        8 -> 12
                        12 -> 16
                        16 -> 32
                        else -> 8
                    }
                    OutlinedButton(onClick = { onSetSeats(nextSeats) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Seats (8/12/16/32)", color = AdminColors.TextPrimary, fontSize = 10.sp)
                    }
                    OutlinedButton(onClick = onMuteSeat1, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Mute #1", color = AdminColors.TextPrimary, fontSize = 10.sp)
                    }
                }
                if (canTerminate) {
                    OutlinedButton(onClick = onTerminate, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Close", color = AdminColors.CoralRed, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
