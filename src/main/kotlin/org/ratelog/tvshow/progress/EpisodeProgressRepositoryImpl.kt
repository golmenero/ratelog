package org.ratelog.tvshow.progress

import org.ratelog.EpisodeNumber
import org.ratelog.SeasonNumber
import org.ratelog.tvshow.TvShow
import org.ratelog.user.User
import org.springframework.stereotype.Repository

@Repository
class EpisodeProgressRepositoryImpl(
    private val episodeProgressDAO: EpisodeProgressDAO,
) : EpisodeProgressRepository {

    override fun findByUserIdAndTvShowId(userId: User.Id, tvShowId: TvShow.Id): List<EpisodeProgress> =
        episodeProgressDAO.findByUserIdAndTvShowId(userId.value, tvShowId.value).map { it.toDomain() }

    override fun findByUserIdAndTvShowIdAndSeasonNumber(
        userId: User.Id,
        tvShowId: TvShow.Id,
        seasonNumber: SeasonNumber,
    ): EpisodeProgress? =
        episodeProgressDAO.findByUserIdAndTvShowIdAndSeasonNumber(userId.value, tvShowId.value, seasonNumber.value)
            ?.toDomain()

    override fun save(progress: EpisodeProgress): EpisodeProgress =
        progress.toEntity().let(episodeProgressDAO::save).toDomain()

    override fun delete(progress: EpisodeProgress) {
        progress.id?.let { episodeProgressDAO.deleteById(it.value) }
    }

    private fun EpisodeProgressEntity.toDomain(): EpisodeProgress =
        EpisodeProgress(
            id = id?.let(EpisodeProgress::Id),
            userId = User.Id(userId),
            tvShowId = TvShow.Id(tvShowId),
            seasonNumber = SeasonNumber(seasonNumber),
            episodeNumber = EpisodeNumber(episodeNumber),
        )

    private fun EpisodeProgress.toEntity(): EpisodeProgressEntity =
        EpisodeProgressEntity(
            id = id?.value,
            userId = userId.value,
            tvShowId = tvShowId.value,
            seasonNumber = seasonNumber.value,
            episodeNumber = episodeNumber.value,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
}
