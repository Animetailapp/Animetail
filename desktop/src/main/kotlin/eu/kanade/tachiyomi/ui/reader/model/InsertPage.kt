package eu.kanade.tachiyomi.ui.reader.model

class InsertPage(val parent: ReaderPage) : ReaderPage(
    index = parent.index,
    data = parent.data,
    url = parent.url,
    imageUrl = parent.imageUrl,
) {
    init {
        chapter = parent.chapter
    }
}
