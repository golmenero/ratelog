package org.ratelog.test

import org.ratelog.*
import org.ratelog.alert.Alert
import org.ratelog.alert.AlertType
import org.ratelog.movie.Movie
import org.ratelog.movie.rating.Rating
import org.ratelog.tvshow.TvSeason
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.rating.SeasonRating
import org.ratelog.tvshow.rating.TvRating
import org.ratelog.tmdb.TmdbGenreResponse
import org.ratelog.tmdb.TmdbMovieResponse
import org.ratelog.tmdb.TmdbTvSeasonResponse
import org.ratelog.tmdb.TmdbTvShowResponse
import org.ratelog.user.User
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

private fun toReview(reviewTitle: String?, reviewText: String?): Review? {
    val title = reviewTitle?.takeIf { it.isNotBlank() }?.let(::ReviewTitle)
    val text = reviewText?.takeIf { it.isNotBlank() }?.let(::ReviewText)
    return if (title == null && text == null) null else Review(title, text)
}

object UserFactory {
    private val idGenerator = AtomicLong(1)

    fun aUser(
        id: Long? = null,
        username: String = "user${idGenerator.getAndIncrement()}",
        email: String = "user${idGenerator.getAndIncrement()}@example.com",
        passwordHash: String = "encoded_password",
        createdAtEpochMs: Long = System.currentTimeMillis(),
        lang: Lang = Lang.en,
        metadataLang: Lang = Lang.en,
        role: Role = Role.USER,
    ) = User(
        id = id?.let { User.Id(it) },
        username = Username(username),
        email = Email(email),
        passwordHash = passwordHash,
        createdAtEpochMs = createdAtEpochMs,
        lang = lang,
        metadataLang = metadataLang,
        role = role,
    )
}

object MovieFactory {
    private val idGenerator = AtomicLong(1)

    fun aMovie(
        id: Long? = null,
        tmdbId: Int = idGenerator.getAndIncrement().toInt(),
        originalTitle: String,
        releaseDate: LocalDate? = LocalDate.now().minusDays(1),
        releaseYear: Int? = null,
        posterPath: String? = null,
        tmdbVoteAverage: Double? = null,
        genres: List<Genre> = emptyList(),
        status: Status? = null,
        needsUpdate: Boolean = true,
    ) = Movie(
        id = id?.let { Movie.Id(it) },
        tmdbId = TmdbId(tmdbId),
        originalTitle = Title(originalTitle),
        releaseDate = releaseDate,
        releaseYear = releaseYear,
        posterPath = posterPath?.let { Url(it) },
        tmdbVoteAverage = tmdbVoteAverage,
        genres = genres,
        status = status,
        needsUpdate = needsUpdate,
    )
}

object TvShowFactory {
    private val idGenerator = AtomicLong(1)

    fun aTvShow(
        id: Long? = null,
        tmdbId: Int = idGenerator.getAndIncrement().toInt(),
        originalName: String,
        firstAirDate: LocalDate? = null,
        firstAirYear: Int? = null,
        posterPath: String? = null,
        tmdbVoteAverage: Double? = null,
        genres: List<Genre> = emptyList(),
        status: Status? = null,
        lastSeasonNumber: Int? = 3,
        lastSeasonAirDate: LocalDate? = LocalDate.now().minusDays(1),
        nextSeasonAirDate: LocalDate? = null,
        needsUpdate: Boolean = true,
    ) = TvShow(
        id = id?.let { TvShow.Id(it) },
        tmdbId = TmdbId(tmdbId),
        originalName = Title(originalName),
        firstAirDate = firstAirDate,
        firstAirYear = firstAirYear,
        posterPath = posterPath?.let { Url(it) },
        tmdbVoteAverage = tmdbVoteAverage,
        genres = genres,
        status = status,
        lastSeasonNumber = lastSeasonNumber,
        lastSeasonAirDate = lastSeasonAirDate,
        nextSeasonAirDate = nextSeasonAirDate,
        needsUpdate = needsUpdate,
    )
}

object TvSeasonFactory {
    private val idGenerator = AtomicLong(1)

    fun aSeason(
        id: Long? = null,
        tvShowId: TvShow.Id,
        seasonNumber: Int = 1,
        episodeCount: Int = 10,
    ) = TvSeason(
        id = id?.let { TvSeason.Id(it) },
        tvShowId = tvShowId,
        seasonNumber = SeasonNumber(seasonNumber),
        episodeCount = EpisodeCount(episodeCount),
    )
}

object AlertFactory {
    fun anAlert(
        id: Long? = null,
        userId: User.Id,
        actorId: User.Id,
        type: AlertType = AlertType.review,
        mediaType: MediaType = MediaType.movie,
        mediaId: Long = 1,
        seasonNumber: Int? = null,
        listId: Long? = null,
        createdAtEpochMs: Long = System.currentTimeMillis(),
    ) = Alert(
        id = id?.let { Alert.Id(it) },
        userId = userId,
        actorId = actorId,
        type = type,
        mediaType = mediaType,
        mediaId = mediaId,
        seasonNumber = seasonNumber?.let(::SeasonNumber),
        listId = listId?.let { org.ratelog.customlist.CustomList.Id(it) },
        createdAtEpochMs = createdAtEpochMs,
    )
}

object RatingFactory {
    private val idGenerator = AtomicLong(1)

    fun aRating(
        id: Long? = null,
        movieId: Movie.Id,
        userId: User.Id,
        directing: Double = 5.0,
        cinematography: Double = 5.0,
        acting: Double = 5.0,
        soundtrack: Double = 5.0,
        screenplay: Double = 5.0,
        createdAt: Instant = Instant.now(),
        reviewTitle: String? = null,
        reviewText: String? = null,
    ) = Rating(
        id = id?.let { Rating.Id(it) },
        movieId = movieId,
        userId = userId,
        directing = Score(directing),
        cinematography = Score(cinematography),
        acting = Score(acting),
        soundtrack = Score(soundtrack),
        screenplay = Score(screenplay),
        createdAt = createdAt,
        score = Score((directing + cinematography + acting + soundtrack + screenplay) / 5.0),
        review = toReview(reviewTitle, reviewText)
    )
}

object TvRatingFactory {
    private val idGenerator = AtomicLong(1)

    fun aTvRating(
        id: Long? = null,
        tvShowId: TvShow.Id,
        userId: User.Id,
        seasonRatings: List<SeasonRating> = emptyList(),
        createdAt: Instant = Instant.now()
    ): TvRating {
        val score = if (seasonRatings.isEmpty()) null
        else Score(seasonRatings.map { it.score.value }.average())
        return TvRating(
            id = id?.let { TvRating.Id(it) },
            tvShowId = tvShowId,
            userId = userId,
            seasonRatings = seasonRatings,
            createdAt = createdAt,
            score = score
        )
    }

    fun aSeasonRating(
        id: Long? = null,
        tvShowId: TvShow.Id,
        seasonNumber: Int,
        userId: User.Id,
        directing: Double = 5.0,
        cinematography: Double = 5.0,
        acting: Double = 5.0,
        soundtrack: Double = 5.0,
        screenplay: Double = 5.0,
        createdAt: Instant = Instant.now(),
        reviewTitle: String? = null,
        reviewText: String? = null,
    ) = SeasonRating(
        id = id?.let { SeasonRating.Id(it) },
        tvShowId = tvShowId,
        seasonNumber = SeasonNumber(seasonNumber),
        userId = userId,
        directing = Score(directing),
        cinematography = Score(cinematography),
        acting = Score(acting),
        soundtrack = Score(soundtrack),
        screenplay = Score(screenplay),
        score = Score((directing + cinematography + acting + soundtrack + screenplay) / 5.0),
        createdAt = createdAt,
        review = toReview(reviewTitle, reviewText)
    )
}