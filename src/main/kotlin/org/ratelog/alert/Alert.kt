package org.ratelog.alert

import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.customlist.CustomList
import org.ratelog.user.User

enum class AlertType {
    review, list_item
}

data class Alert(
    val id: Id?,
    val userId: User.Id,
    val actorId: User.Id,
    val type: AlertType,
    val mediaType: MediaType,
    val mediaId: Long,
    val seasonNumber: SeasonNumber? = null,
    val listId: CustomList.Id? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
) {
    data class Id(val value: Long)
}

data class AlertCount(val value: Long)
