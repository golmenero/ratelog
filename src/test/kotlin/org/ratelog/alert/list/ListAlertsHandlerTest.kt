package org.ratelog.alert.list

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.alert.AlertType
import org.ratelog.movie.Movie
import org.ratelog.test.AlertFactory
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.test.InMemoryCustomListRepository
import org.ratelog.test.InMemoryMovieRepository
import org.ratelog.test.InMemoryRatingRepository
import org.ratelog.test.InMemoryTvRatingRepository
import org.ratelog.test.InMemoryTvShowRepository
import org.ratelog.test.InMemoryUserRepository
import org.ratelog.test.MovieFactory
import org.ratelog.test.RatingFactory
import org.ratelog.test.TvShowFactory
import org.ratelog.test.UserFactory
import org.ratelog.user.User

class ListAlertsHandlerTest {

    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var userRepository: InMemoryUserRepository
    private lateinit var movieRepository: InMemoryMovieRepository
    private lateinit var tvShowRepository: InMemoryTvShowRepository
    private lateinit var ratingRepository: InMemoryRatingRepository
    private lateinit var tvRatingRepository: InMemoryTvRatingRepository
    private lateinit var customListRepository: InMemoryCustomListRepository
    private lateinit var handler: ListAlertsHandler

    @BeforeEach
    fun setUp() {
        alertRepository = InMemoryAlertRepository()
        userRepository = InMemoryUserRepository()
        movieRepository = InMemoryMovieRepository()
        tvShowRepository = InMemoryTvShowRepository()
        ratingRepository = InMemoryRatingRepository()
        tvRatingRepository = InMemoryTvRatingRepository()
        customListRepository = InMemoryCustomListRepository()
        handler = ListAlertsHandler(
            alertRepository,
            userRepository,
            movieRepository,
            tvShowRepository,
            ratingRepository,
            tvRatingRepository,
            customListRepository,
        )
    }

    @Test
    fun `given alerts when listing them then only the user alerts are returned ordered by date`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        movieRepository.save(MovieFactory.aMovie(id = 1, tmdbId = 550, originalTitle = "Fight Club"))
        ratingRepository.save(
            RatingFactory.aRating(
                id = 1,
                movieId = Movie.Id(1),
                userId = User.Id(1),
                reviewTitle = "Review title",
                reviewText = "Review text",
            )
        )
        alertRepository.saveAll(
            listOf(
                AlertFactory.anAlert(
                    userId = User.Id(2),
                    actorId = User.Id(1),
                    mediaId = 1,
                    createdAtEpochMs = 100,
                ),
                AlertFactory.anAlert(
                    userId = User.Id(2),
                    actorId = User.Id(1),
                    mediaId = 1,
                    createdAtEpochMs = 200,
                ),
                AlertFactory.anAlert(
                    userId = User.Id(1),
                    actorId = User.Id(2),
                    mediaId = 1,
                    createdAtEpochMs = 300,
                ),
            )
        )

        // When
        val result = handler.handle(ListAlertsQuery(User.Id(2)))

        // Then
        assertTrue(result.isRight())
        val alerts = result.fold({ fail("Should not return error") }, { it })
        assertEquals(2, alerts.size)
        assertEquals(200, alerts[0].createdAtEpochMs)
        assertEquals(100, alerts[1].createdAtEpochMs)
        assertEquals("actor", alerts[0].actorUsername)
        assertEquals("Fight Club", alerts[0].mediaTitle)
        assertEquals(550, alerts[0].tmdbId)
        assertEquals(AlertType.review, alerts[0].type)
        assertEquals("Review title", alerts[0].reviewTitle)
        assertEquals("Review text", alerts[0].reviewText)
        assertEquals(5.0, alerts[0].score)
    }

    @Test
    fun `given a tv show review alert and a list item alert when listing them then media season and list data are resolved`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        tvShowRepository.save(TvShowFactory.aTvShow(id = 5, tmdbId = 1399, originalName = "Game of Thrones"))
        val list = customListRepository.save(
            org.ratelog.customlist.CustomList(
                id = null,
                userId = User.Id(1),
                name = org.ratelog.ListName("Favorites"),
                isPublic = true,
                createdAtEpochMs = 1,
            )
        )
        alertRepository.saveAll(
            listOf(
                AlertFactory.anAlert(
                    userId = User.Id(2),
                    actorId = User.Id(1),
                    type = AlertType.review,
                    mediaType = org.ratelog.MediaType.tvshow,
                    mediaId = 5,
                    seasonNumber = 3,
                    createdAtEpochMs = 100,
                ),
                AlertFactory.anAlert(
                    userId = User.Id(2),
                    actorId = User.Id(1),
                    type = AlertType.list_item,
                    mediaType = org.ratelog.MediaType.tvshow,
                    mediaId = 5,
                    listId = list.id!!.value,
                    createdAtEpochMs = 200,
                ),
            )
        )

        // When
        val result = handler.handle(ListAlertsQuery(User.Id(2)))

        // Then
        assertTrue(result.isRight())
        val alerts = result.fold({ fail("Should not return error") }, { it })
        assertEquals(2, alerts.size)
        val reviewAlert = alerts.first { it.type == AlertType.review }
        val listAlert = alerts.first { it.type == AlertType.list_item }
        assertEquals("Game of Thrones", reviewAlert.mediaTitle)
        assertEquals(1399, reviewAlert.tmdbId)
        assertEquals(3, reviewAlert.seasonNumber?.value)
        assertEquals("Favorites", listAlert.listName)
    }
}
