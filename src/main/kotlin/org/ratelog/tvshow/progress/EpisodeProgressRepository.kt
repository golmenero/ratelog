package org.ratelog.tvshow.progress

import org.ratelog.EpisodeNumber
import org.ratelog.SeasonNumber
import org.ratelog.tvshow.TvShow
import org.ratelog.user.User

data class EpisodeProgress(
    val id: Id?,
    val userId: User.Id,
    val tvShowId: TvShow.Id,
    val seasonNumber: SeasonNumber,
    val episodeNumber: EpisodeNumber,
) {
    data class Id(val value: Long)
}

interface EpisodeProgressRepository {
    fun findByUserIdAndTvShowId(userId: User.Id, tvShowId: TvShow.Id): List<EpisodeProgress>
    fun findByUserIdAndTvShowIdAndSeasonNumber(
        userId: User.Id,
        tvShowId: TvShow.Id,
        seasonNumber: SeasonNumber,
    ): EpisodeProgress?

    fun save(progress: EpisodeProgress): EpisodeProgress
    fun delete(progress: EpisodeProgress)
}
