package org.ratelog.tvshow

import org.springframework.data.annotation.Id
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Table("tv_seasons")
data class TvSeasonEntity(
    @Id val id: Long? = null,
    @Column("tv_show_id") val tvShowId: Long,
    @Column("season_number") val seasonNumber: Int,
    @Column("episode_count") val episodeCount: Int,
)

@Repository
interface TvSeasonDAO : CrudRepository<TvSeasonEntity, Long> {

    @Query(
        """
        SELECT * FROM tv_seasons
        WHERE tv_show_id = :tvShowId
        ORDER BY season_number
        """
    )
    fun findByTvShowId(tvShowId: Long): List<TvSeasonEntity>

    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM tv_seasons WHERE tv_show_id = :tvShowId)
        """
    )
    fun existsAnyByTvShowId(tvShowId: Long): Boolean
}
