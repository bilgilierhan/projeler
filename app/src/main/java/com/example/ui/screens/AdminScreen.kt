package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BulletinEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NewsAgencyEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.UserEntity
import com.example.data.model.NewsCategory
import com.example.data.model.UserRole
import com.example.data.network.AgencyScanReport
import com.example.ui.components.CategoryBadge
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.theme.EducationEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TurkishCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    currentUser: UserEntity,
    articles: List<NewsArticleEntity>,
    agencies: List<NewsAgencyEntity>,
    filterRules: List<FilterRuleEntity>,
    bulletins: List<BulletinEntity>,
    allUsers: List<UserEntity>,
    scanReports: List<AgencyScanReport>,
    isScanning: Boolean,
    onScanAll: () -> Unit,
    onToggleAgency: (NewsAgencyEntity) -> Unit,
    onAddAgency: (String, String, String, NewsCategory, String) -> Unit,
    onDeleteAgency: (String) -> Unit,
    onAddFilterRule: (String, NewsCategory, Int) -> Unit,
    onToggleFilterRule: (FilterRuleEntity) -> Unit,
    onDeleteFilterRule: (Int) -> Unit,
    onPublishBulletin: (String, NewsCategory?, String?, String?) -> Unit,
    onDeleteBulletin: (String) -> Unit,
    onSendBroadcast: (String, String, NewsCategory) -> Unit,
    onUpdateUserRole: (String, UserRole) -> Unit,
    onToggleUserActive: (UserEntity) -> Unit
) {
    val role = UserRole.fromRaw(currentUser.role)
    if (!role.canAccessAdminPanel()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = TurkishCrimson.copy(alpha = 0.1f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, TurkishCrimson.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Yönetim Paneli Yetkisi Gerekli", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Bu alan Editör ve Yönetici rolleri içindir. Test etmek için 'Yönetici Girişi' ile oturum açabilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    var adminTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddAgencyDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = adminTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = adminTab == 0,
                onClick = { adminTab = 0 },
                text = { Text("Yayın & Bildirim") },
                icon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_overview")
            )
            Tab(
                selected = adminTab == 1,
                onClick = { adminTab = 1 },
                text = { Text("Ajanslar (${agencies.size})") },
                icon = { Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_agencies")
            )
            Tab(
                selected = adminTab == 2,
                onClick = { adminTab = 2 },
                text = { Text("Filtre Motoru") },
                icon = { Icon(Icons.Default.Rule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_filters")
            )
            Tab(
                selected = adminTab == 3,
                onClick = { adminTab = 3 },
                text = { Text("Üyeler (${allUsers.size})") },
                icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_users")
            )
        }

        when (adminTab) {
            0 -> AdminOverviewAndPublishTab(
                articles = articles,
                agencies = agencies,
                bulletins = bulletins,
                allUsers = allUsers,
                onPublishBulletin = onPublishBulletin,
                onDeleteBulletin = onDeleteBulletin,
                onSendBroadcast = onSendBroadcast
            )
            1 -> AdminAgenciesTab(
                agencies = agencies,
                scanReports = scanReports,
                isScanning = isScanning,
                onScanAll = onScanAll,
                onToggleAgency = onToggleAgency,
                onOpenAddDialog = { showAddAgencyDialog = true },
                onDeleteAgency = onDeleteAgency
            )
            2 -> AdminFiltersTab(
                rules = filterRules,
                onAddRule = onAddFilterRule,
                onToggleRule = onToggleFilterRule,
                onDeleteRule = onDeleteFilterRule
            )
            3 -> AdminUsersTab(
                currentUserId = currentUser.id,
                users = allUsers,
                onUpdateRole = onUpdateUserRole,
                onToggleActive = onToggleUserActive
            )
        }
    }

    if (showAddAgencyDialog) {
        AddAgencyDialog(
            onDismiss = { showAddAgencyDialog = false },
            onConfirm = { code, name, url, cat, desc ->
                onAddAgency(code, name, url, cat, desc)
                showAddAgencyDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewAndPublishTab(
    articles: List<NewsArticleEntity>,
    agencies: List<NewsAgencyEntity>,
    bulletins: List<BulletinEntity>,
    allUsers: List<UserEntity>,
    onPublishBulletin: (String, NewsCategory?, String?, String?) -> Unit,
    onDeleteBulletin: (String) -> Unit,
    onSendBroadcast: (String, String, NewsCategory) -> Unit
) {
    var editionType by rememberSaveable { mutableStateOf("Sabah Bülteni") }
    var bulletinFocus by remember { mutableStateOf<NewsCategory?>(null) }
    var customBulletinTitle by rememberSaveable { mutableStateOf("") }
    var customBulletinIntro by rememberSaveable { mutableStateOf("") }

    var alertTitle by rememberSaveable { mutableStateOf("") }
    var alertMessage by rememberSaveable { mutableStateOf("") }
    var alertCategory by remember { mutableStateOf(NewsCategory.YAPAY_ZEKA) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile("Taranan Haber", "${articles.size}", ElectricCyan, Modifier.weight(1f))
                MetricTile("Aktif Ajans", "${agencies.count { it.isEnabled }}", EducationEmerald, Modifier.weight(1f))
                MetricTile("Kayıtlı Üye", "${allUsers.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }

        item {
            FirebaseAiNoticeBanner(compact = true)
        }

        // Instant Push Notification Composer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = TurkishCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Anlık Bildirim Gönder (Push / Sistem)", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = alertTitle,
                        onValueChange = { alertTitle = it },
                        label = { Text("Bildirim Başlığı") },
                        placeholder = { Text("Örn: Son Dakika • Yerli LLM Güncellemesi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_alert_title_input")
                    )
                    OutlinedTextField(
                        value = alertMessage,
                        onValueChange = { alertMessage = it },
                        label = { Text("Bildirim İçeriği") },
                        placeholder = { Text("Üyelere iletilecek özet mesaj...") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_alert_message_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NewsCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = alertCategory == cat,
                                onClick = { alertCategory = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSendBroadcast(alertTitle, alertMessage, alertCategory)
                            alertTitle = ""
                            alertMessage = ""
                        },
                        enabled = alertMessage.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_send_alert_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Anlık Bildirimi Yayınla")
                    }
                }
            }
        }

        // Bulletin Compiler & Publisher
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Newspaper, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bülten Derle & Yayınla", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sabah Bülteni", "Akşam Özeti", "Haftalık Yapay Zeka").forEach { type ->
                            FilterChip(
                                selected = editionType == type,
                                onClick = { editionType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = bulletinFocus == null,
                            onClick = { bulletinFocus = null },
                            label = { Text("Karma (Tümü)") }
                        )
                        NewsCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = bulletinFocus == cat,
                                onClick = { bulletinFocus = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customBulletinTitle,
                        onValueChange = { customBulletinTitle = it },
                        label = { Text("Özel Başlık (Opsiyonel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customBulletinIntro,
                        onValueChange = { customBulletinIntro = it },
                        label = { Text("Editör Notu (Opsiyonel)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onPublishBulletin(editionType, bulletinFocus, customBulletinTitle, customBulletinIntro)
                            customBulletinTitle = ""
                            customBulletinIntro = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_publish_bulletin_btn")
                    ) {
                        Text("Bülteni AI ile Derle ve Yayınla")
                    }
                }
            }
        }

        items(bulletins, key = { it.id }) { b ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${b.editionType} • ${b.articleCount} haber",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteBulletin(b.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = TurkishCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAgenciesTab(
    agencies: List<NewsAgencyEntity>,
    scanReports: List<AgencyScanReport>,
    isScanning: Boolean,
    onScanAll: () -> Unit,
    onToggleAgency: (NewsAgencyEntity) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDeleteAgency: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onScanAll,
                    enabled = !isScanning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_scan_all_btn")
                ) {
                    Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isScanning) "Taranıyor..." else "Ajansları Tara")
                }
                OutlinedButton(
                    onClick = onOpenAddDialog,
                    modifier = Modifier.testTag("admin_add_agency_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ajans Ekle")
                }
            }
        }

        if (scanReports.isNotEmpty()) {
            item {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Son Canlı Tarama Raporu", style = MaterialTheme.typography.titleSmall)
                        scanReports.forEach { r ->
                            Text(
                                text = "• ${r.agencyCode}: ${r.statusMessage}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        items(agencies, key = { it.id }) { agency ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = agency.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(agency.name, style = MaterialTheme.typography.titleSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = agency.isEnabled,
                                onCheckedChange = { onToggleAgency(agency) }
                            )
                            IconButton(onClick = { onDeleteAgency(agency.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Ajansı Sil", tint = TurkishCrimson)
                            }
                        }
                    }
                    Text(
                        text = agency.rssUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(NewsCategory.fromRaw(agency.defaultCategory))
                        Text(
                            text = "Durum: ${agency.lastScanStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFiltersTab(
    rules: List<FilterRuleEntity>,
    onAddRule: (String, NewsCategory, Int) -> Unit,
    onToggleRule: (FilterRuleEntity) -> Unit,
    onDeleteRule: (Int) -> Unit
) {
    var newKeyword by rememberSaveable { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(NewsCategory.YAPAY_ZEKA) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Yeni Filtre Anahtar Kelimesi", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = newKeyword,
                        onValueChange = { newKeyword = it },
                        label = { Text("Anahtar Kelime (ör: kuantum, yks, gpu)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_keyword_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NewsCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCat == cat,
                                onClick = { selectedCat = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onAddRule(newKeyword, selectedCat, 18)
                            newKeyword = ""
                        },
                        enabled = newKeyword.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_keyword_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kuralı Ekle")
                    }
                }
            }
        }

        items(rules, key = { it.id }) { rule ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "#${rule.keyword}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryBadge(NewsCategory.fromRaw(rule.category))
                            Text(
                                text = "Ağırlık: +${rule.weight}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = rule.isActive, onCheckedChange = { onToggleRule(rule) })
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Sil", tint = TurkishCrimson)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersTab(
    currentUserId: String,
    users: List<UserEntity>,
    onUpdateRole: (String, UserRole) -> Unit,
    onToggleActive: (UserEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(users, key = { it.id }) { user ->
            val userRole = UserRole.fromRaw(user.role)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (user.id != currentUserId) {
                            Switch(
                                checked = user.isActive,
                                onCheckedChange = { onToggleActive(user) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { candidate ->
                            FilterChip(
                                selected = userRole == candidate,
                                onClick = {
                                    if (user.id != currentUserId) {
                                        onUpdateRole(user.id, candidate)
                                    }
                                },
                                label = { Text(candidate.displayName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddAgencyDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, NewsCategory, String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var rssUrl by remember { mutableStateOf("https://") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NewsCategory.TEKNOLOJI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Ulusal Ajans / RSS Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Kısa Kod (ör: AA, TRT)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ajans Adı") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = rssUrl,
                    onValueChange = { rssUrl = it },
                    label = { Text("RSS / Atom URL") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Açıklama") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NewsCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code, name, rssUrl, category, desc) },
                enabled = code.isNotBlank() && name.isNotBlank() && rssUrl.startsWith("http")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
