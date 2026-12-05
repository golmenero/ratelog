package org.ratelog.test

import org.ratelog.Rank
import org.ratelog.ReleaseYear
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.TvShowRepository
import org.ratelog.tvshow.rating.TvRating
import org.ratelog.tvshow.rating.TvRatingRepository
import org.ratelog.user.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryTvRatingRepository(
    private val tvShowRepository: TvShowRepository? = null,
) : TvRatingRepository {
    private val store = ConcurrentHashMap<TvRating.Id, TvRating>()
    private val idGenerator = AtomicLong(1)

    override fun findByTvShowIdAndUserId(tvShowId: TvShow.Id, userId: User.Id): TvRating? =
        store.values.find { it.tvShowId == tvShowId && it.userId == userId }

    override fun findRankedByUserIdWithFilters(
        userId: User.Id,
        genreId: String?,
        limit: Int,
        name: String?,
        ratingCategory: String?,
        releaseYear: ReleaseYear?
    ): List<Pair<Rank, TvRating>> =
        store.values
            .filter { it.userId == userId }
            .filter { matchesReleaseYear(it.tvShowId, releaseYear) }
            .sortedByDescending {
                when (ratingCategory) {
                    "directing" -> it.seasonRatings.map { sr -> sr.directing.value }.average()
                    "cinematography" -> it.seasonRatings.map { sr -> sr.cinematography.value }.average()
                    "acting" -> it.seasonRatings.map { sr -> sr.acting.value }.average()
                    "soundtrack" -> it.seasonRatings.map { sr -> sr.soundtrack.value }.average()
                    "screenplay" -> it.seasonRatings.map { sr -> sr.screenplay.value }.average()
                    else -> it.score?.value ?: 0.0
                }
            }
            .take(limit)
            .mapIndexed { index, rating -> Pair(Rank(index + 1), rating) }

    private fun matchesReleaseYear(tvShowId: TvShow.Id, releaseYear: ReleaseYear?): Boolean =
        releaseYear == null || tvShowRepository?.findById(tvShowId)?.firstAirYear == releaseYear.value

    override fun save(rating: TvRating) {
        val ratingToSave = if (rating.id == null) {
            rating.copy(id = TvRating.Id(idGenerator.getAndIncrement()))
        } else {
            rating
        }
        store[ratingToSave.id!!] = ratingToSave
    }

    override fun deleteById(tvRatingId: TvRating.Id) {
        store.remove(tvRatingId)
    }
}
