package org.ratelog.tvshow.refresh

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.TmdbId
import org.ratelog.tvshow.TvDescriptionRepository
import org.ratelog.tvshow.TvSeason
import org.ratelog.tvshow.TvSeasonRepository
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.TvShowRepository
import org.ratelog.tvshow.withResolvedUpdateFlag
import org.ratelog.tmdb.TmdbClient
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

data class RefreshTvShowMetadata(
    val tmdbId: TmdbId,
)

data class RefreshTvShowMetadataResult(
    val show: TvShow,
)

interface RefreshTvShowMetadataHandlerError {
    data object TvShowNotFound : RefreshTvShowMetadataHandlerError
}

@Component
class RefreshTvShowMetadataHandler(
    private val tmdbClient: TmdbClient,
    private val tvShowRepository: TvShowRepository,
    private val tvDescriptionRepository: TvDescriptionRepository,
    private val tvSeasonRepository: TvSeasonRepository,
) {
    @Transactional
    fun handle(command: RefreshTvShowMetadata): Either<RefreshTvShowMetadataHandlerError, RefreshTvShowMetadataResult> = either {
        val storedShow = tvShowRepository.findByTmdbId(command.tmdbId)

        val show = storedShow
            ?.takeIf { !it.needsUpdate }
            ?: tmdbClient.tvShowDetailsWithSeasons(command.tmdbId)
                .bind()
                .let { tmdb ->
                    val savedShow = tvShowRepository.save(tmdb.show.copy(id = storedShow?.id).withResolvedUpdateFlag())
                    val showId = savedShow.id!!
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
                    savedShow
                }

        if (!tvDescriptionRepository.existsAnyByTmdbId(show.tmdbId)) {
            tmdbClient.tvTranslations(show.tmdbId, show.originalName).fold(
                { },
                { tvDescriptionRepository.saveAll(it) }
            )
        }

        RefreshTvShowMetadataResult(show)
    }
}
