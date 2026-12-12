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

package uz.unnarsx.cherrygram.chats.gemini.network;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.utils.proxy.ProxySettings;

import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Credentials;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import uz.unnarsx.cherrygram.chats.gemini.GeminiErrorDTO;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

public class ApiClient {
    private static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static String getUrl(String path) {
        String baseUrl = CherrygramMessagesConfig.INSTANCE.getGeminiBaseUrl().trim();
        if (baseUrl.isEmpty()) {
            baseUrl = DEFAULT_BASE_URL;
        } else if (!baseUrl.contains("://")) {
            baseUrl = "https://" + baseUrl;
        }
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + "/v1beta/models" + path;
    }

    public static OkHttpClient createClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS);

        Proxy.Type type = Proxy.Type.SOCKS;
        String address = null;
        int port = 0;
        String user = null;
        String password = null;

        int mode = CherrygramMessagesConfig.INSTANCE.getGeminiProxyMode();
        if (mode == CherrygramMessagesConfig.GEMINI_PROXY_TELEGRAM) {
            if (SharedConfig.isProxyEnabled() && SharedConfig.currentProxy.settings.getType() == ProxySettings.Type.SOCKS5) {
                ProxySettings settings = SharedConfig.currentProxy.settings;
                address = settings.getAddress();
                port = settings.getPort();
                user = settings.getUser();
                password = settings.getPassword();
            }
        } else if (mode == CherrygramMessagesConfig.GEMINI_PROXY_CUSTOM) {
            if (CherrygramMessagesConfig.INSTANCE.getGeminiProxyType() == CherrygramMessagesConfig.GEMINI_PROXY_HTTP) {
                type = Proxy.Type.HTTP;
            }
            address = CherrygramMessagesConfig.INSTANCE.getGeminiProxyAddress().trim();
            port = CherrygramMessagesConfig.INSTANCE.getGeminiProxyPort();
            user = CherrygramMessagesConfig.INSTANCE.getGeminiProxyUser();
            password = CherrygramMessagesConfig.INSTANCE.getGeminiProxyPassword();
        }

        if (address == null || address.isEmpty() || port <= 0) return builder.build();

        InetSocketAddress proxyAddress = InetSocketAddress.createUnresolved(address, port);
        builder.proxy(new Proxy(type, proxyAddress));

        if (user != null && !user.isEmpty()) {
            if (type == Proxy.Type.HTTP) {
                String credential = Credentials.basic(user, password);
                builder.proxyAuthenticator((route, response) -> response.request().newBuilder()
                        .header("Proxy-Authorization", credential)
                        .build());
            } else {
                PasswordAuthentication authentication = new PasswordAuthentication(user, password.toCharArray());
                Authenticator.setDefault(new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        if (getRequestorType() == RequestorType.PROXY
                                && proxyAddress.getHostString().equals(getRequestingHost())
                                && proxyAddress.getPort() == getRequestingPort()) {
                            return authentication;
                        }
                        return null;
                    }
                });
            }
        }

        return builder.build();
    }

    public static String getErrorMessage(int responseCode, String responseBody) {
        try {
            GeminiErrorDTO.ErrorDetails error = new Gson().fromJson(responseBody, GeminiErrorDTO.ErrorResponse.class).getError();
            return "Error " + error.getCode() + ": " + error.getMessage();
        } catch (Exception e) {
            return "Error " + responseCode + ": " + responseBody;
        }
    }

    public static void fetchModels(Context context, Theme.ResourcesProvider resourcesProvider, String apiKey, ApiCallback callback) {
        AlertDialog progressDialog = new AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER, resourcesProvider);
        executor.execute(() -> {
            List<ModelInfo> modelList = new ArrayList<>();
            try {
                AndroidUtilities.runOnUIThread(progressDialog::show);

                Request request = new Request.Builder()
                        .url(getUrl(""))
                        .header("x-goog-api-key", apiKey.trim())
                        .header("Accept-Language", LocaleController.getInstance().getCurrentLocale().getLanguage())
                        .build();

                try (Response response = createClient().newCall(request).execute()) {
                    String responseBody = response.body().string();

                    if (response.isSuccessful()) {
                        JsonObject jsonObject = JsonParser.parseString(responseBody).getAsJsonObject();
                        JsonArray modelsArray = jsonObject.getAsJsonArray("models");

                        for (JsonElement element : modelsArray) {
                            JsonObject obj = element.getAsJsonObject();
                            String name = obj.get("name").getAsString();
                            String displayName = obj.get("displayName").getAsString();
                            String description = obj.has("description") ? obj.get("description").getAsString() : null;
                            modelList.add(new ModelInfo(name, displayName, description));
                        }
                    } else {
                        CherrygramLogger.e(() -> "Ошибка API_ERROR: " + response.code() + " " + responseBody);
                        showErrorAlert(context, progressDialog, resourcesProvider, getErrorMessage(response.code(), responseBody));
                    }
                }
            } catch (Exception e) {
                CherrygramLogger.e(() -> "Ошибка NETWORK_ERROR: " + e.getMessage());
                showErrorAlert(context, progressDialog, resourcesProvider, e.toString());
            }
            dismissProgressDialog(progressDialog);

            callback.onResult(modelList);
        });
    }

    private static void showErrorAlert(Context context, AlertDialog progressDialog, Theme.ResourcesProvider resourcesProvider, String message) {
        dismissProgressDialog(progressDialog);

        AndroidUtilities.runOnUIThread(() -> new AlertDialog.Builder(context, AlertDialog.ALERT_TYPE_MESSAGE, resourcesProvider)
                .setTitle(getString(R.string.CP_GeminiAI_Header))
                .setMessage(message)
                .setPositiveButton(getString(R.string.OK), null)
                .create()
                .show());
    }

    private static void dismissProgressDialog(AlertDialog progressDialog) {
        AndroidUtilities.runOnUIThread(() -> {
            try {
                if (progressDialog.isShowing()) progressDialog.dismiss();
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        });
    }

}
