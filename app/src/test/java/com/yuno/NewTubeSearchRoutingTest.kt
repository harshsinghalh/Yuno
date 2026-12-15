package com.yuno

import com.liskovsoft.mediaserviceinterfaces.data.SearchOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NewTubeSearchRoutingTest {
    @Test fun exactTypeTokensMatch() {
        val types = mapOf(
            YouTubeSearchParams.ContentType.VIDEO to SearchOptions.TYPE_VIDEO,
            YouTubeSearchParams.ContentType.CHANNEL to SearchOptions.TYPE_CHANNEL,
            YouTubeSearchParams.ContentType.PLAYLIST to SearchOptions.TYPE_PLAYLIST,
            YouTubeSearchParams.ContentType.MOVIE to SearchOptions.TYPE_MOVIE
        )
        types.forEach { (type, expected) ->
            assertEquals(expected, NewTubeSearchRouting.options(YouTubeSearchParams.build(contentType = type)))
        }
    }
    @Test fun exactFeaturesMatch() {
        val k = YouTubeSearchParams.Feature.FOUR_K
        val hdr = YouTubeSearchParams.Feature.HDR
        assertEquals(SearchOptions.FEATURE_4K, NewTubeSearchRouting.options(YouTubeSearchParams.build(features = setOf(k))))
        assertEquals(SearchOptions.FEATURE_HDR, NewTubeSearchRouting.options(YouTubeSearchParams.build(features = setOf(hdr))))
        assertEquals(SearchOptions.FEATURE_4K or SearchOptions.FEATURE_HDR,
            NewTubeSearchRouting.options(YouTubeSearchParams.build(features = setOf(k, hdr))))
    }
    @Test fun unsupportedFiltersNeverBecomeUnfiltered() {
        assertEquals(-1, NewTubeSearchRouting.options(null))
        assertNull(NewTubeSearchRouting.options(YouTubeSearchParams.build(contentType = YouTubeSearchParams.ContentType.SHORTS)))
        assertNull(NewTubeSearchRouting.options(YouTubeSearchParams.build(duration = YouTubeSearchParams.Duration.UNDER_3_MINUTES)))
        assertNull(NewTubeSearchRouting.options(YouTubeSearchParams.build(contentType = YouTubeSearchParams.ContentType.VIDEO,
            uploadDate = YouTubeSearchParams.UploadDate.THIS_WEEK)))
        assertNull(NewTubeSearchRouting.options("invalid"))
    }
    @Test fun cursorScopesAreDistinct() {
        val home = NewTubeSearchRouting.Scope("home", "popular videos", -1)
        val search = NewTubeSearchRouting.Scope("search", "popular videos", -1)
        assertNotEquals(home, search)
        assertNotEquals(search, search.copy(query = "NASA"))
        assertNotEquals(search, search.copy(options = SearchOptions.TYPE_VIDEO))
    }
}
