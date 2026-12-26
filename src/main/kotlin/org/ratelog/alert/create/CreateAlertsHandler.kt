package org.ratelog.alert.create

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.alert.Alert
import org.ratelog.alert.AlertRepository
import org.ratelog.alert.AlertType
import org.ratelog.customlist.CustomList
import org.ratelog.user.User
import org.ratelog.user.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class CreateAlertsCommand(
    val actorId: User.Id,
    val type: AlertType,
    val mediaType: MediaType,
    val mediaId: Long,
    val seasonNumber: SeasonNumber? = null,
    val listId: CustomList.Id? = null,
)

@Service
class CreateAlertsHandler(
    private val userRepository: UserRepository,
    private val alertRepository: AlertRepository,
) {
    @Transactional
    fun handle(command: CreateAlertsCommand): Either<Nothing, Unit> = either {
        val now = System.currentTimeMillis()
        userRepository.findFollowersByUserId(command.actorId)
            .filter { it.id != command.actorId }
            .map { follower ->
                Alert(
                    id = null,
                    userId = follower.id!!,
                    actorId = command.actorId,
                    type = command.type,
                    mediaType = command.mediaType,
                    mediaId = command.mediaId,
                    seasonNumber = command.seasonNumber,
                    listId = command.listId,
                    createdAtEpochMs = now,
                )
            }
            .let(alertRepository::saveAll)
            .let { }
    }
}
