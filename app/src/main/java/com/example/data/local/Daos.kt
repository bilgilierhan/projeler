package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun updateUserRole(userId: String, role: String)

    @Query("UPDATE users SET isActive = :isActive WHERE id = :userId")
    suspend fun updateUserActive(userId: String, isActive: Boolean)
}

@Dao
interface AgencyDao {
    @Query("SELECT * FROM agencies ORDER BY code ASC")
    fun observeAllAgencies(): Flow<List<NewsAgencyEntity>>

    @Query("SELECT * FROM agencies WHERE isEnabled = 1")
    suspend fun getEnabledAgencies(): List<NewsAgencyEntity>

    @Query("SELECT COUNT(*) FROM agencies")
    suspend fun countAgencies(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(agencies: List<NewsAgencyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgency(agency: NewsAgencyEntity)

    @Query("UPDATE agencies SET isEnabled = :enabled WHERE id = :agencyId")
    suspend fun setAgencyEnabled(agencyId: String, enabled: Boolean)

    @Query("DELETE FROM agencies WHERE id = :agencyId")
    suspend fun deleteAgency(agencyId: String)

    @Query("UPDATE agencies SET lastScanAt = :scanAt, lastScanCount = :count, lastScanStatus = :status WHERE id = :agencyId")
    suspend fun updateScanResult(agencyId: String, scanAt: Long, count: Int, status: String)
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY isBreaking DESC, publishedAt DESC")
    fun observeAllArticles(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getArticleById(id: String): NewsArticleEntity?

    @Query("SELECT COUNT(*) FROM articles")
    suspend fun countArticles(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(articles: List<NewsArticleEntity>)

    @Update
    suspend fun updateArticle(article: NewsArticleEntity)

    @Query("UPDATE articles SET isBookmarked = :bookmarked WHERE id = :articleId")
    suspend fun setBookmarked(articleId: String, bookmarked: Boolean)

    @Query("UPDATE articles SET aiSummary = :summary, aiKeyTakeaways = :takeaways, aiSentiment = :sentiment, isAiPlaceholder = :isPlaceholder WHERE id = :articleId")
    suspend fun updateAiSummary(
        articleId: String,
        summary: String,
        takeaways: String,
        sentiment: String,
        isPlaceholder: Boolean
    )

    @Query("DELETE FROM articles WHERE id = :articleId")
    suspend fun deleteArticle(articleId: String)
}

@Dao
interface FilterRuleDao {
    @Query("SELECT * FROM filter_rules ORDER BY category ASC, weight DESC")
    fun observeAllRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE isActive = 1")
    suspend fun getActiveRules(): List<FilterRuleEntity>

    @Query("SELECT COUNT(*) FROM filter_rules")
    suspend fun countRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<FilterRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FilterRuleEntity)

    @Query("UPDATE filter_rules SET isActive = :active WHERE id = :ruleId")
    suspend fun setRuleActive(ruleId: Int, active: Boolean)

    @Query("DELETE FROM filter_rules WHERE id = :ruleId")
    suspend fun deleteRule(ruleId: Int)
}

@Dao
interface BulletinDao {
    @Query("SELECT * FROM bulletins ORDER BY publishedAt DESC")
    fun observeAllBulletins(): Flow<List<BulletinEntity>>

    @Query("SELECT COUNT(*) FROM bulletins")
    suspend fun countBulletins(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBulletin(bulletin: BulletinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bulletins: List<BulletinEntity>)

    @Query("DELETE FROM bulletins WHERE id = :bulletinId")
    suspend fun deleteBulletin(bulletinId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationLogEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun countNotifications(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(log: NotificationLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<NotificationLogEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Int)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()
}
