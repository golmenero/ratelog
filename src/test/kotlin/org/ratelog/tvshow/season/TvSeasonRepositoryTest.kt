package org.ratelog.tvshow.season

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.EpisodeCount
import org.ratelog.SeasonNumber
import org.ratelog.test.InMemoryTvSeasonRepository
import org.ratelog.test.TvSeasonFactory
import org.ratelog.tvshow.TvShow

class TvSeasonRepositoryTest {

    private lateinit var repository: InMemoryTvSeasonRepository

    @BeforeEach
    fun setUp() {
        repository = InMemoryTvSeasonRepository()
    }

    @Test
    fun `should return no seasons when none exist for a tv show`() {
        val result = repository.findByTvShowId(TvShow.Id(1))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `should return the seasons of a tv show ordered by season number`() {
        repository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 2, episodeCount = 8),
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 10),
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(2), seasonNumber = 1, episodeCount = 6),
        ))

        val result = repository.findByTvShowId(TvShow.Id(1))

        assertEquals(2, result.size)
        assertEquals(1, result[0].seasonNumber.value)
        assertEquals(2, result[1].seasonNumber.value)
    }

    @Test
    fun `should return false when no seasons exist for a tv show`() {
        val exists = repository.existsAnyByTvShowId(TvShow.Id(1))

        assertFalse(exists)
    }

    @Test
    fun `should return true when at least one season exists for a tv show`() {
        repository.saveAll(listOf(TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 10)))

        val exists = repository.existsAnyByTvShowId(TvShow.Id(1))

        assertTrue(exists)
    }

    @Test
    fun `should update the episode count when the season already exists`() {
        repository.saveAll(listOf(TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 6)))

        repository.saveAll(listOf(TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 9)))

        val result = repository.findByTvShowId(TvShow.Id(1))
        assertEquals(1, result.size)
        assertEquals(9, result[0].episodeCount.value)
    }

    @Test
    fun `should save the season number and the episode count`() {
        repository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 3, episodeCount = 12)
        ))

        val result = repository.findByTvShowId(TvShow.Id(1))
        assertEquals(SeasonNumber(3), result[0].seasonNumber)
        assertEquals(EpisodeCount(12), result[0].episodeCount)
        assertEquals(TvShow.Id(1), result[0].tvShowId)
    }
}
