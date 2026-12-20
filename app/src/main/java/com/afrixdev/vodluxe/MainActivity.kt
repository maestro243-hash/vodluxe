package com.afrixdev.vodluxe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF09080F)
private val Purple = Color(0xFF9B5CFF)
private val Pink = Color(0xFFFF4FA3)
private val Glass = Color(0xFF211A30)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            VodLuxeTheme {
                VodLuxeScreen()
            }
        }
    }
}

@Composable
fun VodLuxeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Pink,
            background = Background,
            surface = Glass
        ),
        content = content
    )
}

data class VideoItem(
    val title: String,
    val duration: String,
    val size: String,
    val extension: String,
    val color: Color
)

private val sampleVideos = listOf(
    VideoItem("Nature Cinematic", "04:32", "125 MB", "MP4", Purple),
    VideoItem("Ocean Experience", "12:18", "340 MB", "MKV", Pink),
    VideoItem("Night City", "08:45", "210 MB", "MP4", Color(0xFF3977FF)),
    VideoItem("Space Journey", "15:20", "520 MB", "MOV", Color(0xFF12BFA5)),
    VideoItem("Mountain Adventure", "06:15", "180 MB", "AVI", Color(0xFFFF9B42))
)

@Composable
fun VodLuxeScreen() {
    Scaffold(
        containerColor = Background,
        bottomBar = { BottomNavigationBar() }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            TopHeader()

            PlayerPreview()

            Column(
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Ma bibliothèque",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "${sampleVideos.size} vidéos",
                        color = Purple,
                        fontSize = 12.sp
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sampleVideos) { video ->
                    VideoCard(video)
                }
            }
        }
    }
}

@Composable
fun TopHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Purple, Pink)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "V",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column {
                Text(
                    "VodLuxe",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    "PREMIUM VIDEO PLAYER",
                    fontSize = 8.sp,
                    color = Color.LightGray,
                    letterSpacing = 1.5.sp
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = Glass,
            modifier = Modifier.border(
                1.dp,
                Purple.copy(alpha = 0.4f),
                CircleShape
            )
        ) {
            Text(
                "⚙",
                modifier = Modifier.padding(11.dp),
                color = Color.White,
                fontSize = 19.sp
            )
        }
    }
}

@Composable
fun PlayerPreview() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF21152F),
                        Color(0xFF100E18),
                        Color(0xFF29142D)
                    )
                )
            )
            .border(
                1.dp,
                Purple.copy(alpha = 0.35f),
                RoundedCornerShape(22.dp)
            )
            .padding(14.dp)
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF08070C)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Purple.copy(alpha = 0.2f))
                        .border(1.dp, Purple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", color = Color.White, fontSize = 23.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "VOTRE EXPÉRIENCE VIDÉO",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp
                )
            }

            Text(
                "VODLUXE",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                color = Purple,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )

            Text(
                "16:9",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                color = Color.LightGray,
                fontSize = 10.sp
            )
        }

        Spacer(modifier = Modifier.height(13.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("00:00", color = Color.White, fontSize = 11.sp)
            Text("Aucune vidéo sélectionnée", color = Color.LightGray, fontSize = 11.sp)
            Text("00:00", color = Color.White, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.DarkGray)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 13.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerButton("↶")
            PlayerButton("◀")
            PlayerButton("▶", true)
            PlayerButton("▶")
            PlayerButton("⛶")
        }
    }
}

@Composable
fun PlayerButton(text: String, primary: Boolean = false) {
    Box(
        modifier = Modifier
            .size(if (primary) 43.dp else 35.dp)
            .clip(CircleShape)
            .background(
                if (primary) Purple
                else Color.White.copy(alpha = 0.07f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = if (primary) 20.sp else 16.sp
        )
    }
}

@Composable
fun VideoCard(video: VideoItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Glass.copy(alpha = 0.85f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(17.dp)
            )
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(width = 100.dp, height = 68.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(video.color, Color(0xFF15111F))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "▶",
                color = Color.White,
                fontSize = 23.sp
            )

            Text(
                video.duration,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                color = Color.White,
                fontSize = 9.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                video.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                "${video.size}  •  ${video.extension}",
                color = Color.LightGray,
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                "Vidéo locale",
                color = Purple,
                fontSize = 10.sp
            )
        }

        Text(
            "⋮",
            color = Color.White,
            fontSize = 23.sp
        )
    }
}

@Composable
fun BottomNavigationBar() {
    NavigationBar(
        containerColor = Color(0xFF100D18),
        contentColor = Color.White
    ) {
        NavigationBarItem(
            selected = true,
            onClick = {},
            icon = { Text("▣") },
            label = { Text("Vidéos") }
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = { Text("♡") },
            label = { Text("Favoris") }
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = { Text("◷") },
            label = { Text("Historique") }
        )

        NavigationBarItem(
            selected = false,
            onClick = {},
            icon = { Text("⚙") },
            label = { Text("Réglages") }
        )
    }
}
