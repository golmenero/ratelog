package org.ratelog.alert.delete

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.alert.Alert
import org.ratelog.alert.AlertRepository
import org.ratelog.user.User
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

sealed interface DeleteAlertError {
    data object AlertNotFound : DeleteAlertError
    data object NotOwner : DeleteAlertError
}

data class DeleteAlertCommand(
    val alertId: Alert.Id,
    val userId: User.Id,
)

@Service
class DeleteAlertHandler(
    private val alertRepository: AlertRepository,
) {
    @Transactional
    fun handle(command: DeleteAlertCommand): Either<DeleteAlertError, Unit> = either {
        val alert = alertRepository.findById(command.alertId)
            ?: raise(DeleteAlertError.AlertNotFound)

        if (alert.userId != command.userId) {
            raise(DeleteAlertError.NotOwner)
        }

        alertRepository.deleteById(command.alertId)
    }
}
