/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.Components.OutlineEditText;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Locale;

import ru.stuffygram.messenger.chats.gemini.network.ApiClient;
import ru.stuffygram.messenger.chats.gemini.network.ModelInfo;
import ru.stuffygram.messenger.core.configs.CherrygramMessagesConfig;
import ru.stuffygram.messenger.core.firebase.FirebaseAnalyticsHelper;
import ru.stuffygram.messenger.core.helpers.CGResourcesHelper;
import ru.stuffygram.messenger.core.helpers.DeeplinkHelper;
import ru.stuffygram.messenger.helpers.ui.PopupHelper;
import ru.stuffygram.messenger.preferences.helpers.SettingsHelper;

public class GeminiPreferencesEntry extends BaseCGPreferencesEntry {

    private final int geminiModelsListButton = 1;

    private OutlineEditText geminiApiKeyField;
    private OutlineEditText geminiModelNameField;
    private OutlineEditText geminiSystemPromptField;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("gemini_preferences_screen");
        return getString(R.string.CP_GeminiAI_Header);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Gemini;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.CP_GeminiAI_API_Key)));
        geminiApiKeyField = new OutlineEditText(getContext(), getResourceProvider());
        geminiApiKeyField.getEditText().setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        geminiApiKeyField.getEditText().setImeOptions(EditorInfo.IME_ACTION_NEXT);
        geminiApiKeyField.getEditText().setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT){
                doOnDone();
            }
            return false;
        });
        geminiApiKeyField.setHint("\uD83D\uDD11");
        geminiApiKeyField.getEditText().setSingleLine(false);
        geminiApiKeyField.getEditText().setFilters(getInputFilter());
        if (!TextUtils.isEmpty(CherrygramMessagesConfig.INSTANCE.getGeminiApiKey())) {
            geminiApiKeyField.getEditText().setText(CherrygramMessagesConfig.INSTANCE.getGeminiApiKey());
        }
        geminiApiKeyField.setMinimumHeight(200);
        geminiApiKeyField.setPadding(dp(16), dp(12), dp(16), dp(12));
        geminiApiKeyField.getEditText().setPadding(dp(16), dp(12), dp(16), dp(12));
        items.add(SettingsHelper.asCustomWithBackground(geminiApiKeyField)
                .slug("apiKeyField")
        );
        items.add(UItem.asShadow(getGeminiApiKeyAdvice()));

        items.add(UItem.asHeader(getString(R.string.CP_GeminiAI_Model)));
        geminiModelNameField = new OutlineEditText(getContext(), getResourceProvider());
        geminiModelNameField.getEditText().setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        geminiModelNameField.getEditText().setImeOptions(EditorInfo.IME_ACTION_NEXT);
        geminiModelNameField.getEditText().setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT){
                doOnDone();
            }
            return false;
        });
        geminiModelNameField.setHint("\uD83E\uDD16");
        geminiModelNameField.getEditText().setSingleLine(true);
        geminiModelNameField.getEditText().setFilters(getInputFilter());
        geminiModelNameField.getEditText().setHint(getString(R.string.CP_GeminiAI_Sample) + " gemini-1.5-flash");
        geminiModelNameField.getEditText().setText(CherrygramMessagesConfig.INSTANCE.getGeminiModelName());
        geminiModelNameField.setMinimumHeight(200);
        geminiModelNameField.setPadding(dp(16), dp(12), dp(16), dp(12));
        geminiModelNameField.getEditText().setPadding(dp(16), dp(12), dp(16), dp(12));
        items.add(SettingsHelper.asCustomWithBackground(geminiModelNameField)
                .slug("modelName")
        );

        items.add(
                SettingsHelper.asTextDetail(
                        geminiModelsListButton,
                        R.drawable.msg_list,
                        getString(R.string.CP_GeminiAI_Model_Selector),
                        getString(R.string.CP_GeminiAI_Model_Selector_Desc)
                )
        );
        items.add(UItem.asShadow(getGeminiModelNameAdvice()));

        items.add(UItem.asHeader(getString(R.string.CP_GeminiAI_System_Prompt)));
        geminiSystemPromptField = new OutlineEditText(getContext(), getResourceProvider());
        geminiSystemPromptField.getEditText().setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        geminiSystemPromptField.getEditText().setImeOptions(EditorInfo.IME_ACTION_DONE);
        geminiSystemPromptField.getEditText().setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE){
                doOnDone();
            }
            return false;
        });
        geminiSystemPromptField.setHint("⚙️");
        geminiSystemPromptField.getEditText().setSingleLine(false);
        geminiSystemPromptField.getEditText().setHint(getString(R.string.CP_GeminiAI_System_Prompt));
        geminiSystemPromptField.getEditText().setText(CherrygramMessagesConfig.INSTANCE.getGeminiSystemPrompt());
        geminiSystemPromptField.setMinimumHeight(200);
        geminiSystemPromptField.setPadding(dp(16), dp(12), dp(16), dp(12));
        geminiSystemPromptField.getEditText().setPadding(dp(16), dp(12), dp(16), dp(12));
        items.add(SettingsHelper.asCustomWithBackground(geminiSystemPromptField)
                .slug("systemPrompt")
        );
        items.add(UItem.asShadow(getString(R.string.CP_GeminiAI_System_Prompt_Desc)));

        items.add(UItem.asHeader(getString(R.string.CP_GeminiAI_Temperature)));
        items.add(
                UItem.asIntSlideView(
                        1,
                        1,
                        CherrygramMessagesConfig.INSTANCE.getGeminiTemperatureValue(),
                        10,
                        val -> String.format(Locale.US, "%.1f", val / 10f),
                        CherrygramMessagesConfig.INSTANCE::setGeminiTemperatureValue
                )
                .slug("temperature")
        );
        items.add(UItem.asShadow(getString(R.string.CP_GeminiAI_Temperature_Desc)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == geminiModelsListButton) {
            CherrygramMessagesConfig.INSTANCE.setGeminiApiKey(
                    geminiApiKeyField.getEditText().getText().toString()
            );

            ApiClient.fetchModels(
                    getContext(),
                    getResourceProvider(),
                    CherrygramMessagesConfig.INSTANCE.getGeminiApiKey(),
                    models -> AndroidUtilities.runOnUIThread(() -> {
                        if (models.isEmpty()) return;

                        ArrayList<String> modelShortTitleArray = new ArrayList<>();
                        ArrayList<String> modelFullTitleArray = new ArrayList<>();
                        ArrayList<String> modelDescriptionArray = new ArrayList<>();

                        for (ModelInfo model : models) {
                            modelShortTitleArray.add(model.name.replace("models/", ""));
                            modelFullTitleArray.add(model.displayName);
                            modelDescriptionArray.add(model.description);
                        }

                        PopupHelper.show(getString(R.string.CP_GeminiAI_Model), modelFullTitleArray, modelDescriptionArray, modelShortTitleArray.indexOf(CherrygramMessagesConfig.INSTANCE.getGeminiModelName()), getContext(), i -> {
                            CherrygramMessagesConfig.INSTANCE.setGeminiModelName(modelShortTitleArray.get(i));
                            geminiModelNameField.getEditText().setText(modelShortTitleArray.get(i));
                        }, getResourceProvider());
                    })
            );
        }
    }

    private InputFilter[] getInputFilter() {
        InputFilter filter = (source, start, end, dest, dstart, dend) -> {
            for (int i = start; i < end; i++) {
                if (Character.isWhitespace(source.charAt(i))) {
                    return "";
                }
            }
            return null;
        };
        return new InputFilter[] { filter };
    }

    private void doOnDone() {
        /*if (geminiApiKeyField.getEditText().length() == 0) {
            Vibrator v = (Vibrator) fragment.getParentActivity().getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) {
                v.vibrate(200);
            }
            AndroidUtilities.shakeView(geminiApiKeyField);
            return;
        }*/
        CherrygramMessagesConfig.INSTANCE.setGeminiApiKey(
                geminiApiKeyField.getEditText().getText().toString()
        );

        /*if (geminiModelNameField.getEditText().length() == 0) {
            Vibrator v = (Vibrator) fragment.getParentActivity().getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) {
                v.vibrate(200);
            }
            AndroidUtilities.shakeView(geminiModelNameField);
            return;
        }*/
        CherrygramMessagesConfig.INSTANCE.setGeminiModelName(
                geminiModelNameField.getEditText().getText().toString()
        );

        CherrygramMessagesConfig.INSTANCE.setGeminiSystemPrompt(
                geminiSystemPromptField.getEditText().getText().toString()
        );
    }

    private CharSequence getGeminiApiKeyAdvice() {
        String advise = getString(R.string.CP_GeminiAI_API_Key_Desc);

        Spannable htmlParsed = new SpannableString(Html.fromHtml(advise, Html.FROM_HTML_MODE_LEGACY));

        return CGResourcesHelper.INSTANCE.getUrlNoUnderlineText(htmlParsed);
    }

    private CharSequence getGeminiModelNameAdvice() {
        String advise = getString(R.string.CP_GeminiAI_Model_Desc);

        Spannable htmlParsed = new SpannableString(Html.fromHtml(advise, Html.FROM_HTML_MODE_LEGACY));

        return CGResourcesHelper.INSTANCE.getUrlNoUnderlineText(htmlParsed);
    }

}
