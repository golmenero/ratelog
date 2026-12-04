package org.ratelog.tvshow.progress

import org.springframework.data.annotation.Id
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Table("episode_progress")
data class EpisodeProgressEntity(
    @Id val id: Long? = null,
    @Column("user_id") val userId: Long,
    @Column("tv_show_id") val tvShowId: Long,
    @Column("season_number") val seasonNumber: Int,
    @Column("episode_number") val episodeNumber: Int,
    @Column("updated_at_epoch_ms") val updatedAtEpochMs: Long,
)

@Repository
interface EpisodeProgressDAO : CrudRepository<EpisodeProgressEntity, Long> {

    @Query(
        """
        SELECT * FROM episode_progress
        WHERE user_id = :userId AND tv_show_id = :tvShowId
        """
    )
    fun findByUserIdAndTvShowId(userId: Long, tvShowId: Long): List<EpisodeProgressEntity>

    @Query(
        """
        SELECT * FROM episode_progress
        WHERE user_id = :userId AND tv_show_id = :tvShowId AND season_number = :seasonNumber
        LIMIT 1
        """
    )
    fun findByUserIdAndTvShowIdAndSeasonNumber(
        userId: Long,
        tvShowId: Long,
        seasonNumber: Int,
    ): EpisodeProgressEntity?
}
