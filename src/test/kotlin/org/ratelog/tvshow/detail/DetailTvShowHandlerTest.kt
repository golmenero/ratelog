package org.ratelog.tvshow.detail

import arrow.core.right
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.ratelog.*
import org.ratelog.test.InMemoryCustomListRepository
import org.ratelog.test.InMemoryEpisodeProgressRepository
import org.ratelog.test.InMemoryTvDescriptionRepository
import org.ratelog.test.InMemoryTvRatingRepository
import org.ratelog.test.InMemoryTvSeasonRepository
import org.ratelog.test.InMemoryTvShowRepository
import org.ratelog.test.TvRatingFactory
import org.ratelog.test.TvSeasonFactory
import org.ratelog.test.TvShowFactory
import org.ratelog.tmdb.TmdbClient
import org.ratelog.tmdb.TvShowDetails
import org.ratelog.tvshow.TvDescription
import org.ratelog.tvshow.TvSeasonInfo
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.progress.EpisodeProgress
import org.ratelog.tvshow.refresh.RefreshTvShowMetadataHandler
import org.ratelog.user.User
import java.time.Instant
import java.time.LocalDate

class DetailTvShowHandlerTest {

    private val tmdbClient: TmdbClient = mock()
    private lateinit var tvShowRepository: InMemoryTvShowRepository
    private lateinit var tvDescriptionRepository: InMemoryTvDescriptionRepository
    private lateinit var tvSeasonRepository: InMemoryTvSeasonRepository
    private lateinit var episodeProgressRepository: InMemoryEpisodeProgressRepository
    private lateinit var tvRatingRepository: InMemoryTvRatingRepository
    private lateinit var customListRepository: InMemoryCustomListRepository
    private lateinit var handler: DetailTvShowHandler

    @BeforeEach
    fun setUp() {
        tvSeasonRepository = InMemoryTvSeasonRepository()
        tvShowRepository = InMemoryTvShowRepository()
        tvDescriptionRepository = InMemoryTvDescriptionRepository()
        episodeProgressRepository = InMemoryEpisodeProgressRepository()
        tvRatingRepository = InMemoryTvRatingRepository()
        customListRepository = InMemoryCustomListRepository()
        handler = DetailTvShowHandler(
            tmdbClient,
            RefreshTvShowMetadataHandler(tmdbClient, tvShowRepository, tvDescriptionRepository, tvSeasonRepository),
            tvShowRepository,
            tvDescriptionRepository,
            tvSeasonRepository,
            episodeProgressRepository,
            tvRatingRepository,
            customListRepository,
        )
        whenever(tmdbClient.tvWatchProviders(any(), any())).thenReturn(WatchProviders(WatchRegion("ES"), emptyList(), null).right())
        whenever(tmdbClient.tvTranslations(any(), any())).thenReturn(emptyList<TvDescription>().right())
    }

    @Test
    fun `should return tv show detail with translated name when description exists for user lang`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Original Name",
            firstAirDate = LocalDate.parse("2023-01-15"),
            posterPath = "/poster.jpg",
            tmdbVoteAverage = 7.5,
            genres = listOf(Genre.DRAMA),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Translated Name"), Overview("Translated overview"))
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals("Translated Name", detail.title)
                assertEquals("Translated overview", detail.overview)
                assertEquals("Original Name", detail.originalTitle)
                assertEquals(2, detail.seasons.size)
            }
        )
    }

    @Test
    fun `should fallback to original name when no description exists for user lang`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Original Name",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)

        val translations = listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("EN Name"), Overview("EN Overview"))
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(123), Title("Original Name"))).thenReturn(translations.right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.es)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals("Original Name", detail.title)
                assertNull(detail.overview)
            }
        )
    }

    @Test
    fun `should save tv show to repository when fetching details`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(123), Title("Test Show"))).thenReturn(emptyList<TvDescription>().right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        val savedShow = tvShowRepository.findByTmdbId(TmdbId(123))
        assertNotNull(savedShow)
        assertEquals("Test Show", savedShow!!.originalName.value)
    }

    @Test
    fun `should return null overall score when show has no ratings`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
        )
        tvShowRepository.save(tmdbShow)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Test Show"), null)
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertNull(detail.overallScore)
            }
        )
    }

    @Test
    fun `should filter out season 0 from seasons list`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Test Show"), null)
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals(2, detail.seasons.size)
                assertEquals(1, detail.seasons[0].seasonNumber)
                assertEquals(2, detail.seasons[1].seasonNumber)
            }
        )
    }

    @Test
    fun `should persist translations when no descriptions exist`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        val translations = listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("EN Name"), Overview("EN Overview")),
            TvDescription(null,TmdbId(123), Lang.es, Title("ES Name"), Overview("ES Overview")),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(123), Title("Test Show"))).thenReturn(translations.right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        val saved = tvDescriptionRepository.findAllByTmdbId(TmdbId(123))
        assertEquals(2, saved.size)
    }

    @Test
    fun `should not fetch translations when descriptions already exist`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("EN Name"), Overview("EN Overview"))
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        verify(tmdbClient, org.mockito.kotlin.never()).tvTranslations(any(), any())
    }

    @Test
    fun `should persist season metadata when none exists`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
        )
        tvShowRepository.save(tmdbShow)

        val seasons = listOf(
            TvSeasonInfo(SeasonNumber(1), EpisodeCount(10)),
            TvSeasonInfo(SeasonNumber(2), EpisodeCount(8)),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, seasons).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(123))
        assertEquals(2, saved.size)
        assertEquals(10, saved[0].episodeCount.value)
        assertEquals(8, saved[1].episodeCount.value)
    }

    @Test
    fun `should return episode count of each season`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)
        tvSeasonRepository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(123), seasonNumber = 1, episodeCount = 10),
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(123), seasonNumber = 2, episodeCount = 8),
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals(2, detail.seasons.size)
                assertEquals(10, detail.seasons[0].episodeCount)
                assertEquals(8, detail.seasons[1].episodeCount)
            }
        )
    }

    @Test
    fun `should return season without episode count when metadata does not exist`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals(2, detail.seasons.size)
                assertNull(detail.seasons[0].episodeCount)
            }
        )
    }

    @Test
    fun `should return current episode of each season`() {
        val tmdbShow = TvShowFactory.aTvShow(
            tmdbId = 123,
            id = 123,
            originalName = "Test Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            lastSeasonNumber = 2,
        )
        tvShowRepository.save(tmdbShow)
        episodeProgressRepository.save(
            EpisodeProgress(
                id = null,
                userId = User.Id(1),
                tvShowId = TvShow.Id(123),
                seasonNumber = SeasonNumber(2),
                episodeNumber = EpisodeNumber(4),
            )
        )

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        val result = handler.handle(query)

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { detail ->
                assertEquals(1, detail.seasons[0].nextEpisode)
                assertEquals(4, detail.seasons[1].nextEpisode)
            }
        )
    }

    @Test
    fun `should update stored tv show when it needs update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        val tmdbShow = TvShowFactory.aTvShow(
            id = null,
            tmdbId = 123,
            originalName = "Updated Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        assertEquals("Updated Show", tvShowRepository.findByTmdbId(TmdbId(123))?.originalName?.value)
    }

    @Test
    fun `should not update stored tv show when it does not need update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)

        val tmdbShow = TvShowFactory.aTvShow(
            id = null,
            tmdbId = 123,
            originalName = "Updated Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        assertEquals("Stored Show", tvShowRepository.findByTmdbId(TmdbId(123))?.originalName?.value)
    }

    @Test
    fun `should mark tv show as not needing update when it has ended`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            genres = listOf(Genre.DRAMA),
            status = Status.ENDED,
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, emptyList()).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        assertFalse(tvShowRepository.findByTmdbId(TmdbId(123))!!.needsUpdate)
    }

    @Test
    fun `should update season metadata when the show needs update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)
        tvSeasonRepository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(123), seasonNumber = 1, episodeCount = 6)
        ))

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(9)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, seasons).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(123))
        assertEquals(1, saved.size)
        assertEquals(9, saved[0].episodeCount.value)
    }

    @Test
    fun `should not update season metadata when the show does not need update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            firstAirDate = LocalDate.parse("2023-01-15"),
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)
        tvSeasonRepository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(123), seasonNumber = 1, episodeCount = 6)
        ))

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(9)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, seasons).right())

        val query = GetTvShowDetail(User.Id(1), TmdbId(123), Lang.en)
        handler.handle(query)

        verify(tmdbClient, never()).tvShowDetailsWithSeasons(TmdbId(123))
        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(123))
        assertEquals(1, saved.size)
        assertEquals(6, saved[0].episodeCount.value)
    }
}
