package org.ratelog.tvshow.top

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.*
import org.ratelog.test.InMemoryTvDescriptionRepository
import org.ratelog.test.InMemoryTvShowRepository
import org.ratelog.test.InMemoryTvRatingRepository
import org.ratelog.test.TvRatingFactory
import org.ratelog.test.TvShowFactory
import org.ratelog.tvshow.TvDescription
import org.ratelog.tvshow.TvShow
import org.ratelog.user.User
import java.time.Instant

class TopTvShowHandlerTest {

    private lateinit var tvRatingRepository: InMemoryTvRatingRepository
    private lateinit var tvShowRepository: InMemoryTvShowRepository
    private lateinit var tvDescriptionRepository: InMemoryTvDescriptionRepository
    private lateinit var handler: TopTvShowHandler

    @BeforeEach
    fun setUp() {
        tvShowRepository = InMemoryTvShowRepository()
        tvRatingRepository = InMemoryTvRatingRepository(tvShowRepository)
        tvDescriptionRepository = InMemoryTvDescriptionRepository()
        handler = TopTvShowHandler(tvRatingRepository, tvShowRepository, tvDescriptionRepository)
    }

    @Test
    fun `should return empty list when user has no ratings`() {
        val query = TopTvShow(User.Id(1), null, null, 10, null, null, Lang.en)

        val result = handler.handle(query)

        assertEquals(0, result.size)
    }

    @Test
    fun `should return ranked tv shows when user has ratings`() {
        val show1 = TvShowFactory.aTvShow(id = 1, tmdbId = 123, originalName = "Show A")
        val show2 = TvShowFactory.aTvShow(id = 2, tmdbId = 456, originalName = "Show B")
        tvShowRepository.save(show1)
        tvShowRepository.save(show2)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Show A"), null),
            TvDescription(null,TmdbId(456), Lang.en, Title("Show B"), null),
        ))

        val rating1 = TvRatingFactory.aTvRating(id = 1, tvShowId = TvShow.Id(1), userId = User.Id(1), createdAt = Instant.now())
        val rating2 = TvRatingFactory.aTvRating(id = 2, tvShowId = TvShow.Id(2), userId = User.Id(1), createdAt = Instant.now())
        tvRatingRepository.save(rating1)
        tvRatingRepository.save(rating2)

        val query = TopTvShow(User.Id(1), null, null, 10, null, null, Lang.en)
        val result = handler.handle(query)

        assertEquals(2, result.size)
        assertEquals(1, result[0].rank.value)
        assertEquals(2, result[1].rank.value)
    }

    @Test
    fun `should respect limit parameter`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 123, originalName = "Show A")
        tvShowRepository.save(show)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Show A"), null),
        ))

        val rating = TvRatingFactory.aTvRating(id = 1, tvShowId = TvShow.Id(1), userId = User.Id(1), createdAt = Instant.now())
        tvRatingRepository.save(rating)

        val query = TopTvShow(User.Id(1), null, null, 0, null, null, Lang.en)
        val result = handler.handle(query)

        assertEquals(0, result.size)
    }

    @Test
    fun `should only return tv shows first aired on the given year when release year is provided`() {
        val show1994 = TvShowFactory.aTvShow(id = 1, tmdbId = 123, originalName = "Show A", firstAirYear = 1994)
        val show1999 = TvShowFactory.aTvShow(id = 2, tmdbId = 456, originalName = "Show B", firstAirYear = 1999)
        tvShowRepository.save(show1994)
        tvShowRepository.save(show1999)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Show A"), null),
            TvDescription(null,TmdbId(456), Lang.en, Title("Show B"), null),
        ))

        tvRatingRepository.save(TvRatingFactory.aTvRating(id = 1, tvShowId = TvShow.Id(1), userId = User.Id(1), createdAt = Instant.now()))
        tvRatingRepository.save(TvRatingFactory.aTvRating(id = 2, tvShowId = TvShow.Id(2), userId = User.Id(1), createdAt = Instant.now()))

        val query = TopTvShow(User.Id(1), null, null, 10, null, ReleaseYear(1994), Lang.en)
        val result = handler.handle(query)

        assertEquals(1, result.size)
        assertEquals("Show A", result[0].title)
    }

    @Test
    fun `should return every tv show when release year is not provided`() {
        val show1994 = TvShowFactory.aTvShow(id = 1, tmdbId = 123, originalName = "Show A", firstAirYear = 1994)
        val show1999 = TvShowFactory.aTvShow(id = 2, tmdbId = 456, originalName = "Show B", firstAirYear = 1999)
        tvShowRepository.save(show1994)
        tvShowRepository.save(show1999)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(123), Lang.en, Title("Show A"), null),
            TvDescription(null,TmdbId(456), Lang.en, Title("Show B"), null),
        ))

        tvRatingRepository.save(TvRatingFactory.aTvRating(id = 1, tvShowId = TvShow.Id(1), userId = User.Id(1), createdAt = Instant.now()))
        tvRatingRepository.save(TvRatingFactory.aTvRating(id = 2, tvShowId = TvShow.Id(2), userId = User.Id(1), createdAt = Instant.now()))

        val query = TopTvShow(User.Id(1), null, null, 10, null, null, Lang.en)
        val result = handler.handle(query)

        assertEquals(2, result.size)
    }
}
