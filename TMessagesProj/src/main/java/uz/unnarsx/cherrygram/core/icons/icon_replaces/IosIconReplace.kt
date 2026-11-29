package uz.unnarsx.cherrygram.core.icons.icon_replaces

import org.telegram.messenger.R

/** Telegram-iOS phone templates, converted from the pinned PDFs in IPHONE.md. Unmapped IDs, account photos and animated emoji stay native. */
class IosIconReplace : BaseIconReplace() {
    override val replaces = hashMapOf(
        R.drawable.msg_viewchats to R.drawable.cg_ios_chat,
        R.drawable.msg_discussion to R.drawable.cg_ios_chat,
        R.drawable.msg_contacts to R.drawable.cg_ios_contacts,
        R.drawable.msg_calls to R.drawable.cg_ios_call,
        R.drawable.msg_calls_regular to R.drawable.cg_ios_call,
        R.drawable.msg_settings to R.drawable.cg_ios_settings,
        R.drawable.msg_settings_old to R.drawable.cg_ios_settings,
        R.drawable.outline_header_search to R.drawable.cg_ios_search,
        R.drawable.msg_search to R.drawable.cg_ios_search,
        R.drawable.msg_input_attach2 to R.drawable.cg_ios_attach,
        R.drawable.msg_input_attach2_solar to R.drawable.cg_ios_attach,
        R.drawable.input_attach to R.drawable.cg_ios_attach,
        R.drawable.send_plane_24 to R.drawable.cg_ios_send,
        R.drawable.msg_edit to R.drawable.cg_ios_edit,
        R.drawable.msg_folders to R.drawable.cg_ios_folder,
        R.drawable.msg2_folder to R.drawable.cg_ios_folder,
        R.drawable.msg_saved to R.drawable.cg_ios_saved,
        R.drawable.msg_copy to R.drawable.cg_ios_copy,
        R.drawable.msg_delete to R.drawable.cg_ios_delete,
        R.drawable.menu_reply to R.drawable.cg_ios_reply,
        R.drawable.msg_forward to R.drawable.cg_ios_forward
    )
}
