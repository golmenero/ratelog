package org.ratelog.movie.rating.add

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.ratelog.MediaType
import org.ratelog.alert.AlertType
import org.ratelog.alert.create.CreateAlertsHandler
import org.ratelog.movie.Movie
import org.ratelog.movie.rating.Rating
import org.ratelog.test.InMemoryAlertRepository
import org.ratelog.test.InMemoryRatingRepository
import org.ratelog.test.InMemoryUserRepository
import org.ratelog.test.RatingFactory
import org.ratelog.test.UserFactory
import org.ratelog.user.User
import java.time.Instant

class AddRatingHandlerTest {

    private lateinit var ratingRepository: InMemoryRatingRepository
    private lateinit var userRepository: InMemoryUserRepository
    private lateinit var alertRepository: InMemoryAlertRepository
    private lateinit var handler: AddRatingHandler

    @BeforeEach
    fun setUp() {
        ratingRepository = InMemoryRatingRepository()
        userRepository = InMemoryUserRepository()
        alertRepository = InMemoryAlertRepository()
        handler = AddRatingHandler(ratingRepository, CreateAlertsHandler(userRepository, alertRepository))
    }

    @Test
    fun `should add rating successfully when all values are valid`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 6.0,
            acting = 7.0,
            soundtrack = 8.0,
            screenplay = 9.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = ratingRepository.findByMovieIdAndUserId(Movie.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals(7.0, savedRating!!.score!!.value)
    }

    @Test
    fun `should return InvalidRatingValue when directing is out of range`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = -1.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddRatingHandlerError.InvalidRatingValue, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `should return InvalidRatingValue when cinematography is out of range`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 11.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
    }

    @Test
    fun `should return InvalidRatingValue when acting is out of range`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = -0.5,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
    }

    @Test
    fun `should return InvalidRatingValue when soundtrack is out of range`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 15.0,
            screenplay = 5.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
    }

    @Test
    fun `should return InvalidRatingValue when screenplay is out of range`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = -1.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
    }

    @Test
    fun `should return RatingAlreadyExists when rating already exists for movie and user`() {
        val existingRating = RatingFactory.aRating(
            id = 1,
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            createdAt = Instant.now(),
            reviewTitle = null, reviewText = null
        )
        ratingRepository.save(existingRating)

        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 7.0,
            cinematography = 7.0,
            acting = 7.0,
            soundtrack = 7.0,
            screenplay = 7.0,
            reviewTitle = null, reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddRatingHandlerError.RatingAlreadyExists, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `should add rating with review when review is provided`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 6.0,
            acting = 7.0,
            soundtrack = 8.0,
            screenplay = 9.0,
            reviewTitle = "Great movie",
            reviewText = "Great movie!"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = ratingRepository.findByMovieIdAndUserId(Movie.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals("Great movie", savedRating!!.review!!.title!!.value)
        assertEquals("Great movie!", savedRating.review.text!!.value)
    }

    @Test
    fun `should sanitize review by removing HTML tags`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null,
            reviewText = "<script>alert('xss')</script>Good movie"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = ratingRepository.findByMovieIdAndUserId(Movie.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals("alert('xss')Good movie", savedRating!!.review!!.text!!.value)
    }

    @Test
    fun `should not save review when review is blank`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = "   ",
            reviewText = "   "
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = ratingRepository.findByMovieIdAndUserId(Movie.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertNull(savedRating!!.review)
    }

    @Test
    fun `should allow line breaks in review text and collapse more than two consecutive`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null,
            reviewText = "Line1\n\nLine2\n\n\nLine3"
        )

        val result = handler.handle(command)

        assertTrue(result.isRight())
        val savedRating = ratingRepository.findByMovieIdAndUserId(Movie.Id(1), User.Id(1))
        assertNotNull(savedRating)
        assertEquals("Line1\n\nLine2\n\nLine3", savedRating!!.review!!.text!!.value)
    }

    @Test
    fun `should return InvalidReviewText when review text exceeds max length`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null,
            reviewText = "a".repeat(5001)
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddRatingHandlerError.InvalidReviewText, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `should return InvalidReviewTitle when review title exceeds max length`() {
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = "a".repeat(101),
            reviewText = null
        )

        val result = handler.handle(command)

        assertTrue(result.isLeft())
        assertEquals(AddRatingHandlerError.InvalidReviewTitle, result.fold({ it }, { fail("Should not return success") }))
    }

    @Test
    fun `given a follower when adding a rating with review then the follower receives a review alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = "Great movie",
            reviewText = "Great movie!"
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        val alerts = alertRepository.findByUserId(User.Id(2))
        assertEquals(1, alerts.size)
        assertEquals(AlertType.review, alerts[0].type)
        assertEquals(MediaType.movie, alerts[0].mediaType)
        assertEquals(1L, alerts[0].mediaId)
        assertEquals(User.Id(1), alerts[0].actorId)
    }

    @Test
    fun `given a follower when adding a rating without review then the follower also receives a review alert`() {
        // Given
        userRepository.save(UserFactory.aUser(id = 1, username = "actor"))
        userRepository.save(UserFactory.aUser(id = 2, username = "follower"))
        userRepository.toggleFollow(User.Id(2), User.Id(1))
        val command = AddRating(
            movieId = Movie.Id(1),
            userId = User.Id(1),
            directing = 5.0,
            cinematography = 5.0,
            acting = 5.0,
            soundtrack = 5.0,
            screenplay = 5.0,
            reviewTitle = null,
            reviewText = null
        )

        // When
        val result = handler.handle(command)

        // Then
        assertTrue(result.isRight())
        val alerts = alertRepository.findByUserId(User.Id(2))
        assertEquals(1, alerts.size)
        assertEquals(AlertType.review, alerts[0].type)
        assertEquals(MediaType.movie, alerts[0].mediaType)
    }
}
