# 🍒 Cherrygram

Cherrygram is a third-party Telegram client with not many but useful modifications.

This is an unofficial fork of the original [Telegram App for Android](https://github.com/DrKLO/Telegram).

This branch is a public-source port of **Cherrygram 11.6.0 / Telegram Android 13.2.2**. It is not an official Telegram build.

## Current Maintainers

- [arsLan4k1390](https://github.com/arsLan4k1390)
- You? :)

## Contributors

- [arsLan4k1390](https://github.com/arsLan4k1390)


## Discussion

Join the [Cherrygram official channel](https://t.me/cherrygram)

Join the [Cherrygram official group](https://t.me/CherrygramSupport)


## API, Protocol documentation

Telegram API manuals: https://core.telegram.org/api

MTproto protocol manuals: https://core.telegram.org/mtproto


## Build this branch (11.6.0)

**Windows: [сборка 11.6 в отдельной папке, API для входа и проверка на устройстве](ports/repro-11.6.0/README.ru.md).** This checkout already contains the port. Do not apply the 11.4 patch, switch to the upstream reproducible-build branch, or overwrite a working 11.4 checkout.

Clone this branch into a new directory, then run `git submodule update --init --recursive --depth 1`. Recursive initialization is required for media, the isolated widget engine and its QuickJS dependency. Use JDK 17, Android SDK 36, Build Tools 36.0.0, NDK 27.2.12479018 and CMake 3.22.1. From the repository root run `bash gradlew :TMessagesProj_App:assembleAfatDebug` (Windows: `.\gradlew.bat :TMessagesProj_App:assembleAfatDebug`). Debug uses the developer's Android debug keystore; release signing is separate.

For login, put your own Telegram `api_id` and `api_hash` from [API development tools](https://my.telegram.org) in the ignored root file `cherrygram-api.properties`, one `key=value` per line. Without it the code can compile, but cannot log in. Do not commit this file or copy the old `Extra.kt` into the new tree. Use your own Firebase project for push notifications. No CI upload credentials are required for the local debug target.

**Cherrygram Settings → Appearance → iOS Liquid Glass** styles profile actions and music, navigation, chat bubbles and send controls, settings cards and switches, shared buttons, menus, dialogs and sheets. A colored control keeps its own hue; neutral glass picks up the local theme accent. Turn the style off to restore the stock surfaces.

The profile header and supported floating controls use the screen’s existing backdrop. Live refraction requires Android 13+, hardware rendering, and blur and Liquid Glass enabled in Power Saving. Ordinary controls without a backdrop use a tinted highlight and rim, not a screenshot or a blur over text and media. Use **Glare effects** to change or disable these highlights.

The public camera choices use Telegram's own camera, Camera2, or the system camera, not a proprietary CameraX backend.

## Port for the public reproducible-build source

For a Windows checkout of **Cherrygram 11.4.0 / Telegram 13.1.1**, use the [pinned source port and Windows instructions (RU)](ports/repro-11.4.0/README.ru.md). The [downloadable package](ports/repro-11.4.0/Cherrygram-port-11.4.0.zip) contains a Git patch, an optional guarded apply script, and the guide — **not an APK**. This ports the local privacy changes, app-wide palettes, public 11.6 launcher/About UI and local message, menu and navigation features without the missing 11.6 native trees. Apply it to the separate reproducible-build checkout, not to this 11.6 source tree.

To build **stock 11.4.0 without the ported features**, you can instead apply just the [debug signing fix](ports/repro-11.4.0/afat-debug-signing.patch) to that checkout with `git apply`. It switches `:TMessagesProj_App:assembleAfatDebug` from the placeholder `Your_Key.jks` to Android's default debug keystore. Release signing is unchanged. The full port already includes this fix.

## Privacy options in this fork

Open **Cherrygram Settings → Ghost Mode** or **Deleted messages**. The same controls are also in **Privacy and Security**. Both of these options are off by default and configured separately for each account:

- **Ghost mode** hides typing in one-to-one cloud chats. Opening a chat still clears its local unread count, but its history receipt is held until Telegram accepts an outgoing text in that chat. Failed sends and scheduled messages do not release it. Adding someone to the exception list or turning Ghost off releases pending receipts for the affected chats. Groups, secret chats and media playback receipts retain their normal behavior.
- By default Ghost stops advertising this session as online. **Use Ghost exceptions for online status** is a separate, confirmed action: it replaces the Telegram account’s Last Seen rules with *Nobody* plus the selected people. Those rules apply on other devices and remain when Ghost is off. After changing the list, apply it again. You can inspect or change the rules in Telegram’s **Last Seen** settings. Other sessions and actions such as sending a message can still reveal activity.
- **Keep deleted text on this device** copies ordinary cached text and captions before an incoming deletion removes them. Open **Deleted messages on this device** from the chat’s ⋮ menu. This is not recovery of past deletions. It does not store files, secret chats, spoilers, view-once/TTL or protected content; messages with unknown protection settings are skipped. The archive is in app-private, no-backup storage, separate from synchronized history. Clear it in Privacy and Security; disabling it or logging out also clears it.

Local Cherrygram options such as the compact message menu and bottom folder bar do not require a donation in this fork. This does not change Telegram Premium, purchases or supporter badges.

### Optional Rust pixel kernel

`Utilities.applyAlphaInvert` can use a Rust implementation of the RGBA/A8 pixel operation. The JNI signature, bitmap locking and C++ fallback are unchanged. The default build does not require a Rust toolchain for this kernel. To opt in on a configured Android checkout of **this branch**:

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android
bash gradlew :TMessagesProj_App:assembleAfatDebug -PcherryRustPixels=true
```

CMake invokes `rustc` from `PATH` (Rust 1.85 tested) and links one `no_std` object per ABI into the existing JNI library. Omit the property to build the C++ kernel. To run the kernel tests without the Android SDK:

```bash
rustc --edition=2021 --test TMessagesProj/jni/pixels/alpha_invert.rs -o /tmp/alpha-invert-tests
/tmp/alpha-invert-tests
```

Android instrumentation tests for the Ghost policy, archive and bitmap JNI call are in `TMessagesProj_AppTests`; run `bash gradlew :TMessagesProj_AppTests:connectedAfatDebugAndroidTest` with the Android prerequisites and a test device.

## Thanks to:
- [Catogram](https://github.com/Catogram/Catogram) and [Nekogram](https://gitlab.com/Nekogram/Nekogram)
- [exteraGram](https://github.com/exteraSquad/exteraGram) and [OwlGram](https://github.com/OwlGramDev/OwlGram)
- [Telegraher](https://github.com/nikitasius/Telegraher) and [Telegram Monet](https://github.com/c3r5b8/Telegram-Monet)
