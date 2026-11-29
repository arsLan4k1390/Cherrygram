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

For login, use your own Telegram `api_id` and `api_hash` from [API development tools](https://my.telegram.org). Put the literal Kotlin functions in `TMessagesProj/src/apiLocal/TelegramApi.kt` (ignored by Git); copy `TMessagesProj/src/apiExample/TelegramApi.kt` as a template. `BuildVars` calls the Kotlin object directly. A clean clone uses the compile-only template and cannot sign in. Old `cherrygram-api.properties` files are no longer read. Use your own Firebase project for push; no CI upload credentials are required for local debug builds.

**Cherrygram Settings → Appearance** has three controls for the iOS 26 look:

- **iOS-style glass** (on by default; an existing choice is migrated) adds the continuous header and scroll-responsive centered title in Chats, chat history and supported settings lists. It also styles the eligible chat composer and side buttons, filters, switches and menus. Disabling it restores the independent chat input and title choices; it does not rewrite them.
- **Capsule navigation** (on under iOS-style glass) uses the phone tab layout, a separate search button and a rim around the visible fill. On the phone, enabling iOS-style icons as well gives Chats, Calls, Contacts and Settings the original one-shot tab animations.
- **iOS-style icons** (off by default) replaces 21 drawable IDs with 14 tintable templates converted from the Telegram-iOS vector assets. Account photos, bots and unmapped icons are left alone. Disabling it restores the previously selected icon pack.

Under **General → Navigation animation**, **Follow appearance (iPhone or Pixel)** uses the iPhone push/pop and interactive drag when phone glass is on, Pixel otherwise. Existing explicit choices are preserved. Sheets, context menus, text/voice sends and thumbnail transitions use component-specific timings. [Source revisions, assets, coverage and device checks (RU)](ports/repro-11.6.0/IPHONE.md).

The renderer uses Telegram’s existing View/RenderNode backdrop bands, not a new Compose layer. On hardware-rendered Android 13+ with blur and Liquid Glass enabled, eligible controls use the optical shader; Android 12/12L and blur-only mode use native blur where a source exists. Without an eligible source, or in Power Saving, material panels use a theme-colored fill and rim. Supported popups use their own screen position in the fragment’s backdrop; protected message menus use the static panel instead. This does not replace unrelated story or preview effects.

Press a profile action, music pill or supported send/floating button to see the lens flatten and release. Controls without a backdrop use a tinted highlight, not refraction. Moving highlights require standard **Glare effects** and enabled animations; the light sampling limit does not cap scrolling or input refresh. See the [Windows build and device checklist (RU)](ports/repro-11.6.0/README.ru.md) for QA and the limits of the host tests.

**New profile design → collectible gifts.** The active collectible emoji status and visible pinned unique gifts share up to six positions around the avatar. Drag horizontally on a gift to rotate, or tap it for Telegram’s gift details. This is a local view of the peer’s real gifts, not a change to ownership or pin order. The classic header and Gifts tab remain available.

The public camera choices use Telegram's own camera, Camera2, or the system camera, not a proprietary CameraX backend.

## Port for the public reproducible-build source

For a Windows checkout of **Cherrygram 11.4.0 / Telegram 13.1.1**, use the [pinned source port and Windows instructions (RU)](ports/repro-11.4.0/README.ru.md). The [downloadable package](ports/repro-11.4.0/Cherrygram-port-11.4.0.zip) contains a Git patch, an optional guarded apply script, and the guide — **not an APK**. This ports the local privacy changes, app-wide palettes, public 11.6 launcher/About UI and local message, menu and navigation features without the missing 11.6 native trees. Apply it to the separate reproducible-build checkout, not to this 11.6 source tree.

To build **stock 11.4.0 without the ported features**, you can instead apply just the [debug signing fix](ports/repro-11.4.0/afat-debug-signing.patch) to that checkout with `git apply`. It switches `:TMessagesProj_App:assembleAfatDebug` from the placeholder `Your_Key.jks` to Android's default debug keystore. Release signing is unchanged. The full port already includes this fix.

## Privacy options in this fork

Open **Cherrygram Settings → Ghost Mode** or **Deleted messages**. The same controls are also in **Privacy and Security**. Both of these options are off by default and configured separately for each account:

- **Ghost mode** can hold history receipts and suppress typing/recording/upload indicators independently. By default, one-to-one cloud chats clear their unread count locally and release a receipt after the server accepts an outgoing text. You can turn off release-after-reply, or choose **Send read receipt** in the chat and confirm. A receipt in a topic applies only to that topic, through the watermark at the time of the tap. Groups and channels are opt-in. Turning Ghost or read holding off, or adding a user exception, releases affected pending receipts. Secret chats, media playback receipts and view counters are not covered.
- By default Ghost stops advertising this session as online. **Use Ghost exceptions for online status** is a separate, confirmed action: it replaces the Telegram account’s Last Seen rules with *Nobody* plus the selected people. Those rules apply on other devices and remain when Ghost is off. After changing the list, apply it again. You can inspect or change the rules in Telegram’s **Last Seen** settings. Other sessions and actions such as sending a message can still reveal activity.
- **Keep deleted text on this device** copies ordinary cached text and captions before an incoming deletion removes them. Open **Deleted messages on this device** from the chat’s ⋮ menu. In forum topics it shows copies for that topic. Tap an entry to see when the deletion was observed or remove that local copy. Saving future bot-chat deletions has its own switch. This is not recovery of past deletions. It does not store files, secret chats, spoilers, view-once/TTL or protected content; messages with unknown protection settings are skipped. The archive is in app-private, no-backup storage, separate from synchronized history. Clear it in Privacy and Security; disabling it or logging out also clears it.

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
