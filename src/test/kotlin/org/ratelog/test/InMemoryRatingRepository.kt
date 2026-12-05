package org.ratelog.test

import org.ratelog.Rank
import org.ratelog.ReleaseYear
import org.ratelog.movie.Movie
import org.ratelog.movie.MovieRepository
import org.ratelog.movie.rating.Rating
import org.ratelog.movie.rating.RatingRepository
import org.ratelog.user.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryRatingRepository(
    private val movieRepository: MovieRepository? = null,
) : RatingRepository {
    private val store = ConcurrentHashMap<Rating.Id, Rating>()
    private val idGenerator = AtomicLong(1)

    override fun findByMovieIdAndUserId(movieId: Movie.Id, userId: User.Id): Rating? =
        store.values.find { it.movieId == movieId && it.userId == userId }

    override fun findRankedByUserIdWithFilters(
        userId: User.Id,
        genreId: String?,
        limit: Int,
        name: String?,
        ratingCategory: String?,
        releaseYear: ReleaseYear?
    ): List<Pair<Rank, Rating>> =
        store.values
            .filter { it.userId == userId }
            .filter { matchesReleaseYear(it.movieId, releaseYear) }
            .sortedByDescending {
                when (ratingCategory) {
                    "directing" -> it.directing.value
                    "cinematography" -> it.cinematography.value
                    "acting" -> it.acting.value
                    "soundtrack" -> it.soundtrack.value
                    "screenplay" -> it.screenplay.value
                    else -> it.score?.value ?: 0.0
                }
            }
            .take(limit)
            .mapIndexed { index, rating -> Pair(Rank(index + 1), rating) }

    private fun matchesReleaseYear(movieId: Movie.Id, releaseYear: ReleaseYear?): Boolean =
        releaseYear == null || movieRepository?.findById(movieId)?.releaseYear == releaseYear.value

    override fun save(rating: Rating) {
        val ratingToSave = if (rating.id == null) {
            rating.copy(id = Rating.Id(idGenerator.getAndIncrement()))
        } else {
            rating
        }
        store[ratingToSave.id!!] = ratingToSave
    }

    override fun deleteById(ratingId: Rating.Id) {
        store.remove(ratingId)
    }
}
