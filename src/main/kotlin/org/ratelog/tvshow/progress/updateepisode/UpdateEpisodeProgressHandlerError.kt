package org.ratelog.tvshow.progress.updateepisode

sealed interface UpdateEpisodeProgressHandlerError {
    data object InvalidDelta : UpdateEpisodeProgressHandlerError
}
