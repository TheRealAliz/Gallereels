@file:androidx.annotation.OptIn(UnstableApi::class)

package com.tamadon.gallereels

import android.content.Intent
import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeedScreen(
    items: List<MediaEntry>,
    startIndex: Int,
    settings: AppSettings,
    favorites: Set<String>,
    paused: Boolean,
    muted: Boolean,
    onToggleMute: () -> Unit,
    onPageSettled: (Int) -> Unit,
    onLike: (MediaEntry) -> Unit,
    onToggleFavorite: (MediaEntry) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, maxOf(items.size - 1, 0))
    ) { items.size }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val context = LocalContext.current

    // فقط یک پخش‌کننده و در نتیجه فقط یک دیکودر ویدیو برای کل فید.
    // قبلاً هر صفحهٔ پیش‌بارگذاری‌شده پخش‌کنندهٔ خودش را می‌ساخت و روی
    // دستگاه‌های کم‌حافظه heap پر می‌شد و برنامه در MediaCodec کرش می‌کرد.
    val player = remember {
        runCatching {
            val renderers = DefaultRenderersFactory(context).setEnableDecoderFallback(true)
            ExoPlayer.Builder(context, renderers).build().apply { playWhenReady = false }
        }.getOrNull()
    }

    DisposableEffect(player) {
        onDispose {
            // آزادسازی کامل هنگام خروج از فید
            runCatching {
                player?.stop()
                player?.clearMediaItems()
                player?.release()
            }
        }
    }

    val currentItem = items.getOrNull(pagerState.currentPage)

    // صفحهٔ ویدیویی که پخش‌کننده به آن وصل است. تا وقتی مورد جدید واقعاً
    // در پخش‌کننده جایگزین نشده، صفحهٔ تازه به پخش‌کننده وصل نمی‌شود؛ این
    // کار از نمایش فریم ویدیوی قبلی به‌عنوان کاور ویدیوی بعدی جلوگیری
    // می‌کند.
    var activeVideoKey by remember { mutableStateOf<String?>(null) }

    val currentItemState = rememberUpdatedState(currentItem)

    DisposableEffect(player) {
        val p = player ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val key = mediaItem?.localConfiguration?.tag as? String
                if (key != null && key == currentItemState.value?.key) {
                    activeVideoKey = key
                }
            }
        }
        p.addListener(listener)
        onDispose { p.removeListener(listener) }
    }

    LaunchedEffect(player, currentItem?.key) {
        val p = player ?: return@LaunchedEffect
        val item = currentItem

        // ابتدا دیکودر قبلی آزاد می‌شود و سپس مورد جدید در پخش‌کننده
        // قرار می‌گیرد. اتصال سطح تصویر فقط پس از onMediaItemTransition
        // انجام می‌شود (پایین‌تر).
        p.stop()
        p.clearMediaItems()

        if (item != null && item.kind == MediaKind.VIDEO) {
            p.setMediaItem(
                MediaItem.Builder()
                    .setUri(item.uri)
                    .setTag(item.key)
                    .build()
            )
            p.prepare()
        } else {
            activeVideoKey = null
        }
    }

    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { onPageSettled(it) }
    }

    val goNext: () -> Unit = {
        scope.launch {
            if (items.size > 1) {
                val n = pagerState.currentPage + 1
                if (n >= items.size) pagerState.scrollToPage(0) else pagerState.animateScrollToPage(n)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            key = { items[it].key },
        ) { page ->
            val item = items[page]
            val current = pagerState.currentPage
            ReelPage(
                item = item,
                isCurrent = page == current,
                player = if (page == current && activeVideoKey == item.key) player else null,
                settings = settings,
                paused = paused,
                muted = muted,
                canAdvance = items.size > 1,
                isFavorite = item.key in favorites,
                onToggleMute = onToggleMute,
                onLike = { onLike(item) },
                onToggleFavorite = { onToggleFavorite(item) },
                onNext = goNext,
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${pagerState.currentPage + 1} / ${items.size}",
                color = Color(0xCCFFFFFF),
                fontSize = 13.sp,
            )
            Spacer(Modifier.weight(1f))
            RoundButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ReelPage(
    item: MediaEntry,
    isCurrent: Boolean,
    player: ExoPlayer?,
    settings: AppSettings,
    paused: Boolean,
    muted: Boolean,
    canAdvance: Boolean,
    isFavorite: Boolean,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onToggleFavorite: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    var userPaused by remember { mutableStateOf(false) }
    var showHeart by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    var boosting by remember { mutableStateOf(false) }
    var seekHint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            userPaused = false
            boosting = false
            seekHint = null
        }
    }
    LaunchedEffect(showHeart) {
        if (showHeart) {
            delay(650)
            showHeart = false
        }
    }
    LaunchedEffect(seekHint) {
        if (seekHint != null) {
            delay(700)
            seekHint = null
        }
    }

    val likeCb by rememberUpdatedState(onLike)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.key, isCurrent, item.kind, player) {
                detectTapGestures(
                    // نگه داشتن سمت راست = پخش با سرعت ۲x تا لحظهٔ رها کردن
                    onPress = { offset ->
                        if (item.kind == MediaKind.VIDEO && isCurrent && player != null &&
                            offset.x > size.width * 0.5f
                        ) {
                            val releasedEarly = withTimeoutOrNull(
                                viewConfiguration.longPressTimeoutMillis
                            ) { tryAwaitRelease() }
                            if (releasedEarly == null) {
                                boosting = true
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    boosting = false
                                }
                            }
                        }
                    },
                    // بدون این، نگه داشتن در پایان به‌جای مکث، یک تپ حساب می‌شود.
                    onLongPress = { },
                    onTap = { userPaused = !userPaused },
                    onDoubleTap = { offset ->
                        if (item.kind == MediaKind.VIDEO && isCurrent && player != null) {
                            val delta = when {
                                offset.x < size.width * 0.4f -> -5_000L
                                offset.x > size.width * 0.6f -> 5_000L
                                else -> 0L
                            }
                            if (delta != 0L) {
                                seekBy(player, delta)
                                seekHint = if (delta < 0) "۵ ثانیه عقب" else "۵ ثانیه جلو"
                            } else {
                                likeCb()
                                showHeart = true
                            }
                        } else {
                            likeCb()
                            showHeart = true
                        }
                    },
                )
            }
    ) {
        if (item.kind == MediaKind.VIDEO) {
            VideoContent(
                item = item,
                isCurrent = isCurrent,
                player = player,
                speedBoost = boosting,
                settings = settings,
                paused = paused || userPaused,
                muted = muted,
                loopVideo = settings.videoEnd == VideoEnd.LOOP || !canAdvance,
                onEnded = onNext,
            )
        } else {
            ImageContent(
                item = item,
                isCurrent = isCurrent,
                settings = settings,
                paused = paused || userPaused,
                onFinished = onNext,
            )
        }

        // سایه پایین صفحه برای خوانایی متن
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(220.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
        )

        if (settings.showInfo) {
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 80.dp, bottom = 40.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDetails = true }
                    .padding(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.size(6.dp))
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = "جزئیات",
                        tint = Color(0xAAFFFFFF),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = "📁 " + item.folderName,
                    color = Color(0xCCFFFFFF),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 12.dp, bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RoundButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "علاقه‌مندی",
                    tint = if (isFavorite) Color(0xFFFF3B5C) else Color.White,
                )
            }
            RoundButton(
                onClick = {
                    runCatching {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = if (item.kind == MediaKind.VIDEO) "video/*" else "image/*"
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, null))
                    }
                }
            ) {
                Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری", tint = Color.White)
            }
            if (item.kind == MediaKind.VIDEO) {
                RoundButton(onClick = onToggleMute) {
                    Icon(
                        painter = painterResource(
                            if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume_up
                        ),
                        contentDescription = if (muted) "باصدا کردن" else "بی‌صدا کردن",
                        tint = Color.White,
                    )
                }
            }
        }

        if (userPaused && isCurrent) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color(0xCCFFFFFF),
                modifier = Modifier.align(Alignment.Center).size(80.dp),
            )
        }

        seekHint?.let { hint ->
            Text(
                text = hint,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }

        if (boosting) {
            Text(
                text = "پخش ۲ برابر",
                color = Color(0xFF0E0E10),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 52.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xEEFFFFFF))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        AnimatedVisibility(
            visible = showHeart,
            enter = scaleIn(initialScale = 0.4f) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF3B5C),
                modifier = Modifier.size(110.dp),
            )
        }
    }

    if (showDetails) {
        MediaDetailsSheet(item = item, onDismiss = { showDetails = false })
    }
}

@Composable
private fun VideoContent(
    item: MediaEntry,
    isCurrent: Boolean,
    player: ExoPlayer?,
    speedBoost: Boolean,
    settings: AppSettings,
    paused: Boolean,
    muted: Boolean,
    loopVideo: Boolean,
    onEnded: () -> Unit,
) {
    var failed by remember(item.key) { mutableStateOf(false) }
    var progress by remember(item.key) { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val endedCb by rememberUpdatedState(onEnded)
    val currentCb by rememberUpdatedState(isCurrent)
    val context = LocalContext.current

    // فقط صفحه‌ای که روی نمایشگر است به پخش‌کننده گوش می‌دهد.
    DisposableEffect(player, isCurrent, item.key) {
        val p = player
        if (p == null || !isCurrent) return@DisposableEffect onDispose { }
        failed = false
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && currentCb) endedCb()
            }

            override fun onPlayerError(error: PlaybackException) {
                failed = true
            }
        }
        p.addListener(listener)
        onDispose {
            // شنونده پیش از تغییر مورد بعدی حذف می‌شود تا رویداد دیرهنگام به کد مرده نرسد.
            p.removeListener(listener)
        }
    }

    LaunchedEffect(player, isCurrent, paused, speedBoost) {
        // فقط صفحهٔ جاری اجازهٔ پخش دارد؛ صفحات همسایه نباید پخش‌کننده را متوقف کنند.
        // نگه داشتن سمت راست، ویدیوی متوقف‌شده را هم موقتاً پخش می‌کند.
        if (isCurrent) player?.playWhenReady = !paused || speedBoost
    }

    LaunchedEffect(player, muted, settings.speed, loopVideo, speedBoost) {
        val p = player ?: return@LaunchedEffect
        p.volume = if (muted) 0f else 1f
        // نگه داشتن سمت راست، پخش را موقتاً ۲ برابر می‌کند.
        p.setPlaybackSpeed(if (speedBoost) 2f else settings.speed.coerceIn(0.25f, 4f))
        p.repeatMode = if (loopVideo) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            !muted,
        )
    }

    LaunchedEffect(player, isCurrent) {
        val p = player ?: return@LaunchedEffect
        while (isCurrent) {
            if (!dragging) {
                val d = p.duration
                progress = if (d > 0) (p.currentPosition.toFloat() / d).coerceIn(0f, 1f) else 0f
            }
            delay(100)
        }
    }

    Box(Modifier.fillMaxSize()) {
        // کاور: فریم اول همان ویدیو. پخش‌کننده روی آن قرار می‌گیرد و پس از
        // آماده شدن، کاور را می‌پوشاند؛ بنابراین هنگام کشیدن فید نه فریم
        // ویدیوی قبلی و نه صفحهٔ سیاه دیده می‌شود.
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(item.uri)
                // کاور فقط برای لحظهٔ جابه‌جایی است؛ 540×960 حافظهٔ کمتری می‌گیرد.
                .size(540, 960)
                .videoFrameMillis(0L)
                .build(),
            contentDescription = null,
            contentScale = if (settings.fillScreen) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.player_texture, null, false) as PlayerView)
                    .apply {
                        // هنگام جدا شدن از پخش‌کننده، آخرین فریم روی صفحه می‌ماند
                        // تا هنگام کشیدن فید، صفحه سیاه نشود.
                        setKeepContentOnPlayerReset(true)
                    }
            },
            update = { v ->
                // پخش‌کننده فقط به صفحهٔ روی نمایشگر وصل می‌شود.
                v.player = if (isCurrent) player else null
                v.resizeMode = if (settings.fillScreen) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            onRelease = { v -> v.player = null },
        )

        if (failed) {
            Text(
                "این ویدیو پخش نشد",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        SeekBar(
            progress = progress,
            onDrag = { f ->
                dragging = true
                progress = f
            },
            onCommit = { f ->
                runCatching {
                    val d = player?.duration ?: C.TIME_UNSET
                    if (d > 0) player?.seekTo((d * f).toLong())
                }
                progress = f
                dragging = false
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars),
        )
    }
}

@Composable
private fun SeekBar(
    progress: Float,
    onDrag: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var active by remember { mutableStateOf(false) }
    val dragCb by rememberUpdatedState(onDrag)
    val commitCb by rememberUpdatedState(onCommit)

    Box(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    commitCb((off.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                var frac = 0f
                detectHorizontalDragGestures(
                    onDragStart = { off ->
                        active = true
                        frac = (off.x / size.width).coerceIn(0f, 1f)
                        dragCb(frac)
                    },
                    onDragEnd = {
                        active = false
                        commitCb(frac)
                    },
                    onDragCancel = {
                        active = false
                        commitCb(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        dragCb(frac)
                    },
                )
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        val h = if (active) 6.dp else 3.dp
        Box(Modifier.fillMaxWidth().height(h).background(Color(0x55FFFFFF)))
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(h).background(Color.White))
    }
}

@Composable
private fun ImageContent(
    item: MediaEntry,
    isCurrent: Boolean,
    settings: AppSettings,
    paused: Boolean,
    onFinished: () -> Unit,
) {
    val finishedCb by rememberUpdatedState(onFinished)
    val auto = settings.autoAdvanceImages
    val seconds = settings.imageSeconds.coerceIn(1, 60)
    val timer = remember { Animatable(0f) }

    LaunchedEffect(isCurrent) {
        if (!isCurrent) timer.snapTo(0f)
    }

    LaunchedEffect(isCurrent, paused, auto, seconds) {
        if (isCurrent && auto && !paused) {
            while (true) {
                val remaining = ((1f - timer.value) * seconds * 1000).toInt()
                    .coerceAtLeast(1)
                timer.animateTo(1f, tween(remaining, easing = LinearEasing))
                finishedCb()
                timer.snapTo(0f)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = item.uri,
            contentDescription = item.name,
            contentScale = if (settings.fillScreen) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        if (auto) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x55FFFFFF))
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .fillMaxWidth(timer.value.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun RoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color(0x55000000))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** پنل جزئیات که با زدن روی نام فایل از پایین باز می‌شود. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaDetailsSheet(item: MediaEntry, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF18181B),
        contentColor = Color(0xFFF2F2F2),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 32.dp)
            ) {
                Text(
                    "جزئیات فایل",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))

                DetailRow("نام فایل", item.name)
                DetailRow("پوشه", item.folderName)
                DetailRow("نوع", if (item.kind == MediaKind.VIDEO) "ویدیو" else "تصویر")
                if (item.durationMs > 0) {
                    DetailRow("مدت زمان", formatDuration(item.durationMs))
                }
                DetailRow("حجم", formatSize(item.size))
                if (item.width > 0 && item.height > 0) {
                    DetailRow("ابعاد", "${item.width} × ${item.height}")
                    DetailRow("نسبت تصویر", aspectLabel(item.width, item.height))
                }
                DetailRow("تاریخ افزوده شدن", formatDate(item.dateAdded))
                item.mimeType?.takeIf { it.isNotBlank() }?.let { DetailRow("فرمت", it) }
                item.path?.takeIf { it.isNotBlank() }?.let { DetailRow("مسیر", it) }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            color = Color(0xFFB9B9C2),
            fontSize = 13.sp,
            modifier = Modifier.width(118.dp),
        )
        Text(
            // جداسازی LTR تا اعداد و واحدها در چیدمان راست‌به‌چپ جابه‌جا نشوند.
            "\u202A" + value + "\u202C",
            color = Color(0xFFF2F2F2),
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider(color = Color(0x1FFFFFFF))
}

private fun seekBy(player: ExoPlayer?, deltaMs: Long) {
    val p = player ?: return
    val duration = p.duration
    if (duration <= 0) return
    runCatching {
        p.seekTo((p.currentPosition + deltaMs).coerceIn(0L, duration))
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    if (bytes < 1024) return "$bytes بایت"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    return String.format(Locale.US, "%.1f %s", value, units[index])
}

private fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0) return "—"
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        .format(Date(epochSeconds * 1000))
}

private fun aspectLabel(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return "—"
    val divisor = gcd(width, height).coerceAtLeast(1)
    return "${width / divisor}:${height / divisor}"
}

private fun gcd(a: Int, b: Int): Int {
    var x = a
    var y = b
    while (y != 0) {
        val t = y
        y = x % y
        x = t
    }
    return x
}
