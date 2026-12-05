package com.example.data.ai

import com.example.data.local.NewsArticleEntity
import com.example.data.model.NewsCategory
import kotlinx.coroutines.delay

data class AiSummaryResult(
    val summary: String,
    val keyTakeaways: List<String>,
    val sentimentLabel: String,
    val isPlaceholder: Boolean = true
)

data class AiBulletinResult(
    val title: String,
    val intro: String,
    val digestBody: String,
    val isPlaceholder: Boolean = true
)

interface AiRepository {
    suspend fun summarizeArticle(article: NewsArticleEntity): AiSummaryResult
    suspend fun generateBulletinDigest(
        articles: List<NewsArticleEntity>,
        editionType: String,
        focusCategory: NewsCategory?
    ): AiBulletinResult
}

/**
 * Placeholder AI implementation used when Firebase AI Logic is not enabled.
 * Clearly labels every output as a sample/placeholder response requiring Firebase.
 */
class PlaceholderAiRepository : AiRepository {

    override suspend fun summarizeArticle(article: NewsArticleEntity): AiSummaryResult {
        delay(350)
        val catLabel = NewsCategory.fromRaw(article.category).displayName
        val cleanSnippet = article.summaryRaw
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(240)

        val summary = buildString {
            append("[Örnek AI Özeti — Firebase Gerekli] ")
            append("${article.agencyName} (${article.agencyCode}) kaynaklı bu $catLabel haberinde: ")
            if (cleanSnippet.isNotBlank()) {
                append(cleanSnippet)
                if (!cleanSnippet.endsWith(".")) append(".")
            } else {
                append(article.title)
                append(" başlıklı gelişme ele alınmaktadır.")
            }
        }

        val keywords = article.matchedKeywords
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(3)

        val takeaways = listOf(
            "Örnek Çıkarım 1: ${article.agencyCode} ajansından $catLabel odaklı öncelikli gelişme.",
            if (keywords.isNotEmpty()) {
                "Örnek Çıkarım 2: Öne çıkan kavramlar — ${keywords.joinToString(", ")}."
            } else {
                "Örnek Çıkarım 2: Ulusal gündem ve sektörel yansımalar takip ediliyor."
            },
            "Örnek Çıkarım 3: Gerçek Gemini analizi için Firebase AI Logic bağlantısı gereklidir."
        )

        val sentiment = when {
            article.relevanceScore >= 90 -> "Yüksek Öncelik • Yenilikçi"
            article.isBreaking -> "Son Dakika • Kritik"
            else -> "Bilgilendirici • Nötr"
        }

        return AiSummaryResult(
            summary = summary,
            keyTakeaways = takeaways,
            sentimentLabel = sentiment,
            isPlaceholder = true
        )
    }

    override suspend fun generateBulletinDigest(
        articles: List<NewsArticleEntity>,
        editionType: String,
        focusCategory: NewsCategory?
    ): AiBulletinResult {
        delay(450)
        val catTitle = focusCategory?.displayName ?: "Eğitim, Teknoloji ve Yapay Zeka"
        val title = "$editionType: $catTitle Özeti"
        val intro = "[Örnek Bülten Girişi — Firebase Gerekli] " +
            "Türkiye'deki ulusal haber ajanslarından taranan ${articles.size} güncel gelişme, " +
            "$catTitle odağında derlenmiştir. Gerçek zamanlı Gemini sentezi için Firebase AI Logic gereklidir."

        val body = buildString {
            appendLine("[Örnek Yapay Zeka Bülten Derlemesi]")
            appendLine()
            if (articles.isEmpty()) {
                appendLine("Seçili kriterlerde henüz taranmış haber bulunamadı.")
            } else {
                articles.take(6).forEachIndexed { index, article ->
                    val cat = NewsCategory.fromRaw(article.category).displayName
                    appendLine("${index + 1}. [${article.agencyCode} • $cat] ${article.title}")
                    val snippet = article.summaryRaw.replace(Regex("\\s+"), " ").trim().take(140)
                    if (snippet.isNotBlank()) {
                        appendLine("   Özet: $snippet...")
                    }
                    appendLine()
                }
            }
            append("Not: Bu bülten metni örnek yapay zeka şablonuyla üretilmiştir; canlı Gemini özetleme için Firebase gereklidir.")
        }

        return AiBulletinResult(
            title = title,
            intro = intro,
            digestBody = body,
            isPlaceholder = true
        )
    }
}
