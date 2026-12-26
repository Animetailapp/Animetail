package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR

enum class StartScreen(val titleRes: StringResource, val tabKey: String) {
    HOME(MR.strings.label_home, "home"),
    ANIME(AYMR.strings.label_anime, "anime"),
    MANGA(AYMR.strings.manga, "manga"),
    UPDATES(MR.strings.label_recent_updates, "updates"),
    HISTORY(MR.strings.label_recent_manga, "history"),
    BROWSE(MR.strings.browse, "browse"),
}
