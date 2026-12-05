package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BulletinEntity
import com.example.data.local.FilterRuleEntity
import com.example.data.local.NewsAgencyEntity
import com.example.data.local.NewsArticleEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.UserEntity
import com.example.data.model.NewsCategory
import com.example.data.model.UserRole
import com.example.data.network.AgencyScanReport
import com.example.data.repository.NewsPlatformRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class HaberViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NewsPlatformRepository(application.applicationContext)

    private val _isSeedReady = MutableStateFlow(false)
    val isSeedReady: StateFlow<Boolean> = _isSeedReady.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = repository.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isLoggedIn: StateFlow<Boolean?> = repository.loggedInUserIdFlow
        .map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val darkThemeOverride: StateFlow<Boolean?> = repository.darkThemePreferenceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val articles: StateFlow<List<NewsArticleEntity>> = repository.articlesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val agencies: StateFlow<List<NewsAgencyEntity>> = repository.agenciesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filterRules: StateFlow<List<FilterRuleEntity>> = repository.filterRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bulletins: StateFlow<List<BulletinEntity>> = repository.bulletinsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notifications: StateFlow<List<NotificationLogEntity>> = repository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Filters
    private val _selectedCategory = MutableStateFlow<NewsCategory?>(null)
    val selectedCategory: StateFlow<NewsCategory?> = _selectedCategory.asStateFlow()

    private val _selectedAgencyCode = MutableStateFlow<String?>(null)
    val selectedAgencyCode: StateFlow<String?> = _selectedAgencyCode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showBookmarksOnly = MutableStateFlow(false)
    val showBookmarksOnly: StateFlow<Boolean> = _showBookmarksOnly.asStateFlow()

    val filteredArticles: StateFlow<List<NewsArticleEntity>> = combine(
        articles,
        _selectedCategory,
        _selectedAgencyCode,
        _searchQuery,
        _showBookmarksOnly
    ) { list, category, agencyCode, query, bookmarksOnly ->
        val q = query.trim().lowercase()
        list.filter { item ->
            val catOk = category == null || item.category == category.name
            val agencyOk = agencyCode == null || item.agencyCode.equals(agencyCode, ignoreCase = true)
            val bookmarkOk = !bookmarksOnly || item.isBookmarked
            val searchOk = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.aiSummary.lowercase().contains(q) ||
                item.agencyName.lowercase().contains(q) ||
                item.matchedKeywords.lowercase().contains(q)
            catOk && agencyOk && bookmarkOk && searchOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // UI transient states
    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanReports = MutableStateFlow<List<AgencyScanReport>>(emptyList())
    val scanReports: StateFlow<List<AgencyScanReport>> = _scanReports.asStateFlow()

    private val _selectedArticle = MutableStateFlow<NewsArticleEntity?>(null)
    val selectedArticle: StateFlow<NewsArticleEntity?> = _selectedArticle.asStateFlow()

    private val _isSummarizingArticle = MutableStateFlow(false)
    val isSummarizingArticle: StateFlow<Boolean> = _isSummarizingArticle.asStateFlow()

    private val _selectedBulletin = MutableStateFlow<BulletinEntity?>(null)
    val selectedBulletin: StateFlow<BulletinEntity?> = _selectedBulletin.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
            _isSeedReady.value = true
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearAuthError() {
        if (_authUiState.value is AuthUiState.Error) {
            _authUiState.value = AuthUiState.Idle
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading
            val res = repository.signIn(email, password)
            _authUiState.value = res.fold(
                onSuccess = { AuthUiState.Idle },
                onFailure = { AuthUiState.Error(it.message ?: "Giriş başarısız.") }
            )
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        categories: Set<NewsCategory>
    ) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState.Loading
            val res = repository.registerUser(fullName, email, password, categories)
            _authUiState.value = res.fold(
                onSuccess = { AuthUiState.Idle },
                onFailure = { AuthUiState.Error(it.message ?: "Kayıt başarısız.") }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _selectedArticle.value = null
            _selectedBulletin.value = null
        }
    }

    fun selectCategory(category: NewsCategory?) {
        _selectedCategory.value = category
    }

    fun selectAgencyCode(code: String?) {
        _selectedAgencyCode.value = code
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleBookmarksOnly() {
        _showBookmarksOnly.value = !_showBookmarksOnly.value
    }

    fun scanAgenciesNow() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val reports = repository.scanAllEnabledAgencies(notifyOnMatch = true)
                _scanReports.value = reports
                val totalMatched = reports.sumOf { it.matchedCount }
                val totalFetched = reports.sumOf { it.fetchedCount }
                _snackbarMessage.value = if (totalFetched > 0) {
                    "${reports.size} ajans tarandı: $totalMatched ilgili haber filtrelendi."
                } else {
                    "Canlı RSS bağlantısı kurulamadı; yerel önbellek aktif."
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Tarama sırasında hata oluştu: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun openArticle(article: NewsArticleEntity) {
        _selectedArticle.value = article
    }

    fun closeArticle() {
        _selectedArticle.value = null
    }

    fun regenerateSummary(article: NewsArticleEntity) {
        viewModelScope.launch {
            _isSummarizingArticle.value = true
            try {
                val updated = repository.regenerateArticleAiSummary(article)
                _selectedArticle.value = updated
                _snackbarMessage.value = "Örnek yapay zeka özeti yenilendi."
            } finally {
                _isSummarizingArticle.value = false
            }
        }
    }

    fun toggleBookmark(article: NewsArticleEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(article)
            if (_selectedArticle.value?.id == article.id) {
                _selectedArticle.value = article.copy(isBookmarked = !article.isBookmarked)
            }
        }
    }

    fun openBulletin(bulletin: BulletinEntity) {
        _selectedBulletin.value = bulletin
    }

    fun closeBulletin() {
        _selectedBulletin.value = null
    }

    fun updatePreferences(
        user: UserEntity,
        categories: Set<NewsCategory>,
        dailyBulletinEnabled: Boolean,
        breakingAlertsEnabled: Boolean,
        bulletinSchedule: String
    ) {
        viewModelScope.launch {
            repository.updateUserPreferences(
                user,
                categories,
                dailyBulletinEnabled,
                breakingAlertsEnabled,
                bulletinSchedule
            )
            _snackbarMessage.value = "Üyelik ve bildirim tercihleriniz kaydedildi."
        }
    }

    fun setDarkThemeOverride(darkMode: Boolean?) {
        viewModelScope.launch {
            repository.setDarkThemeOverride(darkMode)
        }
    }

    // --- Admin Controls ---

    fun toggleAgencyEnabled(agency: NewsAgencyEntity) {
        viewModelScope.launch {
            repository.toggleAgencyEnabled(agency)
        }
    }

    fun addAgency(
        code: String,
        name: String,
        rssUrl: String,
        category: NewsCategory,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.addAgency(code, name, rssUrl, category, description)
            _snackbarMessage.value = res.fold(
                onSuccess = { "$name ajansı sisteme eklendi." },
                onFailure = { it.message ?: "Ajans eklenemedi." }
            )
        }
    }

    fun deleteAgency(agencyId: String) {
        viewModelScope.launch {
            repository.deleteAgency(agencyId)
            _snackbarMessage.value = "Haber ajansı kaldırıldı."
        }
    }

    fun addFilterRule(keyword: String, category: NewsCategory, weight: Int) {
        viewModelScope.launch {
            repository.addFilterRule(keyword, category, weight)
            _snackbarMessage.value = "'$keyword' anahtar kelimesi eklendi."
        }
    }

    fun toggleFilterRule(rule: FilterRuleEntity) {
        viewModelScope.launch {
            repository.toggleFilterRule(rule)
        }
    }

    fun deleteFilterRule(ruleId: Int) {
        viewModelScope.launch {
            repository.deleteFilterRule(ruleId)
        }
    }

    fun publishBulletin(
        editionType: String,
        focusCategory: NewsCategory?,
        customTitle: String?,
        customIntro: String?
    ) {
        viewModelScope.launch {
            val author = currentUser.value?.fullName ?: "Yönetici"
            val created = repository.publishBulletin(
                editionType = editionType,
                focusCategory = focusCategory,
                articles = articles.value,
                customTitle = customTitle,
                customIntro = customIntro,
                authorName = author
            )
            _snackbarMessage.value = "Bülten yayınlandı ve bildirim gönderildi: ${created.title}"
        }
    }

    fun deleteBulletin(bulletinId: String) {
        viewModelScope.launch {
            repository.deleteBulletin(bulletinId)
            _snackbarMessage.value = "Bülten silindi."
        }
    }

    fun sendInstantBroadcast(title: String, message: String, category: NewsCategory) {
        viewModelScope.launch {
            val deliveredToTray = repository.sendAdminBroadcastNotification(title, message, category)
            _snackbarMessage.value = if (deliveredToTray) {
                "Anlık bildirim tüm cihazlara ve bildirim kutusuna gönderildi."
            } else {
                "Bildirim kaydı oluşturuldu (Sistem bildirimi için bildirim izni verin)."
            }
        }
    }

    fun markNotificationRead(id: Int) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun updateUserRole(userId: String, role: UserRole) {
        viewModelScope.launch {
            repository.updateUserRole(userId, role)
            _snackbarMessage.value = "Üye rolü ${role.displayName} olarak güncellendi."
        }
    }

    fun toggleUserActive(user: UserEntity) {
        viewModelScope.launch {
            repository.toggleUserActive(user)
        }
    }
}
