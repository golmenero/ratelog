package org.ratelog.tvshow

import org.ratelog.EpisodeCount
import org.ratelog.SeasonNumber
import org.springframework.stereotype.Repository

@Repository
class TvSeasonRepositoryImpl(
    private val tvSeasonDAO: TvSeasonDAO,
) : TvSeasonRepository {

    override fun findByTvShowId(tvShowId: TvShow.Id): List<TvSeason> =
        tvSeasonDAO.findByTvShowId(tvShowId.value).map { it.toDomain() }

    override fun existsAnyByTvShowId(tvShowId: TvShow.Id): Boolean =
        tvSeasonDAO.existsAnyByTvShowId(tvShowId.value)

    override fun saveAll(seasons: List<TvSeason>) {
        if (seasons.isEmpty()) return

        val existing = tvSeasonDAO.findByTvShowId(seasons.first().tvShowId.value)
            .associateBy { it.seasonNumber }

        val entities = seasons.map { season ->
            season.copy(
                id = existing[season.seasonNumber.value]?.id?.let(TvSeason::Id)
            ).toEntity()
        }

        tvSeasonDAO.saveAll(entities)
    }

    private fun TvSeasonEntity.toDomain(): TvSeason =
        TvSeason(
            id = id?.let(TvSeason::Id),
            tvShowId = TvShow.Id(tvShowId),
            seasonNumber = SeasonNumber(seasonNumber),
            episodeCount = EpisodeCount(episodeCount),
        )

    private fun TvSeason.toEntity(): TvSeasonEntity =
        TvSeasonEntity(
            id = id?.value,
            tvShowId = tvShowId.value,
            seasonNumber = seasonNumber.value,
            episodeCount = episodeCount.value,
        )
}
