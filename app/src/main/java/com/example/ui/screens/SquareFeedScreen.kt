package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erlive.app.R
import com.example.ui.components.PriyaBrandedAsyncImage
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPaginationFooter
import com.example.ui.components.PriyaPullToRefreshBox
import com.example.ui.components.PriyaSectionLoadingState
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.storage.FeedComment
import com.example.ui.storage.LocalFeatureStorage
import com.example.ui.storage.LocalFeedPost
import com.example.ui.storage.LocalFeedStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.theme.LiveRed
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SquareFeedScreen(
  onAddNewPost: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  var selectedTab by remember { mutableStateOf("Post") }
  var showSearchBar by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var commentingPost by remember { mutableStateOf<LocalFeedPost?>(null) }

  val feedUpdateSignal by LocalFeedStorage.feedUpdateSignal.collectAsState()
  val followUpdateSignal by SocialAgencyStorage.followUpdateSignal.collectAsState()
  var posts by remember(feedUpdateSignal) {
    mutableStateOf(LocalFeatureStorage.getFeedPosts(context))
  }
  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsStateWithLifecycle()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.DISCOVER_SQUARE] ?: com.example.ui.loading.ScreenLoadState()
  var visibleLimit by remember { mutableIntStateOf(15) }

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.DISCOVER_SQUARE,
      hasCachedData = posts.isNotEmpty(),
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        delay(180L)
        val refreshed = LocalFeatureStorage.getFeedPosts(context)
        posts = refreshed
        PriyaLoadingManager.Global.completeScreenLoad(
          screenKey = PriyaLoadingScreens.DISCOVER_SQUARE,
          hasMore = refreshed.size > visibleLimit
        )
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.DISCOVER_SQUARE, t)
      }
    }
  }

  LaunchedEffect(Unit) {
    LocalFeedStorage.ensureLoaded(context)
    posts = LocalFeatureStorage.getFeedPosts(context)
    triggerRefresh(isUserRefresh = false)
  }

  DisposableEffect(Unit) {
    LocalFeedStorage.ensureLoaded(context)
    posts = LocalFeatureStorage.getFeedPosts(context)
    onDispose { }
  }

  val filteredPosts = remember(posts, selectedTab, searchQuery) {
    val q = searchQuery.trim().lowercase()
    posts.filter { post ->
      val typeMatches = when (selectedTab) {
        "Video" -> post.postType.equals("Video", ignoreCase = true)
        "Caption" -> post.postType.equals("Caption", ignoreCase = true)
        else -> !post.postType.equals("Video", ignoreCase = true) &&
          !post.postType.equals("Caption", ignoreCase = true)
      }
      val queryMatches = q.isBlank() ||
        post.caption.lowercase().contains(q) ||
        post.authorName.lowercase().contains(q)
      typeMatches && queryMatches
    }
  }

  val displayedPosts = remember(filteredPosts, visibleLimit) { filteredPosts.take(visibleLimit) }
  val topSafePadding = com.example.ui.components.rememberResponsiveTopBarPadding(extraTopSpacing = 8.dp)

  PriyaPullToRefreshBox(
    isRefreshing = screenLoadState.isRefreshing,
    onRefresh = { triggerRefresh(isUserRefresh = true) },
    modifier = modifier.fillMaxSize().testTag("square_feed_screen")
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topSafePadding, bottom = 90.dp)
    ) {
      // 1. Top Header: Exact User-Provided Discover Neon Bar (Post | Video | Caption | Search | +)
      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          ExactDiscoverTopBar(
            selectedTab = selectedTab,
            showSearchBar = showSearchBar,
            onTabSelected = { selectedTab = it },
            onToggleSearch = {
              showSearchBar = !showSearchBar
              if (!showSearchBar) searchQuery = ""
            },
            onAddNewPost = onAddNewPost
          )

          AnimatedVisibility(visible = showSearchBar) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = {
                Text("Search $selectedTab by caption or user...", color = TextMuted, fontSize = 12.5.sp)
              },
              singleLine = true,
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = NeonCyan)
                  }
                }
              },
              shape = RoundedCornerShape(16.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = NeonPink.copy(alpha = 0.55f),
                focusedContainerColor = Color(0xFF1A0133),
                unfocusedContainerColor = Color(0xFF140026)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .testTag("feed_search_input")
            )
          }

          Spacer(modifier = Modifier.height(14.dp))
        }
      }

      screenLoadState.error?.let { loadErr ->
        item {
          PriyaLoadErrorBanner(
            error = loadErr,
            onRetry = { triggerRefresh(isUserRefresh = true) }
          )
        }
      }

      // 2. Real-Time Filtered Feed Posts (renders clean empty background when no posts exist)
      if (screenLoadState.isInitialLoading && filteredPosts.isEmpty()) {
        item {
          PriyaSectionLoadingState(label = "Loading community posts...")
        }
      } else if (filteredPosts.isNotEmpty()) {
        items(displayedPosts, key = { it.postId }) { post ->
          SquareFeedCard(
            post = post,
            currentUserId = activeUserId,
            followSignal = followUpdateSignal,
            onOpenComments = { commentingPost = post },
            modifier = Modifier.testTag("feed_card_${post.postId}")
          )
          Spacer(modifier = Modifier.height(16.dp))
        }

        if (filteredPosts.size > visibleLimit || screenLoadState.isLoadingMore) {
          item {
            PriyaPaginationFooter(
              isLoadingMore = screenLoadState.isLoadingMore,
              hasMore = filteredPosts.size > visibleLimit,
              onLoadMore = {
                if (PriyaLoadingManager.Global.beginLoadMore(PriyaLoadingScreens.DISCOVER_SQUARE)) {
                  coroutineScope.launch {
                    delay(220L)
                    visibleLimit += 15
                    PriyaLoadingManager.Global.completeLoadMore(
                      PriyaLoadingScreens.DISCOVER_SQUARE,
                      hasMore = filteredPosts.size > visibleLimit
                    )
                  }
                }
              }
            )
          }
        }
      }
    }
  }

  commentingPost?.let { targetPost ->
    FeedCommentsDialog(
      post = targetPost,
      currentUserId = activeUserId,
      onDismiss = { commentingPost = null }
    )
  }
}

@Composable
fun SquareFeedCard(
  post: LocalFeedPost,
  currentUserId: String,
  followSignal: Long = 0L,
  onOpenComments: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val isLikedByMe = post.likedUsers[currentUserId] == true
  var localLiked by remember(post.postId, isLikedByMe) { mutableStateOf(isLikedByMe) }
  var localLikesCount by remember(post.postId, post.likeCount) { mutableIntStateOf(post.likeCount) }
  var isBookmarked by remember { mutableStateOf(false) }

  val isAuthorSelf = post.authorId.isBlank() || post.authorId == currentUserId
  var isFollowingAuthor by remember(post.authorId, currentUserId, followSignal) {
    mutableStateOf(
      if (isAuthorSelf) false
      else SocialAgencyStorage.isFollowing(context, currentUserId, post.authorId)
    )
  }

  val relativeTime = remember(post.timestamp) {
    try {
      DateUtils.getRelativeTimeSpanString(
        post.timestamp,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE
      ).toString()
    } catch (_: Exception) {
      "Recent"
    }
  }

  val resolvedAvatar = remember(post.authorAvatarUri, post.authorId) {
    LocalImageStorage.resolveImageModel(
      context = context,
      candidateUri = post.authorAvatarUri,
      imageType = LocalImageStorage.ImageType.PROFILE,
      entityId = post.authorId,
      defaultFallbackRes = R.drawable.img_profile_max
    )
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = 1.8.dp,
        brush = Brush.verticalGradient(
          listOf(
            NeonPink,
            Color(0xFF8A00D4),
            NeonCyan.copy(alpha = 0.8f)
          )
        ),
        shape = RoundedCornerShape(18.dp)
      )
      .background(
        Brush.verticalGradient(
          listOf(
            Color(0xFF1A0133),
            Color(0xFF0F0022)
          )
        )
      )
      .padding(14.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Header: Profile picture + Username + Level + Follow button + Type tag
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        PriyaBrandedAsyncImage(
          model = resolvedAvatar,
          contentDescription = post.authorName,
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .border(1.5.dp, NeonCyan, CircleShape),
          contentScale = ContentScale.Crop,
          fallbackRes = R.drawable.img_profile_max
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = post.authorName.ifBlank { "Priya User" },
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )

            // Level Pill
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.horizontalGradient(listOf(NeonGold, Color(0xFFFF9100))))
                .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
              Text(
                text = "Lv.${post.authorLevel.coerceAtLeast(1)}",
                color = Color.Black,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
              )
            }
          }

          Text(
            text = relativeTime,
            color = TextMuted,
            fontSize = 11.sp
          )
        }

        if (!isAuthorSelf) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(
                if (isFollowingAuthor) Color(0xFF059669) else NeonPink
              )
              .clickable {
                if (isFollowingAuthor) {
                  SocialAgencyStorage.unfollowUser(context, currentUserId, post.authorId)
                  isFollowingAuthor = false
                } else {
                  SocialAgencyStorage.followUser(context, currentUserId, post.authorId)
                  isFollowingAuthor = true
                }
              }
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .testTag("feed_follow_btn_${post.postId}"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Icon(
                imageVector = if (isFollowingAuthor) Icons.Filled.Check else Icons.Filled.Add,
                contentDescription = if (isFollowingAuthor) "Following" else "Follow",
                tint = Color.White,
                modifier = Modifier.size(12.dp)
              )
              Text(
                text = if (isFollowingAuthor) "Following" else "Follow",
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
          Spacer(modifier = Modifier.width(6.dp))
        }

        // Post Type Tag
        if (post.postType.isNotBlank()) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
              .background(Color(0xFF1B0033))
              .padding(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Text(
              text = post.postType,
              color = NeonCyan,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // Caption Text
      if (post.caption.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = post.caption,
          color = Color.White.copy(alpha = 0.95f),
          fontSize = if (post.postType.equals("Caption", ignoreCase = true)) 16.sp else 14.sp,
          fontWeight = if (post.postType.equals("Caption", ignoreCase = true)) FontWeight.SemiBold else FontWeight.Normal,
          lineHeight = 21.sp
        )
      }

      // Media Preview Box (Video player or Photo preview)
      if (!post.mediaUri.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        if (post.postType.equals("Video", ignoreCase = true)) {
          FeedVideoPlayerBox(
            mediaUri = post.mediaUri.orEmpty(),
            postId = post.postId
          )
        } else {
          val resolvedMedia = remember(post.mediaUri) {
            LocalImageStorage.resolveImageModel(
              context = context,
              candidateUri = post.mediaUri,
              imageType = LocalImageStorage.ImageType.ROOM_COVER,
              entityId = post.postId,
              defaultFallbackRes = R.drawable.bg_party_scenic
            )
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1.35f)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF1E013A))
          ) {
            PriyaBrandedAsyncImage(
              model = resolvedMedia,
              contentDescription = "Post image",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
              fallbackRes = R.drawable.bg_party_scenic
            )
          }
        }
      }

      // Interactive Action Bar: Like, Comment, Share, Bookmark
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
          // Heart / Like
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clickable {
                val willLike = !localLiked
                localLiked = willLike
                localLikesCount = if (willLike) localLikesCount + 1 else (localLikesCount - 1).coerceAtLeast(0)
                LocalFeatureStorage.toggleLikePost(context, post.postId, currentUserId)
              }
              .testTag("feed_like_btn_${post.postId}")
          ) {
            Icon(
              imageVector = if (localLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
              contentDescription = "Like",
              tint = if (localLiked) LiveRed else Color.White,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "$localLikesCount",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }

          // Comment
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clickable { onOpenComments?.invoke() }
              .testTag("feed_comment_btn_${post.postId}")
          ) {
            Icon(
              imageVector = Icons.Filled.ChatBubbleOutline,
              contentDescription = "Comments",
              tint = NeonCyan,
              modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "${post.commentCount}",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium
            )
          }

          // Share
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = "Share",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
              .size(19.dp)
              .clickable {
                val shareBody = buildString {
                  append(post.authorName.ifBlank { "Priya Live" })
                  if (post.caption.isNotBlank()) {
                    append(": ")
                    append(post.caption)
                  }
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                runCatching {
                  context.startActivity(Intent.createChooser(intent, "Share ${post.postType}"))
                }.onFailure {
                  Toast.makeText(context, "Unable to open share chooser", Toast.LENGTH_SHORT).show()
                }
              }
              .testTag("feed_share_btn_${post.postId}")
          )
        }

        // Bookmark
        Icon(
          imageVector = Icons.Filled.Bookmark,
          contentDescription = "Bookmark",
          tint = if (isBookmarked) NeonPinkBright else Color.White.copy(alpha = 0.5f),
          modifier = Modifier
            .size(20.dp)
            .clickable { isBookmarked = !isBookmarked }
        )
      }
    }
  }
}

@Composable
private fun FeedVideoPlayerBox(
  mediaUri: String,
  postId: String
) {
  var isPlaying by remember(postId) { mutableStateOf(false) }
  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

  DisposableEffect(postId) {
    onDispose {
      try {
        videoViewRef?.stopPlayback()
      } catch (_: Throwable) {}
      videoViewRef = null
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(1.35f)
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF0A0016))
      .clickable {
        val vv = videoViewRef ?: return@clickable
        if (isPlaying) {
          vv.pause()
          isPlaying = false
        } else {
          vv.start()
          isPlaying = true
        }
      }
      .testTag("feed_video_player_$postId"),
    contentAlignment = Alignment.Center
  ) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { ctx ->
        VideoView(ctx).apply {
          setVideoURI(Uri.parse(mediaUri))
          setOnCompletionListener { isPlaying = false }
          setOnPreparedListener { mp ->
            mp.isLooping = false
            seekTo(1)
          }
          setOnErrorListener { _, _, _ ->
            isPlaying = false
            true
          }
          videoViewRef = this
        }
      }
    )

    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(Color(0x99000000))
        .border(1.2.dp, NeonCyan, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
        contentDescription = if (isPlaying) "Pause Video" else "Play Video",
        tint = Color.White,
        modifier = Modifier.size(26.dp)
      )
    }
  }
}

@Composable
private fun FeedCommentsDialog(
  post: LocalFeedPost,
  currentUserId: String,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val currentProfile = remember(currentUserId) {
    UserProfileStorage.getProfileForUser(context, currentUserId)
  }
  var comments by remember(post.postId) {
    mutableStateOf(LocalFeedStorage.getComments(context, post.postId))
  }
  var draft by remember { mutableStateOf("") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = Color(0xFF140129),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .testTag("feed_comments_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Comments (${comments.size})",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close comments", tint = Color.White)
          }
        }

        if (comments.isEmpty()) {
          Text(
            text = "No comments yet. Be the first to comment!",
            color = TextMuted,
            fontSize = 12.5.sp,
            modifier = Modifier.padding(vertical = 12.dp)
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            items(comments, key = { it.commentId }) { item: FeedComment ->
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFF210542))
                  .padding(horizontal = 10.dp, vertical = 8.dp)
              ) {
                Text(
                  text = item.authorName,
                  color = NeonCyan,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = item.text,
                  color = Color.White,
                  fontSize = 13.sp
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = { Text("Write a comment...", color = TextMuted, fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = NeonCyan,
              unfocusedBorderColor = NeonPink.copy(alpha = 0.5f)
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("feed_comment_input")
          )
          IconButton(
            onClick = {
              val added = LocalFeedStorage.addComment(
                context = context,
                postId = post.postId,
                authorId = currentUserId,
                authorName = currentProfile.username.ifBlank { "User" },
                authorAvatarUri = currentProfile.profileImageUri,
                text = draft
              )
              if (added != null) {
                draft = ""
                comments = LocalFeedStorage.getComments(context, post.postId)
              }
            },
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(NeonCyan)
              .testTag("feed_comment_send_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = Color.Black)
          }
        }
      }
    }
  }
}

@Composable
private fun ExactDiscoverTopBar(
  selectedTab: String,
  showSearchBar: Boolean,
  onTabSelected: (String) -> Unit,
  onToggleSearch: () -> Unit,
  onAddNewPost: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 50.dp)
      .aspectRatio(6.9116f)
  ) {
    Image(
      painter = painterResource(id = R.drawable.bar_discover_top_nav),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.fillMaxSize()
    )

    Row(modifier = Modifier.fillMaxSize()) {
      DiscoverBarHotspot(
        contentDescription = "Post",
        tag = "feed_tab_post",
        isActive = selectedTab == "Post",
        showIndicator = false,
        onClick = { onTabSelected("Post") },
        modifier = Modifier.weight(0.228f)
      )
      DiscoverBarHotspot(
        contentDescription = "Video",
        tag = "feed_tab_video",
        isActive = selectedTab == "Video",
        showIndicator = selectedTab == "Video",
        onClick = { onTabSelected("Video") },
        modifier = Modifier.weight(0.230f)
      )
      DiscoverBarHotspot(
        contentDescription = "Caption",
        tag = "feed_tab_caption",
        isActive = selectedTab == "Caption",
        showIndicator = selectedTab == "Caption",
        onClick = { onTabSelected("Caption") },
        modifier = Modifier.weight(0.281f)
      )
      DiscoverBarHotspot(
        contentDescription = "Search",
        tag = "feed_search_toggle_btn",
        isActive = showSearchBar,
        showIndicator = showSearchBar,
        onClick = onToggleSearch,
        modifier = Modifier.weight(0.127f)
      )
      DiscoverBarHotspot(
        contentDescription = "Add Post",
        tag = "feed_add_post_btn",
        isActive = false,
        showIndicator = false,
        onClick = onAddNewPost,
        modifier = Modifier.weight(0.134f)
      )
    }
  }
}

@Composable
private fun DiscoverBarHotspot(
  contentDescription: String,
  tag: String,
  isActive: Boolean,
  showIndicator: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val overlayAlpha by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.18f
      isActive -> 0.10f
      else -> 0f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "discover_hotspot_alpha_$tag"
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .semantics {
        this.contentDescription = contentDescription
        this.role = Role.Button
      }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .testTag(tag),
    contentAlignment = Alignment.BottomCenter
  ) {
    if (overlayAlpha > 0f && showIndicator) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 4.dp, vertical = 6.dp)
          .clip(RoundedCornerShape(50))
          .background(NeonCyan.copy(alpha = overlayAlpha))
      )
    } else if (isPressed) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 4.dp, vertical = 6.dp)
          .clip(RoundedCornerShape(50))
          .background(Color.White.copy(alpha = overlayAlpha))
      )
    }
    if (showIndicator) {
      Box(
        modifier = Modifier
          .padding(bottom = 5.dp)
          .fillMaxWidth(0.62f)
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(
            Brush.horizontalGradient(
              listOf(Color.Transparent, NeonCyan, Color.Transparent)
            )
          )
      )
    }
  }
}
