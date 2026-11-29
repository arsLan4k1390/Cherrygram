/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.preferences

import org.telegram.ui.ActionBar.BaseFragment
import uz.unnarsx.cherrygram.donates.adsgram.AdsScreen
import uz.unnarsx.cherrygram.preferences.folders.FoldersPreferencesEntry
import uz.unnarsx.cherrygram.preferences.tabs.MainTabsPreferencesEntry

object CherrygramPreferencesNavigator {

    // A settings stack can belong to a different slot than UserConfig.selectedAccount.
    private fun <T : BaseFragment> T.openFor(host: BaseFragment): T {
        setCurrentAccount(host.currentAccount)
        host.presentFragment(this)
        return this
    }

    fun createCherrySettings(fragment: BaseFragment): BaseFragment =
        CGPreferencesEntry().openFor(fragment)

    fun createGeneral(fragment: BaseFragment): BaseFragment =
        GeneralPreferencesEntry().openFor(fragment)

    fun createAppearance(fragment: BaseFragment): BaseFragment =
        AppearancePreferencesEntry().openFor(fragment)

    fun createAppIcons(fragment: BaseFragment): BaseFragment =
        AppIconsPreferencesEntry().openFor(fragment)

    fun createFoldersPrefs(fragment: BaseFragment): BaseFragment =
        FoldersPreferencesEntry().openFor(fragment)

    fun createTabs(fragment: BaseFragment): BaseFragment =
        MainTabsPreferencesEntry().openFor(fragment)

    fun createMessagesAndProfiles(fragment: BaseFragment): BaseFragment =
        MessagesAndProfilesPreferencesEntry().openFor(fragment)

    fun createChats(fragment: BaseFragment): BaseFragment =
        ChatsPreferencesEntry().openFor(fragment)

    fun createMessages(fragment: BaseFragment): BaseFragment =
        MessagesPreferencesEntry().openFor(fragment)

    fun createGemini(fragment: BaseFragment): BaseFragment =
        GeminiPreferencesEntry().openFor(fragment)

    fun createMessageFilter(fragment: BaseFragment): BaseFragment =
        MessageFiltersPreferencesEntry().openFor(fragment)

    fun createMessageMenu(fragment: BaseFragment): BaseFragment =
        MessageMenuPreferencesEntry().openFor(fragment)

    fun createCamera(fragment: BaseFragment): BaseFragment =
        CameraPreferencesEntry().openFor(fragment)

    fun createExperimental(fragment: BaseFragment): BaseFragment =
        ExperimentalPreferencesEntry().openFor(fragment)

    fun createPrivacy(fragment: BaseFragment): BaseFragment =
        PrivacyPreferencesEntry().openFor(fragment)

    fun createGhost(fragment: BaseFragment): BaseFragment =
        PrivacyPreferencesEntry(PrivacyPreferencesEntry.Section.GHOST).openFor(fragment)

    fun createDeleted(fragment: BaseFragment): BaseFragment =
        PrivacyPreferencesEntry(PrivacyPreferencesEntry.Section.DELETED).openFor(fragment)

    @JvmOverloads
    fun createDonate(fragment: BaseFragment, force: Boolean = false): BaseFragment =
        DonatesPreferencesEntry().forceShowDonates(force).openFor(fragment)

    fun createAlternativeSupport(fragment: BaseFragment): BaseFragment =
        AlternativeSupportScreen().openFor(fragment)

    fun createStars(fragment: BaseFragment, customTitle: String?, userName: String?, type: Int) = fragment.presentFragment(StarsIntroActivityCG(customTitle, userName, type))

    fun createADS(fragment: BaseFragment): BaseFragment =
        AdsScreen().openFor(fragment)

    fun createAbout(fragment: BaseFragment): BaseFragment =
        AboutPreferencesEntry().openFor(fragment)

    // 11.6 folded the old debug screen into Experimental; keep existing deep links working.
    fun createDebug(fragment: BaseFragment): BaseFragment = createExperimental(fragment)

}
