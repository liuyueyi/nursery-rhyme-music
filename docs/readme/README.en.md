# Little Piano — offline Android piano practice

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · English · [日本語](README.ja.md) · [한국어](README.ko.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Español](README.es.md)

Little Piano is a beginner-friendly, open-source Android piano app for practicing sheet music, playing rhythm games and recording your own performances. It works offline on Android 7.0 (API 24) and later, without an account or microphone permission.

[Project website](https://liuyueyi.github.io/nursery-rhyme-music/) · [Download APK](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [Privacy policy](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![Little Piano home screen](../home34.png)

## Features

- Follow numbered or staff notation with note-by-note feedback, demonstration playback and adjustable speed.
- Play a rhythm game with three speed settings, scoring and local best scores.
- Play multiple instrument sounds, record performances, and import or export individual `.piano` files (up to 16 MiB each).
- Find songs by title, composer or region, save favorites, and resume practice; progress and recordings are stored locally.
- Switch between Simplified Chinese, Traditional Chinese, English, Japanese, Korean, French, German and Spanish.

## Install and build

Download the signed APK from [GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) and install it on an Android 7.0+ device. Your device may ask you to allow installation from the chosen source.

To build locally, install JDK 21, Android SDK 36, NDK 28.2.13676358 and CMake 3.22.1, then run `./gradlew assembleDebug testDebugUnitTest lintDebug`. The debug APK is produced in `app/build/outputs/apk/debug/`. See the [Chinese developer guide](../../README.md#构建和测试) for signing and release instructions.

## FAQ

**Does it require internet or an account?** The app itself works offline and does not require an account. Downloading an APK or sharing a file through another service may require internet.

**Are recordings audio from a microphone?** No. The app records key events and timings; it does not record ambient sound. Uninstalling the app or clearing its data removes local works; backups and exported copies may exist separately.

**Can I reuse every song and sound?** No. Original project code is MIT licensed where contributors have authority to license it. Scores, lyrics, arrangements, samples and other third-party materials have separate rights; see the [rights review](../copyright-review.md) and [sample credits](../recordings.md). The current catalog lacks complete worldwide distribution authorization evidence.

## Contributing and contact

Report issues or contribute via [GitHub](https://github.com/liuyueyi/nursery-rhyme-music). Developer: yihui · [Contact](mailto:yihuihuiyi@gmail.com) · [MIT License](../../LICENSE).
