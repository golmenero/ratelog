package org.ratelog.tvshow

import org.ratelog.Genre
import org.ratelog.Status
import org.ratelog.Title
import org.ratelog.TmdbId
import org.ratelog.Url
import org.ratelog.user.User
import java.time.LocalDate

data class TvShow(
    val id: Id?,
    val tmdbId: TmdbId,
    val originalName: Title,
    val firstAirDate: LocalDate?,
    val firstAirYear: Int?,
    val posterPath: Url?,
    val tmdbVoteAverage: Double?,
    val genres: List<Genre>,
    val status: Status?,
    val lastSeasonNumber: Int?,
    val lastSeasonAirDate: LocalDate?,
    val nextSeasonAirDate: LocalDate?,
    val needsUpdate: Boolean = true,
) {
    data class Id(val value: Long)

    val isFinal: Boolean
        get() = status == Status.ENDED || status == Status.CANCELED
}

fun TvShow.withResolvedUpdateFlag(): TvShow = copy(needsUpdate = !isFinal)

interface TvShowRepository {
    fun findById(id: TvShow.Id): TvShow?
    fun findByTmdbId(tmdbId: TmdbId): TvShow?
    fun save(show: TvShow): TvShow
    fun findFollowedTvShows(userId: User.Id): List<TvShow>
    fun findFollowedTvShowsWithoutLastSeasonRating(userId: User.Id): List<TvShow>
    fun findTvShowsToUpdate(): List<TvShow>
    fun isFollowed(userId: User.Id, showId: TvShow.Id): Boolean
    fun toggleFollow(userId: User.Id, showId: TvShow.Id)
}
