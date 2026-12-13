package org.ratelog.movie.rating

import org.ratelog.Rank
import org.ratelog.ReleaseYear
import org.ratelog.Review
import org.ratelog.ReviewText
import org.ratelog.ReviewTitle
import org.ratelog.Score
import org.ratelog.movie.Movie
import org.ratelog.user.User
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class RatingRepositoryImpl(
        private val ratingDAO: RatingDAO,
    ) : RatingRepository {
    override fun findByMovieIdAndUserId(movieId: Movie.Id, userId: User.Id): Rating? =
        ratingDAO.findFirstByMovieIdAndUserId(movieId.value, userId.value)?.toDomain()

    override fun save(rating: Rating) {
        rating.toEntity().let(ratingDAO::save)
    }

    override fun deleteById(ratingId: Rating.Id) {
        ratingDAO.deleteById(ratingId.value)
    }

    override fun findRankedByUserIdWithFilters(
        userId: User.Id, genreId: String?, limit: Int, name: String?, ratingCategory: String?, releaseYear: ReleaseYear?
    ): List<Pair<Rank, Rating>> =
        ratingDAO.findRankedRows(userId.value, genreId, name, limit, ratingCategory, releaseYear?.value)
            .map { Rank(it.rank.toInt()) to it.toDomain() }

    private fun RatingEntity.toDomain(): Rating {
        return Rating(
            id = id?.let { Rating.Id(it) },
            movieId = movieId.let(Movie::Id),
            userId = userId.let(User::Id),
            directing = Score(directing),
            cinematography = Score(cinematography),
            acting = Score(acting),
            soundtrack = Score(soundtrack),
            screenplay = Score(screenplay),
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            score = score?.let(::Score),
            review = toReview(reviewTitle, reviewText),
        )
    }

    private fun RatedMovieRow.toDomain(): Rating {
        return Rating(
            id = id?.let { Rating.Id(it) },
            movieId = movieId.let(Movie::Id),
            userId = userId.let(User::Id),
            directing = Score(directing),
            cinematography = Score(cinematography),
            acting = Score(acting),
            soundtrack = Score(soundtrack),
            screenplay = Score(screenplay),
            createdAt = Instant.ofEpochMilli(createdAtEpochMs),
            score = score?.let(::Score),
            review = toReview(reviewTitle, reviewText),
        )
    }

    private fun Rating.toEntity(): RatingEntity {
        return RatingEntity(
            id = id?.value,
            movieId = movieId.value,
            userId = userId.value,
            directing = directing.value,
            cinematography = cinematography.value,
            acting = acting.value,
            soundtrack = soundtrack.value,
            screenplay = screenplay.value,
            createdAtEpochMs = createdAt.toEpochMilli(),
            score = score?.value,
            reviewTitle = review?.title?.value,
            reviewText = review?.text?.value,
        )
    }

    private fun toReview(reviewTitle: String?, reviewText: String?): Review? {
        val title = reviewTitle?.takeIf { it.isNotBlank() }?.let(::ReviewTitle)
        val text = reviewText?.takeIf { it.isNotBlank() }?.let(::ReviewText)
        return if (title == null && text == null) null else Review(title, text)
    }
}
