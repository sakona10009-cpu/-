package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.LocalProgressEntity
import com.example.data.local.LocalReviewEntity
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import com.example.domain.model.MemorizationStatus
import com.example.ui.theme.AmiriFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.AlertDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademyScreen(
    supplications: List<SupplicationEntity>,
    selectedSupplicationId: String,
    sections: List<SupplicationSectionEntity>,
    progressList: List<LocalProgressEntity>,
    reviewsList: List<LocalReviewEntity>,
    preferences: AppPreferences,
    initialSectionNumber: Int = 1,
    onSelectSupplication: (String) -> Unit,
    onPlaySection: (String, Int) -> Unit,
    onRecordStage: (String, Int, Int, Int) -> Unit,
    onRescheduleReview: (String, Int, Int) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = 5 Stages / Full Test, 1 = Reviews
    var fullSupplicationTestMode by remember { mutableStateOf(false) }
    var editingReview by remember { mutableStateOf<LocalReviewEntity?>(null) }
    var selectedSectionNum by remember(selectedSupplicationId, initialSectionNumber) {
        mutableIntStateOf(initialSectionNumber.coerceAtLeast(1))
    }
    var selectedStage by remember(selectedSupplicationId, selectedSectionNum) { mutableIntStateOf(1) }

    val progressMap = remember(progressList, selectedSupplicationId) {
        progressList.filter { it.supplicationId == selectedSupplicationId }
            .associateBy { it.sectionNumber }
    }
    val currentSection = sections.firstOrNull { it.sectionNumber == selectedSectionNum } ?: sections.firstOrNull()
    val currentProgress = currentSection?.let { progressMap[it.sectionNumber] }
    val status = MemorizationStatus.fromRaw(currentProgress?.status)

    val nowMs = System.currentTimeMillis()
    val dueReviews = reviewsList.filter { it.nextReviewEpochMs <= nowMs }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Academy Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_academy_banner_1797329706259),
                    contentDescription = "أكاديمية الحفظ والمراجعة",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xDD0A2E22), Color(0x880A2E22))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        "أكاديمية الحفظ والمراجعة",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFE6C875)
                    )
                    Text(
                        "٥ مراحل تفاعلية + جدول مراجعة متباعد (+١، +٣، +٧، +١٤، +٣٠ يوماً)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFAF7F0)
                    )
                }
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("مراحل الحفظ الخمس") },
                    modifier = Modifier.testTag("academy_tab_stages")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("مراجعات اليوم (${dueReviews.size})") },
                    modifier = Modifier.testTag("academy_tab_reviews")
                )
            }

            if (activeTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Supplication Switcher
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            supplications.forEachIndexed { idx, sup ->
                                SegmentedButton(
                                    selected = sup.id == selectedSupplicationId,
                                    onClick = {
                                        onSelectSupplication(sup.id)
                                        selectedSectionNum = 1
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = supplications.size)
                                ) {
                                    Text(sup.title)
                                }
                            }
                        }
                    }

                    // Section vs Full-Supplication Test Mode Toggle
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !fullSupplicationTestMode,
                                onClick = { fullSupplicationTestMode = false },
                                label = { Text("حفظ واختبار مقطع محدد") }
                            )
                            FilterChip(
                                selected = fullSupplicationTestMode,
                                onClick = { fullSupplicationTestMode = true },
                                label = { Text("اختبار الدعاء كاملاً") },
                                modifier = Modifier.testTag("full_supplication_test_chip")
                            )
                        }
                    }

                    if (!fullSupplicationTestMode) {
                        // Section Selector Chips
                        item {
                            Text("اختر المقطع للبدء أو المراجعة:", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(sections, key = { it.id }) { sec ->
                                    val secProg = progressMap[sec.sectionNumber]
                                    val secStatus = MemorizationStatus.fromRaw(secProg?.status)
                                    val suffix = when (secStatus) {
                                        MemorizationStatus.TESTED -> " ★"
                                        MemorizationStatus.MEMORIZED -> " ✓"
                                        MemorizationStatus.READ -> " •"
                                        MemorizationStatus.UNREAD -> ""
                                    }
                                    FilterChip(
                                        selected = sec.sectionNumber == selectedSectionNum,
                                        onClick = { selectedSectionNum = sec.sectionNumber },
                                        label = { Text("مقطع ${sec.sectionNumber}$suffix") },
                                        modifier = Modifier.testTag("academy_sec_${sec.sectionNumber}")
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            FullSupplicationMasteryQuiz(
                                supplicationId = selectedSupplicationId,
                                supplicationTitle = supplications.firstOrNull { it.id == selectedSupplicationId }?.title ?: "الدعاء",
                                sections = sections,
                                showTashkeel = preferences.showTashkeel,
                                fontSizeSp = preferences.readerFontSizeSp,
                                onPassedSections = { testedSectionNumbers, score ->
                                    testedSectionNumbers.forEach { secNum ->
                                        onRecordStage(selectedSupplicationId, secNum, 5, score)
                                    }
                                }
                            )
                        }
                    }

                    // Status & Stage Pills
                    if (!fullSupplicationTestMode && currentSection != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "المقطع ${currentSection.sectionNumber} — ${status.arabicLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        TextButton(
                                            onClick = { onPlaySection(selectedSupplicationId, currentSection.sectionNumber) }
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("سماع")
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val stageLabels = listOf(
                                            1 to "١. اقرأ واسمع",
                                            2 to "٢. إخفاء كلمات",
                                            3 to "٣. ترتيب الكلمات",
                                            4 to "٤. إكمال العبارة",
                                            5 to "٥. اختبار التثبيت"
                                        )
                                        stageLabels.forEach { (num, label) ->
                                            val completed = (currentProgress?.highestStage ?: 0) >= num
                                            FilterChip(
                                                selected = selectedStage == num,
                                                onClick = { selectedStage = num },
                                                leadingIcon = if (completed) {
                                                    { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                } else null,
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("academy_stage_$num")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Stage Content
                        item(key = "${currentSection.id}_$selectedStage") {
                            val displayText = if (preferences.showTashkeel) {
                                currentSection.arabicTextWithTashkeel
                            } else {
                                currentSection.arabicTextPlain
                            }
                            when (selectedStage) {
                                1 -> StageOneReadAndListen(
                                    text = displayText,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    onPlay = { onPlaySection(selectedSupplicationId, currentSection.sectionNumber) },
                                    onComplete = {
                                        onRecordStage(selectedSupplicationId, currentSection.sectionNumber, 1, 100)
                                        selectedStage = 2
                                    }
                                )
                                2 -> StageTwoHideWords(
                                    sectionId = currentSection.id,
                                    text = displayText,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    onPassed = { score ->
                                        onRecordStage(selectedSupplicationId, currentSection.sectionNumber, 2, score)
                                        selectedStage = 3
                                    }
                                )
                                3 -> StageThreeOrderWords(
                                    sectionId = currentSection.id,
                                    text = displayText,
                                    onPassed = { score ->
                                        onRecordStage(selectedSupplicationId, currentSection.sectionNumber, 3, score)
                                        selectedStage = 4
                                    }
                                )
                                4 -> StageFourCompletePhrase(
                                    sectionId = currentSection.id,
                                    text = displayText,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    onPassed = { score ->
                                        onRecordStage(selectedSupplicationId, currentSection.sectionNumber, 4, score)
                                        selectedStage = 5
                                    }
                                )
                                5 -> StageFiveMasteryTest(
                                    sectionId = currentSection.id,
                                    text = displayText,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    onPassed = { score ->
                                        onRecordStage(selectedSupplicationId, currentSection.sectionNumber, 5, score)
                                    }
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(72.dp)) }
                }
            } else {
                // Spaced Repetition Reviews Tab
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (reviewsList.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Text("لا توجد مراجعات مجدولة بعد", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        "عندما تجتاز المرحلة ٥ لأي مقطع سيُجدول تلقائياً للمراجعة بعد يوم، ٣ أيام، ٧ أيام، ١٤ يوماً، و٣٠ يوماً.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    } else {
                        items(reviewsList, key = { it.id }) { rev ->
                            val isDue = rev.nextReviewEpochMs <= nowMs
                            val supTitle = supplications.firstOrNull { it.id == rev.supplicationId }?.title ?: rev.supplicationId
                            val dateFmt = remember(rev.nextReviewEpochMs) {
                                SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date(rev.nextReviewEpochMs))
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDue) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (isDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "$supTitle — مقطع ${rev.sectionNumber}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (isDue) "مستحق للمراجعة اليوم (فترة +${rev.intervalDays} يوم)"
                                            else "المراجعة القادمة: $dateFmt (+${rev.intervalDays} يوم)",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            "مرات المراجعة المنجزة: ${rev.completedReviews}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = {
                                                onSelectSupplication(rev.supplicationId)
                                                selectedSectionNum = rev.sectionNumber
                                                selectedStage = 5
                                                fullSupplicationTestMode = false
                                                activeTab = 0
                                            },
                                            modifier = Modifier.testTag("review_now_${rev.id}")
                                        ) {
                                            Text("مراجعة")
                                        }
                                        TextButton(
                                            onClick = { editingReview = rev },
                                            modifier = Modifier.testTag("edit_review_date_${rev.id}")
                                        ) {
                                            Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تعديل الموعد")
                                        }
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

    editingReview?.let { rev ->
        AlertDialog(
            onDismissRequest = { editingReview = null },
            title = { Text("تعديل موعد المراجعة — مقطع ${rev.sectionNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر الفاصل الزمني الجديد للمراجعة:", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "غداً (+١ يوم)", 3 to "بعد ٣ أيام", 7 to "بعد أسبوع", 14 to "بعد ١٤ يوماً", 30 to "بعد شهر").forEach { (days, label) ->
                            OutlinedButton(onClick = {
                                onRescheduleReview(rev.supplicationId, rev.sectionNumber, days)
                                editingReview = null
                            }) {
                                Text(label)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { editingReview = null }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun StageOneReadAndListen(
    text: String,
    fontSizeSp: Float,
    onPlay: () -> Unit,
    onComplete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المرحلة ١: قراءة واستماع بتركيز", style = MaterialTheme.typography.titleLarge)
            Text(
                text = text,
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.75f).sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onPlay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("استمع للمقطع")
                }
                Button(
                    onClick = onComplete,
                    modifier = Modifier.weight(1f).testTag("stage1_complete_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("أكملت القراءة والسماع")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageTwoHideWords(
    sectionId: String,
    text: String,
    fontSizeSp: Float,
    onPassed: (Int) -> Unit
) {
    val words = remember(sectionId, text) { text.split(Regex("\\s+")).filter { it.isNotBlank() } }
    val hiddenIndices = remember(words) {
        words.indices.filter { idx -> idx % 3 == 1 && words[idx].length > 2 }.take(6)
    }
    val chosen = remember(sectionId) { mutableStateListOf<String>() }
    val bank = remember(hiddenIndices) {
        hiddenIndices.map { words[it] }.shuffled(java.util.Random(sectionId.hashCode().toLong()))
    }
    var feedback by remember(sectionId) { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المرحلة ٢: أكمل الكلمات المخفية", style = MaterialTheme.typography.titleLarge)

            val rendered = buildString {
                var blankCursor = 0
                words.forEachIndexed { idx, w ->
                    if (idx in hiddenIndices) {
                        val filled = chosen.getOrNull(blankCursor)
                        append(if (filled != null) " [$filled] " else " [____] ")
                        blankCursor++
                    } else {
                        append(w).append(' ')
                    }
                }
            }

            Text(
                text = rendered,
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.7f).sp
            )

            if (hiddenIndices.isNotEmpty()) {
                Text("اختر الكلمات بالترتيب لملء الفراغات:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bank.forEach { w ->
                        OutlinedButton(
                            onClick = { if (chosen.size < hiddenIndices.size) chosen.add(w) },
                            enabled = chosen.size < hiddenIndices.size
                        ) { Text(w) }
                    }
                }
            }

            if (feedback != null) {
                Text(feedback!!, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { chosen.clear(); feedback = null }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة")
                }
                Button(
                    onClick = {
                        if (hiddenIndices.isEmpty()) {
                            onPassed(100)
                        } else {
                            val correct = hiddenIndices.indices.count { i -> chosen.getOrNull(i) == words[hiddenIndices[i]] }
                            val score = (correct * 100) / hiddenIndices.size
                            if (score >= 70) {
                                onPassed(score)
                            } else {
                                feedback = "النتيجة $score% — حاول ترتيب الكلمات بدقة أكثر (المطلوب 70% فأعلى)."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("stage2_verify_button")
                ) {
                    Text("تحقق وانتقل للمرحلة ٣")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageThreeOrderWords(
    sectionId: String,
    text: String,
    onPassed: (Int) -> Unit
) {
    val targetWords = remember(sectionId, text) {
        text.split(Regex("\\s+")).filter { it.isNotBlank() }.take(8)
    }
    val shuffled = remember(targetWords) {
        targetWords.withIndex().shuffled(java.util.Random(sectionId.hashCode().toLong() + 7))
    }
    val selectedIndices = remember(sectionId) { mutableStateListOf<Int>() }
    var feedback by remember(sectionId) { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المرحلة ٣: ترتيب بداية المقطع", style = MaterialTheme.typography.titleLarge)

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (selectedIndices.isEmpty()) "اضغط على الكلمات أدناه لترتيب العبارة..."
                    else selectedIndices.joinToString(" ") { targetWords[it] },
                    modifier = Modifier.padding(14.dp),
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shuffled.forEach { indexed ->
                    val used = indexed.index in selectedIndices
                    FilterChip(
                        selected = used,
                        onClick = { if (!used) selectedIndices.add(indexed.index) },
                        label = { Text(indexed.value) }
                    )
                }
            }

            if (feedback != null) {
                Text(feedback!!, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { selectedIndices.clear(); feedback = null }) {
                    Text("مسح وإعادة")
                }
                Button(
                    onClick = {
                        val matches = targetWords.indices.count { i -> selectedIndices.getOrNull(i) == i }
                        val score = if (targetWords.isEmpty()) 100 else (matches * 100) / targetWords.size
                        if (score >= 75) {
                            onPassed(score)
                        } else {
                            feedback = "الترتيب مطابق بنسبة $score% — أعد المحاولة للوصول إلى 75% فأعلى."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("stage3_verify_button")
                ) {
                    Text("تأكيد الترتيب")
                }
            }
        }
    }
}

@Composable
private fun StageFourCompletePhrase(
    sectionId: String,
    text: String,
    fontSizeSp: Float,
    onPassed: (Int) -> Unit
) {
    val words = remember(sectionId, text) { text.split(Regex("\\s+")).filter { it.isNotBlank() } }
    val splitPoint = (words.size / 2).coerceAtLeast(1)
    val firstHalf = remember(words) { words.take(splitPoint).joinToString(" ") }
    val correctSecondHalf = remember(words) { words.drop(splitPoint).joinToString(" ") }
    val options = remember(sectionId, words) {
        val tailWords = words.drop(splitPoint)
        val distractor1 = if (tailWords.size > 3) tailWords.reversed().joinToString(" ") else "وَأَعِذْنِي مِنْ هَوَايَ وَزَلَلِي"
        val distractor2 = words.take(tailWords.size.coerceAtLeast(3)).reversed().joinToString(" ")
        listOf(correctSecondHalf, distractor1, distractor2)
            .distinct()
            .shuffled(java.util.Random(sectionId.hashCode().toLong() + 19))
    }
    var selectedOption by remember(sectionId) { mutableStateOf<String?>(null) }
    var feedback by remember(sectionId) { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المرحلة ٤: إكمال العبارة", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "$firstHalf ...",
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.7f).sp
            )
            options.forEach { opt ->
                val isSelected = selectedOption == opt
                Card(
                    onClick = { selectedOption = opt },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = opt,
                        modifier = Modifier.padding(12.dp),
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp
                    )
                }
            }
            if (feedback != null) {
                Text(feedback!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    if (selectedOption == correctSecondHalf) {
                        onPassed(100)
                    } else {
                        feedback = "التكملة المختارة غير مطابقة لنص الدعاء، حاول مرة أخرى."
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("stage4_verify_button")
            ) {
                Text("تحقق وانتقل للاختبار النهائي")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageFiveMasteryTest(
    sectionId: String,
    text: String,
    fontSizeSp: Float,
    onPassed: (Int) -> Unit
) {
    val words = remember(sectionId, text) { text.split(Regex("\\s+")).filter { it.isNotBlank() } }
    val testIndices = remember(words) {
        words.indices.filter { it % 4 == 2 && words[it].length > 2 }.take(5)
    }
    val chosen = remember(sectionId) { mutableStateListOf<String>() }
    val bank = remember(testIndices) {
        testIndices.map { words[it] }.shuffled(java.util.Random(sectionId.hashCode().toLong() + 31))
    }
    var resultText by remember(sectionId) { mutableStateOf<String?>(null) }
    var answerChecks by remember(sectionId) { mutableStateOf<List<Triple<Int, String, String>>>(emptyList()) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المرحلة ٥: اختبار التثبيت وجدولة المراجعة", style = MaterialTheme.typography.titleLarge)

            val rendered = buildString {
                var c = 0
                words.forEachIndexed { idx, w ->
                    if (idx in testIndices) {
                        append(chosen.getOrNull(c)?.let { " [$it] " } ?: " [؟] ")
                        c++
                    } else append(w).append(' ')
                }
            }
            Text(
                text = rendered,
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.7f).sp
            )

            if (testIndices.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bank.forEach { w ->
                        OutlinedButton(
                            onClick = { if (chosen.size < testIndices.size) chosen.add(w) },
                            enabled = chosen.size < testIndices.size
                        ) { Text(w) }
                    }
                }
            }

            if (resultText != null) {
                Text(resultText!!, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            if (answerChecks.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تفاصيل الإجابات الصحيحة والخاطئة:", style = MaterialTheme.typography.labelLarge)
                        answerChecks.forEach { (num, given, expected) ->
                            val isCorrect = given == expected
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isCorrect) "فراغ $num: إجابتك «$given» صحيحة"
                                    else "فراغ $num: إجابتك «${given.ifBlank { "فارغ" }}» — الصحيح «$expected»",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { chosen.clear(); resultText = null; answerChecks = emptyList() }) {
                    Text("إعادة الاختبار")
                }
                Button(
                    onClick = {
                        val breakdown = testIndices.indices.map { i ->
                            Triple(i + 1, chosen.getOrNull(i).orEmpty(), words[testIndices[i]])
                        }
                        answerChecks = breakdown
                        val score = if (testIndices.isEmpty()) 100 else {
                            val ok = breakdown.count { it.second == it.third }
                            (ok * 100) / testIndices.size
                        }
                        if (score >= 80) {
                            resultText = "تم تثبيت الحفظ بنجاح بنسبة $score%! وتمت جدولة المراجعة المتباعدة."
                            onPassed(score)
                        } else {
                            resultText = "حصلت على $score% — يلزم 80% فأعلى لاجتياز الاختبار."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("stage5_submit_test"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("اعتماد النتيجة وجدولة المراجعة")
                }
            }
        }
    }
}

private data class FullQuizItem(
    val sectionNumber: Int,
    val promptText: String,
    val expectedWord: String,
    val options: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullSupplicationMasteryQuiz(
    supplicationId: String,
    supplicationTitle: String,
    sections: List<SupplicationSectionEntity>,
    showTashkeel: Boolean,
    fontSizeSp: Float,
    onPassedSections: (List<Int>, Int) -> Unit
) {
    val questions = remember(supplicationId, sections, showTashkeel) {
        if (sections.isEmpty()) emptyList()
        else {
            val step = (sections.size / 6).coerceAtLeast(1)
            val sampled = sections.filterIndexed { index, _ -> index % step == 0 }.take(6)
            val allWords = sections.flatMap { sec ->
                (if (showTashkeel) sec.arabicTextWithTashkeel else sec.arabicTextPlain)
                    .split(Regex("\\s+")).filter { it.length > 3 }
            }.distinct()

            sampled.mapIndexedNotNull { idx, sec ->
                val raw = if (showTashkeel) sec.arabicTextWithTashkeel else sec.arabicTextPlain
                val wList = raw.split(Regex("\\s+")).filter { it.isNotBlank() }
                val targetWord = wList.firstOrNull { it.length > 3 } ?: wList.lastOrNull() ?: return@mapIndexedNotNull null
                val prompt = wList.joinToString(" ") { if (it == targetWord) "[____]" else it }
                val distractors = allWords.filter { it != targetWord }
                    .shuffled(java.util.Random(supplicationId.hashCode().toLong() + idx))
                    .take(2)
                val opts = (listOf(targetWord) + distractors).distinct()
                    .shuffled(java.util.Random(supplicationId.hashCode().toLong() + sec.sectionNumber))
                FullQuizItem(sec.sectionNumber, prompt, targetWord, opts)
            }
        }
    }

    val selectedAnswers = remember(supplicationId) { androidx.compose.runtime.mutableStateMapOf<Int, String>() }
    var graded by remember(supplicationId) { mutableStateOf(false) }
    var summaryMsg by remember(supplicationId) { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("اختبار $supplicationTitle كاملاً", style = MaterialTheme.typography.titleLarge)
            Text(
                "أجب عن الأسئلة المنتقاة من مقاطع الدعاء، وسيتم عرض الإجابات الصحيحة والخاطئة فوراً.",
                style = MaterialTheme.typography.bodyMedium
            )

            questions.forEach { q ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مقطع ${q.sectionNumber}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = q.promptText,
                            fontFamily = AmiriFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.65f).sp
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            q.options.forEach { opt ->
                                FilterChip(
                                    selected = selectedAnswers[q.sectionNumber] == opt,
                                    onClick = { if (!graded) selectedAnswers[q.sectionNumber] = opt },
                                    label = { Text(opt) }
                                )
                            }
                        }
                        if (graded) {
                            val chosen = selectedAnswers[q.sectionNumber]
                            val ok = chosen == q.expectedWord
                            Text(
                                text = if (ok) "إجابة صحيحة: ${q.expectedWord}"
                                else "إجابة خاطئة (${chosen ?: "لم تُختر"}) — الصحيح: ${q.expectedWord}",
                                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (summaryMsg != null) {
                Text(summaryMsg!!, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    selectedAnswers.clear()
                    graded = false
                    summaryMsg = null
                }) { Text("إعادة") }
                Button(
                    onClick = {
                        graded = true
                        val total = questions.size.coerceAtLeast(1)
                        val correctCount = questions.count { selectedAnswers[it.sectionNumber] == it.expectedWord }
                        val score = (correctCount * 100) / total
                        if (score >= 80) {
                            summaryMsg = "أحسنت! نتيجتك $score% ($correctCount من $total) — تم توثيق الحفظ للمقاطع المختبرة."
                            onPassedSections(questions.map { it.sectionNumber }, score)
                        } else {
                            summaryMsg = "نتيجتك $score% ($correctCount من $total) — راجع الإجابات الموضحة أعلاه ثم أعد المحاولة."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("submit_full_dua_quiz_btn")
                ) { Text("تصحيح الاختبار الكامل") }
            }
        }
    }
}
