package org.ratelog.movie

import org.ratelog.Genre
import org.ratelog.Status
import org.ratelog.Title
import org.ratelog.TmdbId
import org.ratelog.Url
import org.ratelog.user.User
import java.time.LocalDate

data class Movie(
    val id: Id?,
    val tmdbId: TmdbId,
    val originalTitle: Title,
    val releaseDate: LocalDate?,
    val releaseYear: Int?,
    val posterPath: Url?,
    val tmdbVoteAverage: Double?,
    val genres: List<Genre>,
    val status: Status?,
    val needsUpdate: Boolean = true,
) {
    data class Id(val value: Long)

    val isFinal: Boolean
        get() = status == Status.RELEASED || status == Status.CANCELED
}

fun Movie.withResolvedUpdateFlag(): Movie = copy(needsUpdate = !isFinal)

interface MovieRepository {
    fun findById(id: Movie.Id): Movie?
    fun findByTmdbId(tmdbId: TmdbId): Movie?
    fun save(movie: Movie): Movie
    fun findFollowedMovies(userId: User.Id): List<Movie>
    fun findFollowedMoviesWithoutRating(userId: User.Id): List<Movie>
    fun findMoviesToUpdate(): List<Movie>
    fun isFollowed(userId: User.Id, movieId: Movie.Id): Boolean
    fun toggleFollow(userId: User.Id, movieId: Movie.Id)
}
