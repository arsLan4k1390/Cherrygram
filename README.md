<p align="center">
  <img src="docs/images/banner.svg" width="100%" alt="Cherrygram: Telegram for Android, with the settings you always wanted">
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=uz.unnarsx.cherrygram"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80" alt="Get it on Google Play"></a>
  <a href="https://github.com/arsLan4k1390/Cherrygram/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" height="80" alt="Get it on GitHub"></a>
  <a href="https://t.me/cherrygram"><img src="docs/images/telegram-channel.svg" height="80" alt="Cherrygram channel on Telegram"></a>
</p>

<p align="center">
  <a href="https://github.com/arsLan4k1390/Cherrygram/releases/latest"><img src="https://img.shields.io/github/v/release/arsLan4k1390/Cherrygram?label=release&labelColor=3f0d1b&color=e64c7f" alt="Latest release"></a>
  <a href="https://play.google.com/store/apps/details?id=uz.unnarsx.cherrygram"><img src="https://img.shields.io/badge/Google_Play-780K%2B-e64c7f?labelColor=3f0d1b" alt="Google Play installs"></a>
  <a href="https://github.com/arsLan4k1390/Cherrygram/releases"><img src="https://img.shields.io/github/downloads/arsLan4k1390/Cherrygram/total?label=GitHub%20downloads&labelColor=3f0d1b&color=e64c7f" alt="GitHub downloads"></a>
  <a href="https://github.com/arsLan4k1390/Cherrygram/stargazers"><img src="https://img.shields.io/github/stars/arsLan4k1390/Cherrygram?style=flat&labelColor=3f0d1b&color=e64c7f" alt="GitHub stars"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-e64c7f?labelColor=3f0d1b" alt="License: GPL-3.0-or-later"></a>
</p>

Cherrygram is an unofficial Telegram client for Android, built on the [official app's source code](https://github.com/DrKLO/Telegram).

The fork focuses on three things: stability, a great camera, and a design inspired by Apple, Samsung and Google guidelines.

## Download

| Source | What you get |
| --- | --- |
| [Google Play](https://play.google.com/store/apps/details?id=uz.unnarsx.cherrygram) | Stable version, updated by the store |
| [GitHub Releases](https://github.com/arsLan4k1390/Cherrygram/releases/latest) | Stable APKs and changelogs |
| [@CherrygramAPKs](https://t.me/CherrygramAPKs) | Stable APKs in Telegram |
| [@CherrygramBetaAPKs](https://t.me/CherrygramBetaAPKs) | Beta versions |

Requires Android 7.0 or later.

## Community

- [Channel](https://t.me/cherrygram): news and releases
- [Support group](https://t.me/CherrygramSupport): questions and bug reports
- [Crowdin](https://crowdin.com/project/cherrygram): help translate Cherrygram
- [Website](https://arslan4k1390.github.io/cherrygram/) and [privacy policy](https://arslan4k1390.github.io/cherrygram/privacy)
- [TikTok](https://www.tiktok.com/@cherrygram_official): short videos about features

## Building

You need Android Studio 2025.1.4, Android SDK 36 and Android NDK 27.2.12479018.

1. Clone the `main_Reproducible_Builds` branch with its submodules:

   ```bash
   git clone -b main_Reproducible_Builds --recursive --shallow-submodules https://github.com/arsLan4k1390/Cherrygram.git
   ```

   If you forgot `--recursive`, run this inside the `Cherrygram` folder:

   ```bash
   git submodule update --init --recursive --depth=1
   ```
2. Switch to `main_Reproducible_Builds` branch and follow the instructions listed in `README.md`
3. To sign the app, fill in `storeFile`, `storePassword`, `keyAlias` and `keyPassword` in the `build.gradle` of `TMessagesProj_App`, `TMessagesProj_AppHuawei` and `TMessagesProj_AppStandalone`.
4. In the [Firebase console](https://console.firebase.google.com/), create two Android apps with the IDs `uz.unnarsx.cherrygram` and `uz.unnarsx.cherrygram.beta`. Enable Firebase Messaging, download `google-services.json` and put it in `TMessagesProj`.
5. Fill in the values in `TMessagesProj/src/main/java/uz/unnarsx/cherrygram/Extra.kt`. Each one has a link to where you get it.
6. Open the project in Android Studio (open it, don't import it) and build.

Telegram's own documentation: [API](https://core.telegram.org/api), [MTProto](https://core.telegram.org/mtproto).

## Contributors

Maintained by [arsLan4k1390](https://github.com/arsLan4k1390), with help from [everyone who has contributed](https://github.com/arsLan4k1390/Cherrygram/graphs/contributors).

Cherrygram also builds on the work of [Catogram](https://github.com/Catogram/Catogram), [Nekogram](https://gitlab.com/Nekogram/Nekogram), [exteraGram](https://github.com/exteraSquad/exteraGram), [OwlGram](https://github.com/OwlGramDev/OwlGram), [Telegraher](https://github.com/nikitasius/Telegraher) and [Telegram Monet](https://github.com/c3r5b8/Telegram-Monet).

## License

[GNU GPL v3.0 or later](LICENSE), with [additional terms](ADDITIONAL_TERMS.md) about attribution and the use of the Cherrygram name, logos and app icons.
