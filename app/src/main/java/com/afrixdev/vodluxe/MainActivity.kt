package com.afrixdev.vodluxe

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import java.util.Locale

private val Background = Color(0xFF0B0812)
private val SurfaceDark = Color(0xFF191222)
private val Purple = Color(0xFF9B5CFF)
private val Pink = Color(0xFFFF4FA3)
private val TextWhite = Color(0xFFF5F0FA)
private val TextGray = Color(0xFFAAA1B5)

private enum class AppTab {
    HOME, AUDIO, TV
}

private data class LocalMedia(
    val uri: Uri,
    val title: String,
    val size: Long,
    val extension: String,
    val isVideo: Boolean
)

class MainActivity : androidx.activity.ComponentActivity() {

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)

        androidx.activity.compose.setContent {
            VodLuxeApp()
        }
    }
}

@Composable
fun VodLuxeApp() {

    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var videos by remember { mutableStateOf(listOf<LocalMedia>()) }
    var audios by remember { mutableStateOf(listOf<LocalMedia>()) }
    var selectedMedia by remember { mutableStateOf<LocalMedia?>(null) }

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->

        val newVideos = uris.mapNotNull { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            getMediaInfo(context, uri)?.takeIf { it.isVideo }
        }

        videos = (videos + newVideos).distinctBy { it.uri }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->

        val newAudios = uris.mapNotNull { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            getMediaInfo(context, uri)?.takeIf { !it.isVideo }
        }

        audios = (audios + newAudios).distinctBy { it.uri }
    }

    LaunchedEffect(selectedMedia?.uri) {

        val media = selectedMedia

        if (media != null) {
            player.setMediaItem(MediaItem.fromUri(media.uri))
            player.prepare()
            player.playWhenReady = true
        } else {
            player.stop()
            player.clearMediaItems()
        }
    }

    MaterialTheme {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(horizontal = 16.dp)
        ) {

            Spacer(Modifier.height(12.dp))

            Header()

            Spacer(Modifier.height(18.dp))

            NavigationBar(
                currentTab = currentTab,
                onTabSelected = {
                    currentTab = it
                    selectedMedia = null
                }
            )

            Spacer(Modifier.height(16.dp))

            when (currentTab) {

                AppTab.HOME -> {

                    if (selectedMedia != null &&
                        selectedMedia?.isVideo == true
                    ) {
                        VideoPlayerPanel(
                            player = player,
                            media = selectedMedia!!
                        )

                        Spacer(Modifier.height(14.dp))
                    }

                    SectionTitle("Récemment sélectionnées")

                    Spacer(Modifier.height(10.dp))

                    if (videos.isEmpty()) {
                        Text(
                            "Tes vidéos apparaîtront ici.",
                            color = TextGray,
                            fontSize = 13.sp
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            videos.take(8).forEach { media ->
                                RecentCard(
                                    media = media,
                                    onClick = {
                                        selectedMedia = media
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle("Ma bibliothèque vidéo")

                        Text(
                            "${videos.size} fichiers",
                            color = Pink,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            videoPicker.launch(arrayOf("video/*"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Purple
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("＋ Ajouter des vidéos")
                    }

                    Spacer(Modifier.height(10.dp))

                    if (videos.isEmpty()) {
                        EmptyLibrary(
                            message = "Aucune vidéo sélectionnée."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(videos) { media ->
                                MediaCard(
                                    media = media,
                                    selected = selectedMedia?.uri == media.uri,
                                    onClick = {
                                        selectedMedia = media
                                    }
                                )
                            }
                        }
                    }
                }

                AppTab.AUDIO -> {

                    if (selectedMedia != null &&
                        !selectedMedia!!.isVideo
                    ) {
                        AudioPlayerPanel(
                            player = player,
                            media = selectedMedia!!
                        )

                        Spacer(Modifier.height(16.dp))
                    }

                    SectionTitle("Ma bibliothèque audio")

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Pink
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("＋ Ajouter des fichiers audio")
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        "${audios.size} fichiers audio",
                        color = TextGray,
                        fontSize = 12.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    if (audios.isEmpty()) {
                        EmptyLibrary(
                            message = "Aucun fichier audio sélectionné."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(audios) { media ->
                                MediaCard(
                                    media = media,
                                    selected = selectedMedia?.uri == media.uri,
                                    onClick = {
                                        selectedMedia = media
                                    }
                                )
                            }
                        }
                    }
                }

                AppTab.TV -> {

                    SectionTitle("Télévision")

                    Spacer(Modifier.height(12.dp))

                    EmptyLibrary(
                        message = "Le module IPTV sera intégré dans la V3."
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    Purple.copy(alpha = 0.18f),
                    RoundedCornerShape(13.dp)
                )
                .border(
                    1.dp,
                    Purple.copy(alpha = 0.6f),
                    RoundedCornerShape(13.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "V",
                color = Pink,
                fontSize = 25.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(Modifier.width(11.dp))

        Column {
            Text(
                "VodLuxe",
                color = TextWhite,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "YOUR MEDIA EXPERIENCE",
                color = TextGray,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun NavigationBar(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SurfaceDark,
                RoundedCornerShape(15.dp)
            )
            .padding(5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        listOf(
            AppTab.HOME to "⌂  Home",
            AppTab.AUDIO to "♫  Audio",
            AppTab.TV to "▣  TV"
        ).forEach { (tab, label) ->

            val selected = currentTab == tab

            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (selected) Purple.copy(alpha = 0.3f)
                        else Color.Transparent,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        onTabSelected(tab)
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected) Pink else TextGray,
                    fontWeight = if (selected) FontWeight.Bold
                    else FontWeight.Normal,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {

    Text(
        title,
        color = TextWhite,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun RecentCard(
    media: LocalMedia,
    onClick: () -> Unit
) {

    Column(
        modifier = Modifier
            .width(135.dp)
            .padding(end = 10.dp)
            .background(
                SurfaceDark,
                RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {

        Text(
            "▶",
            color = Pink,
            fontSize = 24.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            media.title,
            color = TextWhite,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MediaCard(
    media: LocalMedia,
    selected: Boolean,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SurfaceDark,
                RoundedCornerShape(14.dp)
            )
            .border(
                1.dp,
                if (selected) Pink else Color.Transparent,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    Purple.copy(alpha = 0.2f),
                    RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (media.isVideo) "▶" else "♫",
                color = Pink,
                fontSize = 21.sp
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                media.title,
                color = TextWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(5.dp))

            Text(
                "${media.extension.uppercase()} • ${formatSize(media.size)}",
                color = TextGray,
                fontSize = 10.sp
            )
        }

        Text(
            "▶",
            color = Pink,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun EmptyLibrary(message: String) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 35.dp),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                "▱",
                color = Purple,
                fontSize = 42.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                message,
                color = TextGray,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun VideoPlayerPanel(
    player: ExoPlayer,
    media: LocalMedia
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SurfaceDark,
                RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
    ) {

        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    this.player = player
                    useController = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                }
            },
            update = {
                it.player = player
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        )

        Spacer(Modifier.height(9.dp))

        Text(
            media.title,
            color = TextWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AudioPlayerPanel(
    player: ExoPlayer,
    media: LocalMedia
) {

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0 } ?: 0L
            delay(500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                SurfaceDark,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(
            modifier = Modifier
                .size(95.dp)
                .background(
                    Purple.copy(alpha = 0.2f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "♫",
                color = Pink,
                fontSize = 43.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            media.title,
            color = TextWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(12.dp))

        Slider(
            value = position.toFloat().coerceAtMost(
                duration.toFloat().coerceAtLeast(1f)
            ),
            onValueChange = {
                player.seekTo(it.toLong())
            },
            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                thumbColor = Pink,
                activeTrackColor = Purple
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(position), color = TextGray, fontSize = 10.sp)
            Text(formatTime(duration), color = TextGray, fontSize = 10.sp)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(
                onClick = {
                    player.seekToPreviousMediaItem()
                }
            ) {
                Text("|◀", color = TextWhite, fontSize = 19.sp)
            }

            IconButton(
                onClick = {
                    player.seekTo((player.currentPosition - 10000).coerceAtLeast(0))
                }
            ) {
                Text("↶", color = TextWhite, fontSize = 23.sp)
            }

            IconButton(
                onClick = {
                    if (player.isPlaying) player.pause()
                    else player.play()
                },
                modifier = Modifier
                    .size(52.dp)
                    .background(Purple, CircleShape)
            ) {
                Text(
                    if (player.isPlaying) "Ⅱ" else "▶",
                    color = Color.White,
                    fontSize = 22.sp
                )
            }

            IconButton(
                onClick = {
                    player.seekTo(player.currentPosition + 10000)
                }
            ) {
                Text("↷", color = TextWhite, fontSize = 23.sp)
            }

            IconButton(
                onClick = {
                    player.seekToNextMediaItem()
                }
            ) {
                Text("▶|", color = TextWhite, fontSize = 19.sp)
            }
        }
    }
}

private fun getMediaInfo(
    context: Context,
    uri: Uri
): LocalMedia? {

    val resolver = context.contentResolver

    var title = "Fichier multimédia"
    var size = 0L

    var cursor: Cursor? = null

    try {
        cursor = resolver.query(
            uri,
            null,
            null,
            null,
            null
        )

        cursor?.use {
            if (it.moveToFirst()) {

                val nameIndex = it.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                val sizeIndex = it.getColumnIndex(
                    OpenableColumns.SIZE
                )

                if (nameIndex >= 0) {
                    title = it.getString(nameIndex) ?: title
                }

                if (sizeIndex >= 0 && !it.isNull(sizeIndex)) {
                    size = it.getLong(sizeIndex)
                }
            }
        }

    } catch (_: Exception) {
    }

    val mimeType = resolver.getType(uri) ?: ""

    val extension = title
        .substringAfterLast('.', "")
        .ifBlank {
            mimeType.substringAfter('/', "media")
        }

    val isVideo = mimeType.startsWith("video/")

    return LocalMedia(
        uri = uri,
        title = title,
        size = size,
        extension = extension,
        isVideo = isVideo
    )
}

private fun formatSize(bytes: Long): String {

    if (bytes <= 0) return "Taille inconnue"

    val mb = bytes / (1024.0 * 1024.0)

    return if (mb >= 1024) {
        String.format(Locale.US, "%.2f Go", mb / 1024)
    } else {
        String.format(Locale.US, "%.1f Mo", mb)
    }
}

private fun formatTime(milliseconds: Long): String {

    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return String.format(
        Locale.US,
        "%02d:%02d",
        minutes,
        seconds
    )
}
