package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

private val PriyaLineHeightStyle = LineHeightStyle(
  alignment = LineHeightStyle.Alignment.Center,
  trim = LineHeightStyle.Trim.None
)

private val PriyaDefaultPlatformStyle = PlatformTextStyle(includeFontPadding = true)

// Material 3 Typography scale calibrated for Bangla & English scripts without vertical glyph clipping
val Typography = Typography(
  displaySmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = 0.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  headlineMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 22.sp,
    lineHeight = 30.sp,
    letterSpacing = 0.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  headlineSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 26.sp,
    letterSpacing = 0.1.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.15.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  titleSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.5.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.1.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  bodyLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.15.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  bodyMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
    letterSpacing = 0.15.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  bodySmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Medium,
    fontSize = 11.5.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  labelLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.2.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  labelMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.2.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  ),
  labelSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.2.sp,
    platformStyle = PriyaDefaultPlatformStyle,
    lineHeightStyle = PriyaLineHeightStyle
  )
)
