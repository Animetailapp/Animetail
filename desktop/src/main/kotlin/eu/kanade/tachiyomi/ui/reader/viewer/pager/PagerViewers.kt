package eu.kanade.tachiyomi.ui.reader.viewer.pager

import com.animetail.desktop.core.AppSettings

object PagerViewers {

    fun createLtr(settings: AppSettings): PagerViewer =
        PagerViewer(PagerConfig.fromAppSettings(settings, isRtl = false, isVertical = false))

    fun createRtl(settings: AppSettings): PagerViewer =
        PagerViewer(PagerConfig.fromAppSettings(settings, isRtl = true, isVertical = false))

    fun createVertical(settings: AppSettings): PagerViewer =
        PagerViewer(PagerConfig.fromAppSettings(settings, isRtl = false, isVertical = true))

    fun createDoublePage(settings: AppSettings): PagerViewer =
        PagerViewer(PagerConfig.fromAppSettings(settings, isRtl = false, isDoublePage = true))
}
