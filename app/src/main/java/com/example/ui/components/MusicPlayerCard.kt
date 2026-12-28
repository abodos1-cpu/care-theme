package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.audio.MusicPlayerState
import com.example.data.audio.QuranStationCategory
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal

@Composable
fun MusicPlayerCard(
    music: MusicPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onOpenFullMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val track = music.currentTrack

    Surface(
        modifier = modifier.testTag("music_player_card"),
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "إذاعة القرآن الكريم",
                        tint = accent.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "إذاعة القرآن الكريم",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )
                }

                IconButton(
                    onClick = onOpenFullMedia,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_full_media_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "فتح شاشة إذاعة القرآن الكاملة",
                        tint = textColors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.primarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (track.isLiveStream) Icons.Rounded.Radio else Icons.Rounded.MenuBook,
                        contentDescription = track.title,
                        tint = accent.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = music.activeSubtitleAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColors.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MiniEqualizerBars(isPlaying = music.isPlaying && !music.isBuffering, accentColor = accent.primary)
                }
            }

            if (!track.isLiveStream) {
                Slider(
                    value = music.progressFraction,
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = CockpitOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (track.isLiveStream) {
                        if (music.isBuffering) "جاري الاتصال..." else "بث مباشر"
                    } else if (music.isBuffering) {
                        "جاري التحميل..."
                    } else {
                        formatTime(music.positionSeconds)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (track.isLiveStream && music.isPlaying) StatusOptimal else textColors.secondary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPrevious)
                            .testTag("music_prev_button"),
                        color = CockpitCardElevated,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "القناة السابقة",
                                tint = textColors.primary
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("music_play_pause_button"),
                        color = accent.primary,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (music.isBuffering) {
                                CircularProgressIndicator(
                                    color = ObsidianBlack,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (music.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNext)
                            .testTag("music_next_button"),
                        color = CockpitCardElevated,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "القناة التالية",
                                tint = textColors.primary
                            )
                        }
                    }
                }

                Text(
                    text = if (track.isLiveStream) {
                        "LIVE"
                    } else if (track.durationSeconds > 0) {
                        formatTime(track.durationSeconds)
                    } else if (track.isEpisodeSeries) {
                        "${music.currentEpisodeIndex + 1}/${track.episodes.size}"
                    } else {
                        "--:--"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.primary
                )
            }
        }
    }
}

@Composable
fun MediaScreen(
    music: MusicPlayerState,
    onSelectCategory: (QuranStationCategory) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onSelectEpisode: (Int) -> Unit = {},
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddLocalAudio: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAddLocalAudio(uri)
            Toast.makeText(context, "تمت إضافة الملف الصوتي لقائمة القرآن", Toast.LENGTH_SHORT).show()
        }
    }

    val currentTrack = music.currentTrack
    val visibleTracks = music.filteredTracksWithIndices

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_radio_screen"),
        contentPadding = PaddingValues(4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "quran_hero_player") {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (currentTrack.isLiveStream) Icons.Rounded.Radio else Icons.Rounded.MenuBook,
                            contentDescription = "إذاعة القرآن الكريم",
                            tint = accent.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val badgeText = when {
                                currentTrack.isLiveStream -> "إذاعة مباشرة"
                                currentTrack.isEpisodeSeries && currentTrack.category == QuranStationCategory.RECITERS ->
                                    "تلاوات مختارة (${currentTrack.episodes.size} سورة)"
                                currentTrack.isEpisodeSeries ->
                                    "سلسلة صوتية (${currentTrack.episodes.size} حلقة)"
                                else -> "تلاوة محلية"
                            }
                            Surface(
                                color = if (currentTrack.isLiveStream) StatusOptimal.copy(alpha = 0.2f) else accent.primarySoft,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (currentTrack.isLiveStream) StatusOptimal else accent.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = currentTrack.category.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColors.secondary
                            )
                        }
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = textColors.heading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = music.activeSubtitleAr,
                            style = MaterialTheme.typography.bodyLarge,
                            color = accent.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        MiniEqualizerBars(isPlaying = music.isPlaying && !music.isBuffering, accentColor = accent.primary)
                    }

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { audioPicker.launch(arrayOf("audio/*")) }
                            .testTag("pick_local_audio_button"),
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accent.primary)
                            Text("تلاوة من الجهاز", color = textColors.primary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (!music.streamErrorAr.isNullOrBlank()) {
                    Surface(
                        color = StatusCritical.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = music.streamErrorAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (currentTrack.isEpisodeSeries) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (currentTrack.category == QuranStationCategory.RECITERS) {
                                "اختر السورة (${music.currentEpisodeIndex + 1} من ${currentTrack.episodes.size})"
                            } else {
                                "حلقات السلسلة (${music.currentEpisodeIndex + 1} من ${currentTrack.episodes.size})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = textColors.secondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currentTrack.episodes.forEachIndexed { epIdx, episode ->
                                val epSelected = epIdx == music.currentEpisodeIndex
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectEpisode(epIdx) }
                                        .testTag("episode_chip_${currentTrack.id}_$epIdx"),
                                    color = if (epSelected) accent.primary else CockpitCardElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (epSelected) accent.primary else CockpitOutline)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${epIdx + 1}. ${episode.titleAr}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (epSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (epSelected) ObsidianBlack else textColors.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!currentTrack.isLiveStream) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Slider(
                            value = music.progressFraction,
                            onValueChange = onSeek,
                            colors = SliderDefaults.colors(
                                thumbColor = accent.primary,
                                activeTrackColor = accent.primary,
                                inactiveTrackColor = CockpitOutline
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTime(music.positionSeconds),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = textColors.secondary
                            )
                            Text(
                                text = if (currentTrack.durationSeconds > 0) formatTime(currentTrack.durationSeconds) else "--:--",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = textColors.secondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "تبديل عشوائي للقنوات",
                            tint = if (music.isShuffle) accent.primary else textColors.secondary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPrevious),
                            color = CockpitCardElevated,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "السابق", tint = textColors.primary)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause),
                            color = accent.primary,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (music.isBuffering) {
                                    CircularProgressIndicator(
                                        color = ObsidianBlack,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "تشغيل أو إيقاف",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onNext),
                            color = CockpitCardElevated,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "التالي", tint = textColors.primary)
                            }
                        }
                    }

                    IconButton(onClick = onToggleRepeat, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "تكرار التلاوة",
                            tint = if (music.isRepeat) accent.primary else textColors.secondary
                        )
                    }
                }

                // Volume Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "مستوى الصوت",
                        tint = accent.primary
                    )
                    Slider(
                        value = music.volume,
                        onValueChange = onVolumeChange,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = accent.primary,
                            activeTrackColor = accent.primary,
                            inactiveTrackColor = CockpitOutline
                        )
                    )
                    Text(
                        text = "${(music.volume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = textColors.secondary
                    )
                }
            }
        }
        }

        // Stations & Reciters Filter Header
        item(key = "quran_stations_filter") {
            Surface(
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "قنوات القرآن والسيرة والمشايخ (${music.tracks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuranStationCategory.entries.forEach { category ->
                            val selected = category == music.selectedCategory
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectCategory(category) }
                                    .testTag("quran_category_${category.id}"),
                                color = if (selected) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = category.labelAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ObsidianBlack else textColors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (visibleTracks.isEmpty()) {
            item(key = "quran_empty_stations") {
                Surface(
                    color = CockpitCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد تلاوات في هذا القسم حالياً — يمكنك اختيار ملف صوتي من الجهاز بالأعلى.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColors.secondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(visibleTracks, key = { it.second.id }) { (actualIndex, item) ->
                val active = actualIndex == music.currentIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTrack(actualIndex) }
                        .testTag("quran_station_${item.id}"),
                    color = if (active) accent.primarySoft else CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (item.isLiveStream) Icons.Rounded.Radio else Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (active) accent.primary else textColors.secondary
                            )
                            Column {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) accent.primary else textColors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textColors.secondary
                                )
                            }
                        }
                        val badgeLabel = when {
                            item.isLiveStream -> "مباشر"
                            item.isEpisodeSeries && item.category == QuranStationCategory.RECITERS -> "${item.episodes.size} سورة"
                            item.isEpisodeSeries -> "${item.episodes.size} حلقة"
                            else -> formatTime(item.durationSeconds)
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) StatusOptimal else accent.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(isPlaying: Boolean, accentColor: Color) {
    val bars = remember { listOf(0.4f, 0.9f, 0.6f, 1.0f, 0.5f, 0.8f) }
    val infiniteTransition = if (isPlaying) rememberInfiniteTransition(label = "eq") else null
    val barStates = if (isPlaying && infiniteTransition != null) {
        bars.mapIndexed { idx, base ->
            infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = base,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 360 + idx * 90),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$idx"
            )
        }
    } else {
        null
    }
    Canvas(modifier = Modifier.width(44.dp).height(16.dp)) {
        val barWidthPx = 4.dp.toPx()
        val spacingPx = 4.dp.toPx()
        val cornerPx = 2.dp.toPx()
        bars.indices.forEach { idx ->
            val frac = barStates?.get(idx)?.value ?: 0.2f
            val barH = size.height * frac.coerceIn(0.15f, 1f)
            val left = idx * (barWidthPx + spacingPx)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(left, size.height - barH),
                size = Size(barWidthPx, barH),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
        }
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
