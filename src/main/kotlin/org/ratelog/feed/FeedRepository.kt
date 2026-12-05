package org.ratelog.feed

import org.ratelog.Lang
import org.ratelog.MediaType
import org.ratelog.Review
import org.ratelog.Score
import org.ratelog.SeasonNumber
import org.ratelog.Title
import org.ratelog.TmdbId
import org.ratelog.Username
import org.ratelog.user.User
import org.springframework.stereotype.Repository

data class FeedItem(
    val tmdbId: TmdbId,
    val title: Title,
    val score: Score?,
    val review: Review?,
    val username: Username,
    val userId: User.Id,
    val createdAtEpochMs: Long,
    val mediaType: MediaType,
    val seasonNumber: SeasonNumber?,
)

@Repository
interface FeedRepository {
    fun findAll(userIds: List<User.Id>, lang: Lang, limit: Int): List<FeedItem>

    fun count(userIds: List<User.Id>): Long
}
