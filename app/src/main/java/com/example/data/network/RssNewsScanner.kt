package com.example.data.network

import android.util.Xml
import androidx.core.text.HtmlCompat
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NewsAgencyEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.model.NewsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AgencyScanReport(
    val agencyId: String,
    val agencyCode: String,
    val agencyName: String,
    val fetchedCount: Int,
    val matchedCount: Int,
    val statusMessage: String,
    val articles: List<NewsArticleEntity>
)

class RssNewsScanner {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val dateFormats = listOf(
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH),
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ENGLISH),
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ENGLISH),
        SimpleDateFormat("dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
    )

    suspend fun scanAgency(
        agency: NewsAgencyEntity,
        rules: List<FilterRuleEntity>
    ): AgencyScanReport = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(agency.rssUrl)
                .header("User-Agent", "HaberAI-Android/1.0 (Turkish News Aggregator)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext AgencyScanReport(
                        agencyId = agency.id,
                        agencyCode = agency.code,
                        agencyName = agency.name,
                        fetchedCount = 0,
                        matchedCount = 0,
                        statusMessage = "HTTP ${response.code}",
                        articles = emptyList()
                    )
                }

                val xmlBody = response.body?.string().orEmpty()
                if (xmlBody.isBlank()) {
                    return@withContext AgencyScanReport(
                        agencyId = agency.id,
                        agencyCode = agency.code,
                        agencyName = agency.name,
                        fetchedCount = 0,
                        matchedCount = 0,
                        statusMessage = "Boş akış",
                        articles = emptyList()
                    )
                }

                val rawItems = parseRssOrAtom(xmlBody)
                val filtered = rawItems.mapNotNull { item ->
                    classifyAndFilter(item, agency, rules)
                }

                AgencyScanReport(
                    agencyId = agency.id,
                    agencyCode = agency.code,
                    agencyName = agency.name,
                    fetchedCount = rawItems.size,
                    matchedCount = filtered.size,
                    statusMessage = "Başarılı (${filtered.size}/${rawItems.size} eşleşme)",
                    articles = filtered
                )
            }
        } catch (e: Exception) {
            AgencyScanReport(
                agencyId = agency.id,
                agencyCode = agency.code,
                agencyName = agency.name,
                fetchedCount = 0,
                matchedCount = 0,
                statusMessage = "Bağlantı hatası: ${e.javaClass.simpleName}",
                articles = emptyList()
            )
        }
    }

    private data class RawFeedItem(
        val title: String,
        val description: String,
        val link: String,
        val pubDateRaw: String
    )

    private fun parseRssOrAtom(xml: String): List<RawFeedItem> {
        val items = mutableListOf<RawFeedItem>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var insideItem = false
        var title = ""
        var description = ""
        var link = ""
        var pubDate = ""
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase(Locale.ROOT)
                    currentTag = tag
                    if (tag == "item" || tag == "entry") {
                        insideItem = true
                        title = ""
                        description = ""
                        link = ""
                        pubDate = ""
                    } else if (insideItem && tag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        if (!href.isNullOrBlank()) {
                            link = href.trim()
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideItem) {
                        val text = parser.text.orEmpty()
                        when (currentTag) {
                            "title" -> title += text
                            "description", "summary", "content", "content:encoded" -> {
                                if (description.length < 1500) description += text
                            }
                            "link" -> if (link.isBlank()) link += text
                            "pubdate", "published", "updated", "dc:date" -> pubDate += text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.ROOT)
                    if (tag == "item" || tag == "entry") {
                        val cleanTitle = cleanHtml(title)
                        val cleanDesc = cleanHtml(description)
                        if (cleanTitle.isNotBlank()) {
                            items.add(
                                RawFeedItem(
                                    title = cleanTitle,
                                    description = cleanDesc,
                                    link = link.trim(),
                                    pubDateRaw = pubDate.trim()
                                )
                            )
                        }
                        insideItem = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return items
    }

    private fun classifyAndFilter(
        item: RawFeedItem,
        agency: NewsAgencyEntity,
        rules: List<FilterRuleEntity>
    ): NewsArticleEntity? {
        val searchText = "${item.title} ${item.description}".lowercase(Locale("tr", "TR"))
        val matched = rules.filter { rule ->
            rule.isActive && searchText.contains(rule.keyword.lowercase(Locale("tr", "TR")))
        }

        val defaultCat = NewsCategory.fromRaw(agency.defaultCategory)
        val isDedicatedAgencyFeed = agency.rssUrl.contains("teknoloji", ignoreCase = true) ||
            agency.rssUrl.contains("egitim", ignoreCase = true) ||
            agency.rssUrl.contains("bilim", ignoreCase = true)

        if (matched.isEmpty() && !isDedicatedAgencyFeed) {
            return null
        }

        val categoryScores = mutableMapOf<NewsCategory, Int>()
        matched.forEach { rule ->
            val cat = NewsCategory.fromRaw(rule.category)
            categoryScores[cat] = (categoryScores[cat] ?: 0) + rule.weight
        }

        val resolvedCategory = categoryScores.maxByOrNull { it.value }?.key ?: defaultCat
        val totalScore = (65 + matched.sumOf { it.weight }).coerceIn(68, 99)
        val matchedNames = matched.map { it.keyword }.distinct().take(5).joinToString(", ")

        val publishedMillis = parseDate(item.pubDateRaw) ?: System.currentTimeMillis()
        val id = sha256Short("${agency.code}:${item.link.ifBlank { item.title }}")
        val cleanSummary = item.description.ifBlank { item.title }.take(420)

        return NewsArticleEntity(
            id = id,
            title = item.title,
            summaryRaw = cleanSummary,
            aiSummary = "[Örnek AI Özeti — Firebase Gerekli] ${agency.name} kaynağından taranan bu ${resolvedCategory.displayName} haberinde ${item.title} konusu öne çıkmaktadır.",
            aiKeyTakeaways = "Ajans: ${agency.name}|Kategori: ${resolvedCategory.displayName}|Gerçek Gemini analizi için Firebase AI Logic gerekir",
            aiSentiment = if (totalScore >= 88) "Yüksek Öncelik" else "Güncel Haber",
            isAiPlaceholder = true,
            agencyCode = agency.code,
            agencyName = agency.name,
            category = resolvedCategory.name,
            sourceUrl = item.link.ifBlank { "https://www.aa.com.tr" },
            publishedAt = publishedMillis,
            isBookmarked = false,
            isBreaking = totalScore >= 90,
            relevanceScore = totalScore,
            matchedKeywords = matchedNames.ifBlank { resolvedCategory.displayName }
        )
    }

    private fun cleanHtml(raw: String): String {
        return HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseDate(raw: String): Long? {
        if (raw.isBlank()) return null
        for (format in dateFormats) {
            try {
                val parsed = format.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(10).joinToString("") { "%02x".format(it) }
    }
}
