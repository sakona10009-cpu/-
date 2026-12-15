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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.SupplicationCatalog
import com.example.domain.model.BlockModel
import com.example.domain.model.ChallengeModel
import com.example.domain.model.FriendRequestModel
import com.example.domain.model.FriendRequestStatus
import com.example.domain.model.FriendshipModel
import com.example.domain.model.GroupModel
import com.example.domain.model.UserProfile
import com.example.ui.SocialUiState

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked

@Composable
fun SocialScreen(
    currentUserId: String,
    isSignedIn: Boolean,
    socialUi: SocialUiState,
    friendRequests: List<FriendRequestModel>,
    friendships: List<FriendshipModel>,
    blocks: List<BlockModel>,
    groups: List<GroupModel>,
    challenges: List<ChallengeModel>,
    onSearchUsername: (String) -> Unit,
    onSendFriendRequest: (String, String) -> Unit,
    onRespondFriendRequest: (FriendRequestModel, Boolean) -> Unit,
    onOpenFriendProfile: (String) -> Unit,
    onCloseFriendProfile: () -> Unit,
    onRemoveFriend: (String) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onCreateGroup: (String, String, List<String>) -> Unit,
    onCreateChallenge: (GroupModel, String, String, Int) -> Unit,
    onCompleteChallenge: (ChallengeModel) -> Unit,
    onSubmitReport: (String, String, String) -> Unit,
    onDismissInviteResolution: () -> Unit,
    onOpenShareStory: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var optionalAuthError by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Friends & Search, 1 = Groups & Challenges
    var usernameQuery by remember { mutableStateOf(socialUi.searchQuery) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var challengeTargetGroup by remember { mutableStateOf<GroupModel?>(null) }
    var reportTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // id to type

    val incomingRequests = friendRequests.filter {
        it.receiverUid == currentUserId && it.status == FriendRequestStatus.PENDING.name
    }
    val outgoingRequests = friendRequests.filter {
        it.senderUid == currentUserId && it.status == FriendRequestStatus.PENDING.name
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الرفقة والمجموعات الخاصة", style = MaterialTheme.typography.headlineMedium)
                OutlinedButton(
                    onClick = onOpenShareStory,
                    modifier = Modifier.testTag("social_share_invite_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة البطاقة")
                }
            }

            if (!isSignedIn) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "وضع الاستخدام المباشر بدون تسجيل دخول",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "جميع ميزات قراءة الأدعية، القراء، التحميل دون إنترنت، وأكاديمية الحفظ والمراجعة تعمل الآن دون الحاجة إلى حساب.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "ميزات الأصدقاء والمجموعات السحابية تتطلب ربط حساب فقط في حال رغبت بالمشاركة مع الآخرين.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (optionalAuthError != null) {
                                Text(optionalAuthError!!, color = MaterialTheme.colorScheme.error)
                            }
                            Button(
                                onClick = {
                                    optionalAuthError = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {},
                                        onAuthError = { optionalAuthError = it },
                                        scope = scope
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("optional_social_signin_btn")
                            ) {
                                Text("ربط بحساب Google للرفقة والمجموعات (اختياري)")
                            }
                        }
                    }
                }
                return@Column
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("الأصدقاء (${friendships.size})") },
                    modifier = Modifier.testTag("social_tab_friends")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("المجموعات (${groups.size})") },
                    modifier = Modifier.testTag("social_tab_groups")
                )
            }

            if (activeTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Exact Username Search
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("البحث باسم المستخدم (@username)", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = usernameQuery,
                                        onValueChange = { usernameQuery = it },
                                        label = { Text("أدخل اسم المستخدم بالضبط") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("social_search_input")
                                    )
                                    Button(
                                        onClick = { onSearchUsername(usernameQuery) },
                                        modifier = Modifier.testTag("social_search_button")
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "بحث")
                                    }
                                }
                                val entry = socialUi.searchResult
                                if (socialUi.searchCompleted && entry == null) {
                                    Text("لم يتم العثور على مستخدم بهذا الاسم.", style = MaterialTheme.typography.bodyMedium)
                                } else if (entry != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.displayName, fontWeight = FontWeight.Bold)
                                                Text("@${entry.username}", style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (entry.userId != currentUserId) {
                                                Button(
                                                    onClick = { onSendFriendRequest(entry.userId, entry.username) },
                                                    modifier = Modifier.testTag("send_friend_request_btn")
                                                ) {
                                                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("إضافة")
                                                }
                                            } else {
                                                Text("هذا حسابك", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Incoming Requests
                    if (incomingRequests.isNotEmpty()) {
                        item {
                            Text("طلبات الصداقة الواردة (${incomingRequests.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(incomingRequests, key = { it.id }) { req ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.senderDisplayName, fontWeight = FontWeight.Bold)
                                        Text("@${req.senderUsername}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = { onRespondFriendRequest(req, true) },
                                        modifier = Modifier.testTag("accept_req_${req.id}")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "قبول", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { onRespondFriendRequest(req, false) },
                                        modifier = Modifier.testTag("reject_req_${req.id}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "رفض", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    if (outgoingRequests.isNotEmpty()) {
                        item {
                            Text("طلبات الصداقة المرسلة (${outgoingRequests.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(outgoingRequests, key = { it.id }) { req ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("إلى @${req.receiverUsername}")
                                    Text("قيد الانتظار", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Friends List
                    item {
                        Text("قائمة الأصدقاء", style = MaterialTheme.typography.titleLarge)
                    }
                    if (friendships.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "لا يوجد أصدقاء بعد. ابحث باسم المستخدم أو شارك بطاقة الدعوة مع أصدقائك.",
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        items(friendships, key = { it.id }) { f ->
                            val friendUid = if (f.user1Uid == currentUserId) f.user2Uid else f.user1Uid
                            val friendProf = socialUi.friendProfilesMap[friendUid]
                            Card(
                                onClick = { onOpenFriendProfile(friendUid) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("friend_card_$friendUid")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!friendProf?.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = friendProf?.photoUrl,
                                            contentDescription = friendProf?.displayName,
                                            modifier = Modifier.size(44.dp).clip(CircleShape)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = friendProf?.displayName ?: "صديق في رفقة الذكر",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = friendProf?.let { "@${it.username}" } ?: friendUid.take(10),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text("عرض الملف", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // Blocked Users
                    if (blocks.isNotEmpty()) {
                        item {
                            Text("المستخدمون المحظورون", style = MaterialTheme.typography.titleMedium)
                        }
                        items(blocks, key = { it.id }) { b ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("@${b.blockedUsername}")
                                    TextButton(onClick = { onUnblockUser(b.blockedUid) }) {
                                        Text("إلغاء الحظر")
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(72.dp)) }
                }
            } else {
                // Groups & Challenges Tab
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCreateGroupDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("create_group_button")
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("إنشاء مجموعة ذكر خاصة")
                        }
                    }

                    items(groups, key = { it.id }) { group ->
                        val groupChallenges = challenges.filter { it.groupId == group.id }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(group.name, style = MaterialTheme.typography.titleLarge)
                                            Text("${group.memberUids.size} أعضاء", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    OutlinedButton(onClick = { challengeTargetGroup = group }) {
                                        Text("تحدي جديد")
                                    }
                                }
                                if (group.description.isNotBlank()) {
                                    Text(group.description, style = MaterialTheme.typography.bodyMedium)
                                }

                                groupChallenges.forEach { ch ->
                                    val doneByMe = currentUserId in ch.completedUids
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ch.title, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "أتمّه ${ch.completedUids.size} من ${ch.memberUids.size}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            if (doneByMe) {
                                                Text("مكتمل ✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            } else {
                                                Button(onClick = { onCompleteChallenge(ch) }) {
                                                    Text("إتمام")
                                                }
                                            }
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

    // Friend Profile Privacy-Respecting Dialog
    socialUi.selectedFriendProfile?.let { prof ->
        AlertDialog(
            onDismissRequest = onCloseFriendProfile,
            title = { Text("${prof.displayName} (@${prof.username})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prof.bio.isNotBlank()) {
                        Text(prof.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (prof.shareProgressWithFriends) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("تقدم الحفظ المشارَك:", style = MaterialTheme.typography.labelLarge)
                                Text("نسبة الإنجاز: ${prof.completionPercent}%")
                                Text("المقاطع المحفوظة: ${prof.totalMemorizedSections}")
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "أخفى هذا الصديق تقدم الحفظ احتراماً للخصوصية.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onRemoveFriend(prof.userId) }) {
                            Icon(Icons.Default.PersonRemove, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("إزالة الصداقة")
                        }
                        TextButton(onClick = { onBlockUser(prof.userId, prof.username) }) {
                            Icon(Icons.Default.Block, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("حظر")
                        }
                        TextButton(onClick = {
                            onCloseFriendProfile()
                            reportTarget = prof.userId to "USER_PROFILE"
                        }) {
                            Icon(Icons.Default.Flag, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("بلاغ")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseFriendProfile) { Text("إغلاق") }
            }
        )
    }

    // Create Group Dialog
    if (showCreateGroupDialog) {
        var grpName by remember { mutableStateOf("") }
        var grpDesc by remember { mutableStateOf("") }
        val selectedFriendUids = remember { mutableStateListOf<String>() }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("إنشاء مجموعة خاصة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grpName,
                        onValueChange = { grpName = it },
                        label = { Text("اسم المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = grpDesc,
                        onValueChange = { grpDesc = it },
                        label = { Text("وصف مختصر (اختياري)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (friendships.isNotEmpty()) {
                        Text("أضف أصدقاء للمجموعة:", style = MaterialTheme.typography.labelLarge)
                        friendships.forEach { f ->
                            val uid = if (f.user1Uid == currentUserId) f.user2Uid else f.user1Uid
                            val p = socialUi.friendProfilesMap[uid]
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = uid in selectedFriendUids,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedFriendUids.add(uid) else selectedFriendUids.remove(uid)
                                    }
                                )
                                Text(p?.displayName ?: uid.take(10))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (grpName.trim().length >= 2) {
                            onCreateGroup(grpName, grpDesc, selectedFriendUids.toList())
                            showCreateGroupDialog = false
                        }
                    }
                ) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Create Challenge Dialog
    challengeTargetGroup?.let { group ->
        var chTitle by remember { mutableStateOf("ختم دعاء الصباح هذا الأسبوع") }
        var chSupId by remember { mutableStateOf(SupplicationCatalog.DUA_SABAH_ID) }
        var chTargetText by remember { mutableStateOf("5") }
        AlertDialog(
            onDismissRequest = { challengeTargetGroup = null },
            title = { Text("إطلاق تحدي في ${group.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chTitle,
                        onValueChange = { chTitle = it },
                        label = { Text("عنوان التحدي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = chSupId == SupplicationCatalog.DUA_SABAH_ID,
                            onClick = { chSupId = SupplicationCatalog.DUA_SABAH_ID },
                            label = { Text("دعاء الصباح") }
                        )
                        FilterChip(
                            selected = chSupId == SupplicationCatalog.DUA_KUMAYL_ID,
                            onClick = { chSupId = SupplicationCatalog.DUA_KUMAYL_ID },
                            label = { Text("دعاء كميل") }
                        )
                    }
                    OutlinedTextField(
                        value = chTargetText,
                        onValueChange = { chTargetText = it.filter { c -> c.isDigit() } },
                        label = { Text("عدد المقاطع المطلوب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateChallenge(group, chSupId, chTitle, chTargetText.toIntOrNull() ?: 5)
                        challengeTargetGroup = null
                    }
                ) { Text("إطلاق") }
            },
            dismissButton = {
                TextButton(onClick = { challengeTargetGroup = null }) { Text("إلغاء") }
            }
        )
    }

    // Report Dialog
    reportTarget?.let { (targetId, targetType) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("إرسال بلاغ للإدارة") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب البلاغ") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reason.trim().length >= 3) {
                            onSubmitReport(targetId, targetType, reason)
                            reportTarget = null
                        }
                    }
                ) { Text("إرسال البلاغ") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("إلغاء") }
            }
        )
    }

    // Incoming Invite Link Resolution Dialog
    socialUi.pendingInviteResolution?.let { inv ->
        AlertDialog(
            onDismissRequest = onDismissInviteResolution,
            title = { Text("دعوة للرفقة") },
            text = {
                Text("دعاك ${inv.ownerDisplayName} (@${inv.ownerUsername}) للانضمام إليه في رفقة الذكر. هل ترغب في إرسال طلب صداقة؟")
            },
            confirmButton = {
                Button(onClick = { onSendFriendRequest(inv.ownerUid, inv.ownerUsername) }) {
                    Text("إرسال طلب صداقة")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissInviteResolution) { Text("لاحقاً") }
            }
        )
    }
}
