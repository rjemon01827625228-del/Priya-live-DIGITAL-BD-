package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.rememberResponsiveTopBarPadding
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem

/**
 * Data model for Page 1 Diamond Top-Up packages.
 */
data class DiamondTopUpItem(
  val id: String,
  val diamonds: Long,
  val bonus: Long,
  val displayPrice: String,
  val priceCents: Long
)

/**
 * Data model for Page 2 Beans to Diamonds Exchange packages.
 */
data class BeansExchangeItem(
  val id: String,
  val beansRequired: Long,
  val diamonds: Long,
  val bonus: Long
)

/**
 * Diamond Top-Up & VIP Mall Screen.
 *
 * Implements the exact two-page design from the reference screenshots:
 * - Header: Back arrow in cyan + "Diamond Top-Up & VIP Mall"
 * - Balance Cards: Diamond Balance (left) + Beans Balance (right)
 * - Section Title: "Instant Diamond Packages"
 * - Page 1: Real Diamond Top-Up packages with price buttons (Magenta Gradient) and secure verification flow.
 * - Page 2: Real Beans to Diamonds Exchange with Beans Required -> Diamonds + Bonus, and atomic exchange logic.
 * - Bottom Pagination: [<] [1] [2] [>] with page selection and responsive scroll.
 */
@Composable
fun DiamondTopUpAndVipMallScreen(
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val topSafePadding = rememberResponsiveTopBarPadding(extraTopSpacing = 10.dp)
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }

  // Current page state: 1 = Top-Up, 2 = Exchange
  var currentPage by remember { mutableIntStateOf(1) }

  // Observe updates from LiveRecordStorage
  val updateNotifier by LiveRecordStorage.updateNotifier.collectAsState()

  // Real balances loaded from storage/database
  var diamondBalance by remember(updateNotifier) {
    mutableStateOf(UserProfileStorage.getDiamondBalance(context, activeUserId))
  }
  var beansBalance by remember(updateNotifier) {
    mutableStateOf(UserProfileStorage.getBeansBalance(context, activeUserId))
  }

  val historicalTransactions = remember(updateNotifier, activeUserId) {
    com.example.ui.storage.StoreCenterStorage.getTransactionHistory(context, activeUserId)
  }

  BackHandler { onBack() }

  // Page 2 Packages (matching screenshot)
  val exchangePackages = remember {
    listOf(
      BeansExchangeItem("ex_100_a", 100, 50, 5),
      BeansExchangeItem("ex_200", 200, 100, 10),
      BeansExchangeItem("ex_500", 500, 250, 30),
      BeansExchangeItem("ex_1000", 1000, 500, 60),
      BeansExchangeItem("ex_2000", 2000, 1000, 120),
      BeansExchangeItem("ex_5000", 5000, 2500, 300),
      BeansExchangeItem("ex_100_b", 100, 50, 5)
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0E0424), Color(0xFF060112), Color(0xFF02000A))
        )
      )
      .testTag("diamond_topup_mall_screen")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = topSafePadding)
    ) {
      // -----------------------------------------------------------------------
      // 1. TOP HEADER: Back Arrow + Screen Title
      // -----------------------------------------------------------------------
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = Color(0xFF00E5FF),
          modifier = Modifier
            .size(28.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onBack
            )
            .testTag("diamond_mall_back_btn")
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
          text = "Diamond Center & Exchange",
          color = Color.White,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // -----------------------------------------------------------------------
      // 2. BALANCE CARDS (Diamonds on Left, Beans on Right)
      // -----------------------------------------------------------------------
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Left Card: DIAMONDS
        Surface(
          modifier = Modifier
            .weight(1f)
            .height(86.dp)
            .testTag("balance_card_diamonds"),
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFFF0F4FF),
          border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF80D8FF)))
          )
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // 3D Faceted Diamond Icon
            Canvas(modifier = Modifier.size(46.dp)) {
              draw3DFacetedDiamond(size.width)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(verticalArrangement = Arrangement.Center) {
              Text(
                text = VipSystem.formatCoins(diamondBalance),
                color = Color(0xFF0A0624),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
              )
              Text(
                text = "DIAMONDS",
                color = Color(0xFF5A4B8F),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              )
            }
          }
        }

        // Right Card: BEANS
        Surface(
          modifier = Modifier
            .weight(1f)
            .height(86.dp)
            .testTag("balance_card_beans"),
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFFF0F4FF),
          border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF80D8FF)))
          )
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // 3D Glossy Golden Bean Icon
            Canvas(modifier = Modifier.size(44.dp)) {
              draw3DGlossyGoldenBean(size.width)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(verticalArrangement = Arrangement.Center) {
              Text(
                text = VipSystem.formatCoins(beansBalance),
                color = Color(0xFF0A0624),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
              )
              Text(
                text = "BEANS",
                color = Color(0xFF5A4B8F),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // -----------------------------------------------------------------------
      // 3. SECTION TITLE
      // -----------------------------------------------------------------------
      Text(
        text = if (currentPage == 1) "Official Sellers & Transaction History" else "Beans to Diamonds Exchange",
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 18.dp)
      )

      Spacer(modifier = Modifier.height(12.dp))

      // -----------------------------------------------------------------------
      // 4. SCROLLABLE LIST (Page 1: Official Seller Notice & History, Page 2: Exchange)
      // -----------------------------------------------------------------------
      AnimatedContent(
        targetState = currentPage,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        label = "page_transition"
      ) { targetPage ->
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (targetPage == 1) {
            // ================= PAGE 1: OFFICIAL SELLERS & TRANSACTION HISTORY =================
            item {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("official_seller_notice_card"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF09062A),
                border = BorderStroke(
                  1.5.dp,
                  Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF7B2CBF)))
                )
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Text(
                    text = "Verified Diamond Top-Up Notice",
                    color = Color(0xFF00E5FF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "Direct self top-up is disabled for account security. Diamonds are credited exclusively by authorized Official Diamond Sellers or earned through Beans Exchange (Page 2).",
                    color = Color(0xFFD0D7E6),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                  )
                }
              }
            }

            item {
              Text(
                text = "Recent Transaction History (${historicalTransactions.size})",
                color = Color(0xFFFFD700),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
              )
            }

            if (historicalTransactions.isEmpty()) {
              item {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(16.dp),
                  color = Color(0xFF09062A),
                  border = BorderStroke(1.dp, Color(0xFF30363D))
                ) {
                  Text(
                    text = "No prior transactions recorded for ID $activeUserId.",
                    color = Color(0xFF8B949E),
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(16.dp)
                  )
                }
              }
            } else {
              items(historicalTransactions, key = { it.id }) { tx ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = Color(0xFF09062A),
                  border = BorderStroke(1.dp, Color(0xFF5A189A))
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${tx.itemName} (${tx.type})",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                      Text(
                        text = "${tx.category} • ${tx.validityText} • ${tx.status}",
                        color = Color(0xFF8B949E),
                        fontSize = 11.5.sp
                      )
                    }
                    Text(
                      text = "-${VipSystem.formatCoins(tx.diamondsSpent)} 💎",
                      color = Color(0xFF00E5FF),
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          } else {
            // ================= PAGE 2: BEANS TO DIAMONDS EXCHANGE =================
            items(exchangePackages, key = { it.id }) { pack ->
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("exchange_item_${pack.beansRequired}"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF09062A),
                border = BorderStroke(
                  1.5.dp,
                  Brush.linearGradient(
                    listOf(Color(0xFF0077FF), Color(0xFF7C4DFF), Color(0xFF0051FF))
                  )
                )
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  // Left: Golden Bean Badge + Beans Text
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1.1f)
                  ) {
                    // Golden rim badge
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E1303))
                        .border(1.5.dp, Color(0xFFFFB300), CircleShape),
                      contentAlignment = Alignment.Center
                    ) {
                      Canvas(modifier = Modifier.size(20.dp)) {
                        draw3DGlossyGoldenBean(size.width)
                      }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                      text = "${VipSystem.formatCoins(pack.beansRequired)} Beans",
                      color = Color.White,
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1
                    )
                  }

                  // Arrow ->
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(16.dp)
                  )

                  Spacer(modifier = Modifier.width(4.dp))

                  // Middle: Blue Diamond Badge + Diamond Text
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1.3f)
                  ) {
                    // Blue rim badge
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF03162C))
                        .border(1.5.dp, Color(0xFF00E5FF), CircleShape),
                      contentAlignment = Alignment.Center
                    ) {
                      Canvas(modifier = Modifier.size(20.dp)) {
                        draw3DFacetedDiamond(size.width)
                      }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                      Text(
                        text = "${VipSystem.formatCoins(pack.diamonds)} Diamonds",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                      )
                      Text(
                        text = "+${VipSystem.formatCoins(pack.bonus)} Bonus",
                        color = Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                      )
                    }
                  }

                  // Right: Exchange Button with Sync Icon
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(16.dp))
                      .background(
                        Brush.horizontalGradient(
                          colors = listOf(
                            Color(0xFFFF007F),
                            Color(0xFFE040FB)
                          )
                        )
                      )
                      .clickable {
                        // Real Atomic Beans to Diamonds Exchange Logic
                        val res = UserProfileStorage.exchangeBeansToDiamonds(
                          context = context,
                          beansRequired = pack.beansRequired,
                          diamondsEarned = pack.diamonds,
                          bonusDiamonds = pack.bonus,
                          userId = activeUserId
                        )
                        if (res.isSuccess) {
                          diamondBalance = res.newDiamondBalance
                          beansBalance = res.newBeansBalance
                          Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                        } else {
                          Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                        }
                      }
                      .padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = "Exchange",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
              }
            }
          }

          item {
            Spacer(modifier = Modifier.height(10.dp))
          }
        }
      }

      // -----------------------------------------------------------------------
      // 5. BOTTOM PAGINATION: [<] [1] [2] [>]
      // -----------------------------------------------------------------------
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = Color(0xFF080424),
          border = BorderStroke(1.5.dp, Color(0xFF1E88E5).copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            // Previous [<]
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable { if (currentPage > 1) currentPage-- },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "Previous Page",
                tint = if (currentPage > 1) Color.White else Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
              )
            }

            // Page 1 Button
            PaginationPageNumber(
              pageNumber = 1,
              isSelected = (currentPage == 1),
              onClick = { currentPage = 1 }
            )

            // Page 2 Button
            PaginationPageNumber(
              pageNumber = 2,
              isSelected = (currentPage == 2),
              onClick = { currentPage = 2 }
            )

            // Next [>]
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable { if (currentPage < 2) currentPage++ },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Next Page",
                tint = if (currentPage < 2) Color.White else Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Pagination single number button.
 */
@Composable
private fun PaginationPageNumber(
  pageNumber: Int,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .size(34.dp)
      .clip(CircleShape)
      .background(if (isSelected) Color(0xFF00B0FF) else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = "$pageNumber",
      color = if (isSelected) Color.White else Color(0xFF8F9EC5),
      fontSize = 14.sp,
      fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold
    )
  }
}

// ============================================================================
// VECTOR DRAWING HELPERS FOR 3D DIAMONDS & 3D GOLDEN BEANS
// ============================================================================

/**
 * Draws a 3D faceted bright blue diamond exactly matching the screenshot.
 */
private fun DrawScope.draw3DFacetedDiamond(dim: Float) {
  val cx = dim / 2f
  val cy = dim / 2f
  val w = dim * 0.88f
  val h = dim * 0.78f

  val topY = cy - h * 0.44f
  val tableY = cy - h * 0.16f
  val bottomY = cy + h * 0.48f

  val leftX = cx - w * 0.48f
  val rightX = cx + w * 0.48f
  val tableLeftX = cx - w * 0.28f
  val tableRightX = cx + w * 0.28f

  // 1. Crown / Top facets
  // Center table facet
  val tablePath = Path().apply {
    moveTo(tableLeftX, topY)
    lineTo(tableRightX, topY)
    lineTo(cx + w * 0.18f, tableY)
    lineTo(cx - w * 0.18f, tableY)
    close()
  }
  drawPath(
    path = tablePath,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFE0F7FA), Color(0xFF80DEEA), Color(0xFF00E5FF)),
      start = Offset(tableLeftX, topY),
      end = Offset(cx, tableY)
    )
  )

  // Top Left facet
  val topLeftPath = Path().apply {
    moveTo(leftX, tableY)
    lineTo(tableLeftX, topY)
    lineTo(cx - w * 0.18f, tableY)
    close()
  }
  drawPath(
    path = topLeftPath,
    color = Color(0xFF29B6F6)
  )

  // Top Right facet
  val topRightPath = Path().apply {
    moveTo(rightX, tableY)
    lineTo(tableRightX, topY)
    lineTo(cx + w * 0.18f, tableY)
    close()
  }
  drawPath(
    path = topRightPath,
    color = Color(0xFF0288D1)
  )

  // 2. Pavilion / Bottom facets
  // Center Lower Triangle
  val pavilionCenter = Path().apply {
    moveTo(cx - w * 0.18f, tableY)
    lineTo(cx + w * 0.18f, tableY)
    lineTo(cx, bottomY)
    close()
  }
  drawPath(
    path = pavilionCenter,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFF00E5FF), Color(0xFF0091EA), Color(0xFF0D47A1)),
      start = Offset(cx, tableY),
      end = Offset(cx, bottomY)
    )
  )

  // Pavilion Left
  val pavilionLeft = Path().apply {
    moveTo(leftX, tableY)
    lineTo(cx - w * 0.18f, tableY)
    lineTo(cx, bottomY)
    close()
  }
  drawPath(
    path = pavilionLeft,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFF00B0FF), Color(0xFF01579B))
    )
  )

  // Pavilion Right
  val pavilionRight = Path().apply {
    moveTo(rightX, tableY)
    lineTo(cx + w * 0.18f, tableY)
    lineTo(cx, bottomY)
    close()
  }
  drawPath(
    path = pavilionRight,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFF0277BD), Color(0xFF0A2472))
    )
  )

  // Specular gleam line on table
  drawLine(
    color = Color.White.copy(alpha = 0.85f),
    start = Offset(tableLeftX + 2.dp.toPx(), topY + 1.dp.toPx()),
    end = Offset(tableRightX - 2.dp.toPx(), topY + 1.dp.toPx()),
    strokeWidth = 1.5.dp.toPx(),
    cap = StrokeCap.Round
  )
}

/**
 * Draws a 3D glossy golden bean exactly matching the screenshot.
 */
private fun DrawScope.draw3DGlossyGoldenBean(dim: Float) {
  val cx = dim / 2f
  val cy = dim / 2f
  val w = dim * 0.84f
  val h = dim * 0.60f

  val bx = cx - w * 0.5f
  val by = cy - h * 0.5f

  // Kidney/Bean organic smooth path
  val beanPath = Path().apply {
    moveTo(bx + w * 0.22f, by)
    cubicTo(bx + w * 0.65f, by - 2.dp.toPx(), bx + w * 0.95f, by + h * 0.25f, bx + w, by + h * 0.65f)
    cubicTo(bx + w * 0.98f, by + h * 0.95f, bx + w * 0.65f, by + h * 1.05f, bx + w * 0.35f, by + h * 0.88f)
    cubicTo(bx + w * 0.10f, by + h * 0.72f, bx, by + h * 0.45f, bx + w * 0.05f, by + h * 0.20f)
    cubicTo(bx + w * 0.08f, by + h * 0.05f, bx + w * 0.15f, by, bx + w * 0.22f, by)
    close()
  }

  // 1. Dark warm amber shadow rim
  drawPath(
    path = beanPath,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFFFD54F), Color(0xFFFFB300), Color(0xFFE65100)),
      start = Offset(bx, by),
      end = Offset(bx + w, by + h)
    )
  )

  // 2. Glossy inner surface
  val innerPath = Path().apply {
    val pad = 2.dp.toPx()
    val iw = w - pad * 2f
    val ih = h - pad * 2f
    val ix = bx + pad
    val iy = by + pad
    moveTo(ix + iw * 0.22f, iy)
    cubicTo(ix + iw * 0.65f, iy - 1.dp.toPx(), ix + iw * 0.95f, iy + ih * 0.25f, ix + iw, iy + ih * 0.65f)
    cubicTo(ix + iw * 0.98f, iy + ih * 0.95f, ix + iw * 0.65f, iy + ih * 1.05f, ix + iw * 0.35f, iy + ih * 0.88f)
    cubicTo(ix + iw * 0.10f, iy + ih * 0.72f, ix, iy + ih * 0.45f, ix + iw * 0.05f, iy + ih * 0.20f)
    cubicTo(ix + iw * 0.08f, iy + ih * 0.05f, ix + iw * 0.15f, iy, ix + iw * 0.22f, iy)
    close()
  }
  drawPath(
    path = innerPath,
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF9C4), Color(0xFFFFD700), Color(0xFFFF8F00)),
      center = Offset(cx - 3.dp.toPx(), cy - 3.dp.toPx()),
      radius = w * 0.60f
    )
  )

  // 3. Specular gloss crescent on top curve
  val glossPath = Path().apply {
    moveTo(bx + w * 0.30f, by + 3.dp.toPx())
    quadraticTo(bx + w * 0.65f, by + 2.dp.toPx(), bx + w * 0.82f, by + h * 0.35f)
    quadraticTo(bx + w * 0.65f, by + 6.dp.toPx(), bx + w * 0.30f, by + 5.dp.toPx())
    close()
  }
  drawPath(
    path = glossPath,
    color = Color.White.copy(alpha = 0.75f)
  )
}
