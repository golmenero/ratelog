package org.ratelog.alert

import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.customlist.CustomList
import org.ratelog.user.User
import org.springframework.stereotype.Repository

@Repository
class AlertRepositoryImpl(
    private val alertDAO: AlertDAO,
) : AlertRepository {
    override fun saveAll(alerts: List<Alert>): List<Alert> =
        alerts.map { it.toEntity() }.let(alertDAO::saveAll).map { it.toDomain() }

    override fun findByUserId(userId: User.Id): List<Alert> =
        alertDAO.findByUserId(userId.value).map { it.toDomain() }

    override fun countByUserId(userId: User.Id): Long =
        alertDAO.countByUserId(userId.value)

    override fun findById(id: Alert.Id): Alert? =
        alertDAO.findById(id.value).orElse(null)?.toDomain()

    override fun deleteById(id: Alert.Id) {
        alertDAO.deleteById(id.value)
    }

    private fun AlertEntity.toDomain(): Alert =
        Alert(
            id = id!!.let { Alert.Id(it) },
            userId = userId.let { User.Id(it) },
            actorId = actorId.let { User.Id(it) },
            type = AlertType.valueOf(type),
            mediaType = MediaType.valueOf(mediaType),
            mediaId = mediaId,
            seasonNumber = seasonNumber?.let(::SeasonNumber),
            listId = listId?.let { CustomList.Id(it) },
            createdAtEpochMs = createdAtEpochMs,
        )

    private fun Alert.toEntity(): AlertEntity =
        AlertEntity(
            id = id?.value,
            userId = userId.value,
            actorId = actorId.value,
            type = type.name,
            mediaType = mediaType.name,
            mediaId = mediaId,
            seasonNumber = seasonNumber?.value,
            listId = listId?.value,
            createdAtEpochMs = createdAtEpochMs,
        )
}
