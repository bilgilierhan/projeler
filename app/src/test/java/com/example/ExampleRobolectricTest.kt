package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.NewsArticleEntity
import com.example.data.model.NewsCategory
import com.example.data.repository.PasswordHasher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("HaberAI", appName)
    }

    @Test
    fun `password hasher verifies salted password`() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash("TestSifre123", salt)
        assertTrue(PasswordHasher.verify("TestSifre123", salt, hash))
        assertFalse(PasswordHasher.verify("YanlisSifre", salt, hash))
    }

    @Test
    fun `placeholder ai repository marks responses as sample`() = runTest {
        val ai = PlaceholderAiRepository()
        val sample = NewsArticleEntity(
            id = "test_1",
            title = "Türkçe Yapay Zeka Modeli Duyuruldu",
            summaryRaw = "Yeni açık kaynaklı model eğitim ve teknoloji alanında kullanılacak.",
            aiSummary = "",
            aiKeyTakeaways = "",
            aiSentiment = "",
            agencyCode = "AA",
            agencyName = "Anadolu Ajansı",
            category = NewsCategory.YAPAY_ZEKA.name,
            sourceUrl = "https://www.aa.com.tr",
            publishedAt = System.currentTimeMillis()
        )
        val result = ai.summarizeArticle(sample)
        assertTrue(result.isPlaceholder)
        assertTrue(result.summary.contains("Firebase Gerekli"))
    }
}
