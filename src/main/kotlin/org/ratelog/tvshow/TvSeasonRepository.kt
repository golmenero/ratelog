package org.ratelog.tvshow

import org.ratelog.EpisodeCount
import org.ratelog.SeasonNumber

data class TvSeason(
    val id: Id?,
    val tvShowId: TvShow.Id,
    val seasonNumber: SeasonNumber,
    val episodeCount: EpisodeCount,
) {
    data class Id(val value: Long)
}

data class TvSeasonInfo(
    val seasonNumber: SeasonNumber,
    val episodeCount: EpisodeCount,
)

interface TvSeasonRepository {
    fun findByTvShowId(tvShowId: TvShow.Id): List<TvSeason>
    fun existsAnyByTvShowId(tvShowId: TvShow.Id): Boolean
    fun saveAll(seasons: List<TvSeason>)
}
