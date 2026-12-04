package org.ratelog.tvshow.progress.updateepisode

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import org.ratelog.EpisodeNumber
import org.ratelog.SeasonNumber
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.TvSeasonRepository
import org.ratelog.tvshow.progress.EpisodeProgress
import org.ratelog.tvshow.progress.EpisodeProgressRepository
import org.ratelog.user.User
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

data class UpdateEpisodeProgress(
    val userId: User.Id,
    val tvShowId: TvShow.Id,
    val seasonNumber: SeasonNumber,
    val delta: Int,
)

@Component
class UpdateEpisodeProgressHandler(
    private val episodeProgressRepository: EpisodeProgressRepository,
    private val tvSeasonRepository: TvSeasonRepository,
) {
    @Transactional
    fun handle(command: UpdateEpisodeProgress): Either<UpdateEpisodeProgressHandlerError, Int> = either {
        ensure(command.delta == 1 || command.delta == -1) { UpdateEpisodeProgressHandlerError.InvalidDelta }

        val current = episodeProgressRepository.findByUserIdAndTvShowIdAndSeasonNumber(
            command.userId,
            command.tvShowId,
            command.seasonNumber,
        )

        val maxEpisode = tvSeasonRepository.findByTvShowId(command.tvShowId)
            .firstOrNull { it.seasonNumber == command.seasonNumber }
            ?.episodeCount
            ?.value

        val currentEpisode = current?.episodeNumber?.value ?: FIRST_EPISODE
        val newEpisode = (currentEpisode + command.delta).coerceIn(FIRST_EPISODE, maxEpisode ?: Int.MAX_VALUE)

        when {
            newEpisode == currentEpisode -> Unit
            newEpisode == FIRST_EPISODE -> current?.let(episodeProgressRepository::delete)
            else -> EpisodeProgress(
                id = current?.id,
                userId = command.userId,
                tvShowId = command.tvShowId,
                seasonNumber = command.seasonNumber,
                episodeNumber = EpisodeNumber(newEpisode),
            ).let(episodeProgressRepository::save)
        }

        newEpisode
    }

    companion object {
        const val FIRST_EPISODE = 1
    }
}
