package com.yuno

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Live, signed-out integration checks, separate from parser unit tests.
 * The emulator must be a fresh install with no personal account.
 * Test actual app entry points rather than a fake backend or fixture.
 * The runner is bounded by the CI shell timeout.
 */
@RunWith(AndroidJUnit4::class)
class NewTubeGuestIntegrationTest {
    @Test
    fun guestContentRoutesAndPagination() = runBlocking {
        assertFalse("Live integration tests must never use a personal account", Account.signedIn)
        val home = InnerTube.guestHome()
        assertTrue("Guest feed must contain real video records",
            home.videos.any { it.id.matches(Regex("[A-Za-z0-9_-]{11}")) && it.title.isNotBlank() })
        if (home.next != null) assertTrue("Guest feed cursor belongs to NewTube", NewTubeCoreBackend.owns(home.next))

        val first = InnerTube.search("NASA moon", null, null)
        assertTrue("Search must contain results", first.hits.isNotEmpty())
        assertTrue("Search must include videos",
            first.hits.filterIsInstance<SearchHit.Video>().any { it.item.title.isNotBlank() })
        val cursor = first.next
        assertTrue("Broad search should supply a NewTube continuation", NewTubeCoreBackend.owns(cursor))
        val second = InnerTube.search("NASA moon", null, cursor)
        val firstKeys = first.hits.map { it.identityKey() }.toSet()
        assertTrue("Continuation must supply at least one new result",
            second.hits.any { it.identityKey() !in firstKeys })

        val wrongScope = runCatching { InnerTube.search("different query", null, cursor) }
        assertTrue("A cursor may not be reused for a different query", wrongScope.exceptionOrNull() is java.io.IOException)
        val wrongFeed = runCatching { InnerTube.guestHome(cursor) }
        assertTrue("A search cursor may not be reused for Home", wrongFeed.exceptionOrNull() is java.io.IOException)

        val videoParams = YouTubeSearchParams.build(contentType = YouTubeSearchParams.ContentType.VIDEO)
        val filtered = InnerTube.search("NASA moon", videoParams)
        assertTrue("NewTube video filter must return videos", filtered.hits.filterIsInstance<SearchHit.Video>().isNotEmpty())
        assertTrue("Broad filtered search must use a NewTube cursor", NewTubeCoreBackend.owns(filtered.next))

        val suggestions = YouTube.searchSuggestions("NASA")
        assertTrue("Suggestions must come back with nonblank values", suggestions.any { it.isNotBlank() })
    }
}
