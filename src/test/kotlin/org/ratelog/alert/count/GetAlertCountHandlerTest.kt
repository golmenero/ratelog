package org.ratelog.alert.count

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.test.AlertFactory
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.user.User

class GetAlertCountHandlerTest {

    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: GetAlertCountHandler

    @BeforeEach
    fun setUp() {
        alertRepository = InMemoryAlertRepository()
        handler = GetAlertCountHandler(alertRepository)
    }

    @Test
    fun `given alerts for different users when counting then only the user alerts are counted`() {
        // Given
        alertRepository.saveAll(
            listOf(
                AlertFactory.anAlert(userId = User.Id(1), actorId = User.Id(3)),
                AlertFactory.anAlert(userId = User.Id(1), actorId = User.Id(3)),
                AlertFactory.anAlert(userId = User.Id(2), actorId = User.Id(3)),
            )
        )

        // When
        val result = handler.handle(GetAlertCountQuery(User.Id(1)))

        // Then
        assertTrue(result.isRight())
        assertEquals(2L, result.fold({ fail("Should not return error") }, { it.value }))
    }

    @Test
    fun `given no alerts when counting then zero is returned`() {
        // When
        val result = handler.handle(GetAlertCountQuery(User.Id(1)))

        // Then
        assertTrue(result.isRight())
        assertEquals(0L, result.fold({ fail("Should not return error") }, { it.value }))
    }
}
