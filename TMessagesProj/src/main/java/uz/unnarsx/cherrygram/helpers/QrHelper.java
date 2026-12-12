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

package uz.unnarsx.cherrygram.helpers;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.TelegramQRCodeWriter;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashMap;

import uz.unnarsx.cherrygram.core.CherrygramLogger;

public class QrHelper {

    public static Bitmap createQR(String text) {
        try {
            HashMap<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 0);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            TelegramQRCodeWriter writer = new TelegramQRCodeWriter();
            Drawable logo = ContextCompat.getDrawable(ApplicationLoader.applicationContext, R.drawable.cg_logo_notch);
            if (logo != null) {
                writer.setCenterDrawable(logo.mutate());
            }
            return writer.encode(text, 768, 768, hints, null, 1.0f, Color.WHITE, Color.BLACK);
        } catch (Exception e) {
            CherrygramLogger.e(e);
        }
        return null;
    }

}
