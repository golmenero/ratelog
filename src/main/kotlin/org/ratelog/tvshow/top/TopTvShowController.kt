package org.ratelog.tvshow.top

import org.ratelog.ReleaseYear
import org.ratelog.annotations.CurrentUser
import org.ratelog.tvshow.premieres.TvShowPremieresHandler
import org.ratelog.tvshow.premieres.TvShowPremieresQuery
import org.ratelog.user.User
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam

data class GetTopTvShowsResponse(
    val rank: Int,
    val tmdbId: Int,
    val name: String,
    val firstAirYear: Int?,
    val posterPath: String?,
    val averageScore: Double,
    val genreIds: List<Int>
)

@Controller
class TopTvShowController(
    private val handler: TopTvShowHandler,
    private val tvShowPremieresHandler: TvShowPremieresHandler,
) {

    @GetMapping("/tvshows")
    fun topsPage(
        @CurrentUser user: User,
        @RequestParam("category", required = false) genreId: String?,
        @RequestParam("ratingCategory", required = false) ratingCategory: String?,
        @RequestParam("limit", required = false, defaultValue = "10") limit: Int,
        @RequestParam("name", required = false) name: String?,
        @RequestParam("year", required = false) year: String?,
        model: Model
    ): String {
        val releaseYear = year?.let { ReleaseYear.parse(it).getOrNull() }

        val tops = TopTvShow(
            userId = user.id!!,
            genreId = genreId,
            ratingCategory = ratingCategory,
            limit = limit,
            name = name,
            releaseYear = releaseYear,
            lang = user.metadataLang,
        ).let(handler::handle)

        model.addAttribute("tops", tops.map { toResponse(it) })
        model.addAttribute("selectedCategory", genreId)
        model.addAttribute("selectedRatingCategory", ratingCategory)
        model.addAttribute("selectedLimit", limit)
        model.addAttribute("selectedName", name)
        model.addAttribute("selectedYear", releaseYear?.value)

        TvShowPremieresQuery(user.id, user.metadataLang).let(tvShowPremieresHandler::handle)
            .fold(
                { },
                {
                    model.addAttribute("premieres", it.items)
                }
            )

        return "tvshows"
    }

    private fun toResponse(item: TopTvShowItem) = GetTopTvShowsResponse(
        rank = item.rank.value,
        tmdbId = item.tvShow.tmdbId.value,
        name = item.title,
        firstAirYear = item.tvShow.firstAirYear,
        posterPath = item.tvShow.posterPath?.value,
        averageScore = item.rating.score?.value ?: 0.0,
        genreIds = item.tvShow.genres.map { it.tmdbId }
    )
}
