package com.shah.jellytv.core.data

import com.shah.jellytv.core.model.CastMember
import com.shah.jellytv.core.model.HomeContent
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.model.LibraryKind
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.core.model.MediaType
import com.shah.jellytv.core.model.Season
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.session.SessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.liveTvApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.client.extensions.userViewApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.SortOrder
import java.util.UUID

/**
 * Реальный репозиторий поверх Jellyfin Kotlin SDK.
 * Все вызовы SDK выполняются на Dispatchers.IO, так как HTTP-клиент SDK
 * читает ответ синхронно на вызывающем потоке.
 */
class JellyfinContentRepository(
    private val sessionManager: SessionManager,
    private val jellyfinService: JellyfinService,
) : ContentRepository {

    private suspend fun session(): SessionState.LoggedIn =
        sessionManager.current() as SessionState.LoggedIn

    private fun api(session: SessionState.LoggedIn): ApiClient =
        jellyfinService.api(session.serverUrl, session.token)

    override suspend fun home(): HomeContent = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        val userId = UUID.fromString(s.userId)
        val featuredFields = listOf(ItemFields.OVERVIEW, ItemFields.GENRES)

        coroutineScope {
            val resumeDeferred = async {
                api.libraryApi
                    .getResumeItems(userId = userId, limit = 12)
                    .content.items.orEmpty()
                    .map { it.toMediaItem(api) }
            }
            val latestDeferred = async {
                api.libraryApi
                    .getLatestMedia(
                        userId = userId,
                        limit = 15,
                        fields = featuredFields,
                        includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
                    )
                    .content
                    .map { it.toMediaItem(api) }
            }
            val nextUpDeferred = async {
                api.showApi
                    .getNextUp(userId = userId, limit = 12)
                    .content.items.orEmpty()
                    .map { it.toMediaItem(api) }
            }
            val popularMoviesDeferred = async {
                api.libraryApi
                    .getItems(
                        userId = userId,
                        includeItemTypes = listOf(BaseItemKind.MOVIE),
                        recursive = true,
                        sortBy = listOf(ItemSortBy.COMMUNITY_RATING),
                        sortOrder = listOf(SortOrder.DESCENDING),
                        limit = 15,
                        enableTotalRecordCount = false,
                    )
                    .content.items.orEmpty()
                    .map { it.toMediaItem(api) }
            }
            val newSeriesDeferred = async {
                api.libraryApi
                    .getItems(
                        userId = userId,
                        includeItemTypes = listOf(BaseItemKind.SERIES),
                        recursive = true,
                        sortBy = listOf(ItemSortBy.DATE_CREATED),
                        sortOrder = listOf(SortOrder.DESCENDING),
                        limit = 15,
                        enableTotalRecordCount = false,
                    )
                    .content.items.orEmpty()
                    .map { it.toMediaItem(api) }
            }

            val resume = resumeDeferred.await()
            val latest = latestDeferred.await()
            val nextUp = nextUpDeferred.await()
            val popularMovies = popularMoviesDeferred.await()
            val newSeries = newSeriesDeferred.await()

            HomeContent(
                featured = latest.take(15),
                resume = resume,
                latest = latest,
                nextUp = nextUp,
                popularMovies = popularMovies,
                newSeries = newSeries,
            )
        }
    }

    /**
     * Библиотеки текущего пользователя (User Views).
     * Сервер отдаёт только те папки, к которым у юзера есть доступ —
     * поэтому вкладки приложения автоматически совпадают с правами.
     */
    override suspend fun libraries(): List<Library> = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        api.userViewApi
            .getUserViews(userId = UUID.fromString(s.userId))
            .content.items.orEmpty()
            .map { dto ->
                Library(
                    id = dto.id.toString(),
                    title = dto.name.orEmpty(),
                    kind = when (dto.collectionType) {
                        CollectionType.MOVIES -> LibraryKind.MOVIES
                        CollectionType.TVSHOWS -> LibraryKind.SERIES
                        CollectionType.LIVETV -> LibraryKind.LIVETV
                        else -> LibraryKind.OTHER
                    },
                )
            }
    }

    override suspend fun libraryItems(
        library: Library,
        startIndex: Int,
        limit: Int,
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        val userId = UUID.fromString(s.userId)

        val types: List<BaseItemKind>?
        val recursive: Boolean
        when (library.kind) {
            LibraryKind.MOVIES -> {
                types = listOf(BaseItemKind.MOVIE)
                recursive = true
            }

            LibraryKind.SERIES -> {
                types = listOf(BaseItemKind.SERIES)
                recursive = true
            }

            // Вид «Эфир» не отдаёт дочерние элементы через обычный /Items —
            // каналы доступны только через LiveTv API.
            LibraryKind.LIVETV -> {
                return@withContext liveTvChannels(api, userId, startIndex, limit)
            }

            LibraryKind.OTHER -> {
                types = null
                recursive = false
            }
        }

        api.libraryApi.getItems(
            userId = userId,
            parentId = UUID.fromString(library.id),
            recursive = recursive,
            includeItemTypes = types,
            sortBy = listOf(ItemSortBy.SORT_NAME),
            startIndex = startIndex,
            limit = limit,
            enableTotalRecordCount = false,
        ).content.items.orEmpty().map { it.toMediaItem(api) }
    }

    override suspend fun item(id: String): MediaItem? = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        api.libraryApi
            .getItem(itemId = UUID.fromString(id), userId = UUID.fromString(s.userId))
            .content
            .toMediaItem(api)
    }

    override suspend fun seasons(seriesId: String): List<Season> = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        api.showApi.getSeasons(
            seriesId = UUID.fromString(seriesId),
            userId = UUID.fromString(s.userId),
        ).content.items.orEmpty()
            .sortedBy { it.indexNumber ?: Int.MAX_VALUE }
            .mapIndexed { position, seasonDto ->
                Season(
                    id = seasonDto.id.toString(),
                    title = seasonDto.name ?: "Сезон ${seasonDto.indexNumber ?: position + 1}",
                    episodes = emptyList(),
                )
            }
    }

    override suspend fun episodes(seriesId: String, seasonId: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val s = session()
            val api = api(s)
            api.showApi.getEpisodes(
                seriesId = UUID.fromString(seriesId),
                userId = UUID.fromString(s.userId),
                seasonId = UUID.fromString(seasonId),
                fields = listOf(ItemFields.OVERVIEW),
                enableUserData = true,
            ).content.items.orEmpty()
                .filter { it.locationType != LocationType.VIRTUAL }
                .sortedBy { it.indexNumber ?: Int.MAX_VALUE }
                .map { it.toMediaItem(api) }
        }

    override suspend fun search(query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        val s = session()
        val api = api(s)
        api.libraryApi.getItems(
            userId = UUID.fromString(s.userId),
            searchTerm = query,
            recursive = true,
            includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
            limit = 60,
        ).content.items.orEmpty().map { it.toMediaItem(api) }
    }

    override suspend fun streamUrl(id: String): String = withContext(Dispatchers.IO) {
        val s = session()
        val base = s.serverUrl.trimEnd('/')
        "$base/Videos/$id/stream?static=true&api_key=${s.token}"
    }

    /** Каналы Live TV: у виртуального вида «Эфир» нет дочерних элементов, поэтому идём в LiveTv API. */
    private suspend fun liveTvChannels(
        api: ApiClient,
        userId: UUID,
        startIndex: Int,
        limit: Int,
    ): List<MediaItem> = api.liveTvApi
        .getLiveTvChannels(
            userId = userId,
            startIndex = startIndex,
            limit = limit,
            enableImages = true,
            sortBy = listOf(ItemSortBy.SORT_NAME),
        )
        .content.items.orEmpty()
        .map { it.toMediaItem(api) }

    private fun String.withAuth(api: ApiClient): String {        val token = api.accessToken ?: return this
        return if (contains("?")) "$this&api_key=$token" else "$this?api_key=$token"
    }

    private fun ApiClient.itemImageUrl(itemId: UUID, type: ImageType, maxWidth: Int): String =
        imageApi.getItemImageUrl(
            itemId = itemId,
            imageType = type,
            maxWidth = maxWidth,
            quality = 100,
        ).withAuth(this)

    private fun BaseItemDto.backdropUrl(api: ApiClient): String? = when {
        !backdropImageTags.isNullOrEmpty() ->
            api.itemImageUrl(id, ImageType.BACKDROP, maxWidth = 1280)
        parentBackdropItemId != null ->
            api.itemImageUrl(parentBackdropItemId!!, ImageType.BACKDROP, maxWidth = 1280)
        seriesId != null ->
            api.itemImageUrl(seriesId!!, ImageType.BACKDROP, maxWidth = 1280)
        else -> null
    }

    private fun BaseItemDto.toMediaItem(api: ApiClient): MediaItem {
        val mediaType = when (type) {
            BaseItemKind.SERIES -> MediaType.SERIES
            BaseItemKind.EPISODE -> MediaType.EPISODE
            else -> MediaType.MOVIE
        }
        val seriesPosterUrl = seriesId?.takeIf { seriesPrimaryImageTag != null }?.let { seriesUuid ->
            api.itemImageUrl(seriesUuid, ImageType.PRIMARY, maxWidth = 500)
        }
        val thumbUrl = if (imageTags?.containsKey(ImageType.THUMB) == true) {
            api.itemImageUrl(id, ImageType.THUMB, maxWidth = 640)
        } else {
            null
        }
        val backdrop = backdropUrl(api)

        return MediaItem(
            id = id.toString(),
            title = name.orEmpty(),
            subtitle = when (mediaType) {
                MediaType.EPISODE -> listOfNotNull(
                    seriesName?.takeIf { it.isNotBlank() },
                    "S${parentIndexNumber ?: 0} · E${indexNumber ?: 0}",
                ).joinToString(" · ")
                else -> listOfNotNull(productionYear?.toString(), officialRating)
                    .joinToString(" · ").ifBlank { null }
            },
            imageUrl = if (imageTags?.containsKey(ImageType.PRIMARY) == true) {
                api.itemImageUrl(id, ImageType.PRIMARY, maxWidth = 500)
            } else {
                seriesPosterUrl
            },
            wideImageUrl = thumbUrl ?: backdrop ?: seriesPosterUrl,
            backdropUrl = backdrop,
            overview = overview,
            year = productionYear,
            ageRating = officialRating?.takeIf { it.isNotBlank() },
            rating = communityRating,
            durationSec = runTimeTicks?.let { (it / 10_000_000).toInt() },
            progress = (userData?.playedPercentage ?: 0.0).toFloat() / 100f,
            type = mediaType,
            genres = genres.orEmpty(),
            cast = people.orEmpty()
                .filter { it.type == PersonKind.ACTOR || it.type == PersonKind.GUEST_STAR }
                .take(15)
                .mapNotNull { person ->
                    val personName = person.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    CastMember(
                        name = personName,
                        role = person.role.orEmpty(),
                        avatarUrl = if (person.primaryImageTag != null) {
                            api.imageApi.getPersonImageUrl(
                                name = personName,
                                imageType = ImageType.PRIMARY,
                                tag = person.primaryImageTag,
                                maxWidth = 200,
                                quality = 100,
                            ).withAuth(api)
                        } else {
                            null
                        },
                    )
                },
            isFavorite = userData?.isFavorite == true,
        )
    }
}
