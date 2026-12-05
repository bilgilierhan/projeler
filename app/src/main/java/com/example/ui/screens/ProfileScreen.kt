package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserEntity
import com.example.data.model.NewsCategory
import com.example.data.model.UserRole
import com.example.ui.theme.EducationEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TurkishCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    user: UserEntity,
    hasNotificationPermission: Boolean,
    darkThemeOverride: Boolean?,
    onRequestNotificationPermission: () -> Unit,
    onUpdatePreferences: (Set<NewsCategory>, Boolean, Boolean, String) -> Unit,
    onSetDarkThemeOverride: (Boolean?) -> Unit,
    onSignOut: () -> Unit
) {
    val role = UserRole.fromRaw(user.role)
    var selectedCategories by remember(user.id, user.subscribedCategories) {
        mutableStateOf(
            user.subscribedCategories.split(",")
                .mapNotNull { raw -> NewsCategory.entries.firstOrNull { it.name == raw.trim() } }
                .toSet()
                .ifEmpty { NewsCategory.entries.toSet() }
        )
    }
    var dailyBulletin by remember(user.id, user.dailyBulletinEnabled) {
        mutableStateOf(user.dailyBulletinEnabled)
    }
    var breakingAlerts by remember(user.id, user.breakingAlertsEnabled) {
        mutableStateOf(user.breakingAlertsEnabled)
    }
    var schedule by remember(user.id, user.bulletinSchedule) {
        mutableStateOf(user.bulletinSchedule)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.fullName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = EducationEmerald.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = EducationEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = role.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EducationEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = TurkishCrimson)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bülten & Anlık Bildirim Tercihleri", style = MaterialTheme.typography.titleMedium)
                    }

                    if (!hasNotificationPermission) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Android Anlık Bildirim İzni Ver")
                        }
                    }

                    Text("Takip Edilen Kategoriler", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NewsCategory.entries.forEach { cat ->
                            val selected = cat in selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategories = if (selected && selectedCategories.size > 1) {
                                        selectedCategories - cat
                                    } else {
                                        selectedCategories + cat
                                    }
                                },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Günlük Bülten Aboneliği", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Seçili kategorilerden özet bülten al",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = dailyBulletin, onCheckedChange = { dailyBulletin = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anlık Son Dakika Bildirimleri", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Yüksek öncelikli ajans haberlerinde uyar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = breakingAlerts, onCheckedChange = { breakingAlerts = it })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bülten Gönderim Saati", style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sabah 08:30", "Akşam 19:00", "Sabah 08:30 & Akşam 19:00").forEach { slot ->
                            FilterChip(
                                selected = schedule == slot,
                                onClick = { schedule = slot },
                                label = { Text(slot) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onUpdatePreferences(selectedCategories, dailyBulletin, breakingAlerts, schedule)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_preferences_button")
                    ) {
                        Text("Tercihleri Kaydet")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Görünüm Teması", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = darkThemeOverride == null,
                            onClick = { onSetDarkThemeOverride(null) },
                            label = { Text("Sistem") }
                        )
                        FilterChip(
                            selected = darkThemeOverride == false,
                            onClick = { onSetDarkThemeOverride(false) },
                            label = { Text("Açık Gazete") }
                        )
                        FilterChip(
                            selected = darkThemeOverride == true,
                            onClick = { onSetDarkThemeOverride(true) },
                            label = { Text("Koyu Masa") }
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TurkishCrimson),
                border = BorderStroke(1.dp, TurkishCrimson.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Oturumu Kapat")
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
