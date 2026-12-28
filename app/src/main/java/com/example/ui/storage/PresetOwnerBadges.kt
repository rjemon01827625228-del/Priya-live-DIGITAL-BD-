package com.example.ui.storage

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.erlive.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PresetBadgeDef(
    val id: String,
    val title: String,
    val category: String,
    @DrawableRes val drawableRes: Int
) {
    val uriKey: String
        get() = "res://$id"
}

object PresetOwnerBadges {

    val allBadges: List<PresetBadgeDef> = listOf(
        PresetBadgeDef(
            id = "badge_custom_gamer",
            title = "GAMER",
            category = "User",
            drawableRes = R.drawable.badge_custom_gamer
        ),
        PresetBadgeDef(
            id = "badge_custom_singer",
            title = "SINGER",
            category = "User",
            drawableRes = R.drawable.badge_custom_singer
        ),
        PresetBadgeDef(
            id = "badge_custom_gift_top_1",
            title = "Gift Top 1",
            category = "User",
            drawableRes = R.drawable.badge_custom_gift_top_1
        ),
        PresetBadgeDef(
            id = "badge_custom_me_emon",
            title = "ME EMON",
            category = "Special",
            drawableRes = R.drawable.badge_custom_me_emon
        ),
        PresetBadgeDef(
            id = "badge_custom_host",
            title = "Host",
            category = "Host",
            drawableRes = R.drawable.badge_custom_host
        ),
        PresetBadgeDef(
            id = "badge_custom_agency",
            title = "Agency",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_agency
        ),
        PresetBadgeDef(
            id = "badge_custom_manager",
            title = "Manager",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_manager
        ),
        PresetBadgeDef(
            id = "badge_custom_bd",
            title = "BD",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_bd
        ),
        PresetBadgeDef(
            id = "badge_custom_customer_support",
            title = "Customer Support",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_customer_support
        ),
        PresetBadgeDef(
            id = "badge_custom_official",
            title = "Official",
            category = "Official",
            drawableRes = R.drawable.badge_custom_official
        ),
        PresetBadgeDef(
            id = "badge_custom_marchant",
            title = "Marchant",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_marchant
        ),
        PresetBadgeDef(
            id = "badge_custom_coin_reseller",
            title = "COIN RESELLER",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_coin_reseller
        ),
        PresetBadgeDef(
            id = "badge_custom_admin_purple",
            title = "ADMIN",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_admin_purple
        ),
        PresetBadgeDef(
            id = "badge_custom_admin_ruby",
            title = "Admin",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_admin_ruby
        ),
        PresetBadgeDef(
            id = "badge_custom_super_admin",
            title = "SUPER ADMIN",
            category = "Staff",
            drawableRes = R.drawable.badge_custom_super_admin
        ),
        PresetBadgeDef(
            id = "badge_custom_ceo_owner",
            title = "CEO & OWNER",
            category = "Owner",
            drawableRes = R.drawable.badge_custom_ceo_owner
        )
    )

    private val badgesById: Map<String, PresetBadgeDef> = allBadges.associateBy { it.id }

    private val legacyIdAliases: Map<String, String> = mapOf(
        "badge_custom_host_pill" to "badge_custom_host",
        "badge_custom_host_crest" to "badge_custom_host",
        "badge_custom_agency_pill" to "badge_custom_agency",
        "badge_custom_agency_emerald" to "badge_custom_agency",
        "badge_custom_manager_wings" to "badge_custom_manager",
        "badge_custom_manager_crimson" to "badge_custom_manager",
        "badge_custom_bd_admin" to "badge_custom_bd",
        "badge_custom_cs" to "badge_custom_customer_support",
        "badge_custom_official_pill" to "badge_custom_official",
        "badge_custom_official_crest" to "badge_custom_official",
        "badge_custom_super_admin_wings" to "badge_custom_super_admin",
        "badge_custom_super_admin_pill" to "badge_custom_super_admin",
        "badge_custom_super_admin_ruby" to "badge_custom_super_admin"
    )

    fun findByUriOrId(uriOrId: String?): PresetBadgeDef? {
        if (uriOrId.isNullOrBlank()) return null
        val normalized = uriOrId.trim().removePrefix("res://")
        val resolvedId = legacyIdAliases[normalized] ?: normalized
        return badgesById[resolvedId]
    }

    @DrawableRes
    fun resolvePresetBadgeRes(uriOrId: String?): Int? {
        return findByUriOrId(uriOrId)?.drawableRes
    }
}

/**
 * Safely renders both static PNG and animated WebP badge drawables without calling
 * Compose's painterResource (which throws ResourceResolutionException on animated WebP).
 */
@Composable
fun PresetBadgeDrawableImage(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    val isRobolectric = remember {
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }
    var decodedDrawable by remember(drawableRes, isRobolectric) {
        mutableStateOf<Drawable?>(null)
    }
    var decodeCompleted by remember(drawableRes, isRobolectric) {
        mutableStateOf(false)
    }

    LaunchedEffect(drawableRes, isRobolectric) {
        if (!isRobolectric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodedDrawable = withContext(Dispatchers.IO) {
                try {
                    val source = ImageDecoder.createSource(context.resources, drawableRes)
                    ImageDecoder.decodeDrawable(source)
                } catch (_: Throwable) {
                    null
                }
            }
        }
        decodeCompleted = true
    }

    val animDrawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        decodedDrawable as? AnimatedImageDrawable
    } else {
        null
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && animDrawable != null) {
        DisposableEffect(animDrawable) {
            try {
                animDrawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                animDrawable.start()
            } catch (_: Throwable) {}
            onDispose {
                try {
                    animDrawable.stop()
                } catch (_: Throwable) {}
            }
        }
    }

    val activeDrawable = decodedDrawable
    if (activeDrawable != null) {
        val imageViewScaleType = remember(contentScale) {
            when (contentScale) {
                ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
                ContentScale.FillBounds -> ImageView.ScaleType.FIT_XY
                else -> ImageView.ScaleType.FIT_CENTER
            }
        }
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = imageViewScaleType
                    adjustViewBounds = true
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    try {
                        setImageDrawable(activeDrawable)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                            activeDrawable is AnimatedImageDrawable &&
                            !activeDrawable.isRunning
                        ) {
                            activeDrawable.start()
                        }
                    } catch (_: Throwable) {}
                }
            },
            update = { imageView ->
                try {
                    if (imageView.drawable !== activeDrawable) {
                        imageView.setImageDrawable(activeDrawable)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                        activeDrawable is AnimatedImageDrawable &&
                        !activeDrawable.isRunning
                    ) {
                        activeDrawable.start()
                    }
                } catch (_: Throwable) {}
            },
            onRelease = { imageView ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        (imageView.drawable as? AnimatedImageDrawable)?.stop()
                    }
                    imageView.setImageDrawable(null)
                } catch (_: Throwable) {}
            },
            modifier = modifier
        )
    } else if (decodeCompleted) {
        val fallbackBitmap = remember(drawableRes) {
            try {
                BitmapFactory.decodeResource(context.resources, drawableRes)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
        if (fallbackBitmap != null) {
            Image(
                bitmap = fallbackBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        } else {
            Box(modifier = modifier)
        }
    } else {
        Box(modifier = modifier)
    }
}

@Composable
fun OwnerBadgeImage(
    uriOrKey: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val presetRes = PresetOwnerBadges.resolvePresetBadgeRes(uriOrKey)
    if (presetRes != null) {
        PresetBadgeDrawableImage(
            drawableRes = presetRes,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else if (!uriOrKey.isNullOrBlank()) {
        AsyncImage(
            model = uriOrKey,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}
