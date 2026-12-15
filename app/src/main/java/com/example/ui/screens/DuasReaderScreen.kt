package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.data.local.AppPreferences
import com.example.data.local.LocalProgressEntity
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import com.example.domain.model.MemorizationStatus
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuasReaderScreen(
    supplications: List<SupplicationEntity>,
    selectedSupplicationId: String,
    sections: List<SupplicationSectionEntity>,
    progressList: List<LocalProgressEntity>,
    preferences: AppPreferences,
    playbackState: PlaybackUiState,
    onSelectSupplication: (String) -> Unit,
    onToggleTashkeel: (Boolean) -> Unit,
    onSelectFontFamily: (String) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onPlayFull: (String, Int) -> Unit,
    onPlaySection: (String, Int) -> Unit,
    onPrevSection: () -> Unit,
    onNextSection: () -> Unit,
    onToggleBookmark: (String, Int) -> Unit,
    onMarkRead: (String, Int) -> Unit,
    onOpenAcademyForSection: (String, Int) -> Unit
) {
    val activeSup = supplications.firstOrNull { it.id == selectedSupplicationId }
    val progressBySection = progressList.filter { it.supplicationId == selectedSupplicationId }
        .associateBy { it.sectionNumber }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var searchQuery by remember(selectedSupplicationId) { mutableStateOf("") }

    val filteredSections = remember(sections, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) sections
        else {
            val plainQ = SupplicationCatalog.stripTashkeel(q)
            sections.filter {
                it.arabicTextWithTashkeel.contains(q, ignoreCase = true) ||
                    it.arabicTextPlain.contains(plainQ, ignoreCase = true) ||
                    it.sectionNumber.toString() == q
            }
        }
    }

    val completedCount = remember(progressBySection) {
        progressBySection.values.count { it.status != MemorizationStatus.UNREAD.name }
    }
    val readerFontFamily: FontFamily = when (preferences.readerFontFamily) {
        "TAJAWAL" -> TajawalFontFamily
        "SYSTEM" -> FontFamily.Default
        else -> AmiriFontFamily
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top Controls Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = if (supplications.isNotEmpty()) {
                        supplications.map { it.id to it.title }
                    } else {
                        listOf(
                            SupplicationCatalog.DUA_SABAH_ID to "دعاء الصباح",
                            SupplicationCatalog.DUA_KUMAYL_ID to "دعاء كميل"
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { idx, (id, title) ->
                            SegmentedButton(
                                selected = selectedSupplicationId == id,
                                onClick = { onSelectSupplication(id) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                                modifier = Modifier.testTag("tab_$id")
                            ) {
                                Text(title)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث داخل نص الدعاء أو برقم المقطع...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("duas_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onChangeFontSize(-2f) },
                                modifier = Modifier.testTag("font_decrease_btn")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "تصغير الخط")
                            }
                            Text("${preferences.readerFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelLarge)
                            IconButton(
                                onClick = { onChangeFontSize(2f) },
                                modifier = Modifier.testTag("font_increase_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "تكبير الخط")
                            }
                        }

                        FilterChip(
                            selected = preferences.showTashkeel,
                            onClick = { onToggleTashkeel(!preferences.showTashkeel) },
                            label = { Text(if (preferences.showTashkeel) "بالتشكيل" else "بدون تشكيل") }
                        )

                        Button(
                            onClick = { onPlayFull(selectedSupplicationId, 1) },
                            modifier = Modifier.testTag("play_full_dua_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("تشغيل كامل")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("AMIRI" to "خط أميري", "TAJAWAL" to "خط تجوال", "SYSTEM" to "الخط الافتراضي")
                            .forEach { (key, label) ->
                                FilterChip(
                                    selected = preferences.readerFontFamily == key,
                                    onClick = { onSelectFontFamily(key) },
                                    label = { Text(label) }
                                )
                            }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = onPrevSection) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = null)
                            Text("السابق")
                        }
                        TextButton(
                            onClick = {
                                val targetIdx = filteredSections.indexOfFirst { it.sectionNumber == playbackState.currentSectionNumber }
                                    .coerceAtLeast(0)
                                scope.launch { listState.animateScrollToItem(targetIdx + 1) }
                            }
                        ) {
                            Text("الانتقال للموضع (${playbackState.currentSectionNumber})")
                        }
                        OutlinedButton(onClick = onNextSection) {
                            Text("التالي")
                            Icon(Icons.Default.SkipNext, contentDescription = null)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (activeSup != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "المصدر الموثق: ${activeSup.sourceName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${activeSup.subtitle} • المقاطع المكتملة: $completedCount من ${sections.size}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                items(filteredSections, key = { it.id }) { sec ->
                    val progress = progressBySection[sec.sectionNumber]
                    val status = MemorizationStatus.fromRaw(progress?.status)
                    val isBookmarked = progress?.bookmarked == true
                    val isCurrentActive = playbackState.supplicationId == sec.supplicationId &&
                        playbackState.currentSectionNumber == sec.sectionNumber

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrentActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                        border = BorderStroke(
                            width = if (isCurrentActive) 2.dp else 1.dp,
                            color = if (isCurrentActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("section_card_${sec.sectionNumber}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "مقطع ${sec.sectionNumber}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = status.arabicLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }

                                Row {
                                    IconButton(
                                        onClick = { onToggleBookmark(sec.supplicationId, sec.sectionNumber) },
                                        modifier = Modifier.testTag("bookmark_btn_${sec.sectionNumber}")
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "علامة مرجعية",
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlaySection(sec.supplicationId, sec.sectionNumber) },
                                        modifier = Modifier.testTag("play_section_btn_${sec.sectionNumber}")
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "تشغيل المقطع",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (preferences.showTashkeel) sec.arabicTextWithTashkeel else sec.arabicTextPlain,
                                fontFamily = readerFontFamily,
                                fontSize = preferences.readerFontSizeSp.sp,
                                lineHeight = (preferences.readerFontSizeSp * 1.75f).sp,
                                fontWeight = FontWeight.Normal
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { onMarkRead(sec.supplicationId, sec.sectionNumber) }) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("تمت القراءة")
                                }
                                TextButton(onClick = { onOpenAcademyForSection(sec.supplicationId, sec.sectionNumber) }) {
                                    Icon(Icons.Default.School, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("احفظ هذا المقطع")
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}
