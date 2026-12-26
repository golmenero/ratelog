package org.ratelog.alert.list

import arrow.core.Either
import arrow.core.raise.either
import org.ratelog.MediaType
import org.ratelog.SeasonNumber
import org.ratelog.alert.Alert
import org.ratelog.alert.AlertRepository
import org.ratelog.alert.AlertType
import org.ratelog.customlist.CustomList
import org.ratelog.customlist.CustomListRepository
import org.ratelog.movie.Movie
import org.ratelog.movie.MovieRepository
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.TvShowRepository
import org.ratelog.user.User
import org.ratelog.user.UserRepository
import org.springframework.stereotype.Service

sealed interface ListAlertsError

data class ListAlertsQuery(
    val userId: User.Id,
)

data class AlertItem(
    val id: Alert.Id,
    val type: AlertType,
    val actorId: User.Id,
    val actorUsername: String,
    val mediaType: MediaType,
    val tmdbId: Int?,
    val mediaTitle: String,
    val seasonNumber: SeasonNumber?,
    val listId: CustomList.Id?,
    val listName: String?,
    val createdAtEpochMs: Long,
)

@Service
class ListAlertsHandler(
    private val alertRepository: AlertRepository,
    private val userRepository: UserRepository,
    private val movieRepository: MovieRepository,
    private val tvShowRepository: TvShowRepository,
    private val customListRepository: CustomListRepository,
) {
    fun handle(query: ListAlertsQuery): Either<ListAlertsError, List<AlertItem>> = either {
        alertRepository.findByUserId(query.userId).mapNotNull { alert -> toItem(alert) }
    }

    private fun toItem(alert: Alert): AlertItem? {
        val actor = userRepository.findById(alert.actorId) ?: return null
        val (tmdbId, mediaTitle) = when (alert.mediaType) {
            MediaType.movie -> movieRepository.findById(Movie.Id(alert.mediaId))
                ?.let { it.tmdbId.value to it.originalTitle.value }
            MediaType.tvshow -> tvShowRepository.findById(TvShow.Id(alert.mediaId))
                ?.let { it.tmdbId.value to it.originalName.value }
        } ?: (null to "")

        return AlertItem(
            id = alert.id!!,
            type = alert.type,
            actorId = alert.actorId,
            actorUsername = actor.username.value,
            mediaType = alert.mediaType,
            tmdbId = tmdbId,
            mediaTitle = mediaTitle,
            seasonNumber = alert.seasonNumber,
            listId = alert.listId,
            listName = alert.listId?.let { customListRepository.findById(it)?.name?.value },
            createdAtEpochMs = alert.createdAtEpochMs,
        )
    }
}
