package org.ratelog.alert.delete

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.alert.Alert
import org.ratelog.test.AlertFactory
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.user.User

class DeleteAlertHandlerTest {

    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: DeleteAlertHandler

    @BeforeEach
    fun setUp() {
        alertRepository = InMemoryAlertRepository()
        handler = DeleteAlertHandler(alertRepository)
    }

    @Test
    fun `given an existing alert when its owner deletes it then the alert is removed`() {
        // Given
        val alert = alertRepository.saveAll(
            listOf(AlertFactory.anAlert(userId = User.Id(1), actorId = User.Id(2)))
        ).first()

        // When
        val result = handler.handle(DeleteAlertCommand(alert.id!!, User.Id(1)))

        // Then
        assertTrue(result.isRight())
        assertNull(alertRepository.findById(alert.id))
    }

    @Test
    fun `given a missing alert when deleting it then alert not found is returned`() {
        // When
        val result = handler.handle(DeleteAlertCommand(Alert.Id(999), User.Id(1)))

        // Then
        assertTrue(result.isLeft())
        assertEquals(DeleteAlertError.AlertNotFound, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `given an alert of another user when deleting it then not owner is returned and alert remains`() {
        // Given
        val alert = alertRepository.saveAll(
            listOf(AlertFactory.anAlert(userId = User.Id(1), actorId = User.Id(2)))
        ).first()

        // When
        val result = handler.handle(DeleteAlertCommand(alert.id!!, User.Id(3)))

        // Then
        assertTrue(result.isLeft())
        assertEquals(DeleteAlertError.NotOwner, result.fold({ it }, { fail("Should not return success") }))
        assertNotNull(alertRepository.findById(alert.id))
    }
}
