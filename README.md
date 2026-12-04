# Stuffygram

Stuffygram is an unofficial Android messaging client based on Telegram for Android and Cherrygram-derived code. It is not affiliated with Telegram FZ-LLC or the original Cherrygram maintainers. Original copyright notices and upstream license terms are retained.

This checkout is hosted at [DranikTT/EclipseGram](https://github.com/DranikTT/EclipseGram); the GitHub repository slug has not yet been renamed to match the Stuffygram app branding.

## Upstream projects and attribution

- [Telegram for Android](https://github.com/DrKLO/Telegram)
- [Cherrygram source project](https://github.com/arsLan4k1390/Cherrygram)
- Additional upstream projects and their licenses are acknowledged in the source and retained notices.

Official Stuffygram community, release/OTA, translation, website, privacy-policy, and donation destinations have not been provided. Community and OTA controls are disabled, and no Cherrygram remote-config or deleted-gifts feed is used. The known repository URL is used only for project links; configure official endpoints before publishing public builds.

## API and protocol documentation

- Telegram API: https://core.telegram.org/api
- MTProto: https://core.telegram.org/mtproto

## Compilation

You will need Android Studio 2025.1.4, Android NDK 27.2.12479018, and Android SDK 36.

1. Clone this repository with its submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/DranikTT/EclipseGram.git Stuffygram
   ```
2. Open the project in Android Studio (open the project; do not import it).
3. Put your Telegram `API_ID` and `API_HASH` in the ignored root `local.properties` file. Do not commit these values.
4. For Firebase/Google services, register an Android app with package ID `ru.stuffygram.messenger` and replace the corresponding `google-services.json` with the configuration generated for that app. Register `ru.stuffygram.messenger.beta` as well if you build the beta variant. The checked-in service JSON files still contain upstream Firebase project credentials; changing their package names does not make those credentials Stuffygram's. Huawei builds likewise require project-owned AGConnect configuration.
5. Configure your own release signing keys in the relevant app module Gradle files before making a release build.
6. Build the debug APK with:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```

The application ID is `ru.stuffygram.messenger`. It installs as a separate Android app from older builds that used the previous application ID.

## Thanks

Thanks to the Telegram, Cherrygram, Catogram, Nekogram, exteraGram, OwlGram, Telegraher, and Telegram Monet projects and their contributors. Please retain the original copyright and license notices when redistributing derived code.
