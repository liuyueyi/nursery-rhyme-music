# Little Piano — オフラインで楽しむ Android ピアノ

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · 日本語 · [한국어](README.ko.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Español](README.es.md)

Little Piano は初心者向けのオープンソース Android アプリです。楽譜に合わせた練習、リズムゲーム、自由演奏と録音を楽しめます。Android 7.0（API 24）以降に対応し、オフラインで利用できます。アカウントやマイク権限は不要です。

[公式サイト](https://liuyueyi.github.io/nursery-rhyme-music/) · [APK をダウンロード](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [プライバシーポリシー](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![アプリのホーム画面](../home34.png)

## 主な機能

- 数字譜と五線譜による一音ずつの練習、お手本再生、速度調整。
- 3 段階の速度で遊べるリズムゲームと端末内のスコア保存。
- 複数の楽器音、自由演奏、演奏の記録。`.piano` ファイルを曲ごとに入出力可能（1 ファイル最大 16 MiB）。
- 曲名・作曲家・地域の検索、お気に入り、端末内の練習記録。画面は 8 言語に対応。

## インストールとビルド

[GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) から署名済み APK を入手し、Android 7.0 以降にインストールします。端末でインストール元の許可が必要な場合があります。

ビルドには JDK 21、Android SDK 36、NDK 28.2.13676358、CMake 3.22.1 が必要です。`./gradlew assembleDebug testDebugUnitTest lintDebug` を実行してください。詳細は[開発者向け説明](../../README.md#构建和测试)を参照してください。

## よくある質問

**ネット接続は必要ですか？** アプリ自体はオフラインで使えます。ダウンロードや外部サービスによる共有には接続が必要な場合があります。

**マイクで録音しますか？** いいえ。鍵盤の操作とタイミングを記録します。アンインストールやデータ消去で端末内の作品は削除されますが、バックアップや書き出したコピーは別に残る場合があります。

**曲や音源も MIT ライセンスですか？** いいえ。権利を持つ貢献者のオリジナルコードに MIT を適用します。楽譜、歌詞、編曲、音源などは個別に権利確認が必要です。現在の曲庫には世界向け配布の完全な許諾証拠がありません。[権利調査](../copyright-review.md)・[音源の出典](../recordings.md)をご覧ください。

開発者：yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [お問い合わせ](mailto:yihuihuiyi@gmail.com) · [MIT License](../../LICENSE)
