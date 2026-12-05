package com.example.data.model

enum class NewsCategory(val displayName: String, val badgeCode: String) {
    YAPAY_ZEKA("Yapay Zeka", "YZ"),
    TEKNOLOJI("Teknoloji", "TEK"),
    EGITIM("Eğitim", "EĞT");

    companion object {
        fun fromRaw(raw: String?): NewsCategory {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEKNOLOJI
        }
    }
}

enum class UserRole(val displayName: String) {
    MEMBER("Standart Üye"),
    EDITOR("Editör"),
    ADMIN("Yönetici");

    fun canAccessAdminPanel(): Boolean = this == ADMIN || this == EDITOR

    companion object {
        fun fromRaw(raw: String?): UserRole {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEMBER
        }
    }
}
