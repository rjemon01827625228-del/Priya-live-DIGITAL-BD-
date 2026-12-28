package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.admin.model.GameConfig
import com.example.ui.storage.DynamicGameStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import java.net.URLEncoder

internal class PriyaGameJsBridge(
    private val context: Context,
    private val game: GameConfig,
    private val onBalanceUpdated: (Long) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun activeUid(): String = UserProfileStorage.getActiveUserId(context)

    @JavascriptInterface
    fun getUserId(): String = activeUid()

    @JavascriptInterface
    fun getBalance(): Long = UserProfileStorage.getDiamondBalance(context, activeUid())

    @JavascriptInterface
    fun getDiamonds(): Long = getBalance()

    @JavascriptInterface
    fun getCoins(): Long = UserProfileStorage.getCoinBalance(context, activeUid())

    @JavascriptInterface
    fun getWinRate(): Double = game.houseRtpPercent

    @JavascriptInterface
    fun getMinBet(): Long = game.minBet

    @JavascriptInterface
    fun getMaxBet(): Long = game.maxBet

    @JavascriptInterface
    fun placeBet(amount: Long): Long {
        if (amount <= 0L) return -1L
        val uid = activeUid()
        val ok = UserProfileStorage.deductDiamonds(context, amount, uid)
        if (!ok) return -1L
        DynamicGameStorage.recordGameBet(context, uid, game.gameId, amount)
        val updated = UserProfileStorage.getDiamondBalance(context, uid)
        mainHandler.post { onBalanceUpdated(updated) }
        return updated
    }

    @JavascriptInterface
    fun creditWin(amount: Long): Long {
        if (amount <= 0L) return getBalance()
        val uid = activeUid()
        val updated = UserProfileStorage.addDiamonds(context, amount, uid)
        DynamicGameStorage.recordGameWin(context, uid, game.gameId, amount)
        mainHandler.post { onBalanceUpdated(updated) }
        return updated
    }

    @JavascriptInterface
    fun recordRound(betAmount: Long, winAmount: Long): Long {
        val uid = activeUid()
        if (betAmount > 0L) {
            val deducted = UserProfileStorage.deductDiamonds(context, betAmount, uid)
            if (!deducted) return -1L
        }
        if (winAmount > 0L) {
            UserProfileStorage.addDiamonds(context, winAmount, uid)
        }
        DynamicGameStorage.recordGameRound(context, uid, game.gameId, betAmount, winAmount)
        val updated = UserProfileStorage.getDiamondBalance(context, uid)
        mainHandler.post { onBalanceUpdated(updated) }
        return updated
    }

    @JavascriptInterface
    fun setBalance(newBalance: Long): Long {
        val uid = activeUid()
        val previous = UserProfileStorage.getDiamondBalance(context, uid)
        val clean = newBalance.coerceAtLeast(0L)
        UserProfileStorage.setDiamondBalance(context, clean, uid)
        val delta = clean - previous
        if (delta < 0L) {
            DynamicGameStorage.recordGameBet(context, uid, game.gameId, -delta)
        } else if (delta > 0L) {
            DynamicGameStorage.recordGameWin(context, uid, game.gameId, delta)
        }
        mainHandler.post { onBalanceUpdated(clean) }
        return clean
    }
}

@Composable
internal fun PartyGameDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val games by DynamicGameStorage.gamesFlow.collectAsState()
    val profileSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
    val activeUserId = remember(profileSignal) { UserProfileStorage.getActiveUserId(context) }

    var liveBalance by remember(activeUserId, profileSignal) {
        mutableLongStateOf(UserProfileStorage.getDiamondBalance(context, activeUserId))
    }
    var selectedGame by remember { mutableStateOf<GameConfig?>(null) }

    LaunchedEffect(Unit) {
        DynamicGameStorage.getGames(context)
        DynamicGameStorage.getDailyStats(context)
        liveBalance = UserProfileStorage.getDiamondBalance(context, UserProfileStorage.getActiveUserId(context))
    }

    // Only real Owner-configured URL games (never fake/hardcoded games)
    val enabledGames = remember(games) {
        games.filter { it.isEnabled && DynamicGameStorage.hasValidGameUrl(it.gameUrl) }
    }

    Dialog(
        onDismissRequest = {
            if (selectedGame != null) {
                selectedGame = null
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = true
        )
    ) {
        BottomSheetModalDialogContainer(
            onDismiss = {
                if (selectedGame != null) {
                    selectedGame = null
                } else {
                    onDismiss()
                }
            }
        ) {
            val activeGame = selectedGame
            if (activeGame == null) {
                // 3-Column Icon-Only Games Selector Sheet
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.50f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1E1A2E), Color(0xFF12101B))
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .pointerInput(Unit) { detectTapGestures { } }
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("party_games_bottom_sheet")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.28f))
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🎮 Games",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x2800E5FF))
                                        .border(0.8.dp, Color(0x6600E5FF), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                        .testTag("games_panel_balance")
                                ) {
                                    Text(
                                        text = "💎 ${VipSystem.formatCoins(liveBalance)}",
                                        color = Color(0xFFFFE082),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("close_games_panel_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Games",
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (enabledGames.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("party_games_empty_state"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        tint = Color(0xFF00E5FF).copy(alpha = 0.7f),
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "No games added yet",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Owner can add your game web link in Owner Panel → Game.",
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        } else {
                            // Strictly 3 games per row, Icon-ONLY (Zero title/name underneath)
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("party_games_grid")
                            ) {
                                items(enabledGames, key = { it.gameId }) { game ->
                                    GameIconOnlyTile(
                                        game = game,
                                        onClick = { selectedGame = game }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                BackHandler { selectedGame = null }

                // Taller gameplay sheet (0.78f default, configurable 0.45f..0.95f in Owner Panel)
                val sheetHeightFraction = activeGame.screenHeightFraction.coerceIn(0.45f, 0.95f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(sheetHeightFraction)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1B1332), Color(0xFF0E0B18))
                            )
                        )
                        .border(
                            1.2.dp,
                            Brush.linearGradient(listOf(Color(0x8800E5FF), Color(0x88EC4899))),
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .pointerInput(Unit) { detectTapGestures { } }
                        .navigationBarsPadding()
                        .testTag("active_game_player_sheet")
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Bar with Back, Real Synced Diamond Balance & Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x44000000))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("active_game_top_bar"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { selectedGame = null },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .testTag("active_game_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Games",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x33FFD700))
                                    .border(1.dp, Color(0x88FFD700), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("active_game_balance_pill")
                            ) {
                                Text(
                                    text = "💎 ${VipSystem.formatCoins(liveBalance)}",
                                    color = Color(0xFFFFEB3B),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .testTag("active_game_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Game",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        ExternalGameWebView(
                            game = activeGame,
                            gameUrl = activeGame.gameUrl.trim(),
                            liveBalance = liveBalance,
                            onBalanceSynced = { liveBalance = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameIconOnlyTile(
    game: GameConfig,
    onClick: () -> Unit
) {
    val accentColors = listOf(Color(0xFF38BDF8), Color(0xFFA855F7))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = accentColors.first())
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        accentColors.first().copy(alpha = 0.24f),
                        accentColors.last().copy(alpha = 0.16f),
                        Color(0xFF1D1830)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(accentColors.first().copy(alpha = 0.85f), accentColors.last().copy(alpha = 0.65f))
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("game_icon_card_${game.gameId}")
    ) {
        if (game.iconUrl.isNotBlank()) {
            AsyncImage(
                model = game.iconUrl,
                contentDescription = game.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .clip(RoundedCornerShape(16.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Filled.SportsEsports,
                contentDescription = game.title,
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ExternalGameWebView(
    game: GameConfig,
    gameUrl: String,
    liveBalance: Long,
    onBalanceSynced: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isLoading by remember(gameUrl) { mutableStateOf(true) }
    var webErrorMessage by remember(gameUrl) { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val enrichedUrl = remember(gameUrl, game.gameId) {
        val uid = UserProfileStorage.getActiveUserId(context)
        val bal = UserProfileStorage.getDiamondBalance(context, uid)
        val sep = if (gameUrl.contains("?")) "&" else "?"
        val encodedUid = runCatching { URLEncoder.encode(uid, "UTF-8") }.getOrDefault(uid)
        "${gameUrl}${sep}uid=$encodedUid&balance=$bal&diamonds=$bal&winRate=${game.houseRtpPercent.toInt()}&minBet=${game.minBet}&maxBet=${game.maxBet}"
    }

    LaunchedEffect(liveBalance, webViewRef) {
        val view = webViewRef ?: return@LaunchedEffect
        val syncScript = """
            (function(){
              window.priyaBalance = $liveBalance;
              window.dispatchEvent(new CustomEvent('priyaBalanceUpdate', { detail: { balance: $liveBalance } }));
              window.postMessage({ type: 'PRIYA_BALANCE_UPDATE', balance: $liveBalance }, '*');
            })();
        """.trimIndent()
        runCatching { view.evaluateJavascript(syncScript, null) }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            } catch (_: Throwable) {}
            webViewRef = null
        }
    }

    Box(modifier = modifier.testTag("active_game_webview_container")) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("active_game_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#0E0B18"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                    }

                    addJavascriptInterface(
                        PriyaGameJsBridge(ctx, game, onBalanceSynced),
                        "PriyaGameBridge"
                    )

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !DynamicGameStorage.hasValidGameUrl(url)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                webErrorMessage = error?.description?.toString()?.ifBlank { null }
                                    ?: "Unable to load game page. Check connection."
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?
                        ) {
                            super.onReceivedHttpError(view, request, errorResponse)
                            val code = errorResponse?.statusCode ?: 0
                            if (request?.isForMainFrame == true && code >= 400) {
                                isLoading = false
                                webErrorMessage = "Game server returned HTTP $code"
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isLoading = false
                            val currentBal = UserProfileStorage.getDiamondBalance(ctx)
                            val script = """
                                (function(){
                                  window.priyaBalance = $currentBal;
                                  window.priyaWinRate = ${game.houseRtpPercent};
                                  window.priyaMinBet = ${game.minBet};
                                  window.priyaMaxBet = ${game.maxBet};
                                  if (!window.__priyaBridgeWired && window.PriyaGameBridge) {
                                    window.__priyaBridgeWired = true;
                                    window.addEventListener('message', function(ev) {
                                      try {
                                        var d = typeof ev.data === 'string' ? JSON.parse(ev.data) : ev.data;
                                        if (!d || !d.type) return;
                                        var next = null;
                                        if (d.type === 'PLACE_BET' && d.amount > 0) {
                                          next = window.PriyaGameBridge.placeBet(Math.floor(Number(d.amount)));
                                        } else if (d.type === 'CREDIT_WIN' && d.amount > 0) {
                                          next = window.PriyaGameBridge.creditWin(Math.floor(Number(d.amount)));
                                        } else if (d.type === 'SET_BALANCE' && typeof d.balance !== 'undefined') {
                                          next = window.PriyaGameBridge.setBalance(Math.floor(Number(d.balance)));
                                        } else if (d.type === 'GAME_ROUND') {
                                          next = window.PriyaGameBridge.recordRound(Math.floor(Number(d.bet || 0)), Math.floor(Number(d.win || 0)));
                                        } else if (d.type === 'GET_BALANCE') {
                                          next = window.PriyaGameBridge.getBalance();
                                        }
                                        if (next !== null && next >= 0) {
                                          window.priyaBalance = next;
                                          window.postMessage({ type: 'PRIYA_BALANCE_UPDATE', balance: next }, '*');
                                        }
                                      } catch (e) {}
                                    });
                                  }
                                  window.dispatchEvent(new CustomEvent('priyaReady', {
                                    detail: { balance: $currentBal, winRate: ${game.houseRtpPercent}, minBet: ${game.minBet}, maxBet: ${game.maxBet} }
                                  }));
                                })();
                            """.trimIndent()
                            view?.evaluateJavascript(script, null)
                        }
                    }
                    loadUrl(enrichedUrl)
                    webViewRef = this
                }
            }
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA0E0B18)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF00E5FF))
            }
        }

        webErrorMessage?.let { errText ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE0E0B18))
                    .padding(24.dp)
                    .testTag("active_game_error_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errText,
                        color = Color(0xFFFF8A80),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            webErrorMessage = null
                            isLoading = true
                            webViewRef?.loadUrl(enrichedUrl)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF), contentColor = Color.Black),
                        modifier = Modifier.testTag("active_game_retry_btn")
                    ) {
                        Text("Retry Game", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
