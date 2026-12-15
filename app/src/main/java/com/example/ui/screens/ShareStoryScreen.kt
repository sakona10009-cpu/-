package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.UserProfile
import com.example.share.StoryCardGenerator
import kotlinx.coroutines.launch

@Composable
fun ShareStoryScreen(
    userProfile: UserProfile?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var includeQr by remember { mutableStateOf(true) }
    var storyBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val displayName = userProfile?.displayName ?: "رفيق الذكر"
    val username = userProfile?.username ?: "rifqat"
    val inviteCode = userProfile?.inviteCode ?: "rifqat"
    val inviteLink = "https://rifqat-al-dhikr.web.app/invite/$inviteCode"
    val shareMessage = "اجعل الذكر رفيق يومك في تطبيق رفقة الذكر. انضم إليّ عبر الرابط الشخصي:\n$inviteLink"

    LaunchedEffect(displayName, username, inviteLink, includeQr) {
        storyBitmap = StoryCardGenerator.generateStoryBitmap(
            context = context,
            displayName = displayName,
            username = username,
            inviteLink = inviteLink,
            includeQr = includeQr
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("share_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
                Text("بطاقة المشاركة ورابط الدعوة", style = MaterialTheme.typography.headlineMedium)
            }

            // Story Preview (1080x1920 -> 9:16)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = storyBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "معاينة بطاقة ستوري إنستغرام",
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .aspectRatio(9f / 16f)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.height(240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("إظهار رمز QR في البطاقة", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(
                        checked = includeQr,
                        onCheckedChange = { includeQr = it },
                        modifier = Modifier.testTag("story_qr_toggle")
                    )
                }
            }

            // Copyable Link + Honest Instagram Link Sticker Note
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("رابط الدعوة الشخصي:", style = MaterialTheme.typography.labelLarge)
                    Text(inviteLink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "ملاحظة للستوري: عند مشاركة البطاقة في Instagram Stories، انسخ الرابط بالضغط أدناه وألصقه في ملصق الرابط (Link Sticker) داخل إنستغرام ليكون قابلاً للضغط للمشاهدين.",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (statusMessage != null) {
                Text(statusMessage!!, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val bmp = storyBitmap ?: return@Button
                    scope.launch {
                        StoryCardGenerator.copyInviteLink(context, inviteLink)
                        val uri = StoryCardGenerator.saveBitmapToCacheUri(context, bmp)
                        StoryCardGenerator.shareToInstagramStory(context, uri)
                        statusMessage = "تم نسخ رابط الدعوة وفتح Instagram Stories."
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_instagram_story_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("مشاركة في Instagram Stories")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = {
                        val bmp = storyBitmap ?: return@FilledTonalButton
                        scope.launch {
                            val uri = StoryCardGenerator.saveBitmapToCacheUri(context, bmp)
                            StoryCardGenerator.shareToPackageOrChooser(
                                context,
                                "org.telegram.messenger",
                                uri,
                                shareMessage,
                                "مشاركة عبر تيليغرام"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("share_telegram_btn")
                ) {
                    Text("تيليغرام")
                }
                FilledTonalButton(
                    onClick = {
                        val bmp = storyBitmap ?: return@FilledTonalButton
                        scope.launch {
                            val uri = StoryCardGenerator.saveBitmapToCacheUri(context, bmp)
                            StoryCardGenerator.shareToPackageOrChooser(
                                context,
                                "com.whatsapp",
                                uri,
                                shareMessage,
                                "مشاركة عبر واتساب"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("share_whatsapp_btn")
                ) {
                    Text("واتساب")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        StoryCardGenerator.copyInviteLink(context, inviteLink)
                        statusMessage = "تم نسخ رابط الدعوة بنجاح."
                    },
                    modifier = Modifier.weight(1f).testTag("copy_invite_link_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("نسخ الرابط")
                }
                OutlinedButton(
                    onClick = {
                        val bmp = storyBitmap ?: return@OutlinedButton
                        scope.launch {
                            StoryCardGenerator.saveBitmapToGallery(context, bmp)
                                .onSuccess { name -> statusMessage = "تم حفظ البطاقة في المعرض ($name)" }
                                .onFailure { err -> statusMessage = err.message ?: "تعذر حفظ الصورة" }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_story_image_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ الصورة")
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}
