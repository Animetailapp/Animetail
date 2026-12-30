package eu.kanade.tachiyomi.ui.player.cast.direct

import java.io.IOException

/** The receiver got the video but couldn't play it, so another link or server may still work. */
class CastVideoRefusedException : IOException("Cast receiver couldn't play the video (LOAD_FAILED)")
