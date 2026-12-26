package eu.kanade.presentation.track.manga

internal object MangaTrackerSearchPreviewProvider {
    val sampleResults: List<MangaTrackSearchItem>
        get() = listOf(
            MangaTrackSearchItem(
                remoteId = 118586L,
                title = "Sousou no Frieren",
                coverUrl = "",
                trackingUrl = "https://anilist.co/manga/118586",
                startDate = "2020-04-28",
                publishingType = "Manga",
                publishingStatus = "Releasing",
                totalChapters = 140L,
                summary = "After a ten-year quest to defeat the Demon King, the elf mage Frieren begins a new journey.",
            ),
            MangaTrackSearchItem(
                remoteId = 101517L,
                title = "Jujutsu Kaisen",
                coverUrl = "",
                trackingUrl = "https://anilist.co/manga/101517",
                startDate = "2018-03-05",
                publishingType = "Manga",
                publishingStatus = "Finished",
                totalChapters = 271L,
                summary = "A high schooler joins a secret society of sorcerers to fight curses.",
            ),
        )
}
