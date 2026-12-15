package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ReaderEntity
import com.example.data.local.SupplicationCatalog
import com.example.data.local.SupplicationEntity
import com.example.data.local.SupplicationSectionEntity
import com.example.domain.model.ReaderGroup
import com.example.domain.model.ReportModel

@Composable
fun AdminScreen(
    isAdmin: Boolean,
    supplications: List<SupplicationEntity>,
    selectedSupplicationId: String,
    activeSections: List<SupplicationSectionEntity>,
    readers: List<ReaderEntity>,
    reports: List<ReportModel>,
    onSelectSupplication: (String) -> Unit,
    onSaveReader: (String?, String, ReaderGroup, String, String, String, Int) -> Unit,
    onAddAudioUrl: (ReaderEntity, String, Int, String, String, Long) -> Unit,
    onCreateSupplication: (String, String, String, String) -> Unit,
    onAddSection: (SupplicationEntity, String) -> Unit,
    onUpdateSupplicationSource: (SupplicationEntity, String, String, String) -> Unit,
    onUpdateSectionText: (SupplicationSectionEntity, String) -> Unit,
    onLoadReports: () -> Unit,
    onResolveReport: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    if (!isAdmin) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("هذه الصفحة مخصصة للمشرفين المصرح لهم فقط.", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onBack) { Text("عودة") }
            }
        }
        return
    }

    LaunchedEffect(Unit) { onLoadReports() }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Readers, 1=Audio URLs, 2=Supplications, 3=Reports

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
                Text("لوحة الإدارة المحمية", style = MaterialTheme.typography.headlineMedium)
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("القراء") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("الصوتيات") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("الأدعية") })
                Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("البلاغات (${reports.size})") })
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        var rName by remember { mutableStateOf("") }
                        var rGroup by remember { mutableStateOf(ReaderGroup.IRAQI) }
                        var rBio by remember { mutableStateOf("") }
                        var rPhotoUrl by remember { mutableStateOf("") }
                        var rSource by remember { mutableStateOf("") }
                        var rOrder by remember { mutableStateOf("10") }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة قارئ حقيقي جديد", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(
                                    value = rName,
                                    onValueChange = { rName = it },
                                    label = { Text("اسم القارئ الحقيقي") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_reader_name_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReaderGroup.entries.forEach { g ->
                                        FilterChip(
                                            selected = rGroup == g,
                                            onClick = { rGroup = g },
                                            label = { Text(g.arabicTitle) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = rBio,
                                    onValueChange = { rBio = it },
                                    label = { Text("نبذة القارئ") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = rPhotoUrl,
                                    onValueChange = { rPhotoUrl = it },
                                    label = { Text("رابط الصورة (HTTPS اختياري)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = rSource,
                                    onValueChange = { rSource = it },
                                    label = { Text("مصدر التسجيل / الإذن الموثق") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = rOrder,
                                    onValueChange = { rOrder = it.filter { c -> c.isDigit() } },
                                    label = { Text("ترتيب الظهور (1 لحمد أبو علي)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (rName.trim().length >= 2) {
                                            onSaveReader(
                                                null, rName, rGroup, rBio, rPhotoUrl, rSource, rOrder.toIntOrNull() ?: 10
                                            )
                                            rName = ""; rBio = ""; rPhotoUrl = ""; rSource = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_save_reader_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("حفظ القارئ في السحابة")
                                }
                            }
                        }

                        Text("القراء الحاليون (${readers.size})", style = MaterialTheme.typography.titleMedium)
                        readers.forEach { r ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(r.name, fontWeight = FontWeight.Bold)
                                    Text("${ReaderGroup.fromRaw(r.groupType).arabicTitle} • ترتيب ${r.featuredOrder}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    1 -> {
                        var selectedReader by remember(readers) { mutableStateOf(readers.firstOrNull()) }
                        var supId by remember { mutableStateOf(SupplicationCatalog.DUA_SABAH_ID) }
                        var secNumText by remember { mutableStateOf("0") }
                        var audioTitle by remember { mutableStateOf("دعاء الصباح — التسجيل الكامل") }
                        var audioUrl by remember { mutableStateOf("") }
                        var sizeBytesText by remember { mutableStateOf("0") }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة رابط تسجيل صوتي موثّق ومأذون", style = MaterialTheme.typography.titleLarge)
                                Text("اختر القارئ:", style = MaterialTheme.typography.labelLarge)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    readers.forEach { r ->
                                        FilterChip(
                                            selected = selectedReader?.id == r.id,
                                            onClick = { selectedReader = r },
                                            label = { Text(r.name) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = supId == SupplicationCatalog.DUA_SABAH_ID,
                                        onClick = { supId = SupplicationCatalog.DUA_SABAH_ID },
                                        label = { Text("دعاء الصباح") }
                                    )
                                    FilterChip(
                                        selected = supId == SupplicationCatalog.DUA_KUMAYL_ID,
                                        onClick = { supId = SupplicationCatalog.DUA_KUMAYL_ID },
                                        label = { Text("دعاء كميل") }
                                    )
                                }
                                OutlinedTextField(
                                    value = secNumText,
                                    onValueChange = { secNumText = it.filter { c -> c.isDigit() } },
                                    label = { Text("رقم المقطع (0 للدعاء كاملاً)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = audioTitle,
                                    onValueChange = { audioTitle = it },
                                    label = { Text("عنوان التسجيل") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = audioUrl,
                                    onValueChange = { audioUrl = it },
                                    label = { Text("الرابط الصوتي المباشر (HTTPS MP3/M4A)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_audio_url_input")
                                )
                                OutlinedTextField(
                                    value = sizeBytesText,
                                    onValueChange = { sizeBytesText = it.filter { c -> c.isDigit() } },
                                    label = { Text("حجم الملف بالبايت (اختياري)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val reader = selectedReader ?: return@Button
                                        if (audioUrl.trim().startsWith("https://")) {
                                            onAddAudioUrl(
                                                reader,
                                                supId,
                                                secNumText.toIntOrNull() ?: 0,
                                                audioTitle,
                                                audioUrl,
                                                sizeBytesText.toLongOrNull() ?: 0L
                                            )
                                            audioUrl = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_save_audio_btn")
                                ) {
                                    Text("نشر التسجيل في المكتبة السحابية")
                                }
                            }
                        }
                    }

                    2 -> {
                        val selectedSup = supplications.firstOrNull { it.id == selectedSupplicationId } ?: supplications.firstOrNull()
                        var titleEdit by remember(selectedSup?.id) { mutableStateOf(selectedSup?.title ?: "") }
                        var subtitleEdit by remember(selectedSup?.id) { mutableStateOf(selectedSup?.subtitle ?: "") }
                        var sourceEdit by remember(selectedSup?.id) { mutableStateOf(selectedSup?.sourceName ?: "") }

                        var newSupTitle by remember { mutableStateOf("") }
                        var newSupSubtitle by remember { mutableStateOf("") }
                        var newSupSource by remember { mutableStateOf("") }
                        var newSupFirstSection by remember { mutableStateOf("") }
                        var newSectionText by remember { mutableStateOf("") }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة دعاء جديد إلى المكتبة", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(value = newSupTitle, onValueChange = { newSupTitle = it }, label = { Text("عنوان الدعاء الجديد") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = newSupSubtitle, onValueChange = { newSupSubtitle = it }, label = { Text("الوصف المختصر") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = newSupSource, onValueChange = { newSupSource = it }, label = { Text("المصدر الديني الموثق") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = newSupFirstSection, onValueChange = { newSupFirstSection = it }, label = { Text("نص المقطع الأول (بالتشكيل)") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (newSupTitle.isNotBlank() && newSupSource.isNotBlank() && newSupFirstSection.isNotBlank()) {
                                            onCreateSupplication(newSupTitle, newSupSubtitle, newSupSource, newSupFirstSection)
                                            newSupTitle = ""; newSupSubtitle = ""; newSupSource = ""; newSupFirstSection = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_create_sup_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("إنشاء الدعاء ونشره")
                                }
                            }
                        }

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إدارة نصوص الأدعية ومصادرها", style = MaterialTheme.typography.titleLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    supplications.forEach { s ->
                                        FilterChip(
                                            selected = selectedSup?.id == s.id,
                                            onClick = { onSelectSupplication(s.id) },
                                            label = { Text(s.title) }
                                        )
                                    }
                                }
                                OutlinedTextField(value = titleEdit, onValueChange = { titleEdit = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = subtitleEdit, onValueChange = { subtitleEdit = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = sourceEdit, onValueChange = { sourceEdit = it }, label = { Text("المصدر الديني") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        selectedSup?.let { onUpdateSupplicationSource(it, titleEdit, subtitleEdit, sourceEdit) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("تحديث بيانات الدعاء") }
                            }
                        }

                        if (selectedSup != null) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إضافة مقطع جديد لـ «${selectedSup.title}»", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = newSectionText,
                                        onValueChange = { newSectionText = it },
                                        label = { Text("نص المقطع الجديد بالتشكيل") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (newSectionText.isNotBlank()) {
                                                onAddSection(selectedSup, newSectionText)
                                                newSectionText = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("admin_add_section_btn")
                                    ) { Text("إضافة المقطع") }
                                }
                            }
                        }

                        var selectedSec by remember(activeSections) { mutableStateOf(activeSections.firstOrNull()) }
                        var secTextEdit by remember(selectedSec) { mutableStateOf(selectedSec?.arabicTextWithTashkeel ?: "") }

                        if (activeSections.isNotEmpty()) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("تحديث مقطع مرقم", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        activeSections.take(8).forEach { s ->
                                            FilterChip(
                                                selected = selectedSec?.id == s.id,
                                                onClick = { selectedSec = s },
                                                label = { Text("${s.sectionNumber}") }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = secTextEdit,
                                        onValueChange = { secTextEdit = it },
                                        label = { Text("النص بالتشكيل") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = { selectedSec?.let { onUpdateSectionText(it, secTextEdit) } },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("حفظ نص المقطع") }
                                }
                            }
                        }
                    }

                    3 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("البلاغات المرسلة", style = MaterialTheme.typography.titleLarge)
                            OutlinedButton(onClick = onLoadReports) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("تحديث")
                            }
                        }
                        if (reports.isEmpty()) {
                            Text("لا توجد بلاغات حالياً.")
                        } else {
                            reports.forEach { rep ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${rep.targetType}: ${rep.targetId.take(16)}", fontWeight = FontWeight.Bold)
                                            Text(rep.reason)
                                            Text("الحالة: ${rep.status}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (rep.status != "RESOLVED") {
                                            Button(onClick = { onResolveReport(rep.id) }) {
                                                Icon(Icons.Default.Check, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("إغلاق")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(72.dp))
            }
        }
    }
}
