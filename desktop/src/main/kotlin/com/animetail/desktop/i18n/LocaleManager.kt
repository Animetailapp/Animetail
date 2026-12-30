package com.animetail.desktop.i18n

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class AppLanguageOption(
    val langTag: String,
    val displayName: String,
    val localizedDisplayName: String?,
)

class DesktopStrings(
    val languageTag: String,
    val locale: Locale,
    val isRtl: Boolean,
    private val strings: Map<String, String>,
    private val plurals: Map<String, Map<String, String>>,
    private val fallbackStrings: Map<String, String>,
    private val fallbackPlurals: Map<String, Map<String, String>>,
) {
    fun hasKey(key: String): Boolean = key in strings || key in fallbackStrings

    fun get(key: String, vararg args: Any): String {
        val template = strings[key] ?: fallbackStrings[key] ?: return key
        if (args.isEmpty()) return template
        return formatSafely(template, fallbackStrings[key], args)
    }

    fun getOrDefault(key: String, fallback: String, vararg args: Any): String {
        val template = strings[key] ?: fallbackStrings[key] ?: fallback
        if (args.isEmpty()) return template
        return formatSafely(template, fallbackStrings[key] ?: fallback, args)
    }

    fun plural(key: String, quantity: Int, vararg args: Any): String {
        val category = selectPluralCategory(locale, quantity)
        val localeMap = plurals[key]
        val baseMap = fallbackPlurals[key]
        val template = localeMap?.get(category)
            ?: localeMap?.get("other")
            ?: baseMap?.get(category)
            ?: baseMap?.get("other")
            ?: return quantity.toString()

        val effectiveArgs: Array<out Any> = if (args.isEmpty() && FORMAT_SPECIFIER_REGEX.containsMatchIn(template)) {
            arrayOf(quantity)
        } else {
            args
        }
        if (effectiveArgs.isEmpty()) return template
        val fallbackTemplate = baseMap?.get(category) ?: baseMap?.get("other")
        return formatSafely(template, fallbackTemplate, effectiveArgs)
    }

    fun formatRelativeDate(
        timestampMillis: Long,
        dateFormat: String = "",
        relativeEnabled: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        if (timestampMillis <= 0L) return ""
        val targetDate = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        val formatter = buildDateFormatter(dateFormat, locale)
        if (!relativeEnabled) return formatter.format(targetDate)

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val daysAgo = ChronoUnit.DAYS.between(targetDate, today).toInt()
        return when {
            daysAgo < -7 -> formatter.format(targetDate)
            daysAgo < 0 -> plural("upcoming_relative_time", abs(daysAgo), abs(daysAgo))
            daysAgo == 0 -> getOrDefault("relative_time_today", "Today")
            daysAgo < 7 -> plural("relative_time", daysAgo, daysAgo)
            else -> formatter.format(targetDate)
        }
    }

    fun formatRelativeDateTime(
        timestampMillis: Long,
        dateFormat: String = "",
        relativeEnabled: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        if (timestampMillis <= 0L) return ""
        val targetDateTime = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDateTime()
        val formatter = buildDateFormatter(dateFormat, locale)
        if (!relativeEnabled) return formatter.format(targetDateTime)

        val nowDateTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDateTime()
        val diffMillis = nowMillis - timestampMillis
        val diffDays = diffMillis / MILLIS_PER_DAY
        val dateDiff = ChronoUnit.DAYS.between(targetDateTime.toLocalDate(), nowDateTime.toLocalDate()).toInt()

        return when {
            diffDays < -7L -> formatter.format(targetDateTime)

            diffDays < 0L -> {
                val upcomingDays = abs(dateDiff).coerceAtLeast(1)
                plural("upcoming_relative_time", upcomingDays, upcomingDays)
            }

            diffDays == 0L -> {
                val hours = (diffMillis / MILLIS_PER_HOUR).toInt()
                when {
                    hours < 0 -> plural("upcoming_relative_time_hours", abs(hours), abs(hours))

                    hours == 0 -> {
                        val minutes = (diffMillis / MILLIS_PER_MINUTE).toInt()
                        when {
                            minutes < 0 -> plural("upcoming_relative_time_minutes", abs(minutes), abs(minutes))
                            minutes == 0 -> getOrDefault("relative_time_now", "Now")
                            else -> plural("relative_time_minutes", minutes, minutes)
                        }
                    }

                    else -> plural("relative_time_hours", hours, hours)
                }
            }

            diffDays < 7L -> plural("relative_time", dateDiff.coerceAtLeast(1), dateDiff.coerceAtLeast(1))

            else -> formatter.format(targetDateTime)
        }
    }

    fun formatTime(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        timeFormat: String = "",
    ): String {
        if (timestampMillis <= 0L) return ""
        val dateTime = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDateTime()
        val effectiveFormat = when (timeFormat.trim().lowercase(Locale.ROOT)) {
            "" -> LocaleManager.preferredTimeFormat
            "system", "default" -> ""
            else -> timeFormat
        }
        return buildTimeFormatter(effectiveFormat, locale).format(dateTime)
    }

    private fun formatSafely(template: String, fallbackTemplate: String?, args: Array<out Any>): String {
        return runCatching {
            String.format(locale, template, *args)
        }.getOrElse {
            if (fallbackTemplate != null && fallbackTemplate != template) {
                runCatching { String.format(Locale.ENGLISH, fallbackTemplate, *args) }.getOrDefault(template)
            } else {
                template
            }
        }
    }

    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L
        private const val MILLIS_PER_HOUR = 3_600_000L
        private const val MILLIS_PER_DAY = 86_400_000L
        private val FORMAT_SPECIFIER_REGEX = Regex("%(\\d+\\$)?[sd]")

        internal fun buildDateFormatter(dateFormat: String, locale: Locale): DateTimeFormatter {
            if (dateFormat.isBlank()) {
                return DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)
            }
            return runCatching {
                DateTimeFormatter.ofPattern(dateFormat, locale)
            }.getOrElse {
                DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)
            }
        }

        internal fun buildTimeFormatter(timeFormat: String, locale: Locale): DateTimeFormatter {
            return when (timeFormat.trim().lowercase(Locale.ROOT)) {
                "12h" -> DateTimeFormatter.ofPattern("h:mm a", locale)

                "24h" -> DateTimeFormatter.ofPattern("HH:mm", locale)

                "", "system", "default" -> DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

                else -> runCatching {
                    DateTimeFormatter.ofPattern(timeFormat, locale)
                }.getOrElse {
                    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                }
            }
        }

        internal fun selectPluralCategory(locale: Locale, quantity: Int): String {
            val n = abs(quantity)
            val lang = locale.language.lowercase(Locale.ROOT)
            return when (lang) {
                "ja", "ko", "zh", "vi", "id", "in", "th", "ms", "my", "km", "tr" -> "other"

                "fr", "pt" -> if (n == 0 || n == 1) "one" else "other"

                "ru", "uk", "sr", "hr", "be" -> {
                    val mod10 = n % 10
                    val mod100 = n % 100
                    when {
                        mod10 == 1 && mod100 != 11 -> "one"
                        mod10 in 2..4 && mod100 !in 12..14 -> "few"
                        else -> "many"
                    }
                }

                "pl" -> {
                    val mod10 = n % 10
                    val mod100 = n % 100
                    when {
                        n == 1 -> "one"
                        mod10 in 2..4 && mod100 !in 12..14 -> "few"
                        else -> "many"
                    }
                }

                "ar" -> {
                    val mod100 = n % 100
                    when {
                        n == 0 -> "zero"
                        n == 1 -> "one"
                        n == 2 -> "two"
                        mod100 in 3..10 -> "few"
                        mod100 in 11..99 -> "many"
                        else -> "other"
                    }
                }

                else -> if (n == 1) "one" else "other"
            }
        }
    }
}

object LocaleManager {

    private val RESOURCE_BUCKETS = listOf("moko", "aniyomi", "tail")
    private val RTL_LANGUAGES = setOf("ar", "fa", "he", "iw", "ur", "sdh")

    val supportedDateFormats: List<String> = listOf(
        "",
        "MM/dd/yy",
        "dd/MM/yy",
        "dd/MM/yyyy",
        "MM/dd/yyyy",
        "yyyy-MM-dd",
        "dd MMM yyyy",
        "MMM dd, yyyy",
    )

    val supportedTimeFormats: List<String> = listOf("", "12h", "24h")

    @Volatile
    var preferredTimeFormat: String = ""
        private set

    fun setTimeFormat(timeFormat: String) {
        preferredTimeFormat = when (timeFormat.trim().lowercase(Locale.ROOT)) {
            "12h" -> "12h"
            "24h" -> "24h"
            else -> ""
        }
    }

    fun formatTime(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        timeFormat: String = "",
    ): String = _currentStrings.value.formatTime(timestampMillis, zoneId, timeFormat)

    fun formatTimePreview(
        timeFormat: String,
        locale: Locale = _currentStrings.value.locale,
    ): String {
        val sample = LocalDateTime.of(2026, 6, 15, 14, 30)
        return DesktopStrings.buildTimeFormatter(timeFormat, locale).format(sample)
    }

    val coreDesktopLanguages: List<String> = listOf(
        "en",
        "es",
        "pt-BR",
        "fr",
        "de",
        "it",
        "ja",
        "ko",
        "zh-CN",
        "ru",
        "in",
        "tr",
        "pl",
        "ar",
        "vi",
    )

    private val systemDefaultLocale: Locale = Locale.getDefault()
    private val cache = ConcurrentHashMap<String, DesktopStrings>()

    private val baseResources: ParsedMokoResources by lazy { loadBaseResources() }
    private val availableLocaleTags: List<String> by lazy { discoverAvailableLanguageTags() }

    private val _currentStrings = MutableStateFlow(forLanguage(""))
    val currentStrings: StateFlow<DesktopStrings> = _currentStrings.asStateFlow()

    /** Non-Composable lookup in the active app language. */
    fun tr(key: String, vararg args: Any): String = _currentStrings.value.get(key, *args)

    /** Non-Composable lookup in the active app language with an explicit fallback. */
    fun trOrDefault(key: String, fallback: String, vararg args: Any): String =
        _currentStrings.value.getOrDefault(key, fallback, *args)

    /** Non-Composable plural lookup in the active app language. */
    fun plural(key: String, quantity: Int, vararg args: Any): String =
        _currentStrings.value.plural(key, quantity, *args)

    /** All discovered language tags (deduplicated canonical BCP-47 tags). */
    fun availableLanguageTags(): List<String> = availableLocaleTags

    /** Raw Android locale folder names listed in `i18n/locales.txt`. */
    fun discoveredAndroidLocaleFolders(): List<String> = rawAndroidLocaleFolders

    private val rawAndroidLocaleFolders: List<String> by lazy { readLocaleFoldersManifest() }

    fun setLanguage(languageTag: String): DesktopStrings {
        val loaded = forLanguage(languageTag)
        if (_currentStrings.value.languageTag != loaded.languageTag || _currentStrings.value.locale != loaded.locale) {
            _currentStrings.value = loaded
        }
        return loaded
    }

    fun forLanguage(languageTag: String): DesktopStrings {
        val normalizedKey = normalizeTagKey(languageTag)
        return cache.computeIfAbsent(normalizedKey) { loadStringsForTag(languageTag) }
    }

    fun resolveLocale(languageTag: String): Locale {
        if (languageTag.isBlank()) return systemDefaultLocale
        val normalized = when (languageTag.trim()) {
            "zh-CN", "zh-rCN" -> "zh-Hans-CN"
            "zh-TW", "zh-rTW" -> "zh-Hant-TW"
            "in" -> "id"
            "pt-rBR" -> "pt-BR"
            "nb-rNO" -> "nb-NO"
            "ka-rGE" -> "ka-GE"
            else -> languageTag.trim().replace("-r", "-")
        }
        val locale = Locale.forLanguageTag(normalized)
        return if (locale.language.isNullOrBlank()) Locale.ENGLISH else locale
    }

    fun supportedAppLanguages(activeLocale: Locale = _currentStrings.value.locale): List<AppLanguageOption> {
        val activeStrings = _currentStrings.value
        val defaultLabel = activeStrings.getOrDefault("label_default", "Default")
        val options = availableLocaleTags.mapNotNull { tag ->
            val nativeName = getLocalizedDisplayName(tag)
            if (nativeName.isBlank()) return@mapNotNull null
            val translatedName = getDisplayName(tag, activeLocale)
            AppLanguageOption(
                langTag = tag,
                displayName = nativeName,
                localizedDisplayName = translatedName.takeIf { !it.equals(nativeName, ignoreCase = true) },
            )
        }.sortedBy { it.displayName.lowercase(activeLocale) }

        return listOf(
            AppLanguageOption(
                langTag = "",
                displayName = defaultLabel,
                localizedDisplayName = getLocalizedDisplayName(systemDefaultLocale.toLanguageTag())
                    .takeIf { it.isNotBlank() },
            ),
        ) + options
    }

    fun getLocalizedDisplayName(langTag: String?): String {
        if (langTag == null) return ""
        val locale = when (langTag.trim()) {
            "" -> systemDefaultLocale
            "zh-CN", "zh-rCN" -> Locale.forLanguageTag("zh-Hans-CN")
            "zh-TW", "zh-rTW" -> Locale.forLanguageTag("zh-Hant-TW")
            "in" -> Locale.forLanguageTag("id")
            else -> Locale.forLanguageTag(langTag.trim().replace("-r", "-"))
        }
        return locale.getDisplayName(locale).replaceFirstChar { it.uppercase(locale) }
    }

    fun getDisplayName(langTag: String, inLocale: Locale = _currentStrings.value.locale): String {
        val locale = resolveLocale(langTag)
        return locale.getDisplayName(inLocale).replaceFirstChar { it.uppercase(inLocale) }
    }

    fun getSourceLanguageDisplayName(lang: String?, strings: DesktopStrings = _currentStrings.value): String {
        return when (lang?.lowercase(Locale.ROOT)) {
            null, "" -> strings.getOrDefault("other_source", "Other")
            "all" -> strings.getOrDefault("multi_lang", "Multi")
            "other" -> strings.getOrDefault("other_source", "Other")
            "pinned" -> strings.getOrDefault("pinned_sources", "Pinned")
            "last_used" -> strings.getOrDefault("last_used_source", "Last used")
            else -> getLocalizedDisplayName(lang)
        }
    }

    fun formatDatePreview(dateFormat: String, locale: Locale = _currentStrings.value.locale): String {
        val today = LocalDate.now()
        return DesktopStrings.buildDateFormatter(dateFormat, locale).format(today)
    }

    private fun normalizeTagKey(languageTag: String): String {
        val trimmed = languageTag.trim()
        if (trimmed.isEmpty()) return ""
        return when (trimmed.lowercase(Locale.ROOT)) {
            "id", "in" -> "in"
            "zh-cn", "zh-rcn", "zh-hans", "zh-hans-cn" -> "zh-CN"
            "zh-tw", "zh-rtw", "zh-hant", "zh-hant-tw" -> "zh-TW"
            "pt-br", "pt-rbr" -> "pt-BR"
            "nb-no", "nb-rno" -> "nb-NO"
            "ka-ge", "ka-rge" -> "ka-GE"
            else -> trimmed.replace("-r", "-")
        }
    }

    private fun loadBaseResources(): ParsedMokoResources {
        val mergedStrings = LinkedHashMap<String, String>(2048)
        val mergedPlurals = LinkedHashMap<String, Map<String, String>>(64)
        for (bucket in RESOURCE_BUCKETS) {
            mergeBucketFolder(bucket, "base", mergedStrings, mergedPlurals)
        }
        DesktopExtraStrings.forLocale("en").forEach { (k, v) -> mergedStrings[k] = v }
        return ParsedMokoResources(mergedStrings, mergedPlurals)
    }

    private fun loadStringsForTag(languageTag: String): DesktopStrings {
        val locale = resolveLocale(languageTag)
        val isRtl = locale.language.lowercase(Locale.ROOT) in RTL_LANGUAGES
        val base = baseResources

        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.uppercase(Locale.ROOT)
        val script = locale.script

        val mergedStrings = LinkedHashMap<String, String>(base.strings.size)
        val mergedPlurals = LinkedHashMap<String, Map<String, String>>(base.plurals.size)

        if (lang == "en") {
            mergeBucketFolder("tail", "en", mergedStrings, mergedPlurals)
            DesktopExtraStrings.forLocale("en").forEach { (k, v) -> mergedStrings[k] = v }
        } else {
            val candidateFolders = buildCandidateFolders(lang, country, script)
            for (folder in candidateFolders) {
                for (bucket in RESOURCE_BUCKETS) {
                    mergeBucketFolder(bucket, folder, mergedStrings, mergedPlurals)
                }
            }
            for (extraKey in buildExtraStringKeys(lang, country, script)) {
                DesktopExtraStrings.forLocale(extraKey).forEach { (k, v) -> mergedStrings[k] = v }
                DesktopExtraStrings.pluralsForLocale(extraKey).forEach { (k, v) ->
                    val existing = mergedPlurals[k]
                    mergedPlurals[k] = if (existing == null) v else existing + v
                }
            }
        }

        return DesktopStrings(
            languageTag = normalizeTagKey(languageTag),
            locale = locale,
            isRtl = isRtl,
            strings = mergedStrings,
            plurals = mergedPlurals,
            fallbackStrings = base.strings,
            fallbackPlurals = base.plurals,
        )
    }

    private fun buildCandidateFolders(lang: String, country: String, script: String): List<String> {
        val folders = LinkedHashSet<String>()
        when (lang) {
            "id", "in" -> {
                folders.add("in")
                folders.add("id")
            }

            "he", "iw" -> {
                folders.add("he")
                folders.add("iw")
            }

            "nb", "no" -> {
                folders.add("no")
                folders.add("nb")
                folders.add("nb-rNO")
            }

            "zh" -> {
                folders.add("zh")
                val isTraditional = script.equals("Hant", ignoreCase = true) ||
                    country in setOf("TW", "HK", "MO")
                folders.add(if (isTraditional) "zh-rTW" else "zh-rCN")
            }

            else -> {
                folders.add(lang)
                if (country.isNotBlank()) {
                    folders.add("$lang-r$country")
                }
            }
        }
        return folders.toList()
    }

    private fun buildExtraStringKeys(lang: String, country: String, script: String): List<String> {
        val keys = LinkedHashSet<String>()
        when (lang) {
            "id", "in" -> keys.add("id")

            "zh" -> {
                val isTraditional = script.equals("Hant", ignoreCase = true) ||
                    country in setOf("TW", "HK", "MO")
                // Add Simplified first as fallback, then Traditional so Traditional overrides.
                keys.add("zh-CN")
                if (isTraditional) keys.add("zh-TW")
            }

            "pt" -> {
                keys.add("pt-BR")
                if (country.isNotBlank()) keys.add("pt-$country")
            }

            else -> {
                keys.add(lang)
                if (country.isNotBlank()) keys.add("$lang-$country")
            }
        }
        return keys.toList()
    }

    private fun mergeBucketFolder(
        bucket: String,
        folder: String,
        targetStrings: MutableMap<String, String>,
        targetPlurals: MutableMap<String, Map<String, String>>,
    ) {
        val loader = LocaleManager::class.java.classLoader ?: Thread.currentThread().contextClassLoader
        loader.getResourceAsStream("i18n/$bucket/$folder/strings.xml")?.use { stream ->
            runCatching { MokoXmlParser.parseStrings(stream) }
                .getOrNull()
                ?.let { targetStrings.putAll(it) }
        }
        loader.getResourceAsStream("i18n/$bucket/$folder/plurals.xml")?.use { stream ->
            runCatching { MokoXmlParser.parsePlurals(stream) }
                .getOrNull()
                ?.let { targetPlurals.putAll(it) }
        }
    }

    private fun readLocaleFoldersManifest(): List<String> {
        val loader = LocaleManager::class.java.classLoader ?: Thread.currentThread().contextClassLoader
        return loader.getResourceAsStream("i18n/locales.txt")?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "base" }
                .toList()
        }.orEmpty()
    }

    private fun discoverAvailableLanguageTags(): List<String> {
        val tags = LinkedHashSet<String>()
        tags.addAll(coreDesktopLanguages)

        rawAndroidLocaleFolders.forEach { folder ->
            val tag = folderToLanguageTag(folder)
            if (tag.isNotBlank()) tags.add(tag)
        }
        return tags.toList()
    }

    private fun folderToLanguageTag(folder: String): String = when (folder) {
        "pt-rBR" -> "pt-BR"
        "zh-rCN" -> "zh-CN"
        "zh-rTW" -> "zh-TW"
        "nb-rNO" -> "nb-NO"
        "ka-rGE" -> "ka-GE"
        "id" -> "in"
        "no" -> "nb-NO"
        "zh" -> "zh-CN"
        else -> folder.replace("-r", "-")
    }
}

fun supportedAppLanguages(activeLocale: Locale = LocaleManager.currentStrings.value.locale): List<AppLanguageOption> =
    LocaleManager.supportedAppLanguages(activeLocale)

fun formatRelativeDate(
    timestampMillis: Long,
    dateFormat: String = "",
    relativeEnabled: Boolean = true,
    locale: Locale = LocaleManager.currentStrings.value.locale,
    strings: DesktopStrings? = null,
): String {
    val active = strings ?: LocaleManager.forLanguage(locale.toLanguageTag())
    return active.formatRelativeDate(
        timestampMillis = timestampMillis,
        dateFormat = dateFormat,
        relativeEnabled = relativeEnabled,
    )
}

fun formatRelativeDateTime(
    timestampMillis: Long,
    dateFormat: String = "",
    relativeEnabled: Boolean = true,
    locale: Locale = LocaleManager.currentStrings.value.locale,
    strings: DesktopStrings? = null,
): String {
    val active = strings ?: LocaleManager.forLanguage(locale.toLanguageTag())
    return active.formatRelativeDateTime(
        timestampMillis = timestampMillis,
        dateFormat = dateFormat,
        relativeEnabled = relativeEnabled,
    )
}

fun formatDateWithPattern(
    timestampMillis: Long,
    dateFormat: String = "",
    locale: Locale = LocaleManager.currentStrings.value.locale,
): String {
    if (timestampMillis <= 0L) return ""
    val dateTime: LocalDateTime = Instant.ofEpochMilli(timestampMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return DesktopStrings.buildDateFormatter(dateFormat, locale).format(dateTime)
}
