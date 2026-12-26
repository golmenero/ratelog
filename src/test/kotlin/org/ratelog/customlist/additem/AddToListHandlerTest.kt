package org.ratelog.customlist.additem

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.ListName
import org.ratelog.MediaType
import org.ratelog.alert.AlertType
import org.ratelog.alert.create.CreateAlertsHandler
import org.ratelog.customlist.CustomList
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.test.InMemoryCustomListRepository
import org.ratelog.test.InMemoryUserRepository
import org.ratelog.test.UserFactory
import org.ratelog.user.User

class AddToListHandlerTest {

    private lateinit var customListRepository: InMemoryCustomListRepository
    private lateinit var userRepository: InMemoryUserRepository
    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: AddToListHandler

    @BeforeEach
    fun setUp() {
        customListRepository = InMemoryCustomListRepository()
        userRepository = InMemoryUserRepository()
        alertRepository = InMemoryAlertRepository()
        handler = AddToListHandler(customListRepository, CreateAlertsHandler(userRepository, alertRepository))
    }

    @Test
    fun `should add item to list successfully`() {
        val list = customListRepository.save(
            CustomList(
                id = null,
                userId = User.Id(1),
                name = ListName("My List"),
                isPublic = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )

        val command = AddToListCommand(
            listId = list.id!!,
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val updatedList = customListRepository.findById(list.id)!!
        assertEquals(1, updatedList.items.size)
        assertEquals(550L, updatedList.items[0].mediaId)
    }

    @Test
    fun `should return ListNotFound when list does not exist`() {
        val command = AddToListCommand(
            listId = CustomList.Id(999),
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddToListError.ListNotFound, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `should return NotOwner when user is not the owner`() {
        val list = customListRepository.save(
            CustomList(
                id = null,
                userId = User.Id(1),
                name = ListName("My List"),
                isPublic = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )

        val command = AddToListCommand(
            listId = list.id!!,
            userId = User.Id(2),
            mediaId = 550L,
            mediaType = "movie"
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddToListError.NotOwner, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `should return ItemAlreadyInList when item already exists`() {
        val list = customListRepository.save(
            CustomList(
                id = null,
                userId = User.Id(1),
                name = ListName("My List"),
                isPublic = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )

        val command1 = AddToListCommand(
            listId = list.id!!,
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )
        handler.handle(command1)

        val command2 = AddToListCommand(
            listId = list.id,
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )

        val result = handler.handle(command2)

        assertTrue(result.isLeft())
        assertEquals(AddToListError.ItemAlreadyInList, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `given a follower when adding an item to a public list then the follower receives a list item alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val list = customListRepository.save(
            CustomList(
                id = null,
                userId = User.Id(1),
                name = ListName("My List"),
                isPublic = true,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        val command = AddToListCommand(
            listId = list.id!!,
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        val alerts = alertRepository.findByUserId(User.Id(2))
        assertEquals(1, alerts.size)
        assertEquals(AlertType.list_item, alerts[0].type)
        assertEquals(MediaType.movie, alerts[0].mediaType)
        assertEquals(550L, alerts[0].mediaId)
        assertEquals(list.id, alerts[0].listId)
        assertEquals(User.Id(1), alerts[0].actorId)
    }

    @Test
    fun `given a follower when adding an item to a private list then no alert is created`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val list = customListRepository.save(
            CustomList(
                id = null,
                userId = User.Id(1),
                name = ListName("My List"),
                isPublic = false,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        val command = AddToListCommand(
            listId = list.id!!,
            userId = User.Id(1),
            mediaId = 550L,
            mediaType = "movie"
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        assertTrue(alertRepository.findByUserId(User.Id(2)).isEmpty())
    }
}
