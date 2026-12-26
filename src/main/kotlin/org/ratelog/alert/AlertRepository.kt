package org.ratelog.alert

import org.ratelog.user.User

interface AlertRepository {
    fun saveAll(alerts: List<Alert>): List<Alert>
    fun findByUserId(userId: User.Id): List<Alert>
    fun countByUserId(userId: User.Id): Long
    fun findById(id: Alert.Id): Alert?
    fun deleteById(id: Alert.Id)
}
