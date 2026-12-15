package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.signOutUser
import com.example.data.local.AppPreferences
import com.example.domain.model.PrivacySettingsModel
import com.example.domain.model.UserProfile
import com.example.notifications.EncouragementNotifier

import com.example.auth.onGoogleSignInClicked

@Composable
fun SettingsAndProfileScreen(
    isSignedIn: Boolean,
    userProfile: UserProfile?,
    privacySettings: PrivacySettingsModel?,
    preferences: AppPreferences,
    isAdmin: Boolean,
    onUpdateProfile: (String, String, String, String, Int) -> Unit,
    onUpdatePrivacyAndNotifications: (Boolean, Boolean, Boolean, Boolean, Int, Int) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onDeleteAccount: (() -> Unit) -> Unit,
    onSignedOut: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var displayName by remember(userProfile?.displayName) { mutableStateOf(userProfile?.displayName ?: "") }
    var username by remember(userProfile?.username) { mutableStateOf(userProfile?.username ?: "") }
    var bio by remember(userProfile?.bio) { mutableStateOf(userProfile?.bio ?: "") }
    var photoUrl by remember(userProfile?.photoUrl) { mutableStateOf(userProfile?.photoUrl ?: "") }
    var weeklyGoal by remember(userProfile?.weeklyGoalSections) {
        mutableStateOf((userProfile?.weeklyGoalSections ?: 5L).toString())
    }

    var privateAccount by remember(privacySettings?.privateAccount, userProfile?.privateAccount) {
        mutableStateOf(privacySettings?.privateAccount ?: userProfile?.privateAccount ?: true)
    }
    var shareProgress by remember(privacySettings?.shareProgressWithFriends, userProfile?.shareProgressWithFriends) {
        mutableStateOf(privacySettings?.shareProgressWithFriends ?: userProfile?.shareProgressWithFriends ?: false)
    }
    var dailyReminder by remember(privacySettings?.dailyWirdReminderEnabled) {
        mutableStateOf(privacySettings?.dailyWirdReminderEnabled ?: true)
    }
    var encouragement by remember(privacySettings?.encouragementNotificationsEnabled) {
        mutableStateOf(privacySettings?.encouragementNotificationsEnabled ?: true)
    }
    var reminderHourText by remember(preferences.reminderHour) {
        mutableStateOf(preferences.reminderHour.toString())
    }
    var reminderMinuteText by remember(preferences.reminderMinute) {
        mutableStateOf(preferences.reminderMinute.toString().padStart(2, '0'))
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var notifPermissionGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUrl = uri.toString()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
                Text("الحساب والخصوصية والإعدادات", style = MaterialTheme.typography.headlineMedium)
            }

            if (isAdmin) {
                Button(
                    onClick = onOpenAdminPanel,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_admin_panel_btn")
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فتح لوحة الإدارة المحمية")
                }
            }

            // Profile Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "صورة الحساب",
                                modifier = Modifier.size(64.dp).clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(48.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الملف الشخصي", style = MaterialTheme.typography.titleLarge)
                            Text("رمز الدعوة: ${userProfile?.inviteCode ?: "---"}", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("صورة")
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("الاسم الظاهر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_display_name_input")
                    )
                    if (isSignedIn) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("اسم المستخدم الفريد (@username)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_username_input")
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("نبذة قصيرة") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = weeklyGoal,
                        onValueChange = { weeklyGoal = it.filter { c -> c.isDigit() } },
                        label = { Text("الهدف الأسبوعي (عدد المقاطع)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateProfile(
                                displayName,
                                username,
                                bio,
                                photoUrl,
                                weeklyGoal.toIntOrNull() ?: 5
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حفظ تعديلات الحساب")
                    }
                }
            }

            // Theme & Privacy & Notifications
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("المظهر والخصوصية والإشعارات", style = MaterialTheme.typography.titleLarge)

                    SettingToggleRow(
                        title = "الوضع الليلي",
                        subtitle = "تبديل التصميم بين الوضع النهاري العاجي والوضع الليلي الزمردي",
                        checked = preferences.darkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        tag = "toggle_dark_theme"
                    )

                    SettingToggleRow(
                        title = "حساب خاص (افتراضي)",
                        subtitle = "يمنع غير الأصدقاء من رؤية ملفك الشخصي",
                        checked = privateAccount,
                        onCheckedChange = { privateAccount = it },
                        tag = "toggle_private_account"
                    )

                    SettingToggleRow(
                        title = "مشاركة تقدم الحفظ مع الأصدقاء",
                        subtitle = "عند الإيقاف تبقى إحصائياتك مرئية لك وحدك فقط",
                        checked = shareProgress,
                        onCheckedChange = { shareProgress = it },
                        tag = "toggle_share_progress"
                    )

                    SettingToggleRow(
                        title = "تذكير الورد اليومي",
                        subtitle = "إشعار يومي لقراءة دعاء الصباح",
                        checked = dailyReminder,
                        onCheckedChange = { dailyReminder = it },
                        tag = "toggle_daily_reminder"
                    )

                    SettingToggleRow(
                        title = "رسائل التشجيع والأوسمة",
                        subtitle = "تفعيل التنبيهات التحفيزية عند التقدم في الحفظ والمراجعة",
                        checked = encouragement,
                        onCheckedChange = { encouragement = it },
                        tag = "toggle_encouragement"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = reminderHourText,
                            onValueChange = { reminderHourText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("ساعة التذكير (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reminderMinuteText,
                            onValueChange = { reminderMinuteText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("الدقيقة") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("السماح بإشعارات النظام للتذكير بالورد")
                        }
                    }

                    Button(
                        onClick = {
                            val h = (reminderHourText.toIntOrNull() ?: 6).coerceIn(0, 23)
                            val m = (reminderMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            onUpdatePrivacyAndNotifications(
                                privateAccount, shareProgress, dailyReminder, encouragement, h, m
                            )
                            EncouragementNotifier(context).scheduleDailyWirdReminder(dailyReminder, h, m)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_privacy_btn")
                    ) {
                        Text("حفظ إعدادات الخصوصية والتذكير")
                    }
                }
            }

            if (isSignedIn) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                        },
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("تسجيل الخروج")
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).testTag("delete_account_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("حذف الحساب")
                    }
                }
            } else {
                var linkError by remember { mutableStateOf<String?>(null) }
                if (linkError != null) {
                    Text(linkError!!, color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(
                    onClick = {
                        linkError = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {},
                            onAuthError = { linkError = it },
                            scope = scope
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_optional_signin_btn")
                ) {
                    Text("ربط بحساب Google للمزامنة السحابية (اختياري)")
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ملاحظة حفظ البيانات: يتم حفظ تقدمك في القراءة والحفظ والتنزيلات تلقائياً على هذا الجهاز دون الحاجة لتسجيل الدخول. في حال غيّرت هاتفك دون تفعيل المزامنة السحابية الاختيارية، فقد لا تنتقل بياناتك المحلية تلقائياً إلى الهاتف الجديد.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(72.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف الحساب") },
            text = {
                Text("سيتم حذف حسابك وملفك الشخصي واسم المستخدم الخاص بك نهائياً. هل أنت متأكد؟")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount(onSignedOut)
                    }
                ) { Text("نعم، احذف الحساب") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
