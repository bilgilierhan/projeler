package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NewsAgencyEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.model.NewsCategory
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.NewsArticleCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TurkishCrimson

@Composable
fun FeedScreen(
    articles: List<NewsArticleEntity>,
    agencies: List<NewsAgencyEntity>,
    selectedCategory: NewsCategory?,
    selectedAgencyCode: String?,
    searchQuery: String,
    showBookmarksOnly: Boolean,
    isScanning: Boolean,
    onSelectCategory: (NewsCategory?) -> Unit,
    onSelectAgency: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleBookmarksOnly: () -> Unit,
    onScanNow: () -> Unit,
    onOpenArticle: (NewsArticleEntity) -> Unit,
    onToggleBookmark: (NewsArticleEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Live Scanner Header Strip
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CANLI AJANS TARAMASI",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${agencies.count { it.isEnabled }} aktif ulusal ajans izleniyor",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Button(
                        onClick = onScanNow,
                        enabled = !isScanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("scan_agencies_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Taranıyor")
                        } else {
                            Icon(
                                Icons.Default.Radar,
                                contentDescription = stringResource(R.string.cd_scan_now),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tara", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            FirebaseAiNoticeBanner()
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Haber, ajans veya anahtar kelime ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feed_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Tüm Kategoriler") },
                        modifier = Modifier.testTag("cat_chip_all")
                    )
                    NewsCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                onSelectCategory(if (selectedCategory == category) null else category)
                            },
                            label = { Text(category.displayName) },
                            modifier = Modifier.testTag("cat_chip_${category.name}")
                        )
                    }
                    FilterChip(
                        selected = showBookmarksOnly,
                        onClick = onToggleBookmarksOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = if (showBookmarksOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (showBookmarksOnly) TurkishCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = { Text("Kaydedilenler") },
                        modifier = Modifier.testTag("filter_bookmarks_chip")
                    )
                }

                // Agency Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedAgencyCode == null,
                        onClick = { onSelectAgency(null) },
                        label = { Text("Tüm Ajanslar", style = MaterialTheme.typography.labelSmall) }
                    )
                    agencies.map { it.code }.distinct().forEach { code ->
                        FilterChip(
                            selected = selectedAgencyCode == code,
                            onClick = { onSelectAgency(if (selectedAgencyCode == code) null else code) },
                            label = { Text(code, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        if (articles.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Radar,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Eşleşen haber bulunamadı",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Filtreleri temizleyin veya ulusal ajans taramasını başlatın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(articles, key = { it.id }) { article ->
                NewsArticleCard(
                    article = article,
                    onClick = { onOpenArticle(article) },
                    onToggleBookmark = { onToggleBookmark(article) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
