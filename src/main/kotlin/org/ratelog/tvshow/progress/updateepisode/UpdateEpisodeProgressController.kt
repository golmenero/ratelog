package org.ratelog.tvshow.progress.updateepisode

import org.ratelog.SeasonNumber
import org.ratelog.annotations.CurrentUser
import org.ratelog.tvshow.TvShow
import org.ratelog.user.User
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.servlet.mvc.support.RedirectAttributes

@Controller
class UpdateEpisodeProgressController(
    private val handler: UpdateEpisodeProgressHandler,
) {

    @PostMapping("/tv/progress")
    fun updateEpisodeProgress(
        @CurrentUser user: User,
        @RequestParam("tvShowId") tvShowId: Long,
        @RequestParam("tmdbId") tmdbId: Int,
        @RequestParam("seasonNumber") seasonNumber: Int,
        @RequestParam("delta") delta: Int,
        redirectAttributes: RedirectAttributes
    ): String =
        UpdateEpisodeProgress(
            userId = user.id!!,
            tvShowId = TvShow.Id(tvShowId),
            seasonNumber = seasonNumber.let(::SeasonNumber),
            delta = delta,
        ).let(handler::handle)
            .mapLeft(::mapError)
            .fold(
                {
                    redirectAttributes.addFlashAttribute("error", it)
                    "redirect:/tv/${tmdbId}"
                },
                {
                    "redirect:/tv/${tmdbId}"
                }
            )

    private fun mapError(error: UpdateEpisodeProgressHandlerError): String = when (error) {
        UpdateEpisodeProgressHandlerError.InvalidDelta -> "error.progress.invalid"
    }
}
