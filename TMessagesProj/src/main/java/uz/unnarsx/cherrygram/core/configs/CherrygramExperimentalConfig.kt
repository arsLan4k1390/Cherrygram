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

package uz.unnarsx.cherrygram.core.configs

import android.app.Activity
import android.content.SharedPreferences
import org.telegram.messenger.ApplicationLoader
import uz.unnarsx.cherrygram.preferences.boolean
import uz.unnarsx.cherrygram.preferences.float

object CherrygramExperimentalConfig {

    private val sharedPreferences: SharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)

    var recordOOMasNonFatal by sharedPreferences.boolean("CG_Record_OOM_AS_NF", true)
    var use_CG_OOMHandler by sharedPreferences.boolean("CG_Use_CG_OOMHandler", true)
    var oomHandlerPopup by sharedPreferences.boolean("CG_OOMHandlerPopup", false)
    var oomHandlerPopupThreshold by sharedPreferences.float("CG_OOMHandlerPopupThreshold", 95f)

}