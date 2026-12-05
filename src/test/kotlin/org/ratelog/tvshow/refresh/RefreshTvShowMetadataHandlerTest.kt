package org.ratelog.tvshow.refresh

import arrow.core.left
import arrow.core.right
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.ratelog.EpisodeCount
import org.ratelog.Lang
import org.ratelog.Overview
import org.ratelog.SeasonNumber
import org.ratelog.Status
import org.ratelog.Title
import org.ratelog.TmdbId
import org.ratelog.test.InMemoryTvDescriptionRepository
import org.ratelog.test.InMemoryTvSeasonRepository
import org.ratelog.test.InMemoryTvShowRepository
import org.ratelog.test.TvShowFactory
import org.ratelog.tmdb.TmdbClient
import org.ratelog.tmdb.TmdbError
import org.ratelog.tmdb.TvShowDetails
import org.ratelog.tvshow.TvDescription
import org.ratelog.tvshow.TvSeasonInfo
import org.ratelog.tvshow.TvShow

class RefreshTvShowMetadataHandlerTest {

    private val tmdbClient: TmdbClient = mock()
    private lateinit var tvShowRepository: InMemoryTvShowRepository
    private lateinit var tvDescriptionRepository: InMemoryTvDescriptionRepository
    private lateinit var tvSeasonRepository: InMemoryTvSeasonRepository
    private lateinit var handler: RefreshTvShowMetadataHandler

    @BeforeEach
    fun setUp() {
        tvShowRepository = InMemoryTvShowRepository()
        tvDescriptionRepository = InMemoryTvDescriptionRepository()
        tvSeasonRepository = InMemoryTvSeasonRepository()
        handler = RefreshTvShowMetadataHandler(tmdbClient, tvShowRepository, tvDescriptionRepository, tvSeasonRepository)
        whenever(tmdbClient.tvTranslations(any(), any())).thenReturn(emptyList<TvDescription>().right())
    }

    @Test
    fun `should save the show and its seasons when it does not exist yet`() {
        val tmdbShow = TvShowFactory.aTvShow(
            id = null,
            tmdbId = 123,
            originalName = "Test Show",
        )
        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(10)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, seasons).right())

        val result = handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertTrue(result.isRight())
        assertEquals("Test Show", tvShowRepository.findByTmdbId(TmdbId(123))?.originalName?.value)
        val savedSeasons = tvSeasonRepository.findByTvShowId(result.getOrNull()!!.show.id!!)
        assertEquals(1, savedSeasons.size)
        assertEquals(10, savedSeasons[0].episodeCount.value)
    }

    @Test
    fun `should update the show when it needs update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        val tmdbShow = TvShowFactory.aTvShow(
            id = null,
            tmdbId = 123,
            originalName = "Updated Show",
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertEquals("Updated Show", tvShowRepository.findByTmdbId(TmdbId(123))?.originalName?.value)
    }

    @Test
    fun `should not update the show when it does not need update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)

        val tmdbShow = TvShowFactory.aTvShow(
            id = null,
            tmdbId = 123,
            originalName = "Updated Show",
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(tmdbShow, emptyList()).right())

        val result = handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertTrue(result.isRight())
        verify(tmdbClient, never()).tvShowDetailsWithSeasons(TmdbId(123))
        assertEquals("Stored Show", tvShowRepository.findByTmdbId(TmdbId(123))?.originalName?.value)
    }

    @Test
    fun `should update the seasons when the show needs update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(9)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, seasons).right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        val savedSeasons = tvSeasonRepository.findByTvShowId(TvShow.Id(123))
        assertEquals(1, savedSeasons.size)
        assertEquals(9, savedSeasons[0].episodeCount.value)
    }

    @Test
    fun `should not update the seasons when the show does not need update`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)
        tvSeasonRepository.saveAll(listOf(
            org.ratelog.test.TvSeasonFactory.aSeason(tvShowId = TvShow.Id(123), seasonNumber = 1, episodeCount = 6)
        ))

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(9)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, seasons).right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        val savedSeasons = tvSeasonRepository.findByTvShowId(TvShow.Id(123))
        assertEquals(1, savedSeasons.size)
        assertEquals(6, savedSeasons[0].episodeCount.value)
    }

    @Test
    fun `should mark the show as not needing update when it has ended`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            status = Status.ENDED,
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, emptyList()).right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertFalse(tvShowRepository.findByTmdbId(TmdbId(123))!!.needsUpdate)
    }

    @Test
    fun `should keep the show needing update while it has not ended`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            status = Status.RETURNING_SERIES,
            needsUpdate = true,
        )
        tvShowRepository.save(storedShow)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TvShowDetails(storedShow, emptyList()).right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertTrue(tvShowRepository.findByTmdbId(TmdbId(123))!!.needsUpdate)
    }

    @Test
    fun `should fetch translations when the show has no descriptions`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)

        val translations = listOf(
            TvDescription(null, TmdbId(123), Lang.en, Title("EN Name"), Overview("EN Overview"))
        )
        whenever(tmdbClient.tvTranslations(TmdbId(123), Title("Stored Show"))).thenReturn(translations.right())

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertEquals(1, tvDescriptionRepository.findAllByTmdbId(TmdbId(123)).size)
    }

    @Test
    fun `should not fetch translations when the show already has descriptions`() {
        val storedShow = TvShowFactory.aTvShow(
            id = 123,
            tmdbId = 123,
            originalName = "Stored Show",
            needsUpdate = false,
        )
        tvShowRepository.save(storedShow)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null, TmdbId(123), Lang.en, Title("EN Name"), Overview("EN Overview"))
        ))

        handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        verify(tmdbClient, never()).tvTranslations(any(), any())
    }

    @Test
    fun `should return error when tmdb fails`() {
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(123))).thenReturn(TmdbError.TvShowNotFound.left())

        val result = handler.handle(RefreshTvShowMetadata(TmdbId(123)))

        assertTrue(result.isLeft())
    }
}
