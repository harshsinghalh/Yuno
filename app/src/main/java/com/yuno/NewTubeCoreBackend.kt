package com.yuno

import android.content.Context
import com.liskovsoft.mediaserviceinterfaces.ContentService
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.sharedutils.okhttp.OkHttpManager
import com.liskovsoft.sharedutils.prefs.GlobalPreferences
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/**
 * Migration slice 1: the exact MediaServiceCore from NewTube 1.17.2.
 * This is a guest-only content adapter. No old account token is read or
 * copied, no account writes, and no claim that Yuno's existing player
 * and signed-in backend have been replaced.
 */
internal object NewTubeCoreBackend {
    private lateinit var application: Context
    private val service: ContentService by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        // This initialization occurs on Dispatchers.IO, on the first request.
        OkHttpManager.setPreferHttp2(true)
        GlobalPreferences.instance(application)
        YouTubeServiceManager.instance().contentService
    }

    fun init(context: Context) {
        application = context.applicationContext
    }

    private const val PREFIX = "newtube-core:"
    private data class Cursor(val scope: NewTubeSearchRouting.Scope, val groups: List<MediaGroup>)
    private val cursors = object : LinkedHashMap<String, Cursor>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Cursor>?): Boolean = size > 48
    }

    fun owns(token: String?) = token?.startsWith(PREFIX) == true

    private fun continuation(scope: NewTubeSearchRouting.Scope, groups: List<MediaGroup>): String? {
        val remaining = groups.filter { !it.nextPageKey.isNullOrBlank() }.distinctBy { it.nextPageKey }
        if (remaining.isEmpty()) return null
        val key = PREFIX + UUID.randomUUID().toString()
        synchronized(cursors) { cursors[key] = Cursor(scope, remaining) }
        return key
    }

    private fun groups(scope: NewTubeSearchRouting.Scope, token: String?): List<MediaGroup> {
        if (token == null) {
            val result = if (scope.options == -1) service.getSearch(scope.query)
                         else service.getSearch(scope.query, scope.options)
            return result ?: throw IOException("NewTube returned no search response. Try again.")
        }
        val previous = synchronized(cursors) { cursors[token] }
            ?: throw IOException("Search page expired. Refresh and try again.")
        if (previous.scope != scope) throw IOException("Search context changed. Refresh to continue.")
        return previous.groups.mapNotNull { group -> service.continueGroup(group) }
    }

    private fun MediaItem.video(): VideoItem? {
        val video = videoId?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) } ?: return null
        val channel = channelId?.takeIf { it.startsWith("UC") }
        return VideoItem(
            id = video,
            title = title.orEmpty(),
            channel = author.orEmpty(),
            channelUrl = channel?.let { "https://www.youtube.com/channel/$it" },
            thumbnail = cardImageUrl,
            avatar = null,
            durationSec = (durationMs / 1000L).coerceAtLeast(0),
            views = -1L,
            uploaded = null,
            live = isLive,
        )
    }

    private fun MediaItem.hit(): SearchHit? = when (type) {
        MediaItem.TYPE_CHANNEL -> channelId?.takeIf { it.startsWith("UC") }?.let {
            SearchHit.Channel(ChannelRef(it, title.orEmpty(), cardImageUrl), secondTitle?.toString())
        }
        MediaItem.TYPE_PLAYLIST -> playlistId?.takeIf { it.isNotBlank() }?.let {
            SearchHit.Playlist(PlaylistRef(it, title.orEmpty(), cardImageUrl, secondTitle?.toString()))
        }
        else -> video()?.let { SearchHit.Video(it, short = isShorts) }
    }

    suspend fun search(query: String, token: String?, options: Int): SearchPage = withContext(Dispatchers.IO) {
        val scope = NewTubeSearchRouting.Scope("search", query.trim(), options)
        val rows = groups(scope, token)
        val hits = rows.flatMap { it.mediaItems.orEmpty() }.mapNotNull { it.hit() }.distinctBy { it.identityKey() }
        SearchPage(hits, continuation(scope, rows))
    }

    suspend fun suggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) emptyList() else service.getSearchTags(query.trim()).orEmpty().distinct()
    }

    // Same signed-out popular-video query as the original Yuno Home, now
    // resolved by the NewTube engine. No synthetic video or account data.
    suspend fun guestHome(token: String?): FeedPage = withContext(Dispatchers.IO) {
        val scope = NewTubeSearchRouting.Scope("home", "popular videos", -1)
        val rows = groups(scope, token)
        val videos = rows.flatMap { it.mediaItems.orEmpty() }.mapNotNull { it.video() }.distinctBy { it.id }
        FeedPage(videos, continuation(scope, rows))
    }
}
