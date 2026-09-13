package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.WebsiteDao
import com.example.data.WebsiteEntity
import com.example.data.WebsiteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimeWorldDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: WebsiteDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.websiteDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `initial website Watch Anime World is present by default`() = runTest {
        val repository = WebsiteRepository(dao, backgroundScope)
        repository.seedInitialWebsiteIfEmpty()

        val list = repository.getWebsitesList()
        assertEquals(1, list.size)
        assertEquals("Watch Anime World", list[0].name)
        assertEquals("https://watchanimeworld.one/", list[0].url)
    }

    @Test
    fun `add website validates and appends to collection`() = runTest {
        val repository = WebsiteRepository(dao, backgroundScope)
        repository.seedInitialWebsiteIfEmpty()

        val addResult = repository.addWebsite("Crunchyroll", "https://crunchyroll.com")
        assertTrue(addResult.isSuccess)

        val list = repository.getWebsitesList()
        assertEquals(2, list.size)
        assertTrue(list.any { it.name == "Crunchyroll" && it.url == "https://crunchyroll.com" })
    }

    @Test
    fun `add website auto formats url without protocol and trims whitespace`() = runTest {
        val repository = WebsiteRepository(dao, backgroundScope)
        repository.seedInitialWebsiteIfEmpty()

        val addResult = repository.addWebsite("  AnimeFLV  ", "  animeflv.net  ")
        assertTrue(addResult.isSuccess)

        val list = repository.getWebsitesList()
        assertTrue(list.any { it.name == "AnimeFLV" && it.url == "https://animeflv.net" })
    }

    @Test
    fun `reject empty and invalid urls`() = runTest {
        val repository = WebsiteRepository(dao, backgroundScope)
        repository.seedInitialWebsiteIfEmpty()

        val emptyUrlResult = repository.addWebsite("Test", "")
        assertTrue(emptyUrlResult.isFailure)

        val emptyNameResult = repository.addWebsite("", "https://example.com")
        assertTrue(emptyNameResult.isFailure)

        val invalidUrlResult = repository.addWebsite("Test", "invalid-no-dot")
        assertTrue(invalidUrlResult.isFailure)
    }

    @Test
    fun `remove website permanently deletes entry`() = runTest {
        val repository = WebsiteRepository(dao, backgroundScope)
        repository.seedInitialWebsiteIfEmpty()

        val added = repository.addWebsite("To Remove", "https://toremove.org").getOrThrow()
        var list = repository.getWebsitesList()
        assertTrue(list.any { it.id == added.id })

        repository.removeWebsite(added.id)
        list = repository.getWebsitesList()
        assertFalse(list.any { it.id == added.id })
    }
}
