package org.ratelog.movie.refresh

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.TmdbId
import org.ratelog.movie.Movie
import org.ratelog.movie.MovieDescriptionRepository
import org.ratelog.movie.MovieRepository
import org.ratelog.movie.withResolvedUpdateFlag
import org.ratelog.tmdb.TmdbClient
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

data class RefreshMovieMetadata(
    val tmdbId: TmdbId,
)

data class RefreshMovieMetadataResult(
    val movie: Movie,
)

interface RefreshMovieMetadataHandlerError {
    data object MovieNotFound : RefreshMovieMetadataHandlerError
}

@Component
class RefreshMovieMetadataHandler(
    private val tmdbClient: TmdbClient,
    private val movieRepository: MovieRepository,
    private val movieDescriptionRepository: MovieDescriptionRepository,
) {
    @Transactional
    fun handle(command: RefreshMovieMetadata): Either<RefreshMovieMetadataHandlerError, RefreshMovieMetadataResult> = either {
        val storedMovie = movieRepository.findByTmdbId(command.tmdbId)

        val movie = storedMovie
            ?.takeIf { !it.needsUpdate }
            ?: tmdbClient.movieDetails(command.tmdbId)
                .bind()
                .let { tmdb -> movieRepository.save(tmdb.copy(id = storedMovie?.id).withResolvedUpdateFlag()) }

        if (!movieDescriptionRepository.existsAnyByTmdbId(movie.tmdbId)) {
            tmdbClient.movieTranslations(movie.tmdbId, movie.originalTitle).fold(
                { },
                { movieDescriptionRepository.saveAll(it) }
            )
        }

        RefreshMovieMetadataResult(movie)
    }
}
