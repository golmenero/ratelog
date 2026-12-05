package org.ratelog.tmdb

import org.ratelog.movie.refresh.RefreshMovieMetadata
import org.ratelog.movie.refresh.RefreshMovieMetadataHandler
import org.ratelog.movie.MovieRepository
import org.ratelog.tvshow.refresh.RefreshTvShowMetadata
import org.ratelog.tvshow.refresh.RefreshTvShowMetadataHandler
import org.ratelog.tvshow.TvShowRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Service
class DailyJobToSyncMetadata(
    private val tvShowRepository: TvShowRepository,
    private val movieRepository: MovieRepository,
    private val refreshTvShowMetadataHandler: RefreshTvShowMetadataHandler,
    private val refreshMovieMetadataHandler: RefreshMovieMetadataHandler,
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
            executor.submit {
                refreshTvShowMetadataHandler.handle(RefreshTvShowMetadata(show.tmdbId))
                    .onLeft { logger.error("Failed to sync TV show ${show.tmdbId.value}: $it") }
            }
        }

        futures.forEach { it.get() }
    }

    private fun syncMovies(executor: ExecutorService) {
        val moviesToSync = movieRepository.findMoviesToUpdate()

        val futures = moviesToSync.map { movie ->
            executor.submit {
                refreshMovieMetadataHandler.handle(RefreshMovieMetadata(movie.tmdbId))
                    .onLeft { logger.error("Failed to sync movie ${movie.tmdbId.value}: $it") }
            }
        }

        futures.forEach { it.get() }
    }
}
