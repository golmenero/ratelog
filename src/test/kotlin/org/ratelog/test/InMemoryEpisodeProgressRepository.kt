package org.ratelog.test

import org.ratelog.SeasonNumber
import org.ratelog.tvshow.TvShow
import org.ratelog.tvshow.progress.EpisodeProgress
import org.ratelog.tvshow.progress.EpisodeProgressRepository
import org.ratelog.user.User
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class InMemoryEpisodeProgressRepository : EpisodeProgressRepository {
    private val store = ConcurrentHashMap<Long, EpisodeProgress>()
    private val idGenerator = AtomicLong(1)

    override fun findByUserIdAndTvShowId(userId: User.Id, tvShowId: TvShow.Id): List<EpisodeProgress> =
        store.values.filter { it.userId == userId && it.tvShowId == tvShowId }

    override fun findByUserIdAndTvShowIdAndSeasonNumber(
        userId: User.Id,
        tvShowId: TvShow.Id,
        seasonNumber: SeasonNumber,
    ): EpisodeProgress? =
        store.values.find { it.userId == userId && it.tvShowId == tvShowId && it.seasonNumber == seasonNumber }

    override fun save(progress: EpisodeProgress): EpisodeProgress {
        val progressToSave = if (progress.id == null) {
            progress.copy(id = EpisodeProgress.Id(idGenerator.getAndIncrement()))
        } else {
            progress
        }
        store[progressToSave.id!!.value] = progressToSave
        return progressToSave
    }

    override fun delete(progress: EpisodeProgress) {
        progress.id?.let { store.remove(it.value) }
    }

    fun clear() {
        store.clear()
        idGenerator.set(1)
    }
}
