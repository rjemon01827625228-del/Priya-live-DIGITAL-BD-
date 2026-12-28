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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.storage.PurchaseResult
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import org.json.JSONArray
import org.json.JSONObject

private const val STORE_ASSET_URL = "file:///android_asset/store/index.html"
private const val STORE_BG_HEX = "#0E0E17"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StoreCenterScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val currentOnBack = rememberUpdatedState(onBack)
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val liveStoreItems by StoreCenterStorage.itemsFlow.collectAsStateWithLifecycle()
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var isPageLoaded by remember { mutableStateOf(false) }

  LaunchedEffect(webViewRef, isPageLoaded, liveStoreItems) {
    val webView = webViewRef ?: return@LaunchedEffect
    if (isPageLoaded) {
      injectStoreStateAndCallbacks(webView, context, activeUserId)
    }
  }

  BackHandler {
    currentOnBack.value()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(android.graphics.Color.parseColor(STORE_BG_HEX)))
      .testTag("store_center_screen")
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
          setBackgroundColor(android.graphics.Color.parseColor(STORE_BG_HEX))
          isVerticalScrollBarEnabled = true
          isHorizontalScrollBarEnabled = false
          isNestedScrollingEnabled = true
          overScrollMode = View.OVER_SCROLL_ALWAYS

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

          val bridge = PriyaStoreBridge(
            context = viewContext.applicationContext,
            buyerUserId = activeUserId,
            onNavigateBack = { currentOnBack.value() },
            onEvaluateJs = { script ->
              evaluateJavascript(script, null)
            }
          )
          addJavascriptInterface(bridge, "PriyaStoreBridge")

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
              isPageLoaded = true
              injectStoreStateAndCallbacks(view, viewContext, activeUserId)
            }
          }

          webViewRef = this
          loadUrl(STORE_ASSET_URL)
        }
      },
      onRelease = { webView ->
        webViewRef = null
        isPageLoaded = false
        webView.removeJavascriptInterface("PriyaStoreBridge")
        webView.stopLoading()
        webView.destroy()
      }
    )
  }
}

internal fun buildCategoryPayloadJson(context: Context): Map<String, String> {
  val activeItems = StoreCenterStorage.getAllItems(context).filter { item ->
    item.isActive &&
      !item.id.startsWith("giveaway_") &&
      !item.presetStyle.startsWith("SVIP_", ignoreCase = true) &&
      !(item.hasVideo && item.imageUrl.isNullOrBlank())
  }
  val grouped = linkedMapOf(
    "cars" to JSONArray(),
    "profile" to JSONArray(),
    "frame" to JSONArray(),
    "theme" to JSONArray(),
    "bubble" to JSONArray(),
    "luckyid" to JSONArray()
  )

  activeItems.forEach { item ->
    val targetCategory = when (item.category.trim().uppercase()) {
      "VEHICLE", "CARS", "CAR" -> "cars"
      "PROFILE" -> "profile"
      "FRAME" -> "frame"
      "THEME" -> "theme"
      "BUBBLE" -> "bubble"
      "LUCKY_ID", "LUCKYID" -> "luckyid"
      else -> null
    } ?: return@forEach

    val resolvedPrice = item.diamondPrice.coerceAtLeast(1_000L)
    val unitLabel = when (item.durationDays) {
      1 -> "beans/day"
      30 -> "beans/month"
      else -> "beans/week"
    }

    val rawImageUrl = item.imageUrl ?: ""
    val displayImageUrl = if (com.example.ui.components.SvgaCodec.isSvgaMediaSource(rawImageUrl)) {
      com.example.ui.components.SvgaCodec.resolveCachedOrLocalSvgaPreviewFile(context, rawImageUrl)
    } else {
      rawImageUrl
    }

    grouped[targetCategory]?.put(
      JSONObject().apply {
        put("id", item.id)
        put("name", item.name)
        put("price", resolvedPrice)
        put("unit", unitLabel)
        put("imageUrl", displayImageUrl)
      }
    )
  }

  return grouped.mapValues { (_, array) -> array.toString() }
}

private fun injectStoreStateAndCallbacks(
  webView: WebView,
  context: Context,
  activeUserId: String
) {
  val escapedUid = JSONObject.quote(activeUserId)
  val categoryPayloads = buildCategoryPayloadJson(context)

  val sb = StringBuilder()
  sb.append("(function(){")
  sb.append("if(!window.StoreApp) return;")
  sb.append("window.StoreApp.setAccountId(").append(escapedUid).append(");")
  sb.append("window.StoreApp.on('onBack', function(){ if(window.PriyaStoreBridge){ window.PriyaStoreBridge.onBack(); } });")
  sb.append("window.StoreApp.on('onPurchase', function(payload){ if(window.PriyaStoreBridge){ window.PriyaStoreBridge.onPurchase(JSON.stringify(payload || {})); } });")
  categoryPayloads.forEach { (category, jsonArray) ->
    sb.append("window.StoreApp.setCategoryItems('").append(category).append("', ").append(jsonArray).append(");")
  }
  sb.append("})();")

  webView.evaluateJavascript(sb.toString(), null)
}

internal class PriyaStoreBridge(
  private val context: Context,
  private val buyerUserId: String,
  private val onNavigateBack: () -> Unit,
  private val onEvaluateJs: (String) -> Unit
) {
  private val mainHandler = Handler(Looper.getMainLooper())

  @JavascriptInterface
  fun onBack() {
    mainHandler.post {
      onNavigateBack()
    }
  }

  @JavascriptInterface
  fun onPurchase(payloadJson: String?) {
    if (payloadJson.isNullOrBlank()) return
    try {
      val root = JSONObject(payloadJson)
      val itemObj = root.optJSONObject("item") ?: return
      val itemId = itemObj.optString("id")
      val itemName = itemObj.optString("name", itemId)
      val category = itemObj.optString("category", "")
      val imageUrl = itemObj.optString("imageUrl").ifBlank { null }
      val duration = root.optString("duration", "1 Week")
      val price = root.optLong("price", 0L)
      val isGift = root.optBoolean("isGift", false)
      val recipientId = root.optString("recipientId", buyerUserId).trim()

      val result = StoreCenterStorage.purchaseFromNewStore(
        context = context,
        buyerUserId = buyerUserId,
        itemId = itemId,
        itemName = itemName,
        category = category,
        price = price,
        durationLabel = duration,
        recipientUserId = recipientId,
        isGift = isGift,
        imageUrl = imageUrl
      )

      val toastMessage = when (result) {
        is PurchaseResult.Success -> {
          if (isGift) {
            "Sent $itemName to ID $recipientId"
          } else {
            "Purchased $itemName ($duration)"
          }
        }
        is PurchaseResult.InsufficientCoins -> {
          "Insufficient beans (${result.currentCoins} / ${result.price})"
        }
        is PurchaseResult.Error -> result.message
      }

      val escapedToast = JSONObject.quote(toastMessage)
      mainHandler.post {
        onEvaluateJs("if(typeof showToast === 'function'){ showToast($escapedToast); }")
      }
    } catch (_: Exception) {
      val escaped = JSONObject.quote("Purchase failed")
      mainHandler.post {
        onEvaluateJs("if(typeof showToast === 'function'){ showToast($escaped); }")
      }
    }
  }
}
