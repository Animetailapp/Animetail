package eu.kanade.presentation.util

import aniyomi.core.common.torrent.DisabledTorrServerException
import com.animetail.desktop.i18n.LocaleManager
import eu.kanade.tachiyomi.network.HttpException
import tachiyomi.domain.items.chapter.model.NoChaptersException
import tachiyomi.domain.items.episode.model.NoEpisodesException
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import java.net.UnknownHostException

val Throwable.formattedMessage: String
    get() = when (this) {
        is DisabledTorrServerException -> LocaleManager.trOrDefault(
            AYMR.strings.torrserver_disabled.key,
            AYMR.strings.torrserver_disabled.defaultValue,
        )

        is HttpException -> LocaleManager.trOrDefault(
            MR.strings.exception_http.key,
            MR.strings.exception_http.defaultValue,
            code,
        )

        is UnknownHostException -> LocaleManager.trOrDefault(
            MR.strings.exception_unknown_host.key,
            MR.strings.exception_unknown_host.defaultValue,
            message.orEmpty(),
        )

        is NoChaptersException, is NoEpisodesException -> LocaleManager.trOrDefault(
            MR.strings.no_results_found.key,
            MR.strings.no_results_found.defaultValue,
        )

        else -> when (val className = this::class.simpleName) {
            "Exception", "IOException", "RuntimeException" -> message ?: className
            else -> if (message.isNullOrBlank()) className ?: toString() else "$className: $message"
        }
    }
