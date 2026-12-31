# 童謠小鋼琴 — 離線 Android 鋼琴練習

[简体中文](../../README.md) · 繁體中文 · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Español](README.es.md)

童謠小鋼琴是一款適合初學者的開源 Android 鋼琴應用，提供曲譜跟彈、節奏遊戲和演奏錄製。支援 Android 7.0（API 24）以上，可離線使用，無須帳號或麥克風權限。

[專案首頁](https://liuyueyi.github.io/nursery-rhyme-music/) · [下載 APK](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [隱私政策](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![應用首頁](../home34.png)

## 功能

- 簡譜與五線譜跟彈、逐音提示、示範播放和速度調整。
- 三種速度的節奏遊戲、本機成績與收藏。
- 多種樂器音色、自由演奏及作品錄製；可逐首匯入或匯出 `.piano` 檔案，每檔上限 16 MiB。
- 搜尋曲名、作曲家或地區，並在本機儲存練習進度與作品；介面支援八種語言。

## 安裝與建置

從 [GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) 下載已簽名 APK，安裝於 Android 7.0 以上裝置；系統可能要求允許從所選來源安裝。

建置需要 JDK 21、Android SDK 36、NDK 28.2.13676358 和 CMake 3.22.1。執行 `./gradlew assembleDebug testDebugUnitTest lintDebug`；詳見[開發說明](../../README.md#构建和测试)。

## 常見問題

**需要網路或帳號嗎？** 應用本身可離線使用，無須帳號；下載或透過其他服務分享檔案可能需要網路。

**錄製會使用麥克風嗎？** 不會，錄製的是按鍵事件和時間。解除安裝或清除資料會移除本機作品，備份及匯出副本可能另外保留。

**所有曲目和音色都採用 MIT 授權嗎？** 不是。貢獻者有權授權的原創程式碼採用 MIT；曲譜、歌詞、編配、音色採樣等第三方內容須各自確認權利。現有曲庫尚缺完整全球發行授權證據，詳見[版權核查](../copyright-review.md)及[音色來源](../recordings.md)。

開發者：yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [聯絡](mailto:yihuihuiyi@gmail.com) · [MIT License](../../LICENSE)
