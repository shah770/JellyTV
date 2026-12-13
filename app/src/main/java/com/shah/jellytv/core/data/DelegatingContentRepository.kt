package com.shah.jellytv.core.data

import com.shah.jellytv.core.model.HomeContent
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.core.model.Season
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.session.SessionState

/**
 * Переключает источник данных: демо-режим -> FakeContentRepository,
 * реальная сессия -> JellyfinContentRepository.
 */
class DelegatingContentRepository(
    private val sessionManager: SessionManager,
    private val fake: FakeContentRepository,
    private val jellyfin: JellyfinContentRepository,
) : ContentRepository {

    private suspend fun impl(): ContentRepository {
        val session = sessionManager.current()
        return if (session is SessionState.LoggedIn && !session.isDemo) jellyfin else fake
    }

    override suspend fun home(): HomeContent = impl().home()
    override suspend fun libraries(): List<Library> = impl().libraries()
    override suspend fun libraryItems(library: Library, startIndex: Int, limit: Int): List<MediaItem> =
        impl().libraryItems(library, startIndex, limit)
    override suspend fun item(id: String): MediaItem? = impl().item(id)
    override suspend fun seasons(seriesId: String): List<Season> = impl().seasons(seriesId)
    override suspend fun episodes(seriesId: String, seasonId: String): List<MediaItem> =
        impl().episodes(seriesId, seasonId)
    override suspend fun search(query: String): List<MediaItem> = impl().search(query)
    override suspend fun streamUrl(id: String): String? = impl().streamUrl(id)
}
