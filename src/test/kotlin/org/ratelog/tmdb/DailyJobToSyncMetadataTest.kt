package org.ratelog.tmdb

import arrow.core.left
import arrow.core.right
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.ratelog.*
import org.ratelog.movie.Movie
import org.ratelog.movie.MovieDescription
import org.ratelog.test.InMemoryMovieDescriptionRepository
import org.ratelog.test.InMemoryMovieRepository
import org.ratelog.test.InMemoryTvDescriptionRepository
import org.ratelog.test.InMemoryTvSeasonRepository
import org.ratelog.test.InMemoryTvShowRepository
import org.ratelog.test.MovieFactory
import org.ratelog.test.TvSeasonFactory
import org.ratelog.test.TvShowFactory
import org.ratelog.tvshow.TvDescription
import org.ratelog.tvshow.TvSeasonInfo
import org.ratelog.tvshow.TvShow

class DailyJobToSyncMetadataTest {

    private val tmdbClient: TmdbClient = mock()
    private lateinit var tvShowRepository: InMemoryTvShowRepository
    private lateinit var movieRepository: InMemoryMovieRepository
    private lateinit var tvDescriptionRepository: InMemoryTvDescriptionRepository
    private lateinit var movieDescriptionRepository: InMemoryMovieDescriptionRepository
    private lateinit var tvSeasonRepository: InMemoryTvSeasonRepository
    private lateinit var job: DailyJobToSyncMetadata

    @BeforeEach
    fun setUp() {
        tvSeasonRepository = InMemoryTvSeasonRepository()
        tvShowRepository = InMemoryTvShowRepository(tvSeasonRepository)
        movieRepository = InMemoryMovieRepository()
        tvDescriptionRepository = InMemoryTvDescriptionRepository()
        movieDescriptionRepository = InMemoryMovieDescriptionRepository()
        job = DailyJobToSyncMetadata(tmdbClient, tvShowRepository, movieRepository, tvDescriptionRepository, movieDescriptionRepository, tvSeasonRepository)
    }

    @Test
    fun `should sync active tv shows when job runs`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test Show", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show)

        val updatedShow = show.copy(originalName = Title("Updated Name"))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(updatedShow, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(100), Title("Test Show"))).thenReturn(emptyList<TvDescription>().right())

        job.sync()

        val saved = tvShowRepository.findById(TvShow.Id(1))
        assertNotNull(saved)
        assertEquals("Updated Name", saved?.originalName?.value)
    }

    @Test
    fun `should sync active movies when job runs`() {
        val movie = MovieFactory.aMovie(id = 1, tmdbId = 200, originalTitle = "Test Movie", status = Status.POST_PRODUCTION)
        movieRepository.save(movie)

        val updatedMovie = movie.copy(originalTitle = Title("Updated Title"))
        whenever(tmdbClient.movieDetails(TmdbId(200))).thenReturn(updatedMovie.right())
        whenever(tmdbClient.movieTranslations(TmdbId(200), Title("Test Movie"))).thenReturn(emptyList<MovieDescription>().right())

        job.sync()

        val saved = movieRepository.findById(Movie.Id(1))
        assertNotNull(saved)
        assertEquals("Updated Title", saved?.originalTitle?.value)
    }

    @Test
    fun `should not update details of released or canceled tv shows`() {
        val endedShow = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Ended Show", status = Status.ENDED)
        val canceledShow = TvShowFactory.aTvShow(id = 2, tmdbId = 101, originalName = "Canceled Show", status = Status.CANCELED)
        val activeShow = TvShowFactory.aTvShow(id = 3, tmdbId = 102, originalName = "Active Show", status = Status.RETURNING_SERIES)
        tvShowRepository.save(endedShow)
        tvShowRepository.save(canceledShow)
        tvShowRepository.save(activeShow)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(endedShow.copy(originalName = Title("Updated Ended")), emptyList()).right())
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(101))).thenReturn(TvShowDetails(canceledShow.copy(originalName = Title("Updated Canceled")), emptyList()).right())
        val updatedActiveShow = activeShow.copy(originalName = Title("Updated"))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(102))).thenReturn(TvShowDetails(updatedActiveShow, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(102), Title("Active Show"))).thenReturn(emptyList<TvDescription>().right())

        job.sync()

        assertEquals("Ended Show", tvShowRepository.findById(TvShow.Id(1))?.originalName?.value)
        assertEquals("Canceled Show", tvShowRepository.findById(TvShow.Id(2))?.originalName?.value)
        assertEquals("Updated", tvShowRepository.findById(TvShow.Id(3))?.originalName?.value)
    }

    @Test
    fun `should not sync released or canceled movies`() {
        val releasedMovie = MovieFactory.aMovie(id = 1, tmdbId = 200, originalTitle = "Released", status = Status.RELEASED)
        val canceledMovie = MovieFactory.aMovie(id = 2, tmdbId = 201, originalTitle = "Canceled", status = Status.CANCELED)
        val activeMovie = MovieFactory.aMovie(id = 3, tmdbId = 202, originalTitle = "Active", status = Status.RUMORED)
        movieRepository.save(releasedMovie)
        movieRepository.save(canceledMovie)
        movieRepository.save(activeMovie)

        val updatedActiveMovie = activeMovie.copy(originalTitle = Title("Updated"))
        whenever(tmdbClient.movieDetails(TmdbId(202))).thenReturn(updatedActiveMovie.right())
        whenever(tmdbClient.movieTranslations(TmdbId(202), Title("Active"))).thenReturn(emptyList<MovieDescription>().right())

        job.sync()

        verify(tmdbClient).movieDetails(TmdbId(202))
    }

    @Test
    fun `should log error and continue when tmdb fails for a tv show`() {
        val show1 = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Show 1", status = Status.RETURNING_SERIES)
        val show2 = TvShowFactory.aTvShow(id = 2, tmdbId = 101, originalName = "Show 2", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show1)
        tvShowRepository.save(show2)

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TmdbError.MovieNotFound.left())
        val updatedShow2 = show2.copy(originalName = Title("Updated"))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(101))).thenReturn(TvShowDetails(updatedShow2, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(101), Title("Show 2"))).thenReturn(emptyList<TvDescription>().right())

        job.sync()

        val saved = tvShowRepository.findById(TvShow.Id(2))
        assertNotNull(saved)
        assertEquals("Updated", saved?.originalName?.value)
    }

    @Test
    fun `should log error and continue when tmdb fails for a movie`() {
        val movie1 = MovieFactory.aMovie(id = 1, tmdbId = 200, originalTitle = "Movie 1", status = Status.IN_PRODUCTION)
        val movie2 = MovieFactory.aMovie(id = 2, tmdbId = 201, originalTitle = "Movie 2", status = Status.PLANNED)
        movieRepository.save(movie1)
        movieRepository.save(movie2)

        whenever(tmdbClient.movieDetails(TmdbId(200))).thenReturn(TmdbError.MovieNotFound.left())
        val updatedMovie2 = movie2.copy(originalTitle = Title("Updated"))
        whenever(tmdbClient.movieDetails(TmdbId(201))).thenReturn(updatedMovie2.right())
        whenever(tmdbClient.movieTranslations(TmdbId(201), Title("Movie 2"))).thenReturn(emptyList<MovieDescription>().right())

        job.sync()

        val saved = movieRepository.findById(Movie.Id(2))
        assertNotNull(saved)
        assertEquals("Updated", saved?.originalTitle?.value)
    }

    @Test
    fun `should fetch translations when no descriptions exist for movie`() {
        val movie = MovieFactory.aMovie(id = 1, tmdbId = 200, originalTitle = "Test", status = Status.RUMORED)
        movieRepository.save(movie)

        val translations = listOf(
            MovieDescription(null,TmdbId(200), Lang.en, Title("EN Title"), Overview("EN Overview")),
            MovieDescription(null,TmdbId(200), Lang.es, Title("ES Title"), Overview("ES Overview")),
        )
        whenever(tmdbClient.movieDetails(TmdbId(200))).thenReturn(movie.right())
        whenever(tmdbClient.movieTranslations(TmdbId(200), Title("Test"))).thenReturn(translations.right())

        job.sync()

        val saved = movieDescriptionRepository.findAllByTmdbId(TmdbId(200))
        assertEquals(2, saved.size)
    }

    @Test
    fun `should not fetch translations when descriptions already exist for movie`() {
        val movie = MovieFactory.aMovie(id = 1, tmdbId = 200, originalTitle = "Test", status = Status.RUMORED)
        movieRepository.save(movie)
        movieDescriptionRepository.saveAll(listOf(
            MovieDescription(null,TmdbId(200), Lang.en, Title("EN Title"), Overview("EN Overview"))
        ))

        whenever(tmdbClient.movieDetails(TmdbId(200))).thenReturn(movie.right())

        job.sync()

        verify(tmdbClient, never()).movieTranslations(TmdbId(200), Title("a-title"))
    }

    @Test
    fun `should fetch translations when no descriptions exist for tv show`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show)

        val translations = listOf(
            TvDescription(null,TmdbId(100), Lang.en, Title("EN Name"), Overview("EN Overview")),
            TvDescription(null,TmdbId(100), Lang.es, Title("ES Name"), Overview("ES Overview")),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(show, emptyList()).right())
        whenever(tmdbClient.tvTranslations(TmdbId(100), Title("Test"))).thenReturn(translations.right())

        job.sync()

        val saved = tvDescriptionRepository.findAllByTmdbId(TmdbId(100))
        assertEquals(2, saved.size)
    }

    @Test
    fun `should not fetch translations when descriptions already exist for tv show`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show)
        tvDescriptionRepository.saveAll(listOf(
            TvDescription(null,TmdbId(100), Lang.en, Title("EN Name"), Overview("EN Overview"))
        ))

        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(show, emptyList()).right())

        job.sync()

        verify(tmdbClient, never()).tvTranslations(TmdbId(100), Title("a-title"))
    }

    @Test
    fun `should sync season metadata of an active tv show`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test Show", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show)

        val seasons = listOf(
            TvSeasonInfo(SeasonNumber(1), EpisodeCount(10)),
            TvSeasonInfo(SeasonNumber(2), EpisodeCount(8)),
        )
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(show, seasons).right())
        whenever(tmdbClient.tvTranslations(TmdbId(100), Title("Test Show"))).thenReturn(emptyList<TvDescription>().right())

        job.sync()

        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(1))
        assertEquals(2, saved.size)
        assertEquals(1, saved[0].seasonNumber.value)
        assertEquals(10, saved[0].episodeCount.value)
        assertEquals(2, saved[1].seasonNumber.value)
        assertEquals(8, saved[1].episodeCount.value)
    }

    @Test
    fun `should sync season metadata of an ended tv show without season metadata`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test Show", status = Status.ENDED)
        tvShowRepository.save(show)

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(6)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(show, seasons).right())

        job.sync()

        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(1))
        assertEquals(1, saved.size)
        assertEquals(6, saved[0].episodeCount.value)
    }

    @Test
    fun `should not sync season metadata of an ended tv show that already has it`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test Show", status = Status.ENDED)
        tvShowRepository.save(show)
        tvSeasonRepository.saveAll(listOf(TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 6)))

        job.sync()

        verify(tmdbClient, never()).tvShowDetailsWithSeasons(TmdbId(100))
        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(1))
        assertEquals(1, saved.size)
        assertEquals(6, saved[0].episodeCount.value)
    }

    @Test
    fun `should update episode count of an active tv show that already has season metadata`() {
        val show = TvShowFactory.aTvShow(id = 1, tmdbId = 100, originalName = "Test Show", status = Status.RETURNING_SERIES)
        tvShowRepository.save(show)
        tvSeasonRepository.saveAll(listOf(TvSeasonFactory.aSeason(tvShowId = TvShow.Id(1), seasonNumber = 1, episodeCount = 6)))

        val seasons = listOf(TvSeasonInfo(SeasonNumber(1), EpisodeCount(9)))
        whenever(tmdbClient.tvShowDetailsWithSeasons(TmdbId(100))).thenReturn(TvShowDetails(show, seasons).right())
        whenever(tmdbClient.tvTranslations(TmdbId(100), Title("Test Show"))).thenReturn(emptyList<TvDescription>().right())

        job.sync()

        val saved = tvSeasonRepository.findByTvShowId(TvShow.Id(1))
        assertEquals(1, saved.size)
        assertEquals(9, saved[0].episodeCount.value)
    }
}
