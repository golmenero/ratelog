package org.ratelog.tvshow.progress.updateepisode

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.EpisodeNumber
import org.ratelog.SeasonNumber
import org.ratelog.test.InMemoryEpisodeProgressRepository
import org.ratelog.test.InMemoryTvSeasonRepository
import org.ratelog.test.TvSeasonFactory
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.progress.EpisodeProgress
import org.ratelog.user.User

class UpdateEpisodeProgressHandlerTest {

    private lateinit var episodeProgressRepository: InMemoryEpisodeProgressRepository
    private lateinit var tvSeasonRepository: InMemoryTvSeasonRepository
    private lateinit var handler: UpdateEpisodeProgressHandler

    @BeforeEach
    fun setUp() {
        episodeProgressRepository = InMemoryEpisodeProgressRepository()
        tvSeasonRepository = InMemoryTvSeasonRepository()
        handler = UpdateEpisodeProgressHandler(episodeProgressRepository, tvSeasonRepository)
    }

    @Test
    fun `should start at the first episode when there is no progress yet`() {
        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        assertTrue(result.isRight())
        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(2, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertEquals(1, saved.size)
        assertEquals(2, saved[0].episodeNumber.value)
    }

    @Test
    fun `should move the next episode forward`() {
        saveProgress(episodeNumber = 3)

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(4, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertEquals(4, saved[0].episodeNumber.value)
    }

    @Test
    fun `should move the next episode backwards`() {
        saveProgress(episodeNumber = 3)

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = -1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(2, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertEquals(2, saved[0].episodeNumber.value)
    }

    @Test
    fun `should delete progress when going back to the first episode`() {
        saveProgress(episodeNumber = 2)

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = -1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(1, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `should keep the first episode when there is no progress yet`() {
        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = -1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(1, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `should keep the progress of other seasons untouched`() {
        saveProgress(seasonNumber = 2, episodeNumber = 5)

        handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertEquals(2, saved.size)
        assertEquals(5, saved.first { it.seasonNumber == SeasonNumber(2) }.episodeNumber.value)
    }

    @Test
    fun `should return error when delta is not one or minus one`() {
        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 5,
            )
        )

        assertTrue(result.isLeft())
        result.fold(
            { error -> assertEquals(UpdateEpisodeProgressHandlerError.InvalidDelta, error) },
            { fail("Should return error") }
        )
    }

    @Test
    fun `should not go beyond the number of episodes of the season`() {
        tvSeasonRepository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(10), seasonNumber = 1, episodeCount = 3)
        ))
        saveProgress(episodeNumber = 3)

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(3, episode) }
        )

        val saved = episodeProgressRepository.findByUserIdAndTvShowId(User.Id(1), TvShow.Id(10))
        assertEquals(3, saved[0].episodeNumber.value)
    }

    @Test
    fun `should not go beyond the number of episodes of the season when there is no progress yet`() {
        tvSeasonRepository.saveAll(listOf(
            TvSeasonFactory.aSeason(tvShowId = TvShow.Id(10), seasonNumber = 1, episodeCount = 2)
        ))

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(2, episode) }
        )
    }

    @Test
    fun `should not limit the episode when the season metadata is unknown`() {
        saveProgress(episodeNumber = 12)

        val result = handler.handle(
            UpdateEpisodeProgress(
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(1),
                delta = 1,
            )
        )

        result.fold(
            { fail("Should not return error") },
            { episode -> assertEquals(13, episode) }
        )
    }

    private fun saveProgress(seasonNumber: Int = 1, episodeNumber: Int) {
        episodeProgressRepository.save(
            EpisodeProgress(
                id = null,
                userId = User.Id(1),
                tvShowId = TvShow.Id(10),
                seasonNumber = SeasonNumber(seasonNumber),
                episodeNumber = EpisodeNumber(episodeNumber),
            )
        )
    }
}
