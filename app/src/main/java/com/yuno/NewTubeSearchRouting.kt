package com.yuno

import com.liskovsoft.mediaserviceinterfaces.data.SearchOptions

/**
 * Match only tokens whose meaning AND encoded bytes are identical to the
 * pinned NewTube SearchFilterHelper. Its duration options use old 4-minute
 * boundaries, and several combinations are missing. Never silently weaken
 * a filter by routing a request to a different or unfiltered query.
 */
internal object NewTubeSearchRouting {
    private val exactOptions = mapOf(
        "EgIQAQ%3D%3D" to SearchOptions.TYPE_VIDEO,
        "EgIQAg%3D%3D" to SearchOptions.TYPE_CHANNEL,
        "EgIQAw%3D%3D" to SearchOptions.TYPE_PLAYLIST,
        "EgIQBA%3D%3D" to SearchOptions.TYPE_MOVIE,
        "EgJwAQ%3D%3D" to SearchOptions.FEATURE_4K,
        "EgPIAQE%3D" to SearchOptions.FEATURE_HDR,
        "EgVwAcgBAQ%3D%3D" to (SearchOptions.FEATURE_4K or SearchOptions.FEATURE_HDR),
    )

    /** -1 = unfiltered NewTube; null = preserve Yuno's existing route. */
    fun options(params: String?): Int? =
        if (params.isNullOrBlank()) -1 else exactOptions[params]

    /** Continuation tokens belong to a particular feed or search request. */
    data class Scope(val kind: String, val query: String, val options: Int)
}
