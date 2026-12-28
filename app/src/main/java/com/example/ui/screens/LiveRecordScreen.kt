package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.rememberResponsiveTopBarPadding
import com.example.ui.storage.HostRewardSummary
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.MonthlyLiveStats
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Live Record & My Beans Full Screen.
 *
 * Designed to faithfully match the reference screenshot:
 * 1. Deep navy and dark purple gradient background with subtle neon curved light sweep.
 * 2. Top bar with circular glowing Back button, "Live Record" header, and subtitle.
 * 3. First Card: Live Record statistics with live camera emblem and 4 metric boxes:
 *    Days, Hours, Minutes, and Live Time.
 * 4. Second Card: My Beans card with 3D gift box emblem, Total Gifts, and Beans Balance (2x rule).
 * 5. Monthly Reset: Based on Asia/Dhaka timezone.
 */
@Composable
fun LiveRecordScreen(
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val topSafePadding = rememberResponsiveTopBarPadding(extraTopSpacing = 12.dp)
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }

  // Observe updates from LiveRecordStorage
  val updateTicker by LiveRecordStorage.updateNotifier.collectAsState()

  // Real-time live seconds ticker for ongoing live streams
  var secondTicker by remember { mutableStateOf(0L) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(1000L)
      secondTicker = System.currentTimeMillis()
    }
  }

  // Calculate current monthly stats
  val currentMonthKey = remember(secondTicker, updateTicker) {
    LiveRecordStorage.getMonthKey()
  }

  val stats: MonthlyLiveStats = remember(activeUserId, currentMonthKey, updateTicker, secondTicker) {
    LiveRecordStorage.getMonthlyStats(context, activeUserId, currentMonthKey)
  }
  val rewardSummary: HostRewardSummary = remember(activeUserId, currentMonthKey, updateTicker, secondTicker) {
    LiveRecordStorage.getHostRewardSummary(context, activeUserId, currentMonthKey)
  }
  var showRewardDialog by remember { mutableStateOf(false) }

  // Display formatted month name in Dhaka time
  val monthDisplayName = remember(currentMonthKey) {
    try {
      val inFormat = SimpleDateFormat("yyyy-MM", Locale.US).apply {
        timeZone = LiveRecordStorage.DHAKA_TIMEZONE
      }
      val outFormat = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
        timeZone = LiveRecordStorage.DHAKA_TIMEZONE
      }
      val date = inFormat.parse(currentMonthKey)
      if (date != null) outFormat.format(date) else currentMonthKey
    } catch (_: Exception) {
      currentMonthKey
    }
  }

  BackHandler { onBack() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0A0318), Color(0xFF060112), Color(0xFF02000A))
        )
      )
      .testTag("live_record_screen")
  ) {
    // Ambient sweeping neon light curves at the bottom
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Soft purple curve
      val p1 = Path().apply {
        moveTo(-w * 0.2f, h * 0.88f)
        cubicTo(w * 0.25f, h * 0.82f, w * 0.65f, h * 0.96f, w * 1.2f, h * 0.86f)
      }
      drawPath(
        path = p1,
        brush = Brush.linearGradient(
          colors = listOf(Color(0xFF9C27B0).copy(alpha = 0.45f), Color(0xFFFF007F).copy(alpha = 0.35f)),
          start = Offset(0f, h * 0.82f),
          end = Offset(w, h * 0.95f)
        ),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
      )

      // Soft cyan curve crossing
      val p2 = Path().apply {
        moveTo(-w * 0.1f, h * 0.94f)
        cubicTo(w * 0.35f, h * 0.98f, w * 0.75f, h * 0.88f, w * 1.2f, h * 0.96f)
      }
      drawPath(
        path = p2,
        brush = Brush.linearGradient(
          colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.35f), Color(0xFF0051FF).copy(alpha = 0.25f)),
          start = Offset(0f, h * 0.94f),
          end = Offset(w, h * 0.96f)
        ),
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = topSafePadding)
        .verticalScroll(rememberScrollState())
    ) {
      // -----------------------------------------------------------------------
      // 1. TOP BAR: Back Button + "Live Record" Header + Subtitle
      // -----------------------------------------------------------------------
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Glowing circular Back Button
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(Color(0xFF0F3278), Color(0xFF06143C))
              )
            )
            .border(
              BorderStroke(
                1.5.dp,
                Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF2979FF)))
              ),
              CircleShape
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onBack
            )
            .testTag("live_record_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Title and Subtitle
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Live ",
              color = Color.White,
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            )
            Text(
              text = "Record",
              color = Color(0xFF00E5FF),
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            )
          }
          Text(
            text = "Your Live Streaming Time",
            color = Color(0xFF8F9EC5),
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
          )
        }

        // Reward Button
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFFFFD700).copy(alpha = 0.16f),
          border = BorderStroke(1.2.dp, Color(0xFFFFD700)),
          modifier = Modifier
            .clickable { showRewardDialog = true }
            .testTag("host_reward_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Filled.CardGiftcard,
              contentDescription = "Host Rewards",
              tint = Color(0xFFFFD700),
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Reward",
              color = Color(0xFFFFD700),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Black
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // -----------------------------------------------------------------------
      // 2. FIRST CARD: "Live Record" Time Card
      // -----------------------------------------------------------------------
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("live_record_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF070C2A).copy(alpha = 0.96f),
        border = BorderStroke(
          1.5.dp,
          Brush.linearGradient(
            colors = listOf(
              Color(0xFF00E5FF),
              Color(0xFF0055FF),
              Color(0xFF00E5FF)
            )
          )
        )
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Left Camera Emblem with dual concentric rings
          Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val w = size.width
              val h = size.height
              val center = Offset(w / 2f, h / 2f)

              // Outer Cyan Ring
              drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.85f),
                radius = w * 0.48f,
                style = Stroke(width = 2.dp.toPx())
              )
              // Inner Magenta Glow Ring
              drawCircle(
                color = Color(0xFFFF2A8D).copy(alpha = 0.45f),
                radius = w * 0.44f,
                style = Stroke(width = 1.dp.toPx())
              )
              // Deep Navy Core Circle
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(Color(0xFF0D2564), Color(0xFF05102E)),
                  center = center,
                  radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = center
              )

              // Camera body
              val camW = w * 0.40f
              val camH = h * 0.28f
              val camX = center.x - camW * 0.54f
              val camY = center.y - camH * 0.52f

              drawRoundRect(
                brush = Brush.linearGradient(
                  colors = listOf(Color(0xFF00E5FF), Color(0xFF0066FF)),
                  start = Offset(camX, camY),
                  end = Offset(camX + camW, camY + camH)
                ),
                topLeft = Offset(camX, camY),
                size = Size(camW, camH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
              )

              // Camera lens triangle
              val lensPath = Path().apply {
                val lx = camX + camW + 2.dp.toPx()
                val ly = center.y - camH * 0.52f
                moveTo(lx, ly + 2.dp.toPx())
                lineTo(lx + camW * 0.35f, ly - 3.dp.toPx())
                lineTo(lx + camW * 0.35f, ly + camH + 3.dp.toPx())
                lineTo(lx, ly + camH - 2.dp.toPx())
                close()
              }
              drawPath(
                path = lensPath,
                brush = Brush.linearGradient(
                  colors = listOf(Color(0xFF00E5FF), Color(0xFF0066FF))
                )
              )

              // Play triangle on camera
              val playPath = Path().apply {
                val px = camX + camW * 0.38f
                val py = camY + camH * 0.28f
                moveTo(px, py)
                lineTo(px + camW * 0.30f, camY + camH * 0.50f)
                lineTo(px, camY + camH * 0.72f)
                close()
              }
              drawPath(path = playPath, color = Color.White)

              // Red record dot at top right
              drawCircle(
                color = Color(0xFFFF1744),
                radius = 3.2.dp.toPx(),
                center = Offset(center.x + w * 0.22f, center.y - h * 0.22f)
              )
            }

            // Red pill badge in bottom center with "LIVE"
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFFF1744))
                .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
              Text(
                text = "LIVE",
                color = Color.White,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          // Right 4 Metric Stat Boxes
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            // 1. Days
            MetricStatBox(
              modifier = Modifier.weight(1f),
              title = "Days",
              value = "${stats.days}",
              valueColor = Color(0xFF00E5FF),
              iconType = MetricIconType.CALENDAR
            )

            // 2. Hours
            MetricStatBox(
              modifier = Modifier.weight(1f),
              title = "Hours",
              value = "${stats.hours}",
              valueColor = Color(0xFFFF2A8D),
              iconType = MetricIconType.CLOCK_MAGENTA
            )

            // 3. Minutes
            MetricStatBox(
              modifier = Modifier.weight(1f),
              title = "Minutes",
              value = "${stats.minutes}",
              valueColor = Color(0xFF00E5FF),
              iconType = MetricIconType.TIMER_CYAN
            )

            // 4. Live Time
            MetricStatBox(
              modifier = Modifier.weight(1.35f),
              title = "Live Time",
              value = stats.formattedLiveTime,
              valueColor = Color(0xFFFFD700),
              iconType = MetricIconType.CLOCK_GOLD
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // -----------------------------------------------------------------------
      // 3. SECOND CARD: "My Beans" Card
      // -----------------------------------------------------------------------
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("my_beans_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF130628).copy(alpha = 0.96f),
        border = BorderStroke(
          1.5.dp,
          Brush.linearGradient(
            colors = listOf(
              Color(0xFFFF007F),
              Color(0xFF9C27B0),
              Color(0xFFFF007F)
            )
          )
        )
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
        ) {
          // Card Top Header: "My Beans" + Subtitle
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "My ",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              )
              Text(
                text = "Beans",
                color = Color(0xFFE040FB),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              )
            }
            Text(
              text = "Your Gift & Beans Balance",
              color = Color(0xFF8F9EC5),
              fontSize = 12.sp,
              fontWeight = FontWeight.Normal
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Gift Emblem + Metrics Pill Box
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Left 3D Gift Box Emblem
            Box(
              modifier = Modifier.size(72.dp),
              contentAlignment = Alignment.Center
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                // Outer Magenta Ring
                drawCircle(
                  color = Color(0xFFFF007F).copy(alpha = 0.85f),
                  radius = w * 0.48f,
                  style = Stroke(width = 2.dp.toPx())
                )
                // Inner Violet Glow Ring
                drawCircle(
                  color = Color(0xFF9C27B0).copy(alpha = 0.45f),
                  radius = w * 0.44f,
                  style = Stroke(width = 1.dp.toPx())
                )
                // Deep Purple Core Circle
                drawCircle(
                  brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2E0854), Color(0xFF110222)),
                    center = center,
                    radius = w * 0.42f
                  ),
                  radius = w * 0.42f,
                  center = center
                )

                // 3D Gift Box
                drawCute3DGiftBox(center = center, boxSize = w * 0.48f)
              }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right Metrics Pill Container
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E0A3C))
                .border(
                  BorderStroke(1.dp, Color(0xFF9C27B0).copy(alpha = 0.5f)),
                  RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                // Total Gifts
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  // Purple Gift Icon
                  Canvas(modifier = Modifier.size(26.dp)) {
                    drawSmallGiftIcon(size.width)
                  }

                  Spacer(modifier = Modifier.width(6.dp))

                  Column {
                    Text(
                      text = "Total Gifts",
                      color = Color(0xFF8F9EC5),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Medium
                    )
                    Text(
                      text = VipSystem.formatCoins(stats.totalGifts),
                      color = Color(0xFFFF4081),
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Black
                    )
                  }
                }

                // Vertical Divider
                Box(
                  modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(Color(0xFF4A148C).copy(alpha = 0.6f))
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Beans Balance (2x Rule)
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1.35f)
                ) {
                  // Golden Bean Icon
                  Canvas(modifier = Modifier.size(24.dp)) {
                    drawGoldenBeanIcon(size.width)
                  }

                  Spacer(modifier = Modifier.width(6.dp))

                  Column {
                    Text(
                      text = "Beans Balance",
                      color = Color(0xFF8F9EC5),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Medium
                    )
                    Text(
                      text = VipSystem.formatCoins(stats.beansBalance),
                      color = Color(0xFFFFD700),
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Black
                    )
                  }

                  Spacer(modifier = Modifier.width(4.dp))

                  // Golden Beans Cluster with flame aura
                  Canvas(modifier = Modifier.size(30.dp)) {
                    drawGoldenBeansCluster(size.width)
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // -----------------------------------------------------------------------
      // 4. MONTHLY PERIOD & RESET INFORMATION
      // -----------------------------------------------------------------------
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0C0620).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.20f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "Monthly Calculation Period • $monthDisplayName",
            color = Color(0xFF00E5FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Live Time and Beans automatically calculate from real broadcasts and gifts. Monthly stats reset on the 1st of every month (Asia/Dhaka) while permanent history remains safely preserved.",
            color = Color(0xFF8E9EC5),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center
          )
        }
      }

      Spacer(modifier = Modifier.height(36.dp))
    }

    if (showRewardDialog) {
      HostRewardBreakdownDialog(
        summary = rewardSummary,
        onDismiss = { showRewardDialog = false }
      )
    }
  }
}

@Composable
fun HostRewardBreakdownDialog(
  summary: HostRewardSummary,
  onDismiss: () -> Unit
) {
  val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
  val videoMin = summary.todayVideoSeconds / 60L
  val partyMin = summary.todayPartySeconds / 60L
  val videoPct = (summary.todayVideoSeconds.toFloat() / LiveRecordStorage.REQUIRED_DAILY_SECONDS.toFloat()).coerceIn(0f, 1f)
  val partyPct = (summary.todayPartySeconds.toFloat() / LiveRecordStorage.REQUIRED_DAILY_SECONDS.toFloat()).coerceIn(0f, 1f)

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = Color(0xFF100826),
      border = BorderStroke(1.5.dp, Color(0xFFFFD700)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("host_reward_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.CardGiftcard,
              contentDescription = null,
              tint = Color(0xFFFFD700),
              modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Host Live Rewards",
              color = Color.White,
              fontSize = 17.sp,
              fontWeight = FontWeight.Black
            )
          }
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier
              .size(22.dp)
              .clickable(onClick = onDismiss)
          )
        }

        // Top Earned Summary
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1C0E3D),
            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f))
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text("Live Days", color = Color(0xFF8F9EC5), fontSize = 11.sp)
              Text(
                text = "${summary.videoCompletedDays}",
                color = Color(0xFF00E5FF),
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
          Surface(
            modifier = Modifier.weight(1.4f),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF281702),
            border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.55f))
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text("Target Beans Earned", color = Color(0xFFFFE082), fontSize = 11.sp)
              Text(
                text = formatter.format(summary.totalRewardBeans),
                color = Color(0xFFFFD700),
                fontSize = 19.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
        }

        // Today Progress Meters (Asia/Dhaka)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF170B33),
          border = BorderStroke(1.dp, Color(0xFF7C4DFF).copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "Today's Progress (Asia/Dhaka)",
              color = Color(0xFF00E5FF),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = summary.todayStatusLabel,
              color = Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold
            )

            Text(
              text = "Video Live: ${videoMin}m / 60m (Best Continuous: ${summary.todayVideoContinuousMaxSeconds / 60L}m)",
              color = Color.White.copy(alpha = 0.85f),
              fontSize = 11.sp
            )
            LinearProgressIndicator(
              progress = { videoPct },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = Color(0xFF00E5FF),
              trackColor = Color(0xFF2D1952)
            )

            Text(
              text = "Party Room Open: ${partyMin}m / 60m",
              color = Color.White.copy(alpha = 0.85f),
              fontSize = 11.sp
            )
            LinearProgressIndicator(
              progress = { partyPct },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = Color(0xFFFF26B9),
              trackColor = Color(0xFF2D1952)
            )
          }
        }

        // Official Rules Breakdown
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Daily Earning Rules (Auto-Credited):",
            color = Color(0xFFFFD700),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
          HostRewardRuleRow(
            title = "60m Continuous Video Live",
            reward = "+1 Day & 8,000 Beans",
            accent = Color(0xFF00E676)
          )
          HostRewardRuleRow(
            title = "60m Broken Video Live (Same Day)",
            reward = "0 Days • 8,000 Beans once/day",
            accent = Color(0xFFFFB300)
          )
          HostRewardRuleRow(
            title = "60m Party / Voice Room Open",
            reward = "+2,000 Beans (1,000 Diamonds)",
            accent = Color(0xFFE040FB)
          )
        }

        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Done", color = Color.Black, fontWeight = FontWeight.Black)
        }
      }
    }
  }
}

@Composable
private fun HostRewardRuleRow(
  title: String,
  reward: String,
  accent: Color
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(Color(0xFF1A0D38))
      .padding(horizontal = 10.dp, vertical = 7.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title,
      color = Color.White.copy(alpha = 0.9f),
      fontSize = 11.sp,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = reward,
      color = accent,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold
    )
  }
}

/**
 * Metric box component for the 4 stats in the first card.
 */
private enum class MetricIconType {
  CALENDAR,
  CLOCK_MAGENTA,
  TIMER_CYAN,
  CLOCK_GOLD
}

@Composable
private fun MetricStatBox(
  modifier: Modifier = Modifier,
  title: String,
  value: String,
  valueColor: Color,
  iconType: MetricIconType
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF081236))
      .border(
        BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.40f)),
        RoundedCornerShape(12.dp)
      )
      .padding(vertical = 10.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      // Icon
      Canvas(modifier = Modifier.size(18.dp)) {
        when (iconType) {
          MetricIconType.CALENDAR -> drawCalendarIcon(size.width)
          MetricIconType.CLOCK_MAGENTA -> drawClockIcon(size.width, Color(0xFFFF2A8D))
          MetricIconType.TIMER_CYAN -> drawStopwatchIcon(size.width, Color(0xFF00E5FF))
          MetricIconType.CLOCK_GOLD -> drawClockIcon(size.width, Color(0xFFFFD700))
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = title,
        color = Color(0xFF8E9EC5),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = value,
        color = valueColor,
        fontSize = if (value.length > 7) 11.5.sp else 16.sp,
        fontWeight = FontWeight.Black,
        maxLines = 1
      )
    }
  }
}

// ============================================================================
// VECTOR DRAWING HELPERS FOR PRECISE, BEAUTIFUL ICONS
// ============================================================================

/**
 * Draws Calendar icon in electric cyan.
 */
private fun DrawScope.drawCalendarIcon(dim: Float) {
  val strokeW = 1.6.dp.toPx()
  val pad = 2.dp.toPx()
  val w = dim - pad * 2f
  val h = dim - pad * 2f

  // Body
  drawRoundRect(
    color = Color(0xFF00E5FF),
    topLeft = Offset(pad, pad + 2.dp.toPx()),
    size = Size(w, h - 2.dp.toPx()),
    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
    style = Stroke(width = strokeW)
  )

  // Top header line
  drawLine(
    color = Color(0xFF00E5FF),
    start = Offset(pad, pad + h * 0.38f),
    end = Offset(pad + w, pad + h * 0.38f),
    strokeWidth = strokeW
  )

  // Top hanger pegs
  drawLine(
    color = Color(0xFF00E5FF),
    start = Offset(pad + w * 0.28f, pad),
    end = Offset(pad + w * 0.28f, pad + 4.dp.toPx()),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )
  drawLine(
    color = Color(0xFF00E5FF),
    start = Offset(pad + w * 0.72f, pad),
    end = Offset(pad + w * 0.72f, pad + 4.dp.toPx()),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )

  // Dots
  listOf(
    Offset(pad + w * 0.30f, pad + h * 0.58f),
    Offset(pad + w * 0.50f, pad + h * 0.58f),
    Offset(pad + w * 0.70f, pad + h * 0.58f),
    Offset(pad + w * 0.30f, pad + h * 0.78f),
    Offset(pad + w * 0.50f, pad + h * 0.78f),
    Offset(pad + w * 0.70f, pad + h * 0.78f)
  ).forEach {
    drawCircle(color = Color(0xFF00E5FF), radius = 1.2.dp.toPx(), center = it)
  }
}

/**
 * Draws Clock icon with customizable color.
 */
private fun DrawScope.drawClockIcon(dim: Float, color: Color) {
  val strokeW = 1.8.dp.toPx()
  val center = Offset(dim / 2f, dim / 2f)
  val radius = dim * 0.44f

  drawCircle(
    color = color,
    radius = radius,
    center = center,
    style = Stroke(width = strokeW)
  )

  // Hour hand
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x, center.y - radius * 0.55f),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )

  // Minute hand
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x + radius * 0.55f, center.y),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )
}

/**
 * Draws Stopwatch/Timer icon in cyan.
 */
private fun DrawScope.drawStopwatchIcon(dim: Float, color: Color) {
  val strokeW = 1.8.dp.toPx()
  val center = Offset(dim / 2f, dim * 0.55f)
  val radius = dim * 0.40f

  // Circular dial
  drawCircle(
    color = color,
    radius = radius,
    center = center,
    style = Stroke(width = strokeW)
  )

  // Top button
  drawLine(
    color = color,
    start = Offset(center.x, 1.dp.toPx()),
    end = Offset(center.x, center.y - radius),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )
  drawLine(
    color = color,
    start = Offset(center.x - 3.dp.toPx(), 1.dp.toPx()),
    end = Offset(center.x + 3.dp.toPx(), 1.dp.toPx()),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )

  // Hand pointing northeast
  drawLine(
    color = color,
    start = center,
    end = Offset(center.x + radius * 0.50f, center.y - radius * 0.50f),
    strokeWidth = strokeW,
    cap = StrokeCap.Round
  )
}

/**
 * Draws cute 3D gift box with ribbon and bow.
 */
private fun DrawScope.drawCute3DGiftBox(center: Offset, boxSize: Float) {
  val bx = center.x - boxSize * 0.5f
  val by = center.y - boxSize * 0.35f
  val bw = boxSize
  val bh = boxSize * 0.72f

  // Gift box body (gradient violet/purple)
  drawRoundRect(
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFF8A2BE2), Color(0xFF6A0DAD), Color(0xFF4A0072)),
      start = Offset(bx, by),
      end = Offset(bx + bw, by + bh)
    ),
    topLeft = Offset(bx, by),
    size = Size(bw, bh),
    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
  )

  // Lid on top
  val lidW = bw * 1.08f
  val lidH = bh * 0.28f
  val lidX = center.x - lidW * 0.5f
  val lidY = by - lidH * 0.35f
  drawRoundRect(
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFF9C27B0), Color(0xFF7B1FA2)),
      start = Offset(lidX, lidY),
      end = Offset(lidX + lidW, lidY + lidH)
    ),
    topLeft = Offset(lidX, lidY),
    size = Size(lidW, lidH),
    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
  )

  // Golden vertical ribbon
  val ribbonW = bw * 0.22f
  val rx = center.x - ribbonW * 0.5f
  drawRoundRect(
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFFFEA00), Color(0xFFFFD700), Color(0xFFFF8F00)),
      start = Offset(rx, lidY),
      end = Offset(rx + ribbonW, by + bh)
    ),
    topLeft = Offset(rx, lidY),
    size = Size(ribbonW, by + bh - lidY),
    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
  )

  // Golden bow loops on top
  val bowY = lidY - 4.dp.toPx()
  // Left loop
  drawOval(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFEA00), Color(0xFFFFD700)),
      center = Offset(center.x - 7.dp.toPx(), bowY),
      radius = 7.dp.toPx()
    ),
    topLeft = Offset(center.x - 13.dp.toPx(), bowY - 4.dp.toPx()),
    size = Size(12.dp.toPx(), 8.dp.toPx())
  )
  // Right loop
  drawOval(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFEA00), Color(0xFFFFD700)),
      center = Offset(center.x + 7.dp.toPx(), bowY),
      radius = 7.dp.toPx()
    ),
    topLeft = Offset(center.x + 1.dp.toPx(), bowY - 4.dp.toPx()),
    size = Size(12.dp.toPx(), 8.dp.toPx())
  )
  // Center knot
  drawCircle(
    color = Color(0xFFFFEA00),
    radius = 3.5.dp.toPx(),
    center = Offset(center.x, bowY)
  )
}

/**
 * Draws small gift icon for the Total Gifts section.
 */
private fun DrawScope.drawSmallGiftIcon(dim: Float) {
  val w = dim * 0.85f
  val h = dim * 0.85f
  val x = (dim - w) / 2f
  val y = (dim - h) / 2f + 2.dp.toPx()

  // Box
  drawRoundRect(
    color = Color(0xFFFF2A8D),
    topLeft = Offset(x, y + h * 0.25f),
    size = Size(w, h * 0.75f),
    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
  )
  // Lid
  drawRoundRect(
    color = Color(0xFFFF529D),
    topLeft = Offset(x - 1.dp.toPx(), y),
    size = Size(w + 2.dp.toPx(), h * 0.30f),
    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
  )
  // Yellow ribbon
  drawRect(
    color = Color(0xFFFFD700),
    topLeft = Offset(x + w * 0.40f, y),
    size = Size(w * 0.20f, h)
  )
}

/**
 * Draws small golden bean icon.
 */
private fun DrawScope.drawGoldenBeanIcon(dim: Float) {
  if (dim <= 1f) return
  val center = Offset(dim / 2f, dim / 2f)
  val w = dim * 0.80f
  val h = dim * 0.55f

  // Kidney/bean shape
  val path = Path().apply {
    val bx = center.x - w * 0.5f
    val by = center.y - h * 0.5f
    moveTo(bx + w * 0.2f, by)
    quadraticTo(bx + w * 0.6f, by - 2.dp.toPx(), bx + w * 0.9f, by + h * 0.3f)
    quadraticTo(bx + w, by + h * 0.8f, bx + w * 0.7f, by + h)
    quadraticTo(bx + w * 0.3f, by + h * 0.9f, bx, by + h * 0.5f)
    quadraticTo(bx, by + h * 0.1f, bx + w * 0.2f, by)
    close()
  }

  drawPath(
    path = path,
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF176), Color(0xFFFFD700), Color(0xFFFF8F00)),
      center = Offset(center.x - 2.dp.toPx(), center.y - 2.dp.toPx()),
      radius = w * 0.6f
    )
  )
}

/**
 * Draws pile of golden beans with subtle flame aura as shown in Screenshot 2.
 */
private fun DrawScope.drawGoldenBeansCluster(dim: Float) {
  if (dim <= 1f) return
  val cx = dim * 0.55f
  val cy = dim * 0.55f

  // Flame aura behind
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFF9100).copy(alpha = 0.55f), Color.Transparent),
      center = Offset(cx, cy),
      radius = dim * 0.55f
    ),
    radius = dim * 0.55f,
    center = Offset(cx, cy)
  )

  // 3 Beans overlapping
  val beanColors = listOf(
    Pair(Offset(cx - 5.dp.toPx(), cy + 4.dp.toPx()), 7.dp.toPx()),
    Pair(Offset(cx + 4.dp.toPx(), cy + 3.dp.toPx()), 7.5.dp.toPx()),
    Pair(Offset(cx, cy - 3.dp.toPx()), 8.dp.toPx())
  )

  beanColors.forEach { (pos, r) ->
    drawOval(
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFEE58), Color(0xFFFFD700), Color(0xFFFF6F00)),
        start = Offset(pos.x - r, pos.y - r * 0.6f),
        end = Offset(pos.x + r, pos.y + r * 0.6f)
      ),
      topLeft = Offset(pos.x - r, pos.y - r * 0.6f),
      size = Size(r * 2f, r * 1.2f)
    )
  }
}
