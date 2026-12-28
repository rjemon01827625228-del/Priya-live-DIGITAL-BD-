package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.erlive.app.R

/**
 * CyberBackground renders the exact user-provided full-screen neon wave skin
 * edge-to-edge smoothly behind all screens in the app.
 */
@Composable
fun CyberBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF02000E))
  ) {
    Image(
      painter = painterResource(id = R.drawable.bg_main_cyber_skin),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize()
    )

    content()
  }
}
