package com.shah.jellytv.core.model

enum class MediaType { MOVIE, SERIES, EPISODE }

/** Тип библиотеки Jellyfin (collectionType из User Views). */
enum class LibraryKind { MOVIES, SERIES, LIVETV, OTHER }

/**
 * Библиотека Jellyfin (User View) — то, что пользователь видит
 * на сервере: «Фильмы», «Сериалы», «Мультфильмы», «4K» и т.д.
 * Вкладки главного экрана строятся из этого списка.
 */
data class Library(
    val id: String,
    val title: String,
    val kind: LibraryKind = LibraryKind.OTHER,
)

data class CastMember(
    val name: String,
    val role: String,
    val avatarUrl: String?,
)

data class Season(
    val title: String,
    val episodes: List<MediaItem>,
    val id: String = "",
)

/**
 * Единая UI-модель для фильма, сериала и серии.
 * Маппится как из демо-данных, так и из BaseItemDto Jellyfin.
 */
data class MediaItem(
    val id: String,
    val title: String,
    /** Например "S1 · E3" для серий или "2014 · Фантастика". */
    val subtitle: String? = null,
    val imageUrl: String? = null,
    val wideImageUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val year: Int? = null,
    /** Возрастной рейтинг из Jellyfin (OfficialRating), например «18+». */
    val ageRating: String? = null,
    /** 0..10 */
    val rating: Float? = null,
    val durationSec: Int? = null,
    /** 0..1 — прогресс просмотра. */
    val progress: Float = 0f,
    val type: MediaType,
    val genres: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val isFavorite: Boolean = false,
)

data class HomeContent(
    val featured: List<MediaItem>,
    val resume: List<MediaItem>,
    val latest: List<MediaItem>,
    val nextUp: List<MediaItem>,
    /** Популярные фильмы (по рейтингу сообщества). */
    val popularMovies: List<MediaItem> = emptyList(),
    /** Новые сериалы (по дате добавления на сервер). */
    val newSeries: List<MediaItem> = emptyList(),
)
