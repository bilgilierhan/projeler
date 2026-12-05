package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val salt: String,
    val role: String,
    val isActive: Boolean = true,
    val subscribedCategories: String = "YAPAY_ZEKA,TEKNOLOJI,EGITIM",
    val dailyBulletinEnabled: Boolean = true,
    val breakingAlertsEnabled: Boolean = true,
    val bulletinSchedule: String = "Sabah 08:30 & Akşam 19:00",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "agencies")
data class NewsAgencyEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val rssUrl: String,
    val defaultCategory: String,
    val description: String,
    val isEnabled: Boolean = true,
    val lastScanAt: Long = 0L,
    val lastScanCount: Int = 0,
    val lastScanStatus: String = "Hazır"
)

@Entity(tableName = "articles")
data class NewsArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summaryRaw: String,
    val aiSummary: String,
    val aiKeyTakeaways: String,
    val aiSentiment: String,
    val isAiPlaceholder: Boolean = true,
    val agencyCode: String,
    val agencyName: String,
    val category: String,
    val sourceUrl: String,
    val publishedAt: Long,
    val isBookmarked: Boolean = false,
    val isBreaking: Boolean = false,
    val relevanceScore: Int = 85,
    val matchedKeywords: String = ""
)

@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val keyword: String,
    val category: String,
    val weight: Int = 10,
    val isActive: Boolean = true
)

@Entity(tableName = "bulletins")
data class BulletinEntity(
    @PrimaryKey val id: String,
    val title: String,
    val editionType: String,
    val focusCategory: String,
    val editorialIntro: String,
    val aiDigestBody: String,
    val articleIdsCsv: String,
    val articleCount: Int,
    val isPublished: Boolean = true,
    val isPlaceholderAi: Boolean = true,
    val createdBy: String,
    val publishedAt: Long
)

@Entity(tableName = "notifications")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val message: String,
    val category: String,
    val agencyCode: String,
    val articleId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
