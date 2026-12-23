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

package uz.unnarsx.cherrygram.chats

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.core.content.edit
import org.telegram.messenger.AccountInstance
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.ChatObject
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.browser.Browser
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.INavigationLayout
import org.telegram.ui.ActionBar.SimpleActionBar
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ActionIntroActivity
import org.telegram.ui.CallLogActivity
import org.telegram.ui.CameraScanActivity
import org.telegram.ui.ChannelCreateActivity
import org.telegram.ui.ChatActivity
import org.telegram.ui.ContactsActivity
import org.telegram.ui.Components.ItemOptions
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.DialogsActivity
import org.telegram.ui.Gifts.GiftSheet
import org.telegram.ui.LaunchActivity
import org.telegram.ui.NewsActivity
import org.telegram.ui.ProxyListActivity
import org.telegram.ui.Wallet.GramWallet
import uz.unnarsx.cherrygram.chats.helpers.ChatActivityHelper
import uz.unnarsx.cherrygram.chats.helpers.ChatsHelper2
import uz.unnarsx.cherrygram.core.CherrygramLogger
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramPrivacyConfig
import uz.unnarsx.cherrygram.core.ui.mainTabs.MainTabsManager
import uz.unnarsx.cherrygram.donates.DonatesManager
import uz.unnarsx.cherrygram.helpers.CreateQRSheet
import uz.unnarsx.cherrygram.helpers.QRCodeSheet
import kotlin.math.abs

// I've created this so CG features can be injected in a source file with 1 line only (maybe)
// Because manual editing of drklo's sources harms your mental health.
object CGChatMenuInjector {

    fun injectCallShortcuts(headerItem: ActionBarMenuItem, userFull: TLRPC.UserFull?) {
        if (userFull != null && userFull.phone_calls_available) {
            headerItem.lazilyAddSubItem(
                ChatActivity.call,
                R.drawable.msg_callback,
                getString(R.string.Call)
            )
            if (userFull.video_calls_available) headerItem.lazilyAddSubItem(
                    ChatActivity.video_call,
                    R.drawable.msg_videocall,
                    getString(R.string.VideoCall)
            )
        }
    }

    fun injectCherrygramShortcuts(
        chatActivity: ChatActivity,
        headerItem: ActionBarMenuItem,
        currentChat: TLRPC.Chat?,
        currentUser: TLRPC.User?,
        secretChat: Boolean
    ) {
        val requireBiometrics = CherrygramPrivacyConfig.askBiometricsToOpenChat && !secretChat
        val isAnyButtonEnabled = requireBiometrics || CherrygramChatsConfig.shortcut_JumpToBegin
                    || CherrygramChatsConfig.shortcut_DeleteAll || CherrygramChatsConfig.shortcut_SavedMessages
                    || CherrygramChatsConfig.shortcut_Browser

        if (isAnyButtonEnabled) headerItem.lazilyAddColoredGap()

        if (requireBiometrics) {
            if (chatActivity.chatsPasswordHelper.shouldRequireBiometrics(currentUser?.id ?: 0, currentChat?.id ?: 0, 0)) {
                headerItem.lazilyAddSubItem(
                    ChatActivityHelper.OPTION_DO_NOT_ASK_PASSCODE,
                    R.drawable.msg_secret,
                    getString(R.string.SP_DoNotAskPin)
                )
            } else {
                headerItem.lazilyAddSubItem(
                    ChatActivityHelper.OPTION_ASK_PASSCODE,
                    R.drawable.msg_secret,
                    getString(R.string.SP_AskPin)
                )
            }
        }

        if (CherrygramChatsConfig.shortcut_JumpToBegin) headerItem.lazilyAddSubItem(
            ChatActivityHelper.OPTION_JUMP_TO_BEGINNING,
            R.drawable.ic_upward,
            getString(R.string.CG_JumpToBeginning)
        )

        if (currentChat != null && !isDeleteAllHidden(currentChat) && (ChatObject.isMegagroup(currentChat) || !ChatObject.isChannel(currentChat))) {
            if (CherrygramChatsConfig.shortcut_DeleteAll) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_DELETE_ALL_FROM_SELF,
                R.drawable.msg_delete,
                getString(R.string.CG_DeleteAllFromSelf)
            )
        }

        if (currentChat != null && !ChatObject.isChannel(currentChat) && currentChat.creator) headerItem.lazilyAddSubItem(
            ChatActivityHelper.OPTION_UPGRADE_GROUP,
                R.drawable.ic_upward,
                getString(R.string.UpgradeGroup)
        )

        if (currentChat != null && currentChat.id != abs(ChatsHelper2.getCustomChatID())
            || currentUser != null && currentUser.id != abs(ChatsHelper2.getCustomChatID())
        ) {
            if (CherrygramChatsConfig.shortcut_SavedMessages) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_GO_TO_SAVED,
                R.drawable.msg_saved,
                getString(R.string.SavedMessages)
            )
        }

        if (CherrygramChatsConfig.shortcut_Browser) headerItem.lazilyAddSubItem(
            ChatActivityHelper.OPTION_OPEN_TELEGRAM_BROWSER,
            R.drawable.msg_language,
            "Telegram Browser"
        )

    }

    fun injectNewsShortcuts(headerItem: ActionBarMenuItem, currentChat: TLRPC.Chat): ActionBarMenuItem.Item? {
        if (!ChatObject.isChannelAndNotMegaGroup(currentChat)) return null

        headerItem.lazilyAddSubItem(
            ChatActivityHelper.OPTION_ADD_TO_NEWS,
            R.drawable.news_plus,
            getString(R.string.ChannelAddToNews)
        )
        headerItem.lazilyAddSubItem(
            ChatActivityHelper.OPTION_REMOVE_FROM_NEWS,
            R.drawable.msg_leave,
            getString(R.string.ChannelRemoveFromNews)
        )
        headerItem.setSubItemShown(ChatActivityHelper.OPTION_ADD_TO_NEWS, false)
        headerItem.setSubItemShown(ChatActivityHelper.OPTION_REMOVE_FROM_NEWS, false)

        return headerItem.lazilyAddColoredGap().apply { setVisibility(View.GONE) }
    }

    fun injectAdminShortcuts(headerItem: ActionBarMenuItem, currentChat: TLRPC.Chat) {
        val isAnyButtonEnabled = CherrygramChatsConfig.admins_Reactions || CherrygramChatsConfig.admins_Permissions || CherrygramChatsConfig.admins_Administrators
                || CherrygramChatsConfig.admins_Members || CherrygramChatsConfig.admins_Statistics || CherrygramChatsConfig.admins_RecentActions

        if (isAnyButtonEnabled) headerItem.lazilyAddColoredGap()

        if (CherrygramChatsConfig.admins_Reactions && ChatObject.canChangeChatInfo(currentChat)) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_REACTIONS,
                R.drawable.msg_reactions2,
                getString(R.string.Reactions)
        )

        if (CherrygramChatsConfig.admins_Permissions && !(ChatObject.isChannel(currentChat) && !currentChat.megagroup) && !currentChat.gigagroup) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_PERMISSIONS,
                R.drawable.msg_permissions,
                getString(R.string.ChannelPermissions)
        )

        if (CherrygramChatsConfig.admins_Administrators) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_ADMINISTRATORS,
                R.drawable.msg_admins,
                getString(R.string.ChannelAdministrators)
        )

        if (CherrygramChatsConfig.admins_Members) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_MEMBERS,
                R.drawable.msg_groups,
                getString(R.string.ChannelMembers)
        )

        if (CherrygramChatsConfig.admins_Permissions && (ChatObject.isChannel(currentChat) && !currentChat.megagroup || currentChat.gigagroup)) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_PERMISSIONS,
                R.drawable.msg_user_remove,
                getString(R.string.ChannelBlacklist)
        )

        if (CherrygramChatsConfig.admins_Statistics && ChatObject.isBoostSupported(currentChat)) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_STATISTICS,
                R.drawable.msg_stats,
                getString(R.string.StatisticsAndBoosts)
        )

        if (CherrygramChatsConfig.admins_RecentActions) headerItem.lazilyAddSubItem(
                ChatActivityHelper.OPTION_FOR_ADMINS_RECENT_ACTIONS,
                R.drawable.msg_log,
                getString(R.string.EventLog)
        )

    }

    private fun isDeleteAllHidden(chat: TLRPC.Chat): Boolean {
        return /*Constants.Cherrygram_Support == chat.id*/ false
    }

    /** Dialogs Activity start */
    fun injectCreateChannel(io: ItemOptions, fragment: BaseFragment) {
        io.add(
            R.drawable.msg_channel,
            getString(R.string.NewChannel)
        ) {
            val preferences = fragment.messagesController.mainSettings

            if (!BuildVars.DEBUG_VERSION && preferences.getBoolean("channel_intro", false)) {
                val args = Bundle().apply {
                    putInt("step", 0)
                }
                fragment.presentFragment(ChannelCreateActivity(args))
            } else {
                fragment.presentFragment(ActionIntroActivity(ActionIntroActivity.ACTION_TYPE_CHANNEL_CREATE))
                preferences.edit { putBoolean("channel_intro", true) }
            }
        }
    }

    fun injectArchived(io: ItemOptions, fragment: BaseFragment) {
        io.addIf(
            !CherrygramPrivacyConfig.hideArchiveFromChatsList && (CherrygramAppearanceConfig.tabsHideAllChats || !MainTabsManager.hasTab(MainTabsManager.TabType.SETTINGS) || !CherrygramAppearanceConfig.showMainTabs),
            R.drawable.msg_archive,
            getString(R.string.ArchivedChats)
        ) {
            openArchivedChats(fragment)
        }
    }

    fun injectSaved(io: ItemOptions, fragment: BaseFragment) {
        io.addIf(
            !MainTabsManager.hasTab(MainTabsManager.TabType.SETTINGS) || !CherrygramAppearanceConfig.showMainTabs,
            R.drawable.msg_saved,
            getString(R.string.SavedMessages)
        ) {
            fragment.presentFragment(ChatActivity.of(ChatsHelper2.getCustomChatID()))
        }
    }

    fun injectCalls(io: ItemOptions, fragment: BaseFragment) {
        val showContacts = !CherrygramAppearanceConfig.showMainTabs || !MainTabsManager.hasTab(MainTabsManager.TabType.CONTACTS)
        val showCalls = !CherrygramAppearanceConfig.showMainTabs || !MainTabsManager.hasTab(MainTabsManager.TabType.CALLS)

        io.addGapIf(showContacts || showCalls)
        io.addIf(
            showContacts,
            R.drawable.msg_contacts,
            getString(R.string.Contacts)
        ) {
            fragment.presentFragment(ContactsActivity(null))
        }
        io.addIf(
            showCalls,
            R.drawable.msg_calls,
            getString(R.string.Calls)
        ) {
            val args = Bundle().apply {
                putBoolean("needFinishFragment", false)
                putBoolean("hasMainTabs", false)
            }
            fragment.presentFragment(CallLogActivity(args))
        }
    }

    fun injectNews(io: ItemOptions, fragment: BaseFragment) {
        io.addIf(
            fragment.messagesController.newsFeedAllowed() && (!CherrygramAppearanceConfig.showMainTabs /*|| !MainTabsManager.hasTab(MainTabsManager.TabType.NEWS*/),
            R.drawable.tabs_news_outline_24,
            getString(R.string.NewsTitle)
        ) {
            val args = Bundle().apply {
                putBoolean("hasMainTabs", false)
            }
            fragment.presentFragment(NewsActivity(args))
        }
    }

    fun isWaltAvailable(fragment: BaseFragment): Boolean {
        val wallet = GramWallet.getInstance(fragment.currentAccount)
        return wallet != null && wallet.hasWaltBalance()
    }

    fun injectWalt(io: ItemOptions, fragment: BaseFragment) {
        val wallet = GramWallet.getInstance(fragment.currentAccount)
        io.addIf(
            isWaltAvailable(fragment),
            R.drawable.wallet_money_solar,
            "Walt (ex. Wallet)"
        ) {
            Browser.openUrl(fragment.context, wallet.waltUrl)
        }
    }

    @JvmOverloads
    fun showQrMenu(fragment: BaseFragment, anchor: View, translateX: Int, translateY: Int, myQr: Runnable, bar: SimpleActionBar? = null, menuResourcesProvider: Theme.ResourcesProvider? = null) {
        if (bar != null && showQrMenuInBar(fragment, bar, myQr, menuResourcesProvider ?: fragment.resourceProvider)) return

        val io = ItemOptions.makeOptions(fragment, menuResourcesProvider, anchor)
        io.setLongPressSelectionEnabled(false)
        io.setGravity(android.view.Gravity.LEFT)
        io.add(R.drawable.msg_qrcode, getString(R.string.AuthAnotherClient)) { scanQR(fragment) }
        io.add(R.drawable.msg_qrcode, getString(R.string.CG_CreateQR)) { createQR(fragment) }
        io.addGap()
        io.add(R.drawable.msg_qrcode, getString(R.string.WalletShowMyQR)) { myQr.run() }
        if (translateY != 0) {
            io.forceBottom(true)
            io.translate(translateX.toFloat(), translateY.toFloat())
        }
        io.show()
    }

    private fun showQrMenuInBar(fragment: BaseFragment, bar: SimpleActionBar, myQr: Runnable, rp: Theme.ResourcesProvider?): Boolean {
        val context = fragment.context ?: return false
        val layout = ActionBarPopupWindow.ActionBarPopupWindowLayout(context, R.drawable.popup_fixed_alert4, rp, ActionBarPopupWindow.ActionBarPopupWindowLayout.FLAG_USE_SWIPEBACK)
        fun row(first: Boolean, last: Boolean, text: String, action: Runnable) {
            ActionBarMenuItem.addItem(first, last, layout, R.drawable.msg_qrcode, text, false, rp).setOnClickListener {
                bar.closeMenuOverlay(true)
                action.run()
            }
        }
        row(first = true, last = false, text = getString(R.string.AuthAnotherClient)) { scanQR(fragment) }
        row(first = false, last = false, text = getString(R.string.CG_CreateQR)) { createQR(fragment) }
        layout.addView(ActionBarPopupWindow.GapView(context, rp), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8))
        row(first = false, last = true, text = getString(R.string.WalletShowMyQR)) { myQr.run() }
        return bar.openBackButtonMenu(layout)
    }

    fun injectGifts(io: ItemOptions, currentAccount: Int, context: Context) {
        val available: Boolean = CherrygramAppearanceConfig.marketPlaceDrawerButton && DonatesManager.checkAllDonatedAccountsForMarketplace()

        io.addGapIf(available)

        io.addIf(
            available,
            R.drawable.menu_gift,
            getString(R.string.Gift2TitleSelf1)
        ) {
            AndroidUtilities.runOnUIThread {
                val alert = GiftSheet(context, currentAccount, UserConfig.getInstance(currentAccount).clientUserId, null, null)
                alert.show()
            }
        }
    }

    fun scanQR(fragment: BaseFragment?) {
        val activity = fragment?.parentActivity

        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            try {
                activity.requestPermissions(
                    arrayOf(Manifest.permission.CAMERA),
                    ActionIntroActivity.CAMERA_PERMISSION_REQUEST_CODE
                )
                return
            } catch (e: Exception) {
                CherrygramLogger.e(e)
            }
        }

        if (activity is LaunchActivity) {
            openCameraScanActivity(fragment)

            if (AndroidUtilities.isTablet() && activity.actionBarLayout != null && activity.rightActionBarLayout != null) {
                activity.actionBarLayout.rebuildFragments(INavigationLayout.REBUILD_FLAG_REBUILD_LAST)
                activity.rightActionBarLayout.rebuildFragments(INavigationLayout.REBUILD_FLAG_REBUILD_LAST)
            }
        }
    }

    fun createQR(fragment: BaseFragment?) {
        CreateQRSheet(fragment?.context, fragment, fragment?.resourceProvider).show()
    }

    fun injectProxySettings(io: ItemOptions, fragment: BaseFragment) {
        io.addGapIf(showProxyButton())
        io.addIf(
            showProxyButton(),
            R.drawable.shield_network_solar,
            getString(R.string.ProxySettings)
        ) {
            fragment.presentFragment(ProxyListActivity())
        }
    }

    fun showProxyButton() : Boolean {
        var available = false

        for (i in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            val userConfig = AccountInstance.getInstance(i).userConfig
            val phone = userConfig?.currentUser?.phone ?: continue

            if (
                phone.startsWith("7")/* || // RU, KZ
                phone.startsWith("98") || // Iran
                phone.startsWith("964") // Iraq*/
            ) {
                available = true
                break
            }
        }
        return available || CherrygramCoreConfig.isDevBuild()
    }

    private fun openCameraScanActivity(fragment: BaseFragment) {
        CameraScanActivity.showAsSheet(fragment, true, CameraScanActivity.TYPE_QR_UNIVERSAL, object : CameraScanActivity.CameraScanActivityDelegate {
            override fun processQr(text: String, action: Runnable): Boolean {
                AndroidUtilities.runOnUIThread({
                    action.run()
                    AndroidUtilities.runOnUIThread({
                        QRCodeSheet.text = text
                        QRCodeSheet(fragment).show()
                    }, 150L)
                }, 600L)
                return true
            }
        })
    }

    fun openArchivedChats(fragment: BaseFragment) {
        val args = Bundle().apply {
            putInt("folderId", 1)
        }
        fragment.presentFragment(DialogsActivity(args))
    }
    /** Dialogs Activity finish */

}