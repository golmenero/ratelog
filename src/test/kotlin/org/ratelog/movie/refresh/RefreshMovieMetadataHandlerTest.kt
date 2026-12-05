package org.ratelog.movie.refresh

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
import org.ratelog.Genre
import org.ratelog.Lang
import org.ratelog.Overview
import org.ratelog.Status
import org.ratelog.Title
import org.ratelog.TmdbId
import org.ratelog.movie.MovieDescription
import org.ratelog.test.InMemoryMovieDescriptionRepository
import org.ratelog.test.InMemoryMovieRepository
import org.ratelog.test.MovieFactory
import org.ratelog.tmdb.TmdbClient
import org.ratelog.tmdb.TmdbError
import java.time.LocalDate

class RefreshMovieMetadataHandlerTest {

    private val tmdbClient: TmdbClient = mock()
    private lateinit var movieRepository: InMemoryMovieRepository
    private lateinit var movieDescriptionRepository: InMemoryMovieDescriptionRepository
    private lateinit var handler: RefreshMovieMetadataHandler

    @BeforeEach
    fun setUp() {
        movieRepository = InMemoryMovieRepository()
        movieDescriptionRepository = InMemoryMovieDescriptionRepository()
        handler = RefreshMovieMetadataHandler(tmdbClient, movieRepository, movieDescriptionRepository)
        whenever(tmdbClient.movieTranslations(any(), any())).thenReturn(emptyList<MovieDescription>().right())
    }

    @Test
    fun `should save the movie when it does not exist yet`() {
        val tmdbMovie = MovieFactory.aMovie(
            id = null,
            tmdbId = 123,
            originalTitle = "Test Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(tmdbMovie.right())

        val result = handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertTrue(result.isRight())
        assertEquals("Test Movie", movieRepository.findByTmdbId(TmdbId(123))?.originalTitle?.value)
    }

    @Test
    fun `should update the movie when it needs update`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
            needsUpdate = true,
        )
        movieRepository.save(storedMovie)

        val tmdbMovie = MovieFactory.aMovie(
            id = null,
            tmdbId = 123,
            originalTitle = "Updated Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(tmdbMovie.right())

        handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertEquals("Updated Movie", movieRepository.findByTmdbId(TmdbId(123))?.originalTitle?.value)
    }

    @Test
    fun `should not update the movie when it does not need update`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
            needsUpdate = false,
        )
        movieRepository.save(storedMovie)

        val tmdbMovie = MovieFactory.aMovie(
            id = null,
            tmdbId = 123,
            originalTitle = "Updated Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
        )
        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(tmdbMovie.right())

        val result = handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertTrue(result.isRight())
        verify(tmdbClient, never()).movieDetails(TmdbId(123))
        assertEquals("Stored Movie", movieRepository.findByTmdbId(TmdbId(123))?.originalTitle?.value)
    }

    @Test
    fun `should mark the movie as not needing update when it is released`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            status = Status.RELEASED,
            needsUpdate = true,
        )
        movieRepository.save(storedMovie)

        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(storedMovie.right())

        handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertFalse(movieRepository.findByTmdbId(TmdbId(123))!!.needsUpdate)
    }

    @Test
    fun `should keep the movie needing update while it is not released`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            releaseDate = LocalDate.parse("2023-01-15"),
            genres = listOf(Genre.ACTION),
            status = Status.IN_PRODUCTION,
            needsUpdate = true,
        )
        movieRepository.save(storedMovie)

        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(storedMovie.right())

        handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertTrue(movieRepository.findByTmdbId(TmdbId(123))!!.needsUpdate)
    }

    @Test
    fun `should fetch translations when the movie has no descriptions`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            needsUpdate = false,
        )
        movieRepository.save(storedMovie)

        val translations = listOf(
            MovieDescription(null, TmdbId(123), Lang.en, Title("EN Title"), Overview("EN Overview"))
        )
        whenever(tmdbClient.movieTranslations(TmdbId(123), Title("Stored Movie"))).thenReturn(translations.right())

        handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertEquals(1, movieDescriptionRepository.findAllByTmdbId(TmdbId(123)).size)
    }

    @Test
    fun `should not fetch translations when the movie already has descriptions`() {
        val storedMovie = MovieFactory.aMovie(
            id = 123,
            tmdbId = 123,
            originalTitle = "Stored Movie",
            needsUpdate = false,
        )
        movieRepository.save(storedMovie)
        movieDescriptionRepository.saveAll(listOf(
            MovieDescription(null, TmdbId(123), Lang.en, Title("EN Title"), Overview("EN Overview"))
        ))

        handler.handle(RefreshMovieMetadata(TmdbId(123)))

        verify(tmdbClient, never()).movieTranslations(any(), any())
    }

    @Test
    fun `should return error when tmdb fails`() {
        whenever(tmdbClient.movieDetails(TmdbId(123))).thenReturn(TmdbError.MovieNotFound.left())

        val result = handler.handle(RefreshMovieMetadata(TmdbId(123)))

        assertTrue(result.isLeft())
    }
}
