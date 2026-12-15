package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.download.ActiveDownloadProgress
import com.example.data.local.AudioFileEntity
import com.example.data.local.ReaderEntity
import com.example.data.local.SupplicationCatalog
import com.example.domain.model.DownloadStatus
import com.example.domain.model.ReaderGroup

@Composable
fun RecitersAndOfflineScreen(
    readers: List<ReaderEntity>,
    audioFiles: List<AudioFileEntity>,
    selectedReaderId: String,
    activeDownloads: Map<String, ActiveDownloadProgress>,
    usedStorageMb: String,
    isAdmin: Boolean,
    onSelectFavoriteReader: (String) -> Unit,
    onListenRecording: (ReaderEntity, AudioFileEntity) -> Unit,
    onDownloadAudio: (AudioFileEntity) -> Unit,
    onDownloadAllForReader: (String) -> Unit,
    onPauseDownload: (String) -> Unit,
    onDeleteDownload: (AudioFileEntity) -> Unit,
    onImportLocalAudio: (Uri, ReaderEntity, String, Int, String) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    var offlineFilterGroup by remember { mutableStateOf<ReaderGroup?>(null) }
    var importTargetReader by remember { mutableStateOf<ReaderEntity?>(null) }
    var importSupId by remember { mutableStateOf(SupplicationCatalog.DUA_SABAH_ID) }
    var importSectionText by remember { mutableStateOf("0") }
    var importTitle by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val reader = importTargetReader
        if (uri != null && reader != null) {
            val secNum = importSectionText.toIntOrNull()?.coerceIn(0, 500) ?: 0
            val defaultTitle = if (importSupId == SupplicationCatalog.DUA_KUMAYL_ID) "دعاء كميل" else "دعاء الصباح"
            onImportLocalAudio(uri, reader, importSupId, secNum, importTitle.ifBlank { defaultTitle })
            importTargetReader = null
        }
    }

    val offlineFiles = audioFiles.filter {
        it.downloadStatus == DownloadStatus.COMPLETED.name &&
            (offlineFilterGroup == null || it.readerGroup == offlineFilterGroup?.name)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Offline Storage Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("التسجيلات المحملة دون إنترنت", style = MaterialTheme.typography.titleLarge)
                            }
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = usedStorageMb,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = offlineFilterGroup == null,
                                onClick = { offlineFilterGroup = null },
                                label = { Text("الكل") }
                            )
                            ReaderGroup.entries.forEach { grp ->
                                FilterChip(
                                    selected = offlineFilterGroup == grp,
                                    onClick = { offlineFilterGroup = grp },
                                    label = { Text(grp.arabicTitle) }
                                )
                            }
                        }

                        if (offlineFiles.isEmpty()) {
                            Text(
                                "لا توجد ملفات محملة حالياً في هذه الفئة. يمكنك تحميل التسجيلات المتاحة أو استيراد ملف صوتي موثّق من هاتفك للعمل دون إنترنت.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            offlineFiles.forEach { file ->
                                val reader = readers.firstOrNull { it.id == file.readerId }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.OfflinePin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.title, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "${file.readerName} • ${formatBytes(file.totalBytes)}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        if (reader != null) {
                                            IconButton(onClick = { onListenRecording(reader, file) }) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "تشغيل دون إنترنت")
                                            }
                                        }
                                        IconButton(onClick = { onDeleteDownload(file) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الملف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 Groups strictly as requested
            ReaderGroup.entries.forEach { group ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (group) {
                                ReaderGroup.HAMAD_ABU_ALI -> "المجموعة الأولى: حمد أبو علي (القارئ الأساسي)"
                                ReaderGroup.IRAQI -> "المجموعة الثانية: القراء العراقيون"
                                ReaderGroup.IRANIAN -> "المجموعة الثالثة: القراء الإيرانيون"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val groupReaders = readers.filter { it.groupType == group.name }
                if (groupReaders.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "لا يوجد قرّاء مضافون في «${group.arabicTitle}» بعد. تلتزم رفقة الذكر بعدم إضافة أسماء أو تسجيلات غير موثقة.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (isAdmin) {
                                    OutlinedButton(onClick = onOpenAdminPanel) {
                                        Text("إضافة قارئ من لوحة الإدارة")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(groupReaders, key = { it.id }) { reader ->
                        val readerRecordings = audioFiles.filter { it.readerId == reader.id }
                        val isFavorite = selectedReaderId == reader.id
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(
                                width = if (isFavorite) 2.dp else 1.dp,
                                color = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("reader_card_${reader.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (reader.photoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = reader.photoUrl,
                                            contentDescription = reader.name,
                                            modifier = Modifier.size(54.dp).clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(reader.name, style = MaterialTheme.typography.titleLarge)
                                        if (reader.bio.isNotBlank()) {
                                            Text(reader.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSelectFavoriteReader(reader.id) },
                                        modifier = Modifier.testTag("fav_reader_${reader.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "تعيين كقارئ مفضل",
                                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (readerRecordings.isEmpty()) {
                                    Text(
                                        "لم تُربط تسجيلات لهذا القارئ بعد — يمكنك إضافة تسجيل موثّق عبر لوحة الإدارة أو استيراد ملفك الصوتي المأذون من جهازك.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    readerRecordings.forEach { file ->
                                        val live = activeDownloads[file.id]
                                        val status = live?.status ?: DownloadStatus.fromRaw(file.downloadStatus)
                                        val totalBytes = (live?.totalBytes ?: file.totalBytes).coerceAtLeast(1L)
                                        val dlBytes = live?.downloadedBytes ?: file.downloadedBytes

                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(file.title, style = MaterialTheme.typography.labelLarge)
                                                        val secLabel = if (file.sectionNumber == 0) "الدعاء كاملاً" else "المقطع ${file.sectionNumber}"
                                                        Text(
                                                            "$secLabel • ${status.arabicLabel} • ${formatBytes(file.totalBytes)}",
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                    IconButton(onClick = { onListenRecording(reader, file) }) {
                                                        Icon(Icons.Default.PlayArrow, contentDescription = "الاستماع", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                    when (status) {
                                                        DownloadStatus.DOWNLOADING -> {
                                                            IconButton(onClick = { onPauseDownload(file.id) }) {
                                                                Icon(Icons.Default.Pause, contentDescription = "إيقاف التحميل")
                                                            }
                                                        }
                                                        DownloadStatus.COMPLETED -> {
                                                            IconButton(onClick = { onDeleteDownload(file) }) {
                                                                Icon(Icons.Default.Delete, contentDescription = "حذف المحمل", tint = MaterialTheme.colorScheme.error)
                                                            }
                                                        }
                                                        else -> {
                                                            IconButton(onClick = { onDownloadAudio(file) }) {
                                                                Icon(Icons.Default.Download, contentDescription = "تحميل للاستماع دون إنترنت")
                                                            }
                                                        }
                                                    }
                                                }
                                                if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED) {
                                                    Spacer(Modifier.height(6.dp))
                                                    LinearProgressIndicator(
                                                        progress = { (dlBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                val hasRemotePending = readerRecordings.any {
                                    it.audioUrl.startsWith("http") &&
                                        it.downloadStatus != DownloadStatus.COMPLETED.name
                                }
                                if (hasRemotePending) {
                                    OutlinedButton(
                                        onClick = { onDownloadAllForReader(reader.id) },
                                        modifier = Modifier.fillMaxWidth().testTag("download_all_${reader.id}")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تنزيل جميع تسجيلات ${reader.name} دون إنترنت")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        importTargetReader = reader
                                        importTitle = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("import_audio_${reader.id}")
                                ) {
                                    Icon(Icons.Default.AudioFile, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("استيراد ملف صوتي موثّق من الجهاز لـ ${reader.name}")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (importTargetReader != null) {
        AlertDialog(
            onDismissRequest = { importTargetReader = null },
            title = { Text("استيراد تسجيل موثّق — ${importTargetReader?.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = importSupId == SupplicationCatalog.DUA_SABAH_ID,
                            onClick = { importSupId = SupplicationCatalog.DUA_SABAH_ID },
                            label = { Text("دعاء الصباح") }
                        )
                        FilterChip(
                            selected = importSupId == SupplicationCatalog.DUA_KUMAYL_ID,
                            onClick = { importSupId = SupplicationCatalog.DUA_KUMAYL_ID },
                            label = { Text("دعاء كميل") }
                        )
                    }
                    OutlinedTextField(
                        value = importSectionText,
                        onValueChange = { importSectionText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("رقم المقطع (0 للدعاء كاملاً)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = importTitle,
                        onValueChange = { importTitle = it },
                        label = { Text("عنوان التسجيل (اختياري)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                    Text("اختيار ملف صوتي")
                }
            },
            dismissButton = {
                TextButton(onClick = { importTargetReader = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
    else "${bytes / 1024L} KB"
}
