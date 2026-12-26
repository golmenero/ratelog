package org.ratelog.alert.count

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.alert.AlertCount
import org.ratelog.alert.AlertRepository
import org.ratelog.user.User
import org.springframework.stereotype.Service

sealed interface GetAlertCountError

data class GetAlertCountQuery(
    val userId: User.Id,
)

@Service
class GetAlertCountHandler(
    private val alertRepository: AlertRepository,
) {
    fun handle(query: GetAlertCountQuery): Either<GetAlertCountError, AlertCount> = either {
        AlertCount(alertRepository.countByUserId(query.userId))
    }
}
