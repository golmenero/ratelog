package org.ratelog.test

import org.ratelog.tvshow.TvSeason
import org.ratelog.tvshow.TvSeasonRepository
import org.ratelog.tvshow.TvShow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryTvSeasonRepository : TvSeasonRepository {
    private val store = ConcurrentHashMap<Long, TvSeason>()
    private val idGenerator = AtomicLong(1)

    override fun findByTvShowId(tvShowId: TvShow.Id): List<TvSeason> =
        store.values.filter { it.tvShowId == tvShowId }.sortedBy { it.seasonNumber.value }

    override fun existsAnyByTvShowId(tvShowId: TvShow.Id): Boolean =
        store.values.any { it.tvShowId == tvShowId }

    override fun saveAll(seasons: List<TvSeason>) {
        seasons.forEach { season ->
            val existingId = store.values
                .find { it.tvShowId == season.tvShowId && it.seasonNumber == season.seasonNumber }
                ?.id
            val seasonToSave = season.copy(id = existingId ?: TvSeason.Id(idGenerator.getAndIncrement()))
            store[seasonToSave.id!!.value] = seasonToSave
        }
    }

    fun clear() {
        store.clear()
        idGenerator.set(1)
    }
}
