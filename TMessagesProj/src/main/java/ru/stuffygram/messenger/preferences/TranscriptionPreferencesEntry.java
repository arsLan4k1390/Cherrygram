package ru.stuffygram.messenger.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import ru.stuffygram.messenger.core.configs.StuffyConfig;
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper;
import ru.stuffygram.messenger.helpers.ui.PopupHelper;
import ru.stuffygram.messenger.preferences.helpers.SettingsHelper;

/**
 * Stuffygram: «Расшифровка голосовых» — бесплатная офлайн-расшифровка голосовых сообщений и кружков.
 */
public class TranscriptionPreferencesEntry extends BaseCGPreferencesEntry {

    private final int freeRow = 1;
    private final int langRow = 2;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("transcription_preferences_screen");
        return getString(R.string.ST_Transcription);
    }

    @Override
    protected String getKey() {
        return "st_transcription";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.ST_Transcription)));
        items.add(SettingsHelper.asSwitchCG(freeRow, getString(R.string.ST_Transcription_Free), getString(R.string.ST_Transcription_Free_Desc))
                .setChecked(StuffyConfig.isFreeTranscription())
                .slug("freeTranscription")
        );
        items.add(UItem.asButton(langRow, getString(R.string.ST_Transcription_Lang), getLangValueText())
                .slug("transcriptionLang")
        );
        items.add(UItem.asShadow(getString(R.string.ST_Transcription_Desc)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == freeRow) {
            StuffyConfig.setFreeTranscription(!StuffyConfig.isFreeTranscription());
            SettingsHelper.updateCheckState(view, StuffyConfig.isFreeTranscription());
        } else if (item.id == langRow) {
            final ArrayList<String> keys = new ArrayList<>();
            final ArrayList<String> values = new ArrayList<>();
            keys.add(getString(R.string.ST_Transcription_Lang_Ru));
            values.add("ru");
            keys.add(getString(R.string.ST_Transcription_Lang_En));
            values.add("en");
            final int selected = Math.max(0, values.indexOf(StuffyConfig.getTranscriptionLang()));
            PopupHelper.show(keys, getString(R.string.ST_Transcription_Lang), selected, getContext(), i -> {
                StuffyConfig.setTranscriptionLang(values.get(i));
                SettingsHelper.updateButtonValue(view, getLangValueText());
            });
        }
    }

    private String getLangValueText() {
        return "en".equals(StuffyConfig.getTranscriptionLang())
                ? getString(R.string.ST_Transcription_Lang_En)
                : getString(R.string.ST_Transcription_Lang_Ru);
    }
}
