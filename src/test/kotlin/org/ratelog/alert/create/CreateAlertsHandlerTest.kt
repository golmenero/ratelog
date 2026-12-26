package org.ratelog.alert.create

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.alert.AlertType
import org.ratelog.customlist.CustomList
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.test.InMemoryUserRepository
import org.ratelog.test.UserFactory
import org.ratelog.user.User

class CreateAlertsHandlerTest {

    private lateinit var userRepository: InMemoryUserRepository
    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: CreateAlertsHandler

    @BeforeEach
    fun setUp() {
        userRepository = InMemoryUserRepository()
        alertRepository = InMemoryAlertRepository()
        handler = CreateAlertsHandler(userRepository, alertRepository)
    }

    @Test
    fun `given an actor with followers when creating alerts then every follower receives an alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower1"))
        userRepository.save(UserFactory.aUser(id = 3, username = "follower2"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        userRepository.toggleFollow(User.Id(3), User.Id(1))

        // When
        val result = handler.handle(
            CreateAlertsCommand(
                actorId = User.Id(1),
                type = AlertType.review,
                mediaType = MediaType.tvshow,
                mediaId = 10,
                seasonNumber = SeasonNumber(2),
            )
        )

        // Then
        assertTrue(result.isRight())
        val follower1Alerts = alertRepository.findByUserId(User.Id(2))
        val follower2Alerts = alertRepository.findByUserId(User.Id(3))
        assertEquals(1, follower1Alerts.size)
        assertEquals(1, follower2Alerts.size)
        assertEquals(AlertType.review, follower1Alerts[0].type)
        assertEquals(MediaType.tvshow, follower1Alerts[0].mediaType)
        assertEquals(10L, follower1Alerts[0].mediaId)
        assertEquals(SeasonNumber(2), follower1Alerts[0].seasonNumber)
        assertEquals(User.Id(1), follower1Alerts[0].actorId)
    }

    @Test
    fun `given an actor without followers when creating alerts then no alerts are stored`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))

        // When
        val result = handler.handle(
            CreateAlertsCommand(
                actorId = User.Id(1),
                type = AlertType.review,
                mediaType = MediaType.movie,
                mediaId = 10,
            )
        )

        // Then
        assertTrue(result.isRight())
        assertTrue(alertRepository.findByUserId(User.Id(1)).isEmpty())
    }

    @Test
    fun `given a list item alert when creating alerts then list id is stored`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))

        // When
        val result = handler.handle(
            CreateAlertsCommand(
                actorId = User.Id(1),
                type = AlertType.list_item,
                mediaType = MediaType.movie,
                mediaId = 10,
                listId = CustomList.Id(7),
            )
        )

        // Then
        assertTrue(result.isRight())
        val alerts = alertRepository.findByUserId(User.Id(2))
        assertEquals(1, alerts.size)
        assertEquals(AlertType.list_item, alerts[0].type)
        assertEquals(CustomList.Id(7), alerts[0].listId)
    }
}
