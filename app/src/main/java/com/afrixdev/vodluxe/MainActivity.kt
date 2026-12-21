package com.afrixdev.vodluxe

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.afrixdev.vodluxe.data.MediaRepository
import com.afrixdev.vodluxe.data.ScannedMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private val Ink = Color(0xFF08060D)
private val Panel = Color(0xFF15101F)
private val Panel2 = Color(0xFF21172E)
private val Violet = Color(0xFF9A62FF)
private val Rose = Color(0xFFFF4F9A)
private val White = Color(0xFFF7F2FC)
private val Muted = Color(0xFF9D93AA)
private val Line = Color(0xFF332641)

private enum class VodTab { HOME, AUDIO, TV }

private data class LocalMedia(
    val uri: Uri,
    val title: String,
    val size: Long,
    val extension: String,
    val duration: Long,
    val isVideo: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 6, 13)
        window.navigationBarColor = android.graphics.Color.rgb(8, 6, 13)
        setContent { VodLuxeApp() }
    }
}

@Composable
fun VodLuxeApp() {
    val context = LocalContext.current
    val activity = context as? Activity

    var tab by remember { mutableStateOf(VodTab.HOME) }
    var videos by remember { mutableStateOf(emptyList<LocalMedia>()) }
    var audios by remember { mutableStateOf(emptyList<LocalMedia>()) }
    var selectedVideo by remember { mutableStateOf<LocalMedia?>(null) }
    var selectedAudio by remember { mutableStateOf<LocalMedia?>(null) }
    var fullScreen by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf("Autorise l'accès aux médias pour analyser ta bibliothèque.") }
    var refreshKey by remember { mutableStateOf(0) }

    val videoPlayer = remember { ExoPlayer.Builder(context).build() }
    val audioPlayer = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(videoPlayer, audioPlayer) {
        onDispose {
            videoPlayer.release()
            audioPlayer.release()
        }
    }

    DisposableEffect(fullScreen) {
        if (fullScreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            enterImmersive(activity)
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            exitImmersive(activity)
        }
        onDispose { }
    }

    fun hasVideoPermission(): Boolean = when {
        Build.VERSION.SDK_INT >= 34 ->
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        Build.VERSION.SDK_INT >= 33 ->
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        else -> context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAudioPermission(): Boolean = when {
        Build.VERSION.SDK_INT >= 33 ->
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        else -> context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshKey++
    }

    fun requestMediaPermissions() {
        val requested = when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val missing = requested.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
        else refreshKey++
    }

    LaunchedEffect(Unit) { requestMediaPermissions() }

    LaunchedEffect(refreshKey) {
        scanning = true
        val videoAllowed = hasVideoPermission()
        val audioAllowed = hasAudioPermission()
        val scanned = withContext(Dispatchers.IO) {
            val videoResult = if (videoAllowed) MediaRepository.scanVideos(context) else emptyList()
            val audioResult = if (audioAllowed) MediaRepository.scanAudios(context) else emptyList()
            videoResult to audioResult
        }
        videos = scanned.first.map { it.toLocal(true) }
        audios = scanned.second.map { it.toLocal(false) }
        scanMessage = when {
            videoAllowed && audioAllowed -> "Bibliothèque actualisée"
            videoAllowed -> "Vidéos chargées. Autorise aussi l'accès audio pour compléter la bibliothèque."
            audioAllowed -> "Audio chargé. Autorise l'accès aux vidéos pour afficher tes films."
            else -> "Accès aux médias refusé. Appuie sur Autoriser pour réessayer."
        }
        scanning = false
    }

    LaunchedEffect(selectedVideo?.uri, videos) {
        val selected = selectedVideo ?: return@LaunchedEffect
        if (videos.isNotEmpty()) {
            val playlist = videos.map { MediaItem.fromUri(it.uri) }
            val index = videos.indexOfFirst { it.uri == selected.uri }
            if (index >= 0) {
                audioPlayer.pause()
                videoPlayer.setMediaItems(playlist, index, 0L)
                videoPlayer.prepare()
                videoPlayer.playWhenReady = true
            }
        }
    }

    LaunchedEffect(selectedAudio?.uri, audios) {
        val selected = selectedAudio ?: return@LaunchedEffect
        if (audios.isNotEmpty()) {
            val playlist = audios.map { MediaItem.fromUri(it.uri) }
            val index = audios.indexOfFirst { it.uri == selected.uri }
            if (index >= 0) {
                videoPlayer.pause()
                audioPlayer.setMediaItems(playlist, index, 0L)
                audioPlayer.prepare()
                audioPlayer.playWhenReady = true
            }
        }
    }

    MaterialTheme {
        if (fullScreen && selectedVideo != null) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                VideoSurface(videoPlayer, Modifier.fillMaxSize())
                Row(
                    Modifier.align(Alignment.TopEnd).padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallPill("‹ Retour") { fullScreen = false }
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallPill("|◀") { videoPlayer.seekToPreviousMediaItem() }
                    SmallPill(if (videoPlayer.isPlaying) "Ⅱ" else "▶") {
                        if (videoPlayer.isPlaying) videoPlayer.pause() else videoPlayer.play()
                    }
                    SmallPill("▶|") { videoPlayer.seekToNextMediaItem() }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0xFF120B1D), Ink, Ink))
                )
            ) {
                AppHeader(scanning, scanMessage, onRefresh = {
                    if (!hasVideoPermission() || !hasAudioPermission()) requestMediaPermissions()
                    else refreshKey++
                })
                TabStrip(tab) { tab = it }

                when (tab) {
                    VodTab.HOME -> HomeScreen(
                        videos = videos,
                        selected = selectedVideo,
                        player = videoPlayer,
                        onSelect = { selectedVideo = it; selectedAudio = null },
                        onFullScreen = { fullScreen = true },
                        onAllow = { requestMediaPermissions() }
                    )
                    VodTab.AUDIO -> AudioScreen(
                        audios = audios,
                        selected = selectedAudio,
                        player = audioPlayer,
                        onSelect = { selectedAudio = it; selectedVideo = null },
                        onAllow = { requestMediaPermissions() }
                    )
                    VodTab.TV -> TvScreen()
                }
            }
        }
    }
}

private fun ScannedMedia.toLocal(video: Boolean) = LocalMedia(
    uri = uri,
    title = title,
    size = size,
    extension = extension,
    duration = duration,
    isVideo = video
)

private fun enterImmersive(activity: Activity?) {
    val window = activity?.window ?: return
    if (Build.VERSION.SDK_INT >= 30) {
        window.insetsController?.let {
            it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    } else {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }
}

private fun exitImmersive(activity: Activity?) {
    val window = activity?.window ?: return
    if (Build.VERSION.SDK_INT >= 30) {
        window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
    } else {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }
}

@Composable
private fun AppHeader(scanning: Boolean, message: String, onRefresh: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(
                Brush.linearGradient(listOf(Violet, Rose))
            ), contentAlignment = Alignment.Center
        ) { Text("V", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("VODLUXE", color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Text(if (scanning) "ANALYSE DE LA BIBLIOTHÈQUE…" else message.uppercase(Locale.ROOT), color = Muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, letterSpacing = 0.7.sp)
        }
        SmallPill("↻", onRefresh)
    }
}

@Composable
private fun TabStrip(selected: VodTab, onSelect: (VodTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(18.dp)).background(Panel).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(VodTab.HOME to "DÉCOUVRIR", VodTab.AUDIO to "MUSIQUE", VodTab.TV to "TÉLÉVISION").forEach { (tab, label) ->
            val active = selected == tab
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                    .background(if (active) Brush.horizontalGradient(listOf(Violet, Rose)) else Brush.linearGradient(listOf(Panel, Panel)))
                    .clickable { onSelect(tab) }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp) }
        }
    }
}

@Composable
private fun HomeScreen(
    videos: List<LocalMedia>, selected: LocalMedia?, player: ExoPlayer,
    onSelect: (LocalMedia) -> Unit, onFullScreen: () -> Unit, onAllow: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (selected != null) {
            VideoNowPlaying(selected, player, onFullScreen)
        } else {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text("TON UNIVERS VIDÉO", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Tous tes fichiers, réunis au même endroit.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(24.dp)).background(
                    Brush.linearGradient(listOf(Color(0xFF34204D), Color(0xFF171020), Color(0xFF3A1736)))
                ).padding(20.dp)) {
                    Column(Modifier.align(Alignment.CenterStart)) {
                        Text("VODLUXE PLAYER", color = Rose, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(7.dp))
                        Text("Le cinéma\nà portée de main.", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp)
                    }
                    Text("▶", Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), color = White.copy(alpha = 0.18f), fontSize = 62.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MA BIBLIOTHÈQUE", color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${videos.size} vidéo${if (videos.size > 1) "s" else ""}", color = Muted, fontSize = 11.sp)
            }
            Text("RÉCENTS", color = Rose, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        if (videos.isEmpty()) {
            EmptyState("AUCUNE VIDÉO DÉTECTÉE", "Autorise l'accès aux vidéos pour analyser automatiquement ton téléphone.", "AUTORISER L'ACCÈS", onAllow)
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(videos, key = { it.uri.toString() }) { media ->
                    MediaRow(media, active = selected?.uri == media.uri, onClick = { onSelect(media) })
                }
            }
        }
    }
}

@Composable
private fun VideoNowPlaying(media: LocalMedia, player: ExoPlayer, onFullScreen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).clip(RoundedCornerShape(22.dp)).background(Panel).border(1.dp, Line, RoundedCornerShape(22.dp)).padding(10.dp)) {
        Box {
            VideoSurface(player, Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(16.dp)))
            SmallPill("⛶", onFullScreen, Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(media.title, color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${media.extension}  •  ${formatSize(media.size)}", color = Muted, fontSize = 10.sp)
        PlayerTransport(player, Modifier.fillMaxWidth())
    }
}

@Composable
private fun VideoSurface(player: ExoPlayer, modifier: Modifier) {
    AndroidView(
        modifier = modifier.background(Color.Black),
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
                controllerAutoShow = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        },
        update = { it.player = player }
    )
}

@Composable
private fun AudioScreen(audios: List<LocalMedia>, selected: LocalMedia?, player: ExoPlayer, onSelect: (LocalMedia) -> Unit, onAllow: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (selected != null) AudioNowPlaying(selected, player)
        else Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
            Text("TON ESPACE AUDIO", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Text("Ta musique, sans interruption.", color = Muted, fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("COLLECTION MUSICALE", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${audios.size} piste${if (audios.size > 1) "s" else ""}", color = Muted, fontSize = 11.sp)
            }
            Text("LOCAL", color = Rose, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        if (audios.isEmpty()) {
            EmptyState("AUCUN AUDIO DÉTECTÉ", "Autorise l'accès à la musique pour remplir automatiquement ta bibliothèque.", "AUTORISER L'ACCÈS", onAllow)
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(audios, key = { it.uri.toString() }) { media ->
                    MediaRow(media, active = selected?.uri == media.uri, onClick = { onSelect(media) })
                }
            }
        }
    }
}

@Composable
private fun AudioNowPlaying(media: LocalMedia, player: ExoPlayer) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).clip(RoundedCornerShape(24.dp)).background(
        Brush.linearGradient(listOf(Color(0xFF2D1C43), Panel, Color(0xFF30172D)))
    ).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(116.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Violet, Rose))), contentAlignment = Alignment.Center) {
            Text("♫", color = White, fontSize = 56.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(12.dp))
        Text(media.title, color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${media.extension}  •  ${formatSize(media.size)}", color = Muted, fontSize = 10.sp)
        PlayerTransport(player, Modifier.fillMaxWidth())
    }
}

@Composable
private fun PlayerTransport(player: ExoPlayer, modifier: Modifier = Modifier) {
    var playing by remember { mutableStateOf(player.isPlaying) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) { duration = player.duration.coerceAtLeast(0L) }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            delay(500)
        }
    }
    Column(modifier.padding(top = 8.dp)) {
        Slider(
            value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            onValueChange = { position = it.toLong() },
            onValueChangeFinished = { if (duration > 0) player.seekTo(position) },
            valueRange = 0f..(duration.coerceAtLeast(1L).toFloat()),
            colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Violet, inactiveTrackColor = Line)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(position), color = Muted, fontSize = 9.sp)
            Text(formatTime(duration), color = Muted, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            SmallPill("|◀") { player.seekToPreviousMediaItem() }
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Rose))).clickable {
                if (player.isPlaying) player.pause() else player.play()
                playing = player.isPlaying
            }, contentAlignment = Alignment.Center) {
                Text(if (playing) "Ⅱ" else "▶", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(16.dp))
            SmallPill("▶|") { player.seekToNextMediaItem() }
        }
    }
}

@Composable
private fun MediaRow(media: LocalMedia, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(if (active) Panel2 else Panel)
            .border(1.dp, if (active) Violet.copy(alpha = 0.65f) else Line.copy(alpha = 0.7f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF3A2454), Color(0xFF24172F)))), contentAlignment = Alignment.Center) {
            Text(if (media.isVideo) "▶" else "♫", color = if (active) Rose else Violet, fontSize = 22.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title, color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text("${media.extension.ifBlank { "MÉDIA" }}  •  ${formatSize(media.size)}  •  ${formatTime(media.duration)}", color = Muted, fontSize = 9.sp, maxLines = 1)
        }
        Text(if (active) "●" else "···", color = if (active) Rose else Muted, fontSize = 16.sp)
    }
}

@Composable
private fun EmptyState(title: String, message: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("◈", color = Violet, fontSize = 38.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        Text(message, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(16.dp))
        SmallPill(action, onAction)
    }
}

@Composable
private fun TvScreen() {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("VODLUXE TV", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Le module IPTV sera intégré dans une prochaine étape.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SmallPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(50)).background(Panel2).border(1.dp, Line, RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(text, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.ROOT, "%.2f Go", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.ROOT, "%.1f Mo", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.ROOT, "%.0f Ko", bytes / 1024.0)
    else -> "$bytes o"
}

private fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L).toInt()
    return String.format(Locale.ROOT, "%02d:%02d", total / 60, total % 60)
}
