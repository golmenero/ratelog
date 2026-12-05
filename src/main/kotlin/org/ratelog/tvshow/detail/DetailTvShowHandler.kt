package org.ratelog.tvshow.detail

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.Genre
import org.ratelog.Lang
import org.ratelog.TmdbId
import org.ratelog.WatchProviders
import org.ratelog.WatchRegion
import org.ratelog.customlist.CustomList
import org.ratelog.customlist.CustomListRepository
import org.ratelog.tvshow.TvDescriptionRepository
import org.ratelog.tvshow.TvSeason
import org.ratelog.tvshow.TvSeasonRepository
import org.ratelog.tvshow.TvShowRepository
import org.ratelog.tvshow.progress.EpisodeProgressRepository
import org.ratelog.tvshow.withResolvedUpdateFlag
import org.ratelog.tmdb.TmdbClient
import org.ratelog.tvshow.rating.TvRatingRepository
import org.ratelog.user.User
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

data class GetTvShowDetail(
    val userId: User.Id,
    val tmdbId: TmdbId,
    val lang: Lang,
    )

data class GetTvShowDetailResult(
    val id: Long,
    val tmdbId: Int,
    val title: String,
    val originalTitle: String,
    val overview: String?,
    val releaseDate: String?,
    val firstAirYear: Int?,
    val posterPath: String?,
    val tmdbVoteAverage: Double?,
    val genres: List<Genre>,
    val status: String?,
    val lastSeasonNumber: Int?,
    val lastSeasonAirDate: String?,
    val nextSeasonAirDate: String?,
    val seasons: List<SeasonInfo>,
    val overallScore: Double?,
    val isRated: Boolean,
    val isFollowed: Boolean,
    val userLists: List<CustomList>,
    val watchProviders: WatchProviders?,
)

data class SeasonInfo(
    val seasonNumber: Int,
    val episodeCount: Int?,
    val nextEpisode: Int,
    val rating: SeasonRatingInfo?,
)

data class SeasonRatingInfo(
    val seasonNumber: Int,
    val directing: Double,
    val cinematography: Double,
    val acting: Double,
    val soundtrack: Double,
    val screenplay: Double,
    val score: Double,
    val reviewTitle: String?,
    val reviewText: String?,
)

@Component
class DetailTvShowHandler(
    private val tmdbClient: TmdbClient,
    private val tvShowRepository: TvShowRepository,
    private val tvDescriptionRepository: TvDescriptionRepository,
    private val tvSeasonRepository: TvSeasonRepository,
    private val episodeProgressRepository: EpisodeProgressRepository,
    private val tvRatingRepository: TvRatingRepository,
    private val customListRepository: CustomListRepository,
) {
    @Transactional
    fun handle(query: GetTvShowDetail): Either<DetailTvShowHandlerError, GetTvShowDetailResult> = either {
        val storedShow = query.tmdbId.let(tvShowRepository::findByTmdbId)
        val savedShow = storedShow
            ?.takeIf { !it.needsUpdate }
            ?: tmdbClient.tvShowDetailsWithSeasons(query.tmdbId)
                .mapLeft { DetailTvShowHandlerError.TvShowNotFound }
                .bind()
                .let { tmdb ->
                    val show = tvShowRepository.save(tmdb.show.copy(id = storedShow?.id).withResolvedUpdateFlag())
                    val showId = show.id!!
                    tvSeasonRepository.saveAll(
                        tmdb.seasons.map { season ->
                            TvSeason(
                                id = null,
                                tvShowId = showId,
                                seasonNumber = season.seasonNumber,
                                episodeCount = season.episodeCount,
                            )
                        }
                    )
                    show
                }

        if (!tvDescriptionRepository.existsAnyByTmdbId(savedShow.tmdbId)) {
            tmdbClient.tvTranslations(savedShow.tmdbId, savedShow.originalName).fold(
                { },
                { tvDescriptionRepository.saveAll(it) }
            )
        }

        val showId = savedShow.id!!

        val description = tvDescriptionRepository.findByTmdbIdAndLang(savedShow.tmdbId, query.lang)
        val title = description?.name?.value ?: savedShow.originalName.value
        val overview = description?.overview?.value

        val rating = tvRatingRepository.findByTvShowIdAndUserId(showId, query.userId)
        val isFollowed = tvShowRepository.isFollowed(query.userId, showId)
        val ratingMap = rating?.seasonRatings?.associateBy { it.seasonNumber.value } ?: emptyMap()
        val seasonMetadata = tvSeasonRepository.findByTvShowId(showId).associateBy { it.seasonNumber.value }
        val progressMap = episodeProgressRepository.findByUserIdAndTvShowId(query.userId, showId)
            .associateBy { it.seasonNumber.value }

        val lastSeason = savedShow.lastSeasonNumber ?: 0
        val seasonNumbers = ((1..lastSeason) + seasonMetadata.keys).distinct().sorted()
        val seasons = seasonNumbers
            .map { seasonNumber ->
                val seasonRating = ratingMap[seasonNumber]
                val ratingInfo = seasonRating?.let { sr ->
                    SeasonRatingInfo(
                        seasonNumber = sr.seasonNumber.value,
                        directing = sr.directing.value,
                        cinematography = sr.cinematography.value,
                        acting = sr.acting.value,
                        soundtrack = sr.soundtrack.value,
                        screenplay = sr.screenplay.value,
                        score = sr.score.value,
                        reviewTitle = sr.review?.title?.value,
                        reviewText = sr.review?.text?.value,
                    )
                }
                SeasonInfo(
                    seasonNumber = seasonNumber,
                    episodeCount = seasonMetadata[seasonNumber]?.episodeCount?.value,
                    nextEpisode = progressMap[seasonNumber]?.episodeNumber?.value ?: 1,
                    rating = ratingInfo,
                )
            }

        val userLists = customListRepository.findByUserId(query.userId)
        val watchProviders = tmdbClient.tvWatchProviders(savedShow.tmdbId, WatchRegion.fromLang(query.lang)).getOrNull()

        GetTvShowDetailResult(
            id = showId.value,
            tmdbId = savedShow.tmdbId.value,
            title = title,
            originalTitle = savedShow.originalName.value,
            overview = overview,
            releaseDate = savedShow.firstAirDate?.toString(),
            firstAirYear = savedShow.firstAirYear,
            posterPath = savedShow.posterPath?.value,
            tmdbVoteAverage = savedShow.tmdbVoteAverage,
            genres = savedShow.genres,
            status = savedShow.status?.value,
            lastSeasonNumber = savedShow.lastSeasonNumber,
            lastSeasonAirDate = savedShow.lastSeasonAirDate?.toString(),
            nextSeasonAirDate = savedShow.nextSeasonAirDate?.toString(),
            seasons = seasons,
            overallScore = rating?.score?.value,
            isRated = rating != null,
            isFollowed = isFollowed,
            userLists = userLists,
            watchProviders = watchProviders,
        )
    }
}
