package com.example.alphaplayer.ui.screens.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

private fun parseM3uUrl(rawUrl: String): Pair<String, Map<String, String>> {
    val headers = mutableMapOf<String, String>()
    if (rawUrl.contains("|")) {
        val parts = rawUrl.split("|")
        val cleanUrl = parts[0].trim()
        for (i in 1 until parts.size) {
            val headerPair = parts[i].split("=")
            if (headerPair.size == 2) {
                headers[headerPair[0].trim()] = headerPair[1].trim()
            }
        }
        return Pair(cleanUrl, headers)
    }
    return Pair(rawUrl.trim(), headers)
}

private fun copyLinkToClipboard(context: Context, url: String) {
    try {
        val cleanUrl = if (url.contains("|")) url.substringBefore("|") else url
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Download Link", cleanUrl)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Download link copied to clipboard!", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to copy link", Toast.LENGTH_SHORT).show()
    }
}

private fun formatTime(millis: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(millis)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) - TimeUnit.HOURS.toMinutes(hours)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis))
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    title: String,
    url: String,
    navController: NavController,
    headersJson: String? = null
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val passedHeaders = remember(headersJson) {
        if (headersJson.isNullOrEmpty()) null
        else try {
            kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(headersJson)
        } catch (e: Exception) {
            null
        }
    }

    LaunchedEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        activity?.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    var isBarsVisible by remember { mutableStateOf(false) }
    var isPlayingState by remember { mutableStateOf(true) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var currentPlaybackSpeed by remember { mutableFloatStateOf(1.0f) }

    var videoScale by remember { mutableFloatStateOf(1f) }
    var videoOffsetX by remember { mutableFloatStateOf(0f) }
    var videoOffsetY by remember { mutableFloatStateOf(0f) }

    var showRewindFeedback by remember { mutableStateOf(false) }
    var showForwardFeedback by remember { mutableStateOf(false) }
    var showBrightnessFeedback by remember { mutableStateOf(false) }
    var showVolumeFeedback by remember { mutableStateOf(false) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    var currentTracks by remember { mutableStateOf<Tracks?>(null) }
    var isSubtitlesEnabled by remember { mutableStateOf(true) }

    var savedPlaybackPositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var currentPositionMs by remember { mutableLongStateOf(savedPlaybackPositionMs) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }

    var resizeModeState by rememberSaveable {
        mutableIntStateOf(if (isLandscape) AspectRatioFrameLayout.RESIZE_MODE_FILL else AspectRatioFrameLayout.RESIZE_MODE_FIT)
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    var currentVolume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }
    var isMuted by remember { mutableStateOf(false) }
    var currentBrightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness.takeIf { it != null && it >= 0 } ?: 0.5f
        )
    }

    val loadControl = remember {
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(10000, 50000, 1500, 3000)
            .build()
    }

    val trackSelector = remember { DefaultTrackSelector(context) }

    val exoPlayer = remember(url, passedHeaders) {
        val (cleanUrl, parsedPipeHeaders) = parseM3uUrl(url)

        val httpDataSourceFactory = DefaultHttpDataSource.Factory().apply {
            val userAgent = parsedPipeHeaders["User-Agent"]
                ?: passedHeaders?.get("User-Agent")
                ?: passedHeaders?.get("user-agent")
                ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

            setUserAgent(userAgent)
            setAllowCrossProtocolRedirects(true)

            val requestProperties = mutableMapOf<String, String>()
            requestProperties["Accept"] = "*/*"
            requestProperties["Accept-Language"] = "en-US,en;q=0.9"
            requestProperties["Connection"] = "keep-alive"

            val refererVal = parsedPipeHeaders["Referer"]
                ?: passedHeaders?.get("Referer")
                ?: passedHeaders?.get("referer")
                ?: when {
                    cleanUrl.contains("fibwatch") -> "https://fibwatch.art/"
                    cleanUrl.contains("b-cdn.net") -> "https://fibwatch.art/"
                    else -> "https://google.com/"
                }

            requestProperties["Referer"] = refererVal
            requestProperties["Origin"] = refererVal.trimEnd('/')

            passedHeaders?.forEach { (k, v) -> requestProperties[k] = v }
            parsedPipeHeaders.forEach { (k, v) -> requestProperties[k] = v }

            setDefaultRequestProperties(requestProperties)
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(cleanUrl)
        val mediaSource = if (cleanUrl.endsWith(".mkv", ignoreCase = true) || cleanUrl.endsWith(".mp4", ignoreCase = true)) {
            ProgressiveMediaSource.Factory(httpDataSourceFactory)
                .createMediaSource(mediaItemBuilder.build())
        } else {
            if (cleanUrl.contains(".m3u8", ignoreCase = true)) {
                mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            DefaultMediaSourceFactory(context)
                .setDataSourceFactory(httpDataSourceFactory)
                .createMediaSource(mediaItemBuilder.build())
        }

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                setMediaSource(mediaSource)
                if (savedPlaybackPositionMs > 0L) {
                    seekTo(savedPlaybackPositionMs)
                }
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = true
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                prepare()

                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        error.printStackTrace()
                        Toast.makeText(context, "Playback Error: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        super.onIsPlayingChanged(isPlaying)
                        isPlayingState = isPlaying
                        isBarsVisible = !isPlaying
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        super.onTracksChanged(tracks)
                        currentTracks = tracks
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        super.onPlaybackStateChanged(playbackState)
                        if (playbackState == Player.STATE_READY) {
                            totalDurationMs = duration.coerceAtLeast(0L)
                        }
                    }
                })
            }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isPlayingState) {
        while (isPlayingState) {
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            savedPlaybackPositionMs = currentPositionMs
            totalDurationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    DisposableEffect(isBarsVisible, isLandscape) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }

        insetsController?.apply {
            if (!isBarsVisible || isLandscape) {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                show(WindowInsetsCompat.Type.systemBars())
            }
        }

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            savedPlaybackPositionMs = exoPlayer.currentPosition
            exoPlayer.pause()
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.release()
        }
    }

    BackHandler {
        navController.popBackStack()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(innerPadding)
        ) {
            // Video View Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = videoScale,
                        scaleY = videoScale,
                        translationX = videoOffsetX,
                        translationY = videoOffsetY
                    )
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            keepScreenOn = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                            resizeMode = resizeModeState
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.resizeMode = resizeModeState
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    }
                )
            }

            // Gesture Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(exoPlayer) {
                        val screenWidth = size.width
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val startX = firstDown.position.x
                            val startY = firstDown.position.y
                            val isLeft = startX < screenWidth / 2f

                            var isDragging = false
                            var isZooming = false
                            val slop = 15f
                            val startTime = System.currentTimeMillis()

                            var initialDistance = 0f
                            var initialScale = videoScale
                            var lastCentroid: Offset? = null

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedPointers = event.changes.filter { it.pressed }

                                if (pressedPointers.isEmpty()) {
                                    if (isDragging) {
                                        coroutineScope.launch {
                                            delay(800L)
                                            if (isLeft) showBrightnessFeedback = false
                                            else showVolumeFeedback = false
                                        }
                                    }
                                    break
                                }

                                if (pressedPointers.size >= 2) {
                                    isZooming = true
                                    isDragging = false

                                    val p1 = pressedPointers[0].position
                                    val p2 = pressedPointers[1].position
                                    val currentDistance = (p1 - p2).getDistance()

                                    if (initialDistance == 0f) {
                                        initialDistance = currentDistance
                                        initialScale = videoScale
                                    } else if (initialDistance > 0f) {
                                        val zoomFactor = currentDistance / initialDistance
                                        videoScale = (initialScale * zoomFactor).coerceIn(1f, 5f)
                                        if (videoScale == 1f) {
                                            videoOffsetX = 0f
                                            videoOffsetY = 0f
                                        }
                                    }

                                    val centroid = (p1 + p2) / 2f
                                    if (lastCentroid != null && videoScale > 1f) {
                                        val panDelta = centroid - lastCentroid!!
                                        videoOffsetX += panDelta.x
                                        videoOffsetY += panDelta.y
                                    }
                                    lastCentroid = centroid

                                    for (change in pressedPointers) {
                                        change.consume()
                                    }
                                } else if (pressedPointers.size == 1 && !isZooming) {
                                    val change = pressedPointers.first()
                                    if (!change.pressed) break

                                    val deltaY = change.position.y - startY
                                    val deltaX = change.position.x - startX

                                    if (!isDragging && (kotlin.math.abs(deltaY) > slop || kotlin.math.abs(deltaX) > slop)) {
                                        if (kotlin.math.abs(deltaY) > kotlin.math.abs(deltaX)) {
                                            isDragging = true
                                            if (isLeft) {
                                                showBrightnessFeedback = true
                                            } else {
                                                showVolumeFeedback = true
                                            }
                                        }
                                    }

                                    if (isDragging) {
                                        change.consume()
                                        val verticalDelta = change.position.y - change.previousPosition.y

                                        if (isLeft) {
                                            val brightnessChange = -verticalDelta / 400f
                                            currentBrightness = min(1f, max(0.01f, currentBrightness + brightnessChange))
                                            activity?.window?.let { win ->
                                                val lp = win.attributes
                                                lp.screenBrightness = currentBrightness
                                                win.attributes = lp
                                            }
                                            showBrightnessFeedback = true
                                        } else {
                                            val volumeChange = -verticalDelta / 25f
                                            currentVolume = min(maxVolume, max(0f, currentVolume + volumeChange))
                                            audioManager.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                currentVolume.toInt(),
                                                AudioManager.FLAG_SHOW_UI
                                            )
                                            showVolumeFeedback = true
                                        }
                                    }
                                }
                            }

                            if (!isDragging && !isZooming) {
                                val duration = System.currentTimeMillis() - startTime
                                if (duration < 250L) {
                                    val currentTime = System.currentTimeMillis()
                                    if (currentTime - lastTapTime < 300L) {
                                        lastTapTime = 0L
                                        val currentPos = exoPlayer.currentPosition
                                        if (isLeft) {
                                            val newPos = (currentPos - 5000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(newPos)
                                            currentPositionMs = newPos
                                            savedPlaybackPositionMs = newPos
                                            coroutineScope.launch {
                                                showRewindFeedback = true
                                                delay(700L)
                                                showRewindFeedback = false
                                            }
                                        } else {
                                            val durationTotal = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                            val newPos = (currentPos + 5000L).coerceAtMost(durationTotal)
                                            exoPlayer.seekTo(newPos)
                                            currentPositionMs = newPos
                                            savedPlaybackPositionMs = newPos
                                            coroutineScope.launch {
                                                showForwardFeedback = true
                                                delay(700L)
                                                showForwardFeedback = false
                                            }
                                        }
                                    } else {
                                        lastTapTime = currentTime
                                        coroutineScope.launch {
                                            delay(300L)
                                            if (lastTapTime == currentTime) {
                                                isBarsVisible = !isBarsVisible
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
            )

            // Feedbacks
            AnimatedVisibility(
                visible = showBrightnessFeedback,
                enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 56.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.WbSunny, contentDescription = "Brightness", tint = Color.White, modifier = Modifier.size(26.dp))
                        Text("${(currentBrightness * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(
                visible = showVolumeFeedback,
                enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 56.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (currentVolume == 0f) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                            contentDescription = "Volume",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Text("${((currentVolume / maxVolume) * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(
                visible = showRewindFeedback,
                enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 56.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.FastRewind, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(26.dp))
                        Text("-5s", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(
                visible = showForwardFeedback,
                enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 56.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("+5s", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.FastForward, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
            }

            // Controls Overlay
            AnimatedVisibility(
                visible = isBarsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {

                    // TOP BAR
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)
                                )
                            )
                    ) {
                        CenterAlignedTopAppBar(
                            modifier = Modifier.statusBarsPadding(),
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                                actionIconContentColor = Color.White
                            ),
                            title = {
                                Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = { copyLinkToClipboard(context, url) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Link")
                                }
                            }
                        )
                    }

                    // CENTER PLAY/PAUSE & SEEK BUTTONS
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val targetPos = (currentPositionMs - 5000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(targetPos)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.FastRewind, contentDescription = "Rewind 5s", tint = Color.White, modifier = Modifier.size(28.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.Red)
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isPlayingState) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val targetPos = (currentPositionMs + 5000L).coerceAtMost(totalDurationMs)
                                exoPlayer.seekTo(targetPos)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.FastForward, contentDescription = "Forward 5s", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }

                    // BOTTOM CONTROL BAR
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        // Progress Slider
                        Slider(
                            value = currentPositionMs.toFloat(),
                            onValueChange = { newPos ->
                                currentPositionMs = newPos.toLong()
                                savedPlaybackPositionMs = currentPositionMs
                                exoPlayer.seekTo(currentPositionMs)
                            },
                            valueRange = 0f..(totalDurationMs.coerceAtLeast(1L)).toFloat(),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.Red)
                                )
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(3.dp),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.Red,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                        )

                        // Bottom Action Row (Play Button ke side me Back/Forward buttons wapas add kar diye hain)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LEFT GROUP: SkipPrevious, Play/Pause, SkipNext, Mute, Time
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { exoPlayer.seekBack() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Previous / Seek Back",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingState) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { exoPlayer.seekForward() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next / Seek Forward",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        isMuted = !isMuted
                                        exoPlayer.volume = if (isMuted) 0f else 1f
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                                        contentDescription = "Mute/Unmute",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                Text(
                                    text = "${formatTime(currentPositionMs)} / ${formatTime(totalDurationMs)}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // RIGHT GROUP: Subtitles, Speed/Settings, Aspect Ratio, Fullscreen
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { showSubtitleSheet = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = if (isSubtitlesEnabled) Color.Red else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { showSpeedSheet = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Playback Speed",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        resizeModeState = when (resizeModeState) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PictureInPictureAlt,
                                        contentDescription = "Aspect Ratio",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        activity?.requestedOrientation = if (isLandscape) {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        if (isLandscape) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // SPEED SELECTION SHEET
                    if (showSpeedSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showSpeedSheet = false },
                            sheetState = rememberModalBottomSheetState(),
                            containerColor = Color(0xFF1E1E1E)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = "Playback Speed",
                                    color = Color.White,
                                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    speeds.forEach { speed ->
                                        TextButton(
                                            onClick = {
                                                currentPlaybackSpeed = speed
                                                exoPlayer.setPlaybackSpeed(speed)
                                                showSpeedSheet = false
                                            }
                                        ) {
                                            Text(
                                                text = "${speed}x",
                                                color = if (currentPlaybackSpeed == speed) Color.Red else Color.White
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }

                    // SUBTITLE / TRACK SELECTION SHEET
                    if (showSubtitleSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showSubtitleSheet = false },
                            sheetState = rememberModalBottomSheetState(),
                            containerColor = Color(0xFF1E1E1E)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = "Subtitles & Audio Tracks",
                                    color = Color.White,
                                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                TextButton(
                                    onClick = {
                                        isSubtitlesEnabled = !isSubtitlesEnabled
                                        val trackSelector = exoPlayer.trackSelector as? DefaultTrackSelector
                                        if (trackSelector != null) {
                                            val parametersBuilder = trackSelector.buildUponParameters()
                                                .setRendererDisabled(C.TRACK_TYPE_TEXT, !isSubtitlesEnabled)
                                            trackSelector.setParameters(parametersBuilder)
                                        }
                                        showSubtitleSheet = false
                                    }
                                ) {
                                    Text(
                                        text = if (isSubtitlesEnabled) "Disable Subtitles" else "Enable Subtitles",
                                        color = Color.White
                                    )
                                }

                                currentTracks?.groups?.forEach { group ->
                                    if (group.type == C.TRACK_TYPE_TEXT || group.type == C.TRACK_TYPE_AUDIO) {
                                        val trackTypeStr = if (group.type == C.TRACK_TYPE_TEXT) "Subtitle" else "Audio"
                                        for (i in 0 until group.length) {
                                            val format = group.getTrackFormat(i)
                                            val trackName = format.label ?: format.language ?: "$trackTypeStr ${i + 1}"
                                            val isSelected = group.isTrackSelected(i)

                                            TextButton(
                                                onClick = {
                                                    val trackSelector = exoPlayer.trackSelector as? DefaultTrackSelector
                                                    if (trackSelector != null) {
                                                        val builder = trackSelector.buildUponParameters()
                                                            .setOverrideForType(
                                                                TrackSelectionOverride(
                                                                    group.mediaTrackGroup,
                                                                    i
                                                                )
                                                            )
                                                        trackSelector.setParameters(builder)
                                                    }
                                                    showSubtitleSheet = false
                                                }
                                            ) {
                                                Text(
                                                    text = "$trackTypeStr: $trackName",
                                                    color = if (isSelected) Color.Red else Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}