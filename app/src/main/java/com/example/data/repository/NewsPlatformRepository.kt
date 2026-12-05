package com.example.data.repository

import android.content.Context
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.AppDatabase
import com.example.data.local.BulletinEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NewsAgencyEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.SessionManager
import com.example.data.local.UserEntity
import com.example.data.model.NewsCategory
import com.example.data.model.UserRole
import com.example.data.network.AgencyScanReport
import com.example.data.network.RssNewsScanner
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.UUID

class NewsPlatformRepository(
    private val context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
    private val sessionManager: SessionManager = SessionManager(context),
    private val rssScanner: RssNewsScanner = RssNewsScanner(),
    val aiRepository: AiRepository = PlaceholderAiRepository()
) {
    private val userDao = db.userDao()
    private val agencyDao = db.agencyDao()
    private val articleDao = db.articleDao()
    private val filterRuleDao = db.filterRuleDao()
    private val bulletinDao = db.bulletinDao()
    private val notificationDao = db.notificationDao()

    val loggedInUserIdFlow: Flow<String?> = sessionManager.loggedInUserIdFlow
    val darkThemePreferenceFlow: Flow<Boolean?> = sessionManager.darkThemePreferenceFlow

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentUserFlow: Flow<UserEntity?> = sessionManager.loggedInUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else userDao.observeUserById(uid)
    }

    val allUsersFlow: Flow<List<UserEntity>> = userDao.observeAllUsers()
    val agenciesFlow: Flow<List<NewsAgencyEntity>> = agencyDao.observeAllAgencies()
    val articlesFlow: Flow<List<NewsArticleEntity>> = articleDao.observeAllArticles()
    val filterRulesFlow: Flow<List<FilterRuleEntity>> = filterRuleDao.observeAllRules()
    val bulletinsFlow: Flow<List<BulletinEntity>> = bulletinDao.observeAllBulletins()
    val notificationsFlow: Flow<List<NotificationLogEntity>> = notificationDao.observeAllNotifications()
    val unreadNotificationCountFlow: Flow<Int> = notificationDao.observeUnreadCount()

    suspend fun ensureSeedData() {
        NotificationHelper.ensureChannels(context)

        if (userDao.countUsers() == 0) {
            val adminSalt = PasswordHasher.generateSalt()
            val memberSalt = PasswordHasher.generateSalt()
            userDao.upsertUser(
                UserEntity(
                    id = "user_admin_1",
                    fullName = "Erhan Bilgili",
                    email = "admin@haberai.tr",
                    passwordHash = PasswordHasher.hash("Admin123!", adminSalt),
                    salt = adminSalt,
                    role = UserRole.ADMIN.name,
                    isActive = true,
                    subscribedCategories = "YAPAY_ZEKA,TEKNOLOJI,EGITIM",
                    dailyBulletinEnabled = true,
                    breakingAlertsEnabled = true,
                    bulletinSchedule = "Sabah 08:30 & Akşam 19:00"
                )
            )
            userDao.upsertUser(
                UserEntity(
                    id = "user_member_1",
                    fullName = "Zeynep Kaya",
                    email = "uye@haberai.tr",
                    passwordHash = PasswordHasher.hash("Uye123!", memberSalt),
                    salt = memberSalt,
                    role = UserRole.MEMBER.name,
                    isActive = true,
                    subscribedCategories = "YAPAY_ZEKA,EGITIM",
                    dailyBulletinEnabled = true,
                    breakingAlertsEnabled = true,
                    bulletinSchedule = "Sabah 08:30"
                )
            )
        }

        if (agencyDao.countAgencies() == 0) {
            agencyDao.insertAll(defaultTurkishAgencies())
        }

        if (filterRuleDao.countRules() == 0) {
            filterRuleDao.insertAll(defaultFilterRules())
        }

        if (articleDao.countArticles() == 0) {
            articleDao.insertIfAbsent(defaultSeedArticles())
        }

        if (bulletinDao.countBulletins() == 0) {
            bulletinDao.insertAll(defaultSeedBulletins())
        }

        if (notificationDao.countNotifications() == 0) {
            notificationDao.insertAll(defaultSeedNotifications())
        }
    }

    // --- Authentication & Membership ---

    suspend fun signIn(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("E-posta ve şifre alanları boş bırakılamaz."))
        }
        val user = userDao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Bu e-posta adresine kayıtlı üye bulunamadı."))
        if (!user.isActive) {
            return Result.failure(IllegalStateException("Hesabınız yönetici tarafından askıya alınmıştır."))
        }
        if (!PasswordHasher.verify(password, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Şifre hatalı. Lütfen tekrar deneyin."))
        }
        sessionManager.setLoggedInUserId(user.id)
        return Result.success(user)
    }

    suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        selectedCategories: Set<NewsCategory>
    ): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 3) {
            return Result.failure(IllegalArgumentException("Ad soyad en az 3 karakter olmalıdır."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Geçerli bir e-posta adresi girin."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Şifre en az 6 karakter olmalıdır."))
        }
        if (userDao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("Bu e-posta adresi ile zaten bir üyelik mevcut."))
        }

        val salt = PasswordHasher.generateSalt()
        val categoriesCsv = if (selectedCategories.isEmpty()) {
            "YAPAY_ZEKA,TEKNOLOJI,EGITIM"
        } else {
            selectedCategories.joinToString(",") { it.name }
        }

        val newUser = UserEntity(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = PasswordHasher.hash(password, salt),
            salt = salt,
            role = UserRole.MEMBER.name,
            isActive = true,
            subscribedCategories = categoriesCsv,
            dailyBulletinEnabled = true,
            breakingAlertsEnabled = true
        )
        userDao.upsertUser(newUser)
        sessionManager.setLoggedInUserId(newUser.id)
        return Result.success(newUser)
    }

    suspend fun signOut() {
        sessionManager.setLoggedInUserId(null)
    }

    suspend fun updateUserPreferences(
        user: UserEntity,
        categories: Set<NewsCategory>,
        dailyBulletinEnabled: Boolean,
        breakingAlertsEnabled: Boolean,
        bulletinSchedule: String
    ) {
        val updated = user.copy(
            subscribedCategories = categories.joinToString(",") { it.name },
            dailyBulletinEnabled = dailyBulletinEnabled,
            breakingAlertsEnabled = breakingAlertsEnabled,
            bulletinSchedule = bulletinSchedule
        )
        userDao.updateUser(updated)
    }

    suspend fun setDarkThemeOverride(darkMode: Boolean?) {
        sessionManager.setDarkThemeOverride(darkMode)
    }

    // --- Live RSS Scanning & AI Summarization ---

    suspend fun scanAllEnabledAgencies(notifyOnMatch: Boolean = true): List<AgencyScanReport> {
        val enabledAgencies = agencyDao.getEnabledAgencies()
        val activeRules = filterRuleDao.getActiveRules()
        val now = System.currentTimeMillis()
        val reports = mutableListOf<AgencyScanReport>()
        val newlyInsertedArticles = mutableListOf<NewsArticleEntity>()

        for (agency in enabledAgencies) {
            val report = rssScanner.scanAgency(agency, activeRules)
            reports.add(report)
            agencyDao.updateScanResult(
                agencyId = agency.id,
                scanAt = now,
                count = report.matchedCount,
                status = report.statusMessage
            )

            for (article in report.articles) {
                if (articleDao.getArticleById(article.id) == null) {
                    val summary = aiRepository.summarizeArticle(article)
                    val enriched = article.copy(
                        aiSummary = summary.summary,
                        aiKeyTakeaways = summary.keyTakeaways.joinToString("|"),
                        aiSentiment = summary.sentimentLabel,
                        isAiPlaceholder = summary.isPlaceholder
                    )
                    newlyInsertedArticles.add(enriched)
                }
            }
        }

        if (newlyInsertedArticles.isNotEmpty()) {
            articleDao.insertIfAbsent(newlyInsertedArticles)
            val topMatch = newlyInsertedArticles.maxByOrNull { it.relevanceScore }
            if (topMatch != null && notifyOnMatch) {
                val notifTitle = "${topMatch.agencyCode} • ${NewsCategory.fromRaw(topMatch.category).displayName}"
                val notifMsg = "${newlyInsertedArticles.size} yeni haber filtrelendi: ${topMatch.title}"
                notificationDao.insertNotification(
                    NotificationLogEntity(
                        title = notifTitle,
                        message = notifMsg,
                        category = topMatch.category,
                        agencyCode = topMatch.agencyCode,
                        articleId = topMatch.id
                    )
                )
                NotificationHelper.sendInstantNotification(context, notifTitle, notifMsg, isBulletin = false)
            }
        }
        return reports
    }

    suspend fun regenerateArticleAiSummary(article: NewsArticleEntity): NewsArticleEntity {
        val result = aiRepository.summarizeArticle(article)
        val takeawaysJoined = result.keyTakeaways.joinToString("|")
        articleDao.updateAiSummary(
            articleId = article.id,
            summary = result.summary,
            takeaways = takeawaysJoined,
            sentiment = result.sentimentLabel,
            isPlaceholder = result.isPlaceholder
        )
        return article.copy(
            aiSummary = result.summary,
            aiKeyTakeaways = takeawaysJoined,
            aiSentiment = result.sentimentLabel,
            isAiPlaceholder = result.isPlaceholder
        )
    }

    suspend fun toggleBookmark(article: NewsArticleEntity) {
        articleDao.setBookmarked(article.id, !article.isBookmarked)
    }

    // --- Admin Panel Operations ---

    suspend fun toggleAgencyEnabled(agency: NewsAgencyEntity) {
        agencyDao.setAgencyEnabled(agency.id, !agency.isEnabled)
    }

    suspend fun addAgency(
        code: String,
        name: String,
        rssUrl: String,
        defaultCategory: NewsCategory,
        description: String
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase()
        val cleanName = name.trim()
        val cleanUrl = rssUrl.trim()
        if (cleanCode.length < 2 || cleanName.isBlank() || !cleanUrl.startsWith("http")) {
            return Result.failure(IllegalArgumentException("Geçerli ajans kodu, adı ve http/https RSS adresi girin."))
        }
        agencyDao.upsertAgency(
            NewsAgencyEntity(
                id = "agency_${UUID.randomUUID().toString().take(8)}",
                code = cleanCode.take(6),
                name = cleanName,
                rssUrl = cleanUrl,
                defaultCategory = defaultCategory.name,
                description = description.ifBlank { "$cleanName ulusal haber akışı" },
                isEnabled = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteAgency(agencyId: String) {
        agencyDao.deleteAgency(agencyId)
    }

    suspend fun addFilterRule(keyword: String, category: NewsCategory, weight: Int) {
        val clean = keyword.trim().lowercase()
        if (clean.length >= 2) {
            filterRuleDao.insertRule(
                FilterRuleEntity(
                    keyword = clean,
                    category = category.name,
                    weight = weight.coerceIn(5, 30),
                    isActive = true
                )
            )
        }
    }

    suspend fun toggleFilterRule(rule: FilterRuleEntity) {
        filterRuleDao.setRuleActive(rule.id, !rule.isActive)
    }

    suspend fun deleteFilterRule(ruleId: Int) {
        filterRuleDao.deleteRule(ruleId)
    }

    suspend fun publishBulletin(
        editionType: String,
        focusCategory: NewsCategory?,
        articles: List<NewsArticleEntity>,
        customTitle: String?,
        customIntro: String?,
        authorName: String
    ): BulletinEntity {
        val targetArticles = if (focusCategory != null) {
            articles.filter { it.category == focusCategory.name }.ifEmpty { articles }
        } else {
            articles
        }.take(6)

        val digest = aiRepository.generateBulletinDigest(targetArticles, editionType, focusCategory)
        val bulletin = BulletinEntity(
            id = "bul_${UUID.randomUUID().toString().take(8)}",
            title = customTitle?.takeIf { it.isNotBlank() } ?: digest.title,
            editionType = editionType,
            focusCategory = focusCategory?.name ?: "ALL",
            editorialIntro = customIntro?.takeIf { it.isNotBlank() } ?: digest.intro,
            aiDigestBody = digest.digestBody,
            articleIdsCsv = targetArticles.joinToString(",") { it.id },
            articleCount = targetArticles.size,
            isPublished = true,
            isPlaceholderAi = digest.isPlaceholder,
            createdBy = authorName,
            publishedAt = System.currentTimeMillis()
        )
        bulletinDao.insertBulletin(bulletin)

        val notifTitle = "Yeni Bülten: ${bulletin.title}"
        val notifMsg = "${bulletin.articleCount} filtrelenmiş haber ile bülteniniz hazır."
        notificationDao.insertNotification(
            NotificationLogEntity(
                title = notifTitle,
                message = notifMsg,
                category = focusCategory?.name ?: NewsCategory.YAPAY_ZEKA.name,
                agencyCode = "BÜLTEN"
            )
        )
        NotificationHelper.sendInstantNotification(context, notifTitle, notifMsg, isBulletin = true)
        return bulletin
    }

    suspend fun deleteBulletin(bulletinId: String) {
        bulletinDao.deleteBulletin(bulletinId)
    }

    suspend fun sendAdminBroadcastNotification(
        title: String,
        message: String,
        category: NewsCategory
    ): Boolean {
        val cleanTitle = title.trim().ifBlank { "Son Dakika • ${category.displayName}" }
        val cleanMsg = message.trim()
        if (cleanMsg.isBlank()) return false

        notificationDao.insertNotification(
            NotificationLogEntity(
                title = cleanTitle,
                message = cleanMsg,
                category = category.name,
                agencyCode = "YÖNETİM"
            )
        )
        return NotificationHelper.sendInstantNotification(context, cleanTitle, cleanMsg, isBulletin = false)
    }

    suspend fun markNotificationRead(id: Int) {
        notificationDao.markRead(id)
    }

    suspend fun markAllNotificationsRead() {
        notificationDao.markAllRead()
    }

    suspend fun updateUserRole(userId: String, role: UserRole) {
        userDao.updateUserRole(userId, role.name)
    }

    suspend fun toggleUserActive(user: UserEntity) {
        userDao.updateUserActive(user.id, !user.isActive)
    }

    // --- Initial Seed Data for Turkish National News Agencies ---

    private fun defaultTurkishAgencies(): List<NewsAgencyEntity> = listOf(
        NewsAgencyEntity(
            id = "aa_tech",
            code = "AA",
            name = "Anadolu Ajansı",
            rssUrl = "https://www.aa.com.tr/tr/rss/default?cat=bilim-teknoloji",
            defaultCategory = NewsCategory.TEKNOLOJI.name,
            description = "Anadolu Ajansı Bilim, Teknoloji ve Yapay Zeka servisi",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 1800_000L,
            lastScanCount = 3,
            lastScanStatus = "Hazır"
        ),
        NewsAgencyEntity(
            id = "aa_edu",
            code = "AA-EĞT",
            name = "Anadolu Ajansı Eğitim",
            rssUrl = "https://www.aa.com.tr/tr/rss/default?cat=egitim",
            defaultCategory = NewsCategory.EGITIM.name,
            description = "MEB, YÖK, üniversiteler ve akademik projeler servisi",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 1800_000L,
            lastScanCount = 2,
            lastScanStatus = "Hazır"
        ),
        NewsAgencyEntity(
            id = "trt_tech",
            code = "TRT",
            name = "TRT Haber",
            rssUrl = "https://www.trthaber.com/bilim_teknoloji_articles.rss",
            defaultCategory = NewsCategory.YAPAY_ZEKA.name,
            description = "TRT Haber Bilim, Teknoloji ve Dijital Dönüşüm akışı",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 2400_000L,
            lastScanCount = 2,
            lastScanStatus = "Hazır"
        ),
        NewsAgencyEntity(
            id = "ntv_tech",
            code = "NTV",
            name = "NTV Teknoloji",
            rssUrl = "https://www.ntv.com.tr/teknoloji.rss",
            defaultCategory = NewsCategory.TEKNOLOJI.name,
            description = "NTV ulusal teknoloji ve yapay zeka gündemi",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 3200_000L,
            lastScanCount = 1,
            lastScanStatus = "Hazır"
        ),
        NewsAgencyEntity(
            id = "dha_main",
            code = "DHA",
            name = "Demirören Haber Ajansı",
            rssUrl = "https://www.dha.com.tr/rss/teknoloji",
            defaultCategory = NewsCategory.TEKNOLOJI.name,
            description = "DHA yurt geneli teknoloji ve Ar-Ge haberleri",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 4000_000L,
            lastScanCount = 1,
            lastScanStatus = "Hazır"
        ),
        NewsAgencyEntity(
            id = "iha_main",
            code = "İHA",
            name = "İhlas Haber Ajansı",
            rssUrl = "https://www.iha.com.tr/rss/teknoloji/",
            defaultCategory = NewsCategory.EGITIM.name,
            description = "İHA ulusal eğitim, TEKNOFEST ve inovasyon ağı",
            isEnabled = true,
            lastScanAt = System.currentTimeMillis() - 4500_000L,
            lastScanCount = 1,
            lastScanStatus = "Hazır"
        )
    )

    private fun defaultFilterRules(): List<FilterRuleEntity> = listOf(
        FilterRuleEntity(keyword = "yapay zeka", category = NewsCategory.YAPAY_ZEKA.name, weight = 25),
        FilterRuleEntity(keyword = "büyük dil modeli", category = NewsCategory.YAPAY_ZEKA.name, weight = 22),
        FilterRuleEntity(keyword = "makine öğrenmesi", category = NewsCategory.YAPAY_ZEKA.name, weight = 20),
        FilterRuleEntity(keyword = "otonom", category = NewsCategory.YAPAY_ZEKA.name, weight = 16),
        FilterRuleEntity(keyword = "üretken yapay", category = NewsCategory.YAPAY_ZEKA.name, weight = 22),
        FilterRuleEntity(keyword = "algoritma", category = NewsCategory.YAPAY_ZEKA.name, weight = 15),
        FilterRuleEntity(keyword = "tübitak", category = NewsCategory.TEKNOLOJI.name, weight = 18),
        FilterRuleEntity(keyword = "çip", category = NewsCategory.TEKNOLOJI.name, weight = 16),
        FilterRuleEntity(keyword = "siber güvenlik", category = NewsCategory.TEKNOLOJI.name, weight = 18),
        FilterRuleEntity(keyword = "uydu", category = NewsCategory.TEKNOLOJI.name, weight = 15),
        FilterRuleEntity(keyword = "teknoloji", category = NewsCategory.TEKNOLOJI.name, weight = 14),
        FilterRuleEntity(keyword = "yazılım", category = NewsCategory.TEKNOLOJI.name, weight = 15),
        FilterRuleEntity(keyword = "eğitim", category = NewsCategory.EGITIM.name, weight = 18),
        FilterRuleEntity(keyword = "üniversite", category = NewsCategory.EGITIM.name, weight = 16),
        FilterRuleEntity(keyword = "meb", category = NewsCategory.EGITIM.name, weight = 20),
        FilterRuleEntity(keyword = "yök", category = NewsCategory.EGITIM.name, weight = 20),
        FilterRuleEntity(keyword = "teknofest", category = NewsCategory.EGITIM.name, weight = 16),
        FilterRuleEntity(keyword = "burs", category = NewsCategory.EGITIM.name, weight = 14)
    )

    private fun defaultSeedArticles(): List<NewsArticleEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            NewsArticleEntity(
                id = "seed_aa_ai_1",
                title = "Türkçe Büyük Dil Modelleri İçin Ulusal Veri Kümesi ve Açık Kaynak Ekosistemi Büyüyor",
                summaryRaw = "Türkiye'deki üniversiteler ve teknoloji geliştirme bölgeleri, Türkçe doğal dil işleme ve üretken yapay zeka modellerinin doğruluğunu artırmak amacıyla ortak açık kaynak veri platformunu devreye aldı.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] Anadolu Ajansı (AA) kaynaklı bu Yapay Zeka haberinde Türkçe büyük dil modellerinin yerel veri kümeleriyle eğitilerek akademi ve sanayi iş birliğinin güçlendirilmesi ele alınıyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: Türkçe dil yapısına özel açık kaynak veri seti oluşturuldu.|Örnek Çıkarım 2: Üniversiteler ve Ar-Ge merkezleri ortak çalışıyor.|Örnek Çıkarım 3: Gerçek Gemini özeti için Firebase AI Logic bağlantısı gerekir.",
                aiSentiment = "Yüksek Öncelik • Yenilikçi",
                isAiPlaceholder = true,
                agencyCode = "AA",
                agencyName = "Anadolu Ajansı",
                category = NewsCategory.YAPAY_ZEKA.name,
                sourceUrl = "https://www.aa.com.tr/tr/bilim-teknoloji",
                publishedAt = now - 900_000L,
                isBookmarked = true,
                isBreaking = true,
                relevanceScore = 97,
                matchedKeywords = "yapay zeka, büyük dil modeli, üniversite"
            ),
            NewsArticleEntity(
                id = "seed_trt_edu_1",
                title = "MEB ve YÖK İş Birliğiyle Liselerde ve Fakültelerde Yapay Zeka Okuryazarlığı Müfredatı Genişletiliyor",
                summaryRaw = "Yeni eğitim döneminde uygulamalı algoritma, veri bilimi ve etik yapay zeka derslerinin hem ortaöğretim bilişim atölyelerinde hem de mühendislik dışı lisans programlarında yaygınlaştırılması hedefleniyor.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] TRT Haber kaynaklı Eğitim haberinde MEB ve YÖK koordinasyonuyla öğrencilere uygulamalı yapay zeka okuryazarlığı kazandıracak yeni müfredat düzenlemesi aktarılıyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: MEB ve YÖK ortak müfredat güncellemesi planlıyor.|Örnek Çıkarım 2: Algoritma ve veri etiği dersleri yaygınlaşıyor.|Örnek Çıkarım 3: Gerçek Gemini analizi için Firebase bağlantısı gerekir.",
                aiSentiment = "Yüksek Öncelik • Kritik",
                isAiPlaceholder = true,
                agencyCode = "TRT",
                agencyName = "TRT Haber",
                category = NewsCategory.EGITIM.name,
                sourceUrl = "https://www.trthaber.com/haber/egitim/",
                publishedAt = now - 2_700_000L,
                isBookmarked = false,
                isBreaking = true,
                relevanceScore = 94,
                matchedKeywords = "meb, yök, eğitim, algoritma"
            ),
            NewsArticleEntity(
                id = "seed_aa_tech_1",
                title = "TÜBİTAK Destekli Yerli Çip Tasarım ve Siber Güvenlik Test Merkezinde Yeni Faz Başladı",
                summaryRaw = "Kritik altyapılar için geliştirilen donanım tabanlı şifreleme modülleri ve düşük güç tüketimli mikrodenetleyici tasarımları laboratuvar doğrulama aşamasına geçti.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] Anadolu Ajansı (AA) Teknoloji servisi, TÜBİTAK destekli yerli çip ve siber güvenlik test altyapısında doğrulama sürecinin başladığını bildiriyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: Yerli mikrodenetleyici tasarımları test aşamasında.|Örnek Çıkarım 2: Donanım tabanlı siber güvenlik ön planda.|Örnek Çıkarım 3: Canlı Gemini analizi için Firebase AI Logic gerekir.",
                aiSentiment = "Yüksek Öncelik • Yenilikçi",
                isAiPlaceholder = true,
                agencyCode = "AA",
                agencyName = "Anadolu Ajansı",
                category = NewsCategory.TEKNOLOJI.name,
                sourceUrl = "https://www.aa.com.tr/tr/bilim-teknoloji",
                publishedAt = now - 5_400_000L,
                isBookmarked = false,
                isBreaking = false,
                relevanceScore = 91,
                matchedKeywords = "tübitak, çip, siber güvenlik"
            ),
            NewsArticleEntity(
                id = "seed_ntv_ai_1",
                title = "Otonom Sistemler ve Endüstriyel Robotikte Görüntü İşleme Tabanlı Yerli Yazılımlar Öne Çıkıyor",
                summaryRaw = "Üretim hatlarında kalite kontrolü milisaniyeler içinde yapan makine öğrenmesi destekli kamera sistemleri ihracat pazarlarında yoğun ilgi görüyor.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] NTV Teknoloji haberinde, sanayi tesislerinde hata tespiti yapan makine öğrenmesi tabanlı yerli görüntü işleme yazılımlarının ihracat başarısı özetleniyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: Makine öğrenmesi ile gerçek zamanlı kalite kontrol.|Örnek Çıkarım 2: Yerli otonom yazılımlar ihracatta büyüyor.|Örnek Çıkarım 3: Gerçek Gemini özeti için Firebase AI Logic gerekir.",
                aiSentiment = "Bilgilendirici • Nötr",
                isAiPlaceholder = true,
                agencyCode = "NTV",
                agencyName = "NTV Teknoloji",
                category = NewsCategory.YAPAY_ZEKA.name,
                sourceUrl = "https://www.ntv.com.tr/teknoloji",
                publishedAt = now - 9_000_000L,
                isBookmarked = false,
                isBreaking = false,
                relevanceScore = 88,
                matchedKeywords = "otonom, makine öğrenmesi, yazılım"
            ),
            NewsArticleEntity(
                id = "seed_iha_edu_1",
                title = "TEKNOFEST ve Üniversite Teknoloji Takımları İçin Yeni Araştırma Burs Programı Açıklandı",
                summaryRaw = "Uzay, uydu haberleşmesi ve yapay zeka kategorilerinde proje geliştiren lisans ve yüksek lisans öğrencilerine laboratuvar ve burs desteği sağlanacak.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] İHA Eğitim haberinde, TEKNOFEST ve üniversite takımlarının uzay ve yapay zeka projelerine yönelik yeni burs destekleri duyuruluyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: Öğrenci teknoloji takımlarına yeni burs desteği.|Örnek Çıkarım 2: Uzay, uydu ve yapay zeka projeleri öncelikli.|Örnek Çıkarım 3: Gerçek Gemini özeti için Firebase AI Logic gerekir.",
                aiSentiment = "Yüksek Öncelik • Yenilikçi",
                isAiPlaceholder = true,
                agencyCode = "İHA",
                agencyName = "İhlas Haber Ajansı",
                category = NewsCategory.EGITIM.name,
                sourceUrl = "https://www.iha.com.tr/teknoloji",
                publishedAt = now - 12_600_000L,
                isBookmarked = false,
                isBreaking = false,
                relevanceScore = 86,
                matchedKeywords = "teknofest, üniversite, burs, uydu"
            ),
            NewsArticleEntity(
                id = "seed_dha_tech_1",
                title = "Anadolu Teknokentlerinde Siber Güvenlik ve Bulut Altyapı Yatırımları Yüzde 34 Arttı",
                summaryRaw = "Ankara, İstanbul, İzmir ve Konya'daki teknokentlerde faaliyet gösteren yazılım girişimleri veri merkezi ve siber savunma çözümlerine odaklanıyor.",
                aiSummary = "[Örnek AI Özeti — Firebase Gerekli] DHA haberinde, Türkiye genelindeki teknokentlerde siber güvenlik ve yerli bulut yazılım yatırımlarının hızla yükseldiği paylaşılıyor.",
                aiKeyTakeaways = "Örnek Çıkarım 1: Teknokentlerde siber güvenlik yatırımları %34 büyüdü.|Örnek Çıkarım 2: Anadolu şehirlerinde yazılım ihracatı artıyor.|Örnek Çıkarım 3: Gerçek Gemini özeti için Firebase AI Logic gerekir.",
                aiSentiment = "Bilgilendirici • Nötr",
                isAiPlaceholder = true,
                agencyCode = "DHA",
                agencyName = "Demirören Haber Ajansı",
                category = NewsCategory.TEKNOLOJI.name,
                sourceUrl = "https://www.dha.com.tr/teknoloji",
                publishedAt = now - 16_200_000L,
                isBookmarked = false,
                isBreaking = false,
                relevanceScore = 84,
                matchedKeywords = "siber güvenlik, yazılım, teknoloji"
            )
        )
    }

    private fun defaultSeedBulletins(): List<BulletinEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            BulletinEntity(
                id = "bul_morning_1",
                title = "Sabah Bülteni: Yapay Zeka ve Ulusal Teknoloji Gündemi",
                editionType = "Sabah Bülteni",
                focusCategory = NewsCategory.YAPAY_ZEKA.name,
                editorialIntro = "[Örnek Bülten Girişi — Firebase Gerekli] AA, TRT Haber ve NTV akışlarından filtrelenen en kritik yapay zeka ve Türkçe dil modeli gelişmeleri tek özette toplandı.",
                aiDigestBody = "[Örnek Yapay Zeka Bülten Derlemesi]\n\n1. [AA • Yapay Zeka] Türkçe Büyük Dil Modelleri İçin Ulusal Veri Kümesi Büyüyor\n2. [NTV • Yapay Zeka] Endüstriyel Robotikte Yerli Görüntü İşleme Yazılımları\n3. [AA • Teknoloji] TÜBİTAK Destekli Yerli Çip ve Siber Güvenlik Test Merkezi\n\nNot: Canlı Gemini bülten üretimi için Firebase AI Logic bağlantısı gereklidir.",
                articleIdsCsv = "seed_aa_ai_1,seed_ntv_ai_1,seed_aa_tech_1",
                articleCount = 3,
                isPublished = true,
                isPlaceholderAi = true,
                createdBy = "Erhan Bilgili (Yönetici)",
                publishedAt = now - 3_600_000L
            ),
            BulletinEntity(
                id = "bul_edu_1",
                title = "Haftalık Eğitim & İnovasyon Derlemesi",
                editionType = "Haftalık Yapay Zeka Raporu",
                focusCategory = NewsCategory.EGITIM.name,
                editorialIntro = "[Örnek Bülten Girişi — Firebase Gerekli] MEB, YÖK ve TEKNOFEST ekseninde eğitim teknolojileri ve öğrenci destek programlarının haftalık özeti.",
                aiDigestBody = "[Örnek Yapay Zeka Bülten Derlemesi]\n\n1. [TRT • Eğitim] MEB ve YÖK İş Birliğiyle Yapay Zeka Okuryazarlığı Müfredatı\n2. [İHA • Eğitim] TEKNOFEST ve Üniversite Takımları İçin Yeni Araştırma Bursları\n\nNot: Canlı Gemini bülten üretimi için Firebase AI Logic bağlantısı gereklidir.",
                articleIdsCsv = "seed_trt_edu_1,seed_iha_edu_1",
                articleCount = 2,
                isPublished = true,
                isPlaceholderAi = true,
                createdBy = "Editör Masası",
                publishedAt = now - 28_800_000L
            )
        )
    }

    private fun defaultSeedNotifications(): List<NotificationLogEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            NotificationLogEntity(
                title = "Son Dakika • Yapay Zeka",
                message = "AA: Türkçe Büyük Dil Modelleri İçin Ulusal Veri Kümesi devreye alındı.",
                category = NewsCategory.YAPAY_ZEKA.name,
                agencyCode = "AA",
                articleId = "seed_aa_ai_1",
                isRead = false,
                createdAt = now - 900_000L
            ),
            NotificationLogEntity(
                title = "Eğitim Gündemi • TRT",
                message = "MEB ve YÖK tarafından liselerde yapay zeka okuryazarlığı müfredatı genişletiliyor.",
                category = NewsCategory.EGITIM.name,
                agencyCode = "TRT",
                articleId = "seed_trt_edu_1",
                isRead = false,
                createdAt = now - 2_700_000L
            ),
            NotificationLogEntity(
                title = "Sabah Bülteni Yayında",
                message = "3 öncelikli gelişme ile Sabah Bülteni okumanız için hazır.",
                category = NewsCategory.TEKNOLOJI.name,
                agencyCode = "BÜLTEN",
                isRead = true,
                createdAt = now - 3_600_000L
            )
        )
    }
}
