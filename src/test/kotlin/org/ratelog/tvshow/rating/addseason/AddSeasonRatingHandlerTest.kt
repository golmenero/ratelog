package org.ratelog.tvshow.rating.addseason

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.alert.AlertType
import org.ratelog.alert.create.CreateAlertsHandler
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.test.InMemoryTvRatingRepository
import org.ratelog.test.InMemoryUserRepository
import org.ratelog.test.TvRatingFactory
import org.ratelog.test.TvShowFactory
import org.ratelog.test.UserFactory
import org.ratelog.tvshow.TvShow
import org.ratelog.user.User

class AddSeasonRatingHandlerTest {

    private lateinit var tvRatingRepository: InMemoryTvRatingRepository
    private lateinit var userRepository: InMemoryUserRepository
    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: AddSeasonRatingHandler

    @BeforeEach
    fun setUp() {
        tvRatingRepository = InMemoryTvRatingRepository()
        userRepository = InMemoryUserRepository()
        alertRepository = InMemoryAlertRepository()
        handler = AddSeasonRatingHandler(tvRatingRepository, CreateAlertsHandler(userRepository, alertRepository))
    }

    @Test
    fun `should add season rating successfully when all values are valid`() {
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(6.0),
            acting = org.ratelog.Score(7.0),
            soundtrack = org.ratelog.Score(8.0),
            screenplay = org.ratelog.Score(9.0),
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals(1, savedRating!!.seasonRatings.size)
        assertEquals(7.0, savedRating.score!!.value)
    }

    @Test
    fun `should add multiple season ratings to same show`() {
        val command1 = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = null, reviewText = null
        )
        handler.handle(command1)

        val command2 = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(2),
            userId = User.Id(1),
            directing = org.ratelog.Score(8.0),
            cinematography = org.ratelog.Score(8.0),
            acting = org.ratelog.Score(8.0),
            soundtrack = org.ratelog.Score(8.0),
            screenplay = org.ratelog.Score(8.0),
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command2)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertEquals(2, savedRating!!.seasonRatings.size)
        assertEquals(6.5, savedRating.score!!.value)
    }

    @Test
    fun `should add season rating with review when review is provided`() {
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(6.0),
            acting = org.ratelog.Score(7.0),
            soundtrack = org.ratelog.Score(8.0),
            screenplay = org.ratelog.Score(9.0),
            reviewTitle = "Great season",
            reviewText = "Great season!"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals(1, savedRating!!.seasonRatings.size)
        assertEquals("Great season", savedRating.seasonRatings[0].review!!.title!!.value)
        assertEquals("Great season!", savedRating.seasonRatings[0].review!!.text!!.value)
    }

    @Test
    fun `should sanitize season review by removing HTML tags`() {
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = null,
            reviewText = "<script>alert('xss')</script>Good season"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals("alert('xss')Good season", savedRating!!.seasonRatings[0].review!!.text!!.value)
    }

    @Test
    fun `should allow line breaks in season review text and collapse more than two consecutive`() {
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = null,
            reviewText = "Line1\n\nLine2\n\n\nLine3"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals("Line1\n\nLine2\n\nLine3", savedRating!!.seasonRatings[0].review!!.text!!.value)
    }

    @Test
    fun `should not save season review when review is blank`() {
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = "   ",
            reviewText = "   "
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = tvRatingRepository.findByTvShowIdAndUserId(TvShow.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertNull(savedRating!!.seasonRatings[0].review)
    }

    @Test
    fun `given a follower when adding a season rating with review then the follower receives a review alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(2),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = "Great season",
            reviewText = "Great season!"
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        val alerts = alertRepository.findByUserId(User.Id(2))
        assertEquals(1, alerts.size)
        assertEquals(AlertType.review, alerts[0].type)
        assertEquals(MediaType.tvshow, alerts[0].mediaType)
        assertEquals(1L, alerts[0].mediaId)
        assertEquals(SeasonNumber(2), alerts[0].seasonNumber)
    }

    @Test
    fun `given a follower when adding a season rating without review then the follower also receives a review alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val command = AddSeasonRating(
            tvShowId = TvShow.Id(1),
            seasonNumber = SeasonNumber(1),
            userId = User.Id(1),
            directing = org.ratelog.Score(5.0),
            cinematography = org.ratelog.Score(5.0),
            acting = org.ratelog.Score(5.0),
            soundtrack = org.ratelog.Score(5.0),
            screenplay = org.ratelog.Score(5.0),
            reviewTitle = null,
            reviewText = null
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        assertEquals(1, alertRepository.findByUserId(User.Id(2)).size)
    }
}
