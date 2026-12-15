package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.domain.model.ContinueMode
import com.example.domain.model.RepeatMode
import kotlin.math.min

fun Modifier.islamicGeometricPattern(lineColor: Color): Modifier = this.drawBehind {
    val step = 72.dp.toPx()
    val cols = (size.width / step).toInt() + 1
    val rows = (size.height / step).toInt() + 1
    for (c in 0..cols) {
        for (r in 0..rows) {
            val cx = c * step
            val cy = r * step
            val half = step * 0.28f
            drawRect(
                color = lineColor,
                topLeft = Offset(cx - half, cy - half),
                size = androidx.compose.ui.geometry.Size(half * 2, half * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
            rotate(45f, pivot = Offset(cx, cy)) {
                drawRect(
                    color = lineColor,
                    topLeft = Offset(cx - half, cy - half),
                    size = androidx.compose.ui.geometry.Size(half * 2, half * 2),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(java.util.Locale.US, "%02d:%02d", min, sec)
}

@Composable
fun MiniAudioPlayerBar(
    state: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onNextSection: () -> Unit,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = state.activeAudioId != null || state.isPlaying || state.errorMessage != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onExpandPlayer)
                .testTag("mini_audio_player"),
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = 6.dp,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "مشغل الصوت",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.supplicationTitle} • مقطع ${state.currentSectionNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.readerName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                            if (state.isOfflinePlayback) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.OfflinePin,
                                    contentDescription = "يعمل دون إنترنت",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (state.repeatMode != RepeatMode.NONE) {
                                Spacer(Modifier.width(8.dp))
                                val remText = if (state.repeatMode == RepeatMode.INFINITE) "مستمر" else "متبقي ${state.remainingRepeats}"
                                Text(
                                    text = "• $remText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل"
                        )
                    }
                    IconButton(
                        onClick = onNextSection,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "المقطع التالي"
                        )
                    }
                }
                if (state.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = { (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullAudioPlayerSheet(
    state: PlaybackUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPreviousSection: () -> Unit,
    onNextSection: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onConfigureRepeat: (RepeatMode, Int, Int, Int) -> Unit,
    onContinueModeSelected: (ContinueMode) -> Unit,
    onClearError: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customRepeatText by remember(state.repeatTargetCount) { mutableStateOf(state.repeatTargetCount.toString()) }
    var rangeStartText by remember(state.rangeStartSection) { mutableStateOf(state.rangeStartSection.toString()) }
    var rangeEndText by remember(state.rangeEndSection) { mutableStateOf(state.rangeEndSection.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.supplicationTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${state.readerName} • المقطع ${state.currentSectionNumber} من ${state.totalSections}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق المشغل")
                }
            }

            if (state.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Default.Close, contentDescription = "إخفاء التنبيه")
                        }
                    }
                }
            }

            // Progress Slider
            Column {
                val maxDur = state.durationMs.coerceAtLeast(1L)
                Slider(
                    value = state.positionMs.coerceIn(0L, maxDur).toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..maxDur.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.secondary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDurationMs(state.positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatDurationMs(state.durationMs), style = MaterialTheme.typography.labelSmall)
                }
            }

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousSection,
                    modifier = Modifier.size(52.dp).testTag("player_prev_button")
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "المقطع السابق", modifier = Modifier.size(32.dp))
                }
                Button(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    modifier = Modifier.size(68.dp).testTag("player_play_pause_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(
                    onClick = onNextSection,
                    modifier = Modifier.size(52.dp).testTag("player_next_button")
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "المقطع التالي", modifier = Modifier.size(32.dp))
                }
            }

            // Playback Speeds
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("سرعة التلاوة", style = MaterialTheme.typography.titleMedium)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                    val selected = kotlin.math.abs(state.playbackSpeed - speed) < 0.01f
                    FilterChip(
                        selected = selected,
                        onClick = { onSpeedSelected(speed) },
                        label = { Text("${speed}x") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Advanced Repeat System
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("نظام التكرار المتقدم", style = MaterialTheme.typography.titleMedium)
                }
                if (state.repeatMode != RepeatMode.NONE) {
                    val label = if (state.repeatMode == RepeatMode.INFINITE) {
                        "تكرار مستمر"
                    } else {
                        "المتبقي: ${state.remainingRepeats}"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RepeatMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.repeatMode == mode,
                        onClick = {
                            val count = customRepeatText.toIntOrNull() ?: state.repeatTargetCount
                            val start = rangeStartText.toIntOrNull() ?: 1
                            val end = rangeEndText.toIntOrNull() ?: min(5, state.totalSections)
                            onConfigureRepeat(mode, count, start, end)
                        },
                        label = { Text(mode.arabicLabel) }
                    )
                }
            }

            if (state.repeatMode == RepeatMode.SINGLE_SECTION ||
                state.repeatMode == RepeatMode.SECTION_RANGE ||
                state.repeatMode == RepeatMode.FULL_SUPPLICATION
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 3, 5, 10, 20).forEach { preset ->
                        FilterChip(
                            selected = state.repeatTargetCount == preset,
                            onClick = {
                                customRepeatText = preset.toString()
                                val start = rangeStartText.toIntOrNull() ?: 1
                                val end = rangeEndText.toIntOrNull() ?: state.totalSections
                                onConfigureRepeat(state.repeatMode, preset, start, end)
                            },
                            label = { Text("$preset مرات") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customRepeatText,
                        onValueChange = { txt ->
                            customRepeatText = txt.filter { it.isDigit() }
                            val c = customRepeatText.toIntOrNull()
                            if (c != null && c in 1..999) {
                                onConfigureRepeat(
                                    state.repeatMode,
                                    c,
                                    rangeStartText.toIntOrNull() ?: 1,
                                    rangeEndText.toIntOrNull() ?: state.totalSections
                                )
                            }
                        },
                        label = { Text("عدد مخصص") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.repeatMode == RepeatMode.SECTION_RANGE) {
                        OutlinedTextField(
                            value = rangeStartText,
                            onValueChange = { txt ->
                                rangeStartText = txt.filter { it.isDigit() }
                                val s = rangeStartText.toIntOrNull()
                                val e = rangeEndText.toIntOrNull()
                                if (s != null && e != null) {
                                    onConfigureRepeat(state.repeatMode, state.repeatTargetCount, s, e)
                                }
                            },
                            label = { Text("من مقطع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rangeEndText,
                            onValueChange = { txt ->
                                rangeEndText = txt.filter { it.isDigit() }
                                val s = rangeStartText.toIntOrNull()
                                val e = rangeEndText.toIntOrNull()
                                if (s != null && e != null) {
                                    onConfigureRepeat(state.repeatMode, state.repeatTargetCount, s, e)
                                }
                            },
                            label = { Text("إلى مقطع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Text("وضع متابعة الاستماع", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContinueMode.entries.forEach { cMode ->
                    FilterChip(
                        selected = state.continueMode == cMode,
                        onClick = { onContinueModeSelected(cMode) },
                        label = { Text(cMode.arabicLabel) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
