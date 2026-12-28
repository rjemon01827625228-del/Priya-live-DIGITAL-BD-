package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import org.json.JSONArray
import org.json.JSONObject

private const val BAG_ASSET_URL = "file:///android_asset/bag/index.html"
private const val BAG_BG_HEX = "#0D0D16"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MyBagScreen(
  onBack: () -> Unit,
  onOpenStore: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val currentOnBack = rememberUpdatedState(onBack)
  val currentOnOpenStore = rememberUpdatedState(onOpenStore)
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var isPageReady by remember { mutableStateOf(false) }

  BackHandler {
    currentOnBack.value()
  }

  LaunchedEffect(profileSyncSignal, isPageReady, activeUserId) {
    val wv = webViewRef ?: return@LaunchedEffect
    if (isPageReady) {
      injectBagInventoryItems(wv, context, activeUserId)
    }
  }

  DisposableEffect(lifecycleOwner, activeUserId) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val wv = webViewRef
        if (wv != null && isPageReady) {
          injectBagInventoryItems(wv, context, activeUserId)
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(android.graphics.Color.parseColor(BAG_BG_HEX)))
      .testTag("my_bag_screen")
  ) {
    AndroidView(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      factory = { viewContext ->
        WebView(viewContext).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
          )
          setBackgroundColor(android.graphics.Color.parseColor(BAG_BG_HEX))
          isVerticalScrollBarEnabled = false
          isHorizontalScrollBarEnabled = false
          overScrollMode = View.OVER_SCROLL_NEVER

          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            useWideViewPort = true
            loadWithOverviewMode = true
          }

          val bridge = PriyaBagBridge(
            context = viewContext.applicationContext,
            activeUserId = activeUserId,
            onNavigateBack = { currentOnBack.value() },
            onNavigateToStore = { category -> currentOnOpenStore.value(category) },
            onInventoryChanged = {
              webViewRef?.let { wv ->
                injectBagInventoryItems(wv, viewContext.applicationContext, activeUserId)
              }
            }
          )
          addJavascriptInterface(bridge, "PriyaBagBridge")

          webChromeClient = WebChromeClient()
          webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?
            ): Boolean {
              val url = request?.url?.toString().orEmpty()
              return !url.startsWith("file:///android_asset/")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              if (view == null) return
              isPageReady = true
              injectBagStateAndCallbacks(view, viewContext.applicationContext, activeUserId)
            }
          }

          webViewRef = this
          loadUrl(BAG_ASSET_URL)
        }
      },
      onRelease = { webView ->
        webViewRef = null
        isPageReady = false
        webView.removeJavascriptInterface("PriyaBagBridge")
        webView.stopLoading()
        webView.destroy()
      }
    )
  }
}

internal fun buildMyBagPayloadJson(context: Context, userId: String): Map<String, String> {
  val uid = userId.trim().ifBlank { UserProfileStorage.getActiveUserId(context) }
  val grouped = linkedMapOf(
    "cars" to JSONArray(),
    "profile" to JSONArray(),
    "frame" to JSONArray(),
    "theme" to JSONArray(),
    "vip" to JSONArray(),
    "luckyid" to JSONArray()
  )

  val catalogItems = (
    StoreCenterStorage.officialFrames +
      StoreCenterStorage.storeVehicles +
      StoreCenterStorage.presetTemplates +
      StoreCenterStorage.getAllItems(context)
    ).associateBy { it.id }

  val equippedByCategory = mapOf(
    "VEHICLE" to StoreCenterStorage.getEquippedItemId(context, "VEHICLE", uid),
    "PROFILE" to StoreCenterStorage.getEquippedItemId(context, "PROFILE", uid),
    "FRAME" to StoreCenterStorage.getEquippedItemId(context, "FRAME", uid),
    "THEME" to StoreCenterStorage.getEquippedItemId(context, "THEME", uid),
    "VIP" to StoreCenterStorage.getEquippedItemId(context, "VIP", uid),
    "LUCKY_ID" to StoreCenterStorage.getEquippedItemId(context, "LUCKY_ID", uid)
  )

  val ownedItems = StoreCenterStorage.getOwnedItems(context, uid)
    .filter { !it.isExpired }

  ownedItems.forEach { owned ->
    val normalizedCategory = StoreCenterStorage.normalizeBagCategory(owned.category)
    val bagTabKey = when (normalizedCategory) {
      "VEHICLE" -> "cars"
      "PROFILE" -> "profile"
      "FRAME" -> "frame"
      "THEME" -> "theme"
      "VIP" -> "vip"
      "LUCKY_ID" -> "luckyid"
      else -> return@forEach
    }

    val catalog = catalogItems[owned.itemId]
    val displayName = when {
      catalog != null -> catalog.name
      owned.itemId.startsWith("frame_svip_") -> {
        val lvl = owned.itemId.removePrefix("frame_svip_").toIntOrNull() ?: 1
        "SVIP $lvl Frame"
      }
      else -> owned.itemId
    }
    val rawImageUrl = catalog?.imageUrl.orEmpty()
    val imageUrl = if (com.example.ui.components.SvgaCodec.isSvgaMediaSource(rawImageUrl)) {
      com.example.ui.components.SvgaCodec.resolveCachedOrLocalSvgaPreviewFile(context, rawImageUrl)
    } else {
      rawImageUrl
    }
    val isEquipped = equippedByCategory[normalizedCategory] == owned.itemId

    grouped[bagTabKey]?.put(
      JSONObject().apply {
        put("id", owned.itemId)
        put("name", displayName)
        put("imageUrl", imageUrl)
        put("expiryText", owned.remainingTimeText)
        put("equipped", isEquipped)
      }
    )
  }

  return grouped.mapValues { (_, array) -> array.toString() }
}

private fun injectBagInventoryItems(
  webView: WebView,
  context: Context,
  activeUserId: String
) {
  val bagPayloads = buildMyBagPayloadJson(context, activeUserId)
  val sb = StringBuilder()
  sb.append("(function(){")
  sb.append("if(!window.MyBagApp) return;")
  bagPayloads.forEach { (category, jsonArray) ->
    sb.append("window.MyBagApp.setBagItems('").append(category).append("', ").append(jsonArray).append(");")
  }
  sb.append("})();")
  webView.evaluateJavascript(sb.toString(), null)
}

private fun injectBagStateAndCallbacks(
  webView: WebView,
  context: Context,
  activeUserId: String
) {
  val bagPayloads = buildMyBagPayloadJson(context, activeUserId)
  val sb = StringBuilder()
  sb.append("(function(){")
  sb.append("if(!window.MyBagApp) return;")
  sb.append("window.MyBagApp.onBack(function(){ if(window.PriyaBagBridge){ window.PriyaBagBridge.onBack(); } });")
  sb.append("window.MyBagApp.onOpenStore(function(category){ if(window.PriyaBagBridge){ window.PriyaBagBridge.onOpenStore(String(category || '')); } });")
  sb.append("window.MyBagApp.onEquipItem(function(payload){ if(window.PriyaBagBridge){ window.PriyaBagBridge.onEquipItem(JSON.stringify(payload || {})); } });")
  bagPayloads.forEach { (category, jsonArray) ->
    sb.append("window.MyBagApp.setBagItems('").append(category).append("', ").append(jsonArray).append(");")
  }
  sb.append("})();")

  webView.evaluateJavascript(sb.toString(), null)
}

internal class PriyaBagBridge(
  private val context: Context,
  private val activeUserId: String,
  private val onNavigateBack: () -> Unit,
  private val onNavigateToStore: (String) -> Unit,
  private val onInventoryChanged: () -> Unit = {}
) {
  private val mainHandler = Handler(Looper.getMainLooper())

  @JavascriptInterface
  fun onBack() {
    mainHandler.post {
      onNavigateBack()
    }
  }

  @JavascriptInterface
  fun onOpenStore(category: String?) {
    val cleanCategory = category?.trim().orEmpty()
    mainHandler.post {
      onNavigateToStore(cleanCategory)
    }
  }

  @JavascriptInterface
  fun onEquipItem(payloadJson: String?) {
    if (payloadJson.isNullOrBlank()) return
    try {
      val root = JSONObject(payloadJson)
      val rawCategory = root.optString("category", "")
      val normalizedCategory = StoreCenterStorage.normalizeBagCategory(rawCategory)
      val equipped = root.optBoolean("equipped", false)
      val itemObj = root.optJSONObject("item")
      val itemId = root.optString("itemId")
        .takeIf { it.isNotBlank() && it != "null" }
        ?: itemObj?.optString("id")?.takeIf { it.isNotBlank() && it != "null" }

      if (equipped && !itemId.isNullOrBlank()) {
        StoreCenterStorage.equipItem(context, normalizedCategory, itemId, activeUserId)
        if (normalizedCategory == "VIP") {
          UserProfileStorage.setVipEnabled(context, activeUserId, true)
        }
      } else {
        StoreCenterStorage.unequipItem(context, normalizedCategory, activeUserId)
      }

      if (normalizedCategory == "FRAME") {
        UserProfileStorage.syncProfileToFirestore(context, activeUserId)
      }

      mainHandler.post {
        onInventoryChanged()
      }
    } catch (_: Exception) {
    }
  }
}
