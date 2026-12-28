package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import kotlinx.coroutines.delay

/**
 * Priya Live Entry Guard:
 * Displays Owner-configured Entry Poster if active, otherwise launches immediately.
 */
@Composable
fun SplashEntryScreen(
  onAnimationFinished: () -> Unit
) {
  val context = LocalContext.current
  val entryPoster = remember {
    DynamicBannerStorage.getBannersForSlot(context, BannerSlot.ENTRY_POSTER).firstOrNull()
  }

  if (entryPoster == null || entryPoster.imageUri.isBlank()) {
    LaunchedEffect(Unit) {
      onAnimationFinished()
    }
    return
  }

  LaunchedEffect(entryPoster.id) {
    delay(2200L)
    onAnimationFinished()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF070312))
  ) {
    AsyncImage(
      model = entryPoster.imageUri,
      contentDescription = entryPoster.title,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize()
    )
  }
}
