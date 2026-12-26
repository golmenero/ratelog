package org.ratelog.alert

import org.ratelog.MediaType
import org.ratelog.alert.AlertType
import org.ratelog.alert.count.GetAlertCountHandler
import org.ratelog.alert.count.GetAlertCountQuery
import org.ratelog.alert.delete.DeleteAlertCommand
import org.ratelog.alert.delete.DeleteAlertError
import org.ratelog.alert.delete.DeleteAlertHandler
import org.ratelog.alert.list.AlertItem
import org.ratelog.alert.list.ListAlertsHandler
import org.ratelog.alert.list.ListAlertsQuery
import org.ratelog.annotations.CurrentUser
import org.ratelog.toDateString
import org.ratelog.user.User
import org.springframework.context.MessageSource
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.ResponseBody

data class AlertResponse(
    val id: Long,
    val type: String,
    val actorId: Long,
    val actorUsername: String,
    val mediaType: String,
    val tmdbId: Int?,
    val mediaHref: String?,
    val mediaTitle: String,
    val seasonNumber: Int?,
    val listId: Long?,
    val listName: String?,
    val reviewTitle: String?,
    val reviewText: String?,
    val score: Double?,
    val createdAt: String,
    val message: String,
)

data class AlertCountResponse(
    val count: Long,
)

@Controller
class AlertController(
    private val listAlertsHandler: ListAlertsHandler,
    private val deleteAlertHandler: DeleteAlertHandler,
    private val getAlertCountHandler: GetAlertCountHandler,
    private val messageSource: MessageSource,
) {
    @GetMapping("/alerts/panel")
    fun alertsPanel(
        @CurrentUser user: User,
        model: Model,
    ): String {
        ListAlertsQuery(user.id!!).let(listAlertsHandler::handle)
            .fold(
                { model.addAttribute("alerts", emptyList<AlertResponse>()) },
                { alerts -> model.addAttribute("alerts", alerts.map { toResponse(it, user.lang.locale) }) }
            )
        return "fragments/alerts-panel :: alertsList"
    }

    @PostMapping("/alerts/{id}/delete")
    @ResponseBody
    fun deleteAlert(
        @PathVariable id: Long,
        @CurrentUser user: User,
    ): ResponseEntity<Void> =
        DeleteAlertCommand(Alert.Id(id), user.id!!).let(deleteAlertHandler::handle)
            .fold(
                { error ->
                    when (error) {
                        DeleteAlertError.AlertNotFound -> ResponseEntity.notFound().build()
                        DeleteAlertError.NotOwner -> ResponseEntity.status(HttpStatus.FORBIDDEN).build()
                    }
                },
                { ResponseEntity.noContent().build() }
            )

    @GetMapping("/alerts/count")
    @ResponseBody
    fun alertCount(@CurrentUser user: User): AlertCountResponse =
        GetAlertCountQuery(user.id!!).let(getAlertCountHandler::handle)
            .fold(
                { AlertCountResponse(0) },
                { AlertCountResponse(it.value) }
            )

    private fun toResponse(alert: AlertItem, locale: java.util.Locale) = AlertResponse(
        id = alert.id.value,
        type = alert.type.name,
        actorId = alert.actorId.value,
        actorUsername = alert.actorUsername,
        mediaType = alert.mediaType.name,
        tmdbId = alert.tmdbId,
        mediaHref = alert.tmdbId?.let {
            if (alert.mediaType == MediaType.movie) "/movie/$it" else "/tv/$it"
        },
        mediaTitle = alert.mediaTitle,
        seasonNumber = alert.seasonNumber?.value,
        listId = alert.listId?.value,
        listName = alert.listName,
        reviewTitle = alert.reviewTitle,
        reviewText = alert.reviewText,
        score = alert.score,
        createdAt = alert.createdAtEpochMs.toDateString(),
        message = toMessage(alert, locale),
    )

    private fun toMessage(alert: AlertItem, locale: java.util.Locale): String {
        val (key, args) = when (alert.type) {
            AlertType.review -> if (alert.seasonNumber != null) {
                "alerts.review.season.message" to arrayOf<Any>(alert.actorUsername, alert.mediaTitle, alert.seasonNumber.value)
            } else {
                "alerts.review.message" to arrayOf<Any>(alert.actorUsername, alert.mediaTitle)
            }
            AlertType.list_item -> if (alert.listName != null) {
                "alerts.list.item.message" to arrayOf<Any>(alert.actorUsername, alert.mediaTitle, alert.listName)
            } else {
                "alerts.list.item.unknown.message" to arrayOf<Any>(alert.actorUsername, alert.mediaTitle)
            }
        }
        return messageSource.getMessage(key, args, locale)
    }
}
