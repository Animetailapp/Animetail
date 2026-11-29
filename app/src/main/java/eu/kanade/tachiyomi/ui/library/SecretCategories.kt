package eu.kanade.tachiyomi.ui.library

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.fragment.app.FragmentActivity
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.util.system.AuthenticatorUtil.authenticate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.tail.TLMR

/**
 * What the library shows: its tabs, and the entries of each category id.
 */
data class SecretLibraryView<T>(
    val categories: List<Category>,
    val entriesByCategoryId: Map<Long, List<T>>,
)

object SecretCategoryFilter {

    /**
     * Hidden categories are never tabs. Secret categories are tabs only while [unlocked].
     *
     * While locked, an entry in any secret category is removed from every category it is in, so it can't show
     * through another tab or the ungrouped and grouped views that flatten all categories. Categories left without
     * entries are dropped from [SecretLibraryView.entriesByCategoryId], matching how the library groups entries.
     */
    fun <T> apply(
        allCategories: List<Category>,
        entriesByCategoryId: Map<Long, List<T>>,
        entryId: (T) -> Long,
        unlocked: Boolean,
    ): SecretLibraryView<T> {
        val tabs = allCategories.filter { !it.hidden && (unlocked || !it.secret) }
        val secretCategoryIds = allCategories.filter { it.secret }.mapTo(HashSet()) { it.id }
        if (unlocked || secretCategoryIds.isEmpty()) {
            return SecretLibraryView(tabs, entriesByCategoryId)
        }

        val secretEntryIds = secretCategoryIds.flatMapTo(HashSet()) { categoryId ->
            entriesByCategoryId[categoryId].orEmpty().map(entryId)
        }
        val entries = entriesByCategoryId
            .filterKeys { it !in secretCategoryIds }
            .mapValues { (_, entries) -> entries.filterNot { entryId(it) in secretEntryIds } }
            .filterValues { it.isNotEmpty() }
        return SecretLibraryView(tabs, entries)
    }

    /**
     * Library rows, one per entry and category, without the entries in a secret category. For lists outside the
     * library, which never show secret entries.
     */
    fun <T> withoutSecretEntries(
        allCategories: List<Category>,
        rows: List<T>,
        entryId: (T) -> Long,
        categoryId: (T) -> Long,
    ): List<T> {
        val secretCategoryIds = allCategories.filter { it.secret }.mapTo(HashSet()) { it.id }
        if (secretCategoryIds.isEmpty()) return rows
        val secretEntryIds = rows.filter { categoryId(it) in secretCategoryIds }.mapTo(HashSet(), entryId)
        return rows.filterNot { entryId(it) in secretEntryIds }
    }
}

/**
 * Whether secret categories are shown. One switch for the anime and manga libraries: it's turned on by the
 * unlock gesture and off as soon as another home tab is shown or the app goes to the background.
 */
object SecretCategoryLock {

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var shownTab: NavKey? = null

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }

    /**
     * Called whenever a home tab is composed. Coming back to the same tab, for example from an entry opened in the
     * secret category, keeps it unlocked; switching to another tab locks it.
     */
    fun onHomeTabShown(tab: NavKey) {
        if (shownTab != null && tab != shownTab) lock()
        shownTab = tab
    }
}

/**
 * The open library page while the secret categories come and go. Kept in the library view model's state, so it changes
 * together with the categories it indexes.
 *
 * Without them the page is the one saved in preferences, which is also what a cold start opens, with the secret
 * categories locked again. While they're shown the page is only kept here, in [unlockedPage], because it indexes the
 * list with them and can be past the end of the list without them. Locking goes back to the saved page, and every page
 * handed out is within the current categories.
 */
data class SecretCategoryPage(
    /** Page in the library with the secret categories, while they're shown. */
    val unlockedPage: Int? = null,
) {

    fun get(savedPage: Int, pageCount: Int): Int {
        return (unlockedPage ?: savedPage).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    }

    /** Returns this with [page] open, or null when the secret categories aren't shown and [page] is to be saved. */
    fun withPage(page: Int): SecretCategoryPage? {
        if (unlockedPage == null) return null
        return copy(unlockedPage = page)
    }

    /**
     * Returns the page for the library's new [categories]: the first secret category when they appear, and the saved
     * page once they're gone.
     */
    fun onCategoriesChanged(categories: List<Category>): SecretCategoryPage {
        val firstSecret = categories.indexOfFirst(Category::secret)
        return SecretCategoryPage(
            unlockedPage = when {
                firstSecret < 0 -> null
                unlockedPage == null -> firstSecret
                else -> unlockedPage
            },
        )
    }
}

/**
 * Counts taps and reports when [requiredTaps] of them came in a row, each at most [maxGapMillis] after the one
 * before. Rapid taps on a plain title are deliberate: scrolling, swiping tabs or a stray touch don't produce them.
 */
class SecretUnlockTapCounter(
    private val requiredTaps: Int = REQUIRED_TAPS,
    private val maxGapMillis: Long = MAX_GAP_MILLIS,
) {
    private var count = 0
    private var lastTapAtMillis = 0L

    /** Returns true when this tap completes the sequence, which then starts over. */
    fun onTap(atMillis: Long): Boolean {
        count = if (count > 0 && atMillis - lastTapAtMillis <= maxGapMillis) count + 1 else 1
        lastTapAtMillis = atMillis
        if (count < requiredTaps) return false
        count = 0
        return true
    }

    companion object {
        const val REQUIRED_TAPS = 5
        const val MAX_GAP_MILLIS = 500L
    }
}

/**
 * Calls [onUnlock] after the secret tap sequence on this element. No ripple and no click semantics, so the title
 * doesn't advertise that it reacts. [onUnlock] is captured once; pass a lambda that reads the current callback.
 */
fun Modifier.secretUnlockTaps(onUnlock: () -> Unit): Modifier = pointerInput(Unit) {
    val counter = SecretUnlockTapCounter()
    detectTapGestures(
        onTap = { if (counter.onTap(SystemClock.uptimeMillis())) onUnlock() },
    )
}

/**
 * Unlocks the secret categories after the tap sequence, asking for the screen lock first when that's turned on.
 * Does nothing when there are no secret categories, so the gesture gives nothing away, or when they are already
 * shown. Returns whether it unlocked.
 */
suspend fun requestSecretCategoryUnlock(
    context: Context,
    hasSecretCategories: suspend () -> Boolean,
    unlock: () -> Unit,
    isUnlocked: () -> Boolean = { SecretCategoryLock.unlocked.value },
): Boolean {
    // Already shown: tapping the title again doesn't ask for the screen lock
    if (isUnlocked() || !hasSecretCategories()) return false
    val allowed = authenticateForSecretCategories(
        context = context,
        title = context.stringResource(TLMR.strings.secret_categories_unlock_title),
    )
    if (allowed) unlock()
    return allowed
}

/**
 * Turning a category's secret flag off or deleting a secret category shows its entries again, so it asks for the
 * screen lock like the unlock gesture does when that's turned on. Returns whether the change may go ahead.
 */
suspend fun confirmSecretCategoryExposure(context: Context, category: Category, title: String): Boolean {
    if (!category.secret) return true
    return authenticateForSecretCategories(context, title)
}

private suspend fun authenticateForSecretCategories(context: Context, title: String): Boolean {
    if (!context.appGraph.libraryPreferences.secretCategoriesRequireAuth.get()) return true
    return (context as? FragmentActivity)?.authenticate(title = title, subtitle = null) == true
}
