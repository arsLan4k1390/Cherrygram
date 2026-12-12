/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.core.ui.sharedMediaTabs

import org.telegram.messenger.R
import org.telegram.ui.Components.SharedMediaLayout
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig

object SharedMediaTabsManager {

    enum class TabType(val tabId: Int, val titleRes: Int) {
        POSTS(SharedMediaLayout.TAB_STORIES, R.string.ProfileStories),
        GIFTS(SharedMediaLayout.TAB_GIFTS, R.string.ProfileGifts),
        SAVED_DIALOGS(SharedMediaLayout.TAB_SAVED_DIALOGS, R.string.SavedDialogsTab),
        GROUP_USERS(SharedMediaLayout.TAB_GROUPUSERS, R.string.GroupMembers),
        MEDIA(SharedMediaLayout.TAB_PHOTOVIDEO, R.string.SharedMediaTab2),
        SAVED_MESSAGES(SharedMediaLayout.TAB_SAVED_MESSAGES, R.string.SavedMessagesTab2),
        FILES(SharedMediaLayout.TAB_FILES, R.string.SharedFilesTab2),
        LINKS(SharedMediaLayout.TAB_LINKS, R.string.SharedLinksTab2),
        MUSIC(SharedMediaLayout.TAB_AUDIO, R.string.SharedMusicTab2),
        POLLS(SharedMediaLayout.TAB_POLL, R.string.SharedPollTab),
        VOICE(SharedMediaLayout.TAB_VOICE, R.string.SharedVoiceTab2),
        GIFS(SharedMediaLayout.TAB_GIF, R.string.SharedGIFsTab2),
        COMMON_GROUPS(SharedMediaLayout.TAB_COMMON_GROUPS, R.string.SharedGroupsTab2),
        SIMILAR(SharedMediaLayout.TAB_RECOMMENDED_CHANNELS, R.string.SimilarChannelsTab)
    }

    data class Tab(
        @JvmField var type: TabType,
        @JvmField var enabled: Boolean
    )

    @JvmStatic
    fun getAllTabs(): MutableList<Tab> {
        val remaining = TabType.entries.toMutableList()
        val result = mutableListOf<Tab>()

        for (p in CherrygramAppearanceConfig.sharedMediaTabsOrder.split(",")) {
            if (p.isEmpty()) continue
            val disabled = p.startsWith("!")
            val type = try {
                TabType.valueOf(if (disabled) p.substring(1) else p)
            } catch (_: Exception) {
                continue
            }
            if (!remaining.remove(type)) continue
            result.add(Tab(type, !disabled))
        }
        for (type in remaining) result.add(Tab(type, true))
        return result
    }

    @JvmStatic
    fun saveTabs(tabs: List<Tab>) {
        CherrygramAppearanceConfig.sharedMediaTabsOrder = tabs.joinToString(",") { (if (it.enabled) "" else "!") + it.type.name }
    }

    fun isCustom(): Boolean = CherrygramAppearanceConfig.sharedMediaTabsOrder.isNotEmpty()

    fun isHidden(tabId: Int): Boolean {
        if (CherrygramAppearanceConfig.sharedMediaTabsOrder.isEmpty()) return false
        return getAllTabs().any { !it.enabled && it.type.tabId == tabId }
    }

    @JvmStatic
    fun reset() {
        CherrygramAppearanceConfig.sharedMediaTabsOrder = ""
    }

    @JvmStatic
    fun <T> arrange(tabs: MutableList<T>, idOf: (T) -> Int) {
        if (CherrygramAppearanceConfig.sharedMediaTabsOrder.isEmpty() || tabs.isEmpty()) return

        val layout = getAllTabs()
        val hidden = layout.filter { !it.enabled }.map { it.type.tabId }.toSet()
        val position = HashMap<Int, Int>()
        layout.forEachIndexed { index, tab -> position[tab.type.tabId] = index }

        var result = tabs.filter { idOf(it) !in hidden }
        if (result.isEmpty()) result = tabs.toList()

        val sorted = result.sortedBy { position[idOf(it)] ?: Int.MAX_VALUE }
        tabs.clear()
        tabs.addAll(sorted)
    }

}
