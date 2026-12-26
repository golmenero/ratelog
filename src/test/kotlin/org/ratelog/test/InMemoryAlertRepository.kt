package org.ratelog.test

import org.ratelog.alert.Alert
import org.ratelog.alert.AlertRepository
import org.ratelog.user.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryAlertRepository : AlertRepository {
    private val store = ConcurrentHashMap<Alert.Id, Alert>()
    private val idGenerator = AtomicLong(1)

    override fun saveAll(alerts: List<Alert>): List<Alert> = alerts.map { alert ->
        val alertToSave = if (alert.id == null) {
            alert.copy(id = Alert.Id(idGenerator.getAndIncrement()))
        } else {
            alert
        }
        store[alertToSave.id!!] = alertToSave
        alertToSave
    }

    override fun findByUserId(userId: User.Id): List<Alert> =
        store.values
            .filter { it.userId == userId }
            .sortedWith(compareByDescending<Alert> { it.createdAtEpochMs }.thenByDescending { it.id?.value ?: 0 })

    override fun countByUserId(userId: User.Id): Long =
        store.values.count { it.userId == userId }.toLong()

    override fun findById(id: Alert.Id): Alert? = store[id]

    override fun deleteById(id: Alert.Id) {
        store.remove(id)
    }
}
