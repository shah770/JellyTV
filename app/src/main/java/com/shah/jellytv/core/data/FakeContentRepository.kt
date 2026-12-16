package com.shah.jellytv.core.data

import com.shah.jellytv.core.model.CastMember
import com.shah.jellytv.core.model.HomeContent
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.model.LibraryKind
import com.shah.jellytv.core.model.MediaItem
import com.shah.jellytv.core.model.MediaType
import com.shah.jellytv.core.model.Season
import kotlinx.coroutines.delay

/**
 * Демо-контент, чтобы приложение можно было посмотреть и потрогать
 * без подключённого Jellyfin-сервера. Постеры — picsum.photos,
 * видео — открытые тестовые ролики Google.
 */
class FakeContentRepository : ContentRepository {

    private fun img(seed: String, w: Int, h: Int) = "https://picsum.photos/seed/$seed/$w/$h"

    private fun cast(seed: String) = listOf(
        CastMember("Анна Соколова", "Мария", img("actor-$seed-1", 200, 200)),
        CastMember("Игорь Ветров", "Даниил", img("cast-$seed-2", 200, 200)),
        CastMember("Марта Лейн", "Ева", img("cast-$seed-3", 200, 200)),
        CastMember("Павел Ким", "Виктор", img("cast-$seed-4", 200, 200)),
        CastMember("Сара Линдт", "Нора", img("cast-$seed-5", 200, 200)),
    )

    private fun movie(index: Int, title: String, year: Int, genre: String, minutes: Int, rating: Float) =
        MediaItem(
            id = "m$index",
            title = title,
            subtitle = "$year · $genre",
            imageUrl = img("jellytv-poster-m$index", 400, 600),
            backdropUrl = img("jellytv-backdrop-m$index", 1280, 720),
            overview = "Захватывающая история о выборе, цене решений и людях, которые оказываются " +
                "лицом к лицу с неизвестным. Один из самых обсуждаемых релизов года.",
            year = year,
            rating = rating,
            durationSec = minutes * 60,
            type = MediaType.MOVIE,
            genres = listOf(genre),
            cast = cast("m$index"),
            isFavorite = index % 4 == 0,
        )

    private val movies = listOf(
        movie(1, "Ночной экспресс", 2024, "Триллер", 118, 7.8f),
        movie(2, "Тихая гавань", 2023, "Драма", 104, 7.2f),
        movie(3, "Код доступа", 2025, "Фантастика", 136, 8.4f),
        movie(4, "Мёртвая зона", 2022, "Хоррор", 96, 6.1f),
        movie(5, "Северный ветер", 2024, "Приключения", 121, 7.5f),
        movie(6, "Город без теней", 2023, "Нуар", 109, 7.9f),
        movie(7, "Последний рейс", 2025, "Боевик", 128, 7.1f),
        movie(8, "Свет на двоих", 2021, "Мелодрама", 99, 6.8f),
        movie(9, "Хроники пыли", 2024, "Вестерн", 143, 8.1f),
        movie(10, "Глубина", 2022, "Триллер", 112, 7.0f),
        movie(11, "Параллели", 2025, "Фантастика", 131, 8.6f),
        movie(12, "Дом у озера", 2023, "Драма", 101, 7.4f),
    )

    private fun episodes(seriesIndex: Int, season: Int, count: Int): List<MediaItem> =
        (1..count).map { ep ->
            MediaItem(
                id = "s${seriesIndex}e${season}_$ep",
                title = "Серия $ep",
                subtitle = "S$season · E$ep",
                imageUrl = img("jellytv-ep-s$seriesIndex-$season-$ep", 640, 360),
                backdropUrl = img("jellytv-ep-backdrop-s$seriesIndex-$season-$ep", 1280, 720),
                overview = "События развиваются стремительно: герои сталкиваются с последствиями " +
                    "прошлых решений, а новая тайна меняет всё.",
                durationSec = 48 * 60,
                progress = if (season == 1 && ep <= 2) 1f else 0f,
                type = MediaType.EPISODE,
            )
        }

    private fun series(index: Int, title: String, year: Int, genre: String, rating: Float) =
        MediaItem(
            id = "s$index",
            title = title,
            subtitle = "$year · $genre",
            imageUrl = img("jellytv-poster-s$index", 400, 600),
            backdropUrl = img("jellytv-backdrop-s$index", 1280, 720),
            overview = "Многосерийная драма с запутанным сюжетом, сильными персонажами и финалами " +
                "сезонов, после которых сложно уснуть.",
            year = year,
            rating = rating,
            type = MediaType.SERIES,
            genres = listOf(genre),
            cast = cast("s$index"),
            seasons = listOf(
                Season("Сезон 1", episodes(index, 1, 8)),
                Season("Сезон 2", episodes(index, 2, 8)),
            ),
            isFavorite = index % 3 == 0,
        )

    private val seriesList = listOf(
        series(1, "Точка невозврата", 2024, "Фантастика", 8.7f),
        series(2, "Наследники", 2023, "Драма", 8.2f),
        series(3, "Архив 19", 2025, "Детектив", 8.0f),
        series(4, "Между мирами", 2022, "Мистика", 7.6f),
        series(5, "Станция «Полюс»", 2024, "Триллер", 8.3f),
        series(6, "Шёпот города", 2023, "Криминал", 7.9f),
        series(7, "Третья смена", 2025, "Комедия", 7.3f),
        series(8, "Эхо", 2021, "Фантастика", 8.5f),
    )

    private val all: List<MediaItem> = movies + seriesList

    private fun channels() = listOf(
        "Первый", "Новости 24", "Кино HD", "Спорт Плюс", "Музыка ТВ",
    ).mapIndexed { index, name ->
        MediaItem(
            id = "ch$index",
            title = name,
            subtitle = "ТВ-канал",
            imageUrl = img("jellytv-channel-$index", 400, 225),
            type = MediaType.MOVIE,
        )
    }

    override suspend fun home(): HomeContent {
        delay(400) // имитация сети
        return HomeContent(
            featured = (movies.reversed().take(10) + seriesList.take(5)),
            resume = movies.take(5).mapIndexed { i, item ->
                item.copy(progress = listOf(0.62f, 0.34f, 0.81f, 0.12f, 0.47f)[i])
            },
            latest = (movies.reversed().take(6) + seriesList.take(4)),
            nextUp = listOf(
                seriesList[0].seasons[0].episodes[2].copy(
                    title = "${seriesList[0].title} — Серия 3",
                    progress = 0.0f,
                ),
                seriesList[1].seasons[0].episodes[2].copy(
                    title = "${seriesList[1].title} — Серия 3",
                    progress = 0.25f,
                ),
                seriesList[4].seasons[0].episodes[2].copy(
                    title = "${seriesList[4].title} — Серия 3",
                    progress = 0.0f,
                ),
            ),
            popularMovies = movies.sortedByDescending { it.rating ?: 0f },
            newSeries = seriesList.sortedByDescending { it.year ?: 0 },
        )
    }

    private val demoLibraries = listOf(
        Library("lib-livetv", "Эфир", LibraryKind.LIVETV),
        Library("lib-movies", "Фильмы", LibraryKind.MOVIES),
        Library("lib-boxsets", "Коллекции", LibraryKind.OTHER),
        Library("lib-series", "Сериалы", LibraryKind.SERIES),
        Library("lib-cartoons", "Мультфильмы", LibraryKind.OTHER),
    )

    override suspend fun libraries(): List<Library> {
        delay(200)
        return demoLibraries
    }

    override suspend fun libraryItems(library: Library, startIndex: Int, limit: Int): List<MediaItem> {
        delay(300)
        val items = when (library.id) {
            "lib-livetv" -> channels()
            "lib-movies" -> movies
            "lib-series" -> seriesList
            "lib-boxsets" -> listOf(
                movies[2].copy(id = "box1", title = "Фантастика — коллекция"),
                movies[4].copy(id = "box2", title = "Приключения — коллекция"),
            )
            // «Мультфильмы» — чтобы показать, что вкладки и контент
            // могут быть любыми, как на сервере
            "lib-cartoons" -> listOf(movies[7], movies[11], seriesList[6], movies[1])
            else -> emptyList()
        }
        return items.drop(startIndex).take(limit)
    }

    override suspend fun item(id: String): MediaItem? {
        delay(200)
        all.forEach { if (it.id == id) return it }
        seriesList.forEach { s ->
            s.seasons.forEach { season ->
                season.episodes.forEach { if (it.id == id) return it }
            }
        }
        return null
    }

    override suspend fun seasons(seriesId: String): List<Season> {
        delay(200)
        return seriesList.firstOrNull { it.id == seriesId }?.seasons.orEmpty()
    }

    override suspend fun episodes(seriesId: String, seasonId: String): List<MediaItem> {
        delay(200)
        val series = seriesList.firstOrNull { it.id == seriesId } ?: return emptyList()
        return series.seasons.firstOrNull { it.id == seasonId }?.episodes.orEmpty()
    }

    override suspend fun search(query: String): List<MediaItem> {
        delay(250)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return all.filter { it.title.lowercase().contains(q) }
    }

    override suspend fun streamUrl(id: String): String =
        // Открытые тестовые потоки Google — для проверки плеера без сервера
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
}
