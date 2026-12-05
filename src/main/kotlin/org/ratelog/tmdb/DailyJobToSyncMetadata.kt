package org.ratelog.tmdb

import org.ratelog.movie.Movie
import org.ratelog.movie.MovieDescriptionRepository
import org.ratelog.movie.MovieRepository
import org.ratelog.movie.withResolvedUpdateFlag
import org.ratelog.tvshow.TvDescriptionRepository
import org.ratelog.tvshow.TvSeason
import org.ratelog.tvshow.TvSeasonInfo
import org.ratelog.tvshow.TvSeasonRepository
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.TvShowRepository
import org.ratelog.tvshow.withResolvedUpdateFlag
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Service
class DailyJobToSyncMetadata(
    private val tmdbClient: TmdbClient,
    private val tvShowRepository: TvShowRepository,
    private val movieRepository: MovieRepository,
    private val tvDescriptionRepository: TvDescriptionRepository,
    private val movieDescriptionRepository: MovieDescriptionRepository,
    private val tvSeasonRepository: TvSeasonRepository,
) {
    private val logger = LoggerFactory.getLogger(DailyJobToSyncMetadata::class.java)

    private val concurrencyLimit = 10

    @Scheduled(cron = "0 28 22 4 12 *")
    fun sync() {
        logger.info("DailyJobToSyncMetadata started")
        try {
            Executors.newFixedThreadPool(concurrencyLimit).use { executor ->
                syncTvShows(executor)
                syncMovies(executor)
            }
            logger.info("DailyJobToSyncMetadata completed successfully")
        } catch (e: Exception) {
            logger.error("DailyJobToSyncMetadata failed", e)
        }
    }

    private fun syncTvShows(executor: ExecutorService) {
        val showsToSync = tvShowRepository.findTvShowsToUpdate()

        val futures = showsToSync.map { show ->
            executor.submit { syncTvShow(show) }
        }

        futures.forEach { it.get() }
    }

    private fun syncMovies(executor: ExecutorService) {
        val moviesToSync = movieRepository.findMoviesToUpdate()

        val futures = moviesToSync.map { movie ->
            executor.submit { syncMovie(movie) }
        }

        futures.forEach { it.get() }
    }

    private fun syncTvShow(show: TvShow) {
        try {
            tmdbClient.tvShowDetailsWithSeasons(show.tmdbId)
                .fold(
                    { err -> logger.error("Failed to sync TV show: $err") },
                    { details ->
                        show.id?.let { id ->
                            tvShowRepository.save(details.show.copy(id = id).withResolvedUpdateFlag())
                        }
                        saveTvSeasons(show, details.seasons)
                    }
                )

            if (!tvDescriptionRepository.existsAnyByTmdbId(show.tmdbId)) {
                tmdbClient.tvTranslations(show.tmdbId, show.originalName)
                    .fold(
                        { err -> logger.error("Failed to sync TV translations: $err") },
                        { tvDescriptionRepository.saveAll(it) }
                    )
            }
        } catch (e: Exception) {
            logger.error("Error syncing TV show", e)
        }
    }

    private fun saveTvSeasons(show: TvShow, seasons: List<TvSeasonInfo>) {
        val showId = show.id ?: return

        tvSeasonRepository.saveAll(
            seasons.map { season ->
                TvSeason(
                    id = null,
                    tvShowId = showId,
                    seasonNumber = season.seasonNumber,
                    episodeCount = season.episodeCount,
                )
            }
        )
    }

    private fun syncMovie(movie: Movie) {
        try {
            tmdbClient.movieDetails(movie.tmdbId)
                .fold(
                    { err -> logger.error("Failed to sync movie: $err") },
                    { details ->
                        movie.id?.let { id ->
                            movieRepository.save(details.copy(id = id).withResolvedUpdateFlag())
                        }
                    }
                )

            if (!movieDescriptionRepository.existsAnyByTmdbId(movie.tmdbId)) {
                tmdbClient.movieTranslations(movie.tmdbId, movie.originalTitle)
                    .fold(
                        { err -> logger.error("Failed to sync movie translations: $err") },
                        { movieDescriptionRepository.saveAll(it) }
                    )
            }
        } catch (e: Exception) {
            logger.error("Error syncing movie", e)
        }
    }
}
