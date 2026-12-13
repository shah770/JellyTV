package com.shah.jellytv.core.data

import com.shah.jellytv.core.model.HomeContent
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.core.model.Season

interface ContentRepository {
    suspend fun home(): HomeContent

    /** Библиотеки (User Views) текущего пользователя — из них строятся вкладки. */
    suspend fun libraries(): List<Library>

    /** Страница элементов конкретной библиотеки. */
    suspend fun libraryItems(
        library: Library,
        startIndex: Int = 0,
        limit: Int = 60,
    ): List<MediaItem>

    suspend fun item(id: String): MediaItem?

    /** Сезоны сериала без списка серий. */
    suspend fun seasons(seriesId: String): List<Season>

    /** Серии конкретного сезона. */
    suspend fun episodes(seriesId: String, seasonId: String): List<MediaItem>

    suspend fun search(query: String): List<MediaItem>

    /** Прямая ссылка на поток для плеера. */
    suspend fun streamUrl(id: String): String?
}
