package eu.kanade.tachiyomi.ui.player.cast

import android.app.Activity
import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity

/** Opens the full-screen controls of the cast session: Google Cast's or the direct backend's. */
fun openCastControls(context: Context, direct: Boolean) {
    if (direct) return DirectCastActivity.open(context)
    val intent = Intent(context, ExpandedControlsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
