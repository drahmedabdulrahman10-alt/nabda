package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri

/**
 * Built-in personal audio recordings in `res/raw/` resolved dynamically by name so a fresh clone
 * without the git-ignored `.ogg` files still compiles and falls back cleanly.
 */
object BuiltInSounds {

    enum class Group(val defaultKey: String) {
        PRAYER("adhan_abdulbasit"),
        SALAWAT("salawat_1")
    }

    data class Entry(
        val key: String,
        val labelAr: String,
        val rawName: String,
        val group: Group
    )

    data class ResolvedSound(
        val entry: Entry,
        val resId: Int,
        val uri: Uri
    )

    /** Stored in `UserSettings.customSounds` when the user explicitly selects Nabda's short tone. */
    const val NABDA_TONE_KEY = "nabda"

    private const val FAJR_RAW_NAME = "adhan_fajr"

    val entries: List<Entry> = listOf(
        Entry("adhan_refaat", "الشيخ محمد رفعت", "adhan_refaat", Group.PRAYER),
        Entry("adhan_abdulbasit", "الشيخ عبد الباسط عبد الصمد", "adhan_abdulbasit", Group.PRAYER),
        Entry("adhan_minshawi", "الشيخ محمد صديق المنشاوي", "adhan_minshawi", Group.PRAYER),
        Entry("adhan_mishary", "الشيخ مشاري العفاسي", "adhan_mishary", Group.PRAYER),
        Entry("adhan_makkah", "الحرم المكي - الشيخ علي ملا", "adhan_makkah", Group.PRAYER),
        Entry("salawat_1", "اللهم صلِّ وسلم وبارك على نبينا محمد", "salawat_1", Group.SALAWAT),
        Entry("salawat_2", "صلِّ على محمد", "salawat_2", Group.SALAWAT),
        Entry("salawat_3", "تذكير بالصلاة على النبي", "salawat_3", Group.SALAWAT)
    )

    private val knownKeys: Set<String> = entries.mapTo(HashSet()) { it.key }

    fun isBuiltInKey(value: String?): Boolean = value != null && value in knownKeys

    fun groupFor(kind: NabdaChannels.Kind): Group? = when (kind) {
        NabdaChannels.Kind.PRAYER -> Group.PRAYER
        NabdaChannels.Kind.SALAWAT -> Group.SALAWAT
        else -> null
    }

    /**
     * Pure selection of the active built-in recording key for [group], or null when Nabda's tone
     * or a custom phone ringtone URI should be used instead.
     */
    fun selectBuiltInKey(
        group: Group,
        chosenKey: String?,
        availableKeys: Set<String>
    ): String? {
        val trimmed = chosenKey?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return group.defaultKey.takeIf { it in availableKeys }
        }
        if (trimmed == NABDA_TONE_KEY) return null
        if (trimmed in knownKeys) {
            return when {
                trimmed in availableKeys -> trimmed
                group.defaultKey in availableKeys -> group.defaultKey
                else -> null
            }
        }
        return null
    }

    /** Builds a name-based raw resource URI so numeric R.raw shifts never break saved channels. */
    internal fun rawResourceUriString(packageName: String, rawName: String): String =
        "android.resource://$packageName/raw/$rawName"

    @SuppressLint("DiscouragedApi")
    private fun rawResId(context: Context, rawName: String): Int =
        context.resources.getIdentifier(rawName, "raw", context.packageName)

    private fun resourceUri(context: Context, rawName: String): Uri =
        Uri.parse(rawResourceUriString(context.packageName, rawName))

    fun available(context: Context, group: Group): List<ResolvedSound> =
        entries.mapNotNull { entry ->
            if (entry.group != group) return@mapNotNull null
            val id = rawResId(context, entry.rawName)
            if (id == 0) null else ResolvedSound(entry, id, resourceUri(context, entry.rawName))
        }

    fun availableByKey(context: Context, group: Group): Map<String, ResolvedSound> =
        available(context, group).associateBy { it.entry.key }

    fun hasFajrAdhan(context: Context): Boolean = rawResId(context, FAJR_RAW_NAME) != 0

    fun fajrUri(context: Context): Uri? {
        val id = rawResId(context, FAJR_RAW_NAME)
        return if (id == 0) null else resourceUri(context, FAJR_RAW_NAME)
    }
}
