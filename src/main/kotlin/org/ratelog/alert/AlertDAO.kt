package org.ratelog.alert

import org.springframework.data.annotation.Id
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Table("alerts")
data class AlertEntity(
    @Id val id: Long? = null,
    @Column("user_id") val userId: Long,
    @Column("actor_id") val actorId: Long,
    val type: String,
    @Column("media_type") val mediaType: String,
    @Column("media_id") val mediaId: Long,
    @Column("season_number") val seasonNumber: Int? = null,
    @Column("list_id") val listId: Long? = null,
    @Column("created_at_epoch_ms") val createdAtEpochMs: Long,
)

@Repository
interface AlertDAO : CrudRepository<AlertEntity, Long> {
    @Query("SELECT * FROM alerts WHERE user_id = :userId ORDER BY created_at_epoch_ms DESC, id DESC")
    fun findByUserId(userId: Long): List<AlertEntity>

    @Query("SELECT COUNT(*) FROM alerts WHERE user_id = :userId")
    fun countByUserId(userId: Long): Long
}
