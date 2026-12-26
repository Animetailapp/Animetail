package eu.kanade.presentation.track.anime

internal object AnimeTrackerSearchPreviewProvider {
    val sampleResults: List<AnimeTrackSearchItem>
        get() = listOf(
            AnimeTrackSearchItem(
                remoteId = 154587L,
                title = "Sousou no Frieren",
                coverUrl = "",
                trackingUrl = "https://anilist.co/anime/154587",
                startDate = "2023-09-29",
                publishingType = "TV",
                publishingStatus = "Finished",
                totalEpisodes = 28L,
                summary = "After a ten-year quest to defeat the Demon King, the elf mage Frieren begins a new journey.",
            ),
            AnimeTrackSearchItem(
                remoteId = 153288L,
                title = "Kusuriya no Hitorigoto",
                coverUrl = "",
                trackingUrl = "https://anilist.co/anime/153288",
                startDate = "2023-10-22",
                publishingType = "TV",
                publishingStatus = "Finished",
                totalEpisodes = 24L,
                summary = "A young apothecary solves mysteries inside the imperial rear palace.",
            ),
        )
}
