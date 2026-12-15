package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.data.local.LocalAchievementEntity
import com.example.data.local.LocalNotificationEntity
import com.example.data.local.LocalProgressEntity
import com.example.data.local.LocalReviewEntity
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationEntity
import com.example.domain.model.MemorizationStatus
import com.example.domain.model.UserProfile
import com.example.ui.components.islamicGeometricPattern
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    supplications: List<SupplicationEntity>,
    progressList: List<LocalProgressEntity>,
    reviewsList: List<LocalReviewEntity>,
    achievements: List<LocalAchievementEntity>,
    notifications: List<LocalNotificationEntity>,
    playbackState: PlaybackUiState,
    isOnline: Boolean,
    onOpenSupplication: (String) -> Unit,
    onListenSupplication: (String) -> Unit,
    onOpenAcademy: (String) -> Unit,
    onOpenRecitersOffline: () -> Unit,
    onOpenSocial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShareStory: () -> Unit,
    onMarkNotificationsRead: () -> Unit
) {
    var showNotificationsDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val encouragingPhrases = remember {
        listOf(
            "ألا بذكر الله تطمئن القلوب — خصص دقائق هادئة للذكر اليوم.",
            "قليلٌ دائم من الدعاء والحفظ يثمر سكينةً في القلب.",
            "اجعل الذكر رفيق يومك في الصباح والمساء بلا تكلف.",
            "كل مقطع تقرأه أو تراجعه خطوةٌ مباركة في رحلتك.",
            "ابدأ بما تيسّر لك اليوم، والله يتقبل منك ويبارك في وقتك."
        )
    }
    var phraseIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(8000L)
            phraseIdx = (phraseIdx + 1) % encouragingPhrases.size
        }
    }

    val dateLabel = remember {
        SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar")).format(Date())
    }
    val totalSections = supplications.sumOf { it.sectionCount }.coerceAtLeast(40)
    val memorizedCount = progressList.count {
        it.status == MemorizationStatus.MEMORIZED.name || it.status == MemorizationStatus.TESTED.name
    }
    val completionPercent = ((memorizedCount * 100) / totalSections).coerceIn(0, 100)
    val nowMs = System.currentTimeMillis()
    val dueReviews = reviewsList.filter { it.nextReviewEpochMs <= nowMs }
    val unreadNotifications = notifications.count { !it.isRead }
    val weeklyGoal = (userProfile?.weeklyGoalSections ?: 5L).toInt().coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .islamicGeometricPattern(MaterialTheme.colorScheme.secondary.copy(alpha = 0.04f)),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Sanctuary Header Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary_1797329705710),
                            contentDescription = "خلفية رفقة الذكر",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x55061610), Color(0xE80A2E22))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.app_icon_foreground_1797329703887),
                                        contentDescription = "شعار رفقة الذكر",
                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "رفقة الذكر",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color(0xFFE6C875)
                                        )
                                        Text(
                                            text = "اجعل الذكر رفيق يومك",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFAF7F0)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            onMarkNotificationsRead()
                                            showNotificationsDialog = true
                                        },
                                        modifier = Modifier.testTag("home_notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifications > 0) {
                                                    Badge { Text("$unreadNotifications") }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Notifications,
                                                contentDescription = "الإشعارات",
                                                tint = Color(0xFFFAF7F0)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onOpenShareStory,
                                        modifier = Modifier.testTag("home_share_story_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "مشاركة التطبيق",
                                            tint = Color(0xFFE6C875)
                                        )
                                    }
                                }
                            }

                            Column {
                                Text(
                                    text = "السلام عليكم، ${userProfile?.displayName ?: "رفيق الذكر"}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD9B864)
                                )
                            }
                        }
                    }
                }
            }

            if (!isOnline) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.OfflinePin, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "أنت تعمل الآن دون إنترنت — قراءة الأدعية والحفظ والملفات المحملة تعمل بالكامل.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Variable Encouraging Arabic Phrase Card
            item {
                Card(
                    onClick = { phraseIdx = (phraseIdx + 1) % encouragingPhrases.size },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("home_encouraging_phrase_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إشراقة اليوم",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = encouragingPhrases[phraseIdx],
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "تبديل العبارة التشجيعية",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // All 10 Quick Access Home Actions
            item {
                Text("الوصول السريع", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                val quickItems: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>> = listOf(
                    Triple("دعاء الصباح", Icons.Default.MenuBook) { onOpenSupplication(SupplicationCatalog.DUA_SABAH_ID) },
                    Triple("دعاء كميل", Icons.Default.MenuBook) { onOpenSupplication(SupplicationCatalog.DUA_KUMAYL_ID) },
                    Triple("مكتبة الأدعية", Icons.Default.MenuBook) { onOpenSupplication(SupplicationCatalog.DUA_SABAH_ID) },
                    Triple("الاستماع إلى القراء", Icons.Default.Headphones) { onOpenRecitersOffline() },
                    Triple("الحفظ والتسميع", Icons.Default.School) { onOpenAcademy(SupplicationCatalog.DUA_SABAH_ID) },
                    Triple("التنزيلات دون إنترنت", Icons.Default.CloudDownload) { onOpenRecitersOffline() },
                    Triple("تقدمي وإنجازاتي", Icons.Default.TrendingUp) {
                        scope.launch {
                            val targetIdx = (listState.layoutInfo.totalItemsCount - 3).coerceAtLeast(0)
                            listState.animateScrollToItem(targetIdx)
                        }
                        Unit
                    },
                    Triple("الأصدقاء والمشاركة", Icons.Default.Group) { onOpenSocial() },
                    Triple("التذكيرات والإشعارات", Icons.Default.Notifications) {
                        onMarkNotificationsRead()
                        showNotificationsDialog = true
                    },
                    Triple("الإعدادات", Icons.Default.Settings) { onOpenSettings() }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2
                ) {
                    quickItems.forEach { (title, icon, action) ->
                        Card(
                            onClick = action,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(title, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Daily Wird Reminder & Last Position Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text("تذكير الورد اليومي", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "حافظ على وردك من دعاء الصباح اليوم قبل شروق الشمس.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { onOpenSupplication(playbackState.supplicationId) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(6.dp))
                                Text("آخر موضع قراءة", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "${playbackState.supplicationTitle} — المقطع ${playbackState.currentSectionNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Supplication Cards: Dua Sabah & Dua Kumayl
            item {
                Text("الأدعية المباركة", style = MaterialTheme.typography.titleLarge)
            }

            items(supplications, key = { it.id }) { sup ->
                val savedCount = progressList.count {
                    it.supplicationId == sup.id &&
                        (it.status == MemorizationStatus.MEMORIZED.name || it.status == MemorizationStatus.TESTED.name)
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_card_${sup.id}")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sup.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sup.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${sup.sectionCount} مقطعاً",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Text(
                            text = "المحفوظ: $savedCount من ${sup.sectionCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onListenSupplication(sup.id) },
                                modifier = Modifier.weight(1f).testTag("listen_${sup.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("الاستماع")
                            }
                            FilledTonalButton(
                                onClick = { onOpenSupplication(sup.id) },
                                modifier = Modifier.weight(1f).testTag("read_${sup.id}")
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("قراءة")
                            }
                            OutlinedButton(
                                onClick = { onOpenAcademy(sup.id) },
                                modifier = Modifier.weight(1f).testTag("memorize_${sup.id}")
                            ) {
                                Icon(Icons.Default.School, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("الحفظ")
                            }
                        }
                    }
                }
            }

            // Today's Reviews & Personal Progress
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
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
                            Text("نسبة الإنجاز الشخصية", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "$completionPercent%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completionPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("المحفوظ: $memorizedCount من $totalSections مقطع", style = MaterialTheme.typography.bodyMedium)
                            Text("الهدف الأسبوعي: $memorizedCount / $weeklyGoal", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مراجعات اليوم المستحقة: ${dueReviews.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            TextButton(onClick = { onOpenAcademy(SupplicationCatalog.DUA_SABAH_ID) }) {
                                Text("متابعة المراجعة")
                            }
                        }
                    }
                }
            }

            // Achievements & Share Story
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الإنجازات", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onOpenShareStory) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة التطبيق")
                    }
                }
                if (achievements.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "احفظ أول مقطع لتبدأ رحلة الأوسمة والتشجيع في رفقة الذكر.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(achievements, key = { it.id }) { ach ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.width(220.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(ach.title, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ach.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("الإشعارات والتشجيعات") },
            text = {
                if (notifications.isEmpty()) {
                    Text("لا توجد إشعارات بعد.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.take(10).forEach { notif ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.labelLarge)
                                    Text(notif.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("حسناً") }
            }
        )
    }
}
