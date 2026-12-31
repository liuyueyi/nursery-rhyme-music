# 童谣小钢琴 | Little Piano

**语言 / Languages：** 简体中文 · [繁體中文](docs/readme/README.zh-TW.md) · [English](docs/readme/README.en.md) · [日本語](docs/readme/README.ja.md) · [한국어](docs/readme/README.ko.md) · [Français](docs/readme/README.fr.md) · [Deutsch](docs/readme/README.de.md) · [Español](docs/readme/README.es.md)

童谣小钢琴是一款面向初学者的开源 Android 钢琴练习应用，支持离线曲谱跟弹、节奏游戏、自由演奏和作品录制。适用于 Android 7.0 及以上，无需注册账号。

各语言页面提供功能、安装、隐私和授权概览；本页保留完整的使用与开发说明。

[项目主页](https://liuyueyi.github.io/nursery-rhyme-music/) · [下载发行版](https://github.com/liuyueyi/nursery-rhyme-music/releases) · [曲库权利核查](docs/copyright-review.md)

## 开源与内容权利

本项目中由项目贡献者拥有且有权授权的原创代码采用 [MIT License](LICENSE)。曲谱、旋律、歌词、音色采样、图片及其他第三方内容不因代码开源而自动获得 MIT 授权；请分别核查其来源、许可和适用范围。现有曲库尚缺少完整的全球分发授权证据，公开 GitHub 源码或 APK 同样属于发行，不能替代权利核验；详见[曲库版权核查台账](docs/copyright-review.md)和[音色来源](docs/recordings.md)。

## GitHub 自动发布

在目标仓库 Settings → Secrets and variables → Actions 中设置以下 repository secrets，勿将密钥文件、密码或其 Base64 内容提交到仓库：

| Secret | 内容 |
| --- | --- |
| `LITTLEPIANO_KEYSTORE_BASE64` | 签名密钥库文件的 Base64 编码 |
| `LITTLEPIANO_STORE_PASSWORD` | 密钥库密码 |
| `LITTLEPIANO_KEY_ALIAS` | 密钥别名 |
| `LITTLEPIANO_KEY_PASSWORD` | 密钥密码 |

在本机 PowerShell 中运行 `[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path 'app/apkkey.jks')))`，将输出直接粘贴到对应 Secret；不要把输出保存到项目文件或提交记录。密钥密码已通过聊天提供，建议评估暴露范围并妥善保管；若更换密钥，已安装版本的更新兼容性取决于签名策略。

将 `app/build.gradle` 的 `versionName` 设为目标版本，提交后推送匹配的 `v` 标签（如 `v3.5`）。[发布工作流](.github/workflows/release.yml)会运行单元测试和 lint、签名构建 APK、验证签名并将 APK 与 SHA-256 校验和附加到对应 GitHub Release。也可在 Actions 手动运行并选择已有的 `v` 标签；标签必须与 `versionName` 一致。调试包不用于发布。新版本需递增 `versionCode`，以便 Android 识别更新。

在仓库 Settings → Pages 中将 Build and deployment 的 Source 设为 **GitHub Actions**。[Pages 工作流](.github/workflows/pages.yml)在 `main` 分支的站点文件变化时部署，也可手动运行；部署后访问上方项目主页。若默认分支不是 `main`，请同步调整工作流的分支条件。首页上的下载链接在首次 Release 发布后生效。

使用 Kotlin、Android Views、Canvas 和 C++ / Oboe，保留 SoundPool 兼容播放。应用无需网络、账号或麦克风权限。

## 常见问题

**需要联网或注册吗？** 应用本身可离线使用，无需注册；下载 APK 或通过第三方服务分享文件时可能需要联网。

**录制会使用麦克风吗？** 不会。录制的是琴键事件和时间。卸载应用或清除数据会移除本机作品，系统备份和导出的副本可能单独保留。

**曲库和音色也采用 MIT 许可证吗？** 不是。项目原创代码与曲谱、歌词、编配和采样等第三方内容的权利需要分别核查；见上方的版权及音色来源说明。

<img src="docs/home34.png" width="30%" alt="音乐首页"> <img src="docs/newen34.png" width="30%" alt="世界曲库"> <img src="docs/records31.png" width="30%" alt="学习记录">

按住唢呐、笛子、箫或小提琴的琴键可持续发声，松开渐弱。钢琴和吉他保留自然衰减。

## 第一次练习

<img src="docs/learn32.png" width="30%" alt="简谱跟弹"> <img src="docs/staff32.png" width="30%" alt="五线谱跟弹"> <img src="docs/glide32.png" width="30%" alt="自由弹奏">

首页点「开始跟弹」进入《两只老虎》，也可以在「世界曲库」选一首喜欢的歌。练到一半返回首页，点「继续跟弹」就能从上次停下的音接着弹。完成后点「再弹一遍」从头开始。先点「示范」听一遍，点右侧倍速可以在原速、0.75 倍和半速之间切换。

```text
1231    1231
345     345
665431  665431
151     151
```

乐句底色标出正在练习的位置，彩色圆点与下方抬起的琴键相对应。按对后高亮移到下一音，按错时数字轻晃。跟弹只判断音高，按错会停留在原处，重复音要分别按下。可以点「重来」从头开始。每首曲子的进度和完成记录都保存在本机，示范播放不改变进度。

| 琴键 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | i |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 唱名 | do | re | mi | fa | sol | la | si | 高音 do |
| 音高 | C4 | D4 | E4 | F4 | G4 | A4 | B4 | C5 |

- 「五线谱」显示高音谱号、音符和对应数字，按乐句自动换行。谱面为八键入门练习做了简化。
- 「自由弹奏」支持多指按键和滑奏。随手弹奏时「回放」可听最近八个音，点「录制」可以录下整段曲子。
- 「开启循环」让练习在最后一个音弹对后直接进入下一轮。点轮数可关闭循环，当前进度保留。每首歌分别累计完整弹过的轮数，示范和音游不会增加轮数。
- 点右上角「横屏」或「竖屏」切换方向。跟弹和自由弹共用一个设置，音游单独记录，默认横屏。首页的「设置与帮助」可恢复跟随系统。
- 点乐器名切换音色。「全」选中全部琴键，也可以点单个数字，再点乐器试听并保存。钢琴、吉他、小提琴、唢呐、笛子和箫使用实录采样，鼓、八音盒和马林巴使用合成音色。详见[音色来源与处理](docs/recordings.md)。

## 录下自己的作品

<img src="docs/recorded33.png" width="30%" alt="录制中"> <img src="docs/timeline33.png" width="30%" alt="回放与长按时间线"> <img src="docs/list33.png" width="30%" alt="我的作品">

1. 从「自由弹奏」点「录制」，弹下第一个音开始计时。录制中可以切换乐器。乐器面板中的试听声不会写进作品，切换用时会保留为停顿。
2. 点「停止」生成草稿，点「保存」输入曲名。停止时仍按着的键会自动松开。录制中离开自由弹奏或切到后台也会结束录制并保存非空草稿。点「自由弹」返回即兴弹奏。
3. 「我的作品」里可试听、命名草稿、跟练或删除。回放保留触键时刻、独立的长按时间、音色、停顿和重叠音。点击「暂停」或「继续」控制播放。竖屏空间足够时，彩条长度代表按住时间，点时间线可跳到相应位置试听。暂停后继续或跳转时，仍需发声的琴键会重新起音。
4. 跟练会按录制顺序逐音高亮，显示长按参考时长，按对才前进。和弦拆为单音练习，时长不参与判定。每首作品单独记住进度。「示范」回放整首，不改变跟练进度。

「我的作品」支持通过系统文件选择器逐首导出和导入 `.piano` 文件。导入会校验文件并创建独立副本，不覆盖原作品；导入和导出均限单个文件 16 MiB，超过上限会提示且不会修改原作品，跟练进度不随文件迁移。

演奏或回放前会申请音频焦点。其他应用打断音频、耳机断开或音频设备断线时，当前声音会停止，回放和音游会暂停；需要时可手动继续。

作品保存在本机应用私有目录。录制首音后会创建草稿，之后约每两秒更新一次；异常退出后可在「我的作品」中打开最近一次成功保存的草稿，最后一次更新之后的内容可能丢失。记录的是带毫秒时间戳的琴键事件，不采集环境声音。卸载应用或清除应用数据会移除本地作品；系统备份、设备迁移或用户选择的文件服务可能保留副本，需在对应服务中单独管理。系统备份受设备设置、容量和服务限制，不保证成功。

<img src="docs/resume33.png" width="26%" alt="接着跟练"> <img src="docs/wide33.png" width="69%" alt="横屏完成跟练">

## 界面语言

首页点「文/A」或「设置与帮助」中的「语言」，可切换简体中文、繁體中文、English、日本語、한국어、Français、Deutsch、Español，或跟随系统。初次使用默认简体中文。跟随系统时，未支持的系统语言回退到英语。应用内可离线切换，重启后保留选择。

曲名、分类、地区和作曲家可以跨语言搜索。例如输入 Beethoven 可找到《致爱丽丝》，输入 Fur Elise 也可以找到 Für Elise。简体及繁体中文保留原有的歌词提示，其他六种语言以唱名辅助识谱。个人作品的名称和演奏内容保持原样。

<img src="docs/lang34.png" width="30%" alt="语言设置"> <img src="docs/search34.png" width="30%" alt="繁体界面跨语言搜索"> <img src="docs/libja34.png" width="30%" alt="日语新增曲目">

## 世界曲库与学习记录

曲库共 140 项，其中 134 首为歌曲、小曲和主题节选，6 条为基础练习。「新增」可查看本版的 36 首，包括 10 首中国童谣、14 首民歌和 12 首世界名曲。「世界名曲」共 32 首。曲谱为入门练习做过节选、移调、音域折叠和节奏简化。国家或地区标记表示相关的传唱传统或作曲家背景。

- 可搜索曲名、作曲家、外文名和地区。「筛选」里可以同时选难度、曲目类型和国家地区。再点同一项可取消，底部显示符合条件的数量。关闭面板会放弃本次更改。
- 难度按当前编曲估算。音符数量、跨四个或更多键位的跳进、半拍音符和较快速度都会影响分级。短曲指不超过 24 个音。
- 点爱心收藏或取消收藏。跟弹、音游、学习记录共享本机收藏，曲库和音游各自保留本次打开应用时的筛选条件。
- 「学习记录」沿用旧版本每首曲子的进度和完整弹奏遍数。第一次跟弹正确后记入记录。完整跟弹至少一次即为已学会，重练到一半的曲目同时出现在练习中和已学会。新版按最近一次正确跟弹排序，旧记录缺少时间时按曲库顺序排列。示范、自由弹和音游不累计跟弹遍数。

## 星光音游

<img src="docs/game32.png" width="85%" alt="横屏下落音符">

[查看《两只老虎》前八音连击实测视频](dist/Starlight-3.2.mp4)（9 秒，模拟器无声录屏）

首页点「星光音游」，点「换曲」可以单独选择挑战曲目，不会改变首页的跟弹进度。开始前可选入门（半速）、慢速（0.75 倍）和原速。点「开始」，等数字落入光圈时按同色键。演奏时只显示曲名、得分、连击和暂停键，顶部细线表示曲目进度。完美命中得 100 分，普通命中得 60 分，连续命中每次多加 5 分，最多加 50 分。错键或漏音会中断连击，仍能继续弹到曲终。挑战时点「暂停」或按系统返回键可暂停并显示换曲、音色和重开按钮。切到后台时自动暂停。成绩按曲目保存在本机。

## 曲目资料

3.5 曲目和参考谱例见[新增曲目说明](docs/songbook35.md)。旧版截图中的曲目数量和语言菜单以新版为准。

3.4 的《圣诞佳音》参考 [Vaughan Williams Memorial Library 的 The First Noel 谱例](https://abcnotation.com/tunePage?a=www.vwml.org%2Fcomponents%2Fcom_rbdmdtallis%2Fmedia%2Fabctranscriptions%2Fabc%2FJHB-18-5-0%2F0000)。《天鹅湖》的主题音程参考 [Swan Lake — Scène](https://tuneonmusic.com/music-sheets/letters/swan-lake/)。这两段均按八键音域重新编配。

新增名曲的曲名与作曲者参考了 [IMSLP 小步舞曲](https://imslp.org/wiki/Minuet_in_G_major%2C_BWV_Anh.114_%28Pezold%2C_Christian%29)。民歌旋律参考了 [Carnegie Hall 圣者的行进](https://www.carnegiehall.org/Education/Programs/Link-Up/National-Program/The-Orchestra-Swings/When-the-Saints-Go-Marching-In) 和 [红河谷](https://musescore.org/sites/musescore.org/files/Red%20River%20Valley.pdf)。选曲和整理时参考了 [Mama Lisa 的日本童谣《青蛙之歌》](https://www.mamalisa.com/?c=85&p=4845&t=es)、[纽约市立大学幼儿音乐教材中的加纳传石子游戏歌](https://guides.hostos.cuny.edu/edu109/chapter13)、[哥伦比亚教学材料中的《小鸡叫》](https://mintic.gov.co/colombiaprograma/847/articles-407407_recurso_1.pdf#page=6) 和 [ABC 曲谱库中的澳大利亚民歌 Waltzing Matilda](https://abcnotation.com/tunePage?a=www.joe-offer.com%2Ffolkinfo%2Fsongs%2Fabc%2F725%2F0000)。应用内曲谱为八键入门简编。

## 构建和测试

使用 JDK 21、Android SDK 36、NDK 28.2.13676358 和 CMake 3.22.1，Android Studio 直接打开项目根目录即可。命令行构建时用 `ANDROID_HOME` 或本地 `local.properties` 指定 SDK 路径。Windows PowerShell 可使用以下命令。

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

调试包在 `app/build/outputs/apk/debug/app-debug.apk`。单元测试检查多语言覆盖、跨语言搜索、分类与收藏筛选、记录排序、指定曲序、全曲库逐音跟弹、循环、音游三档速度下的判定位置与计分、长段录制和重叠音回放、作品存取和草稿恢复、进度边界、48 个实录琴键的音高与起音以及全部 72 个样本。

Google Play 的发布构建使用 `app/apkkey.jks`，通过进程环境变量读取签名参数；缺少参数时发布构建会失败，不会自动改用调试签名。签名文件及本地凭据不应提交或随项目压缩包分发。下面的 PowerShell 示例通过交互输入，不把密码写入仓库；如需在 CI 中使用，应通过 CI 的密钥管理器注入相同变量。

```powershell
$env:LITTLEPIANO_KEY_ALIAS = Read-Host 'Key alias'
$env:LITTLEPIANO_STORE_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Keystore password' -AsSecureString)).Password
$env:LITTLEPIANO_KEY_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Key password' -AsSecureString)).Password
.\gradlew.bat --no-daemon --no-configuration-cache bundleRelease assembleRelease
Remove-Item Env:LITTLEPIANO_KEY_ALIAS, Env:LITTLEPIANO_STORE_PASSWORD, Env:LITTLEPIANO_KEY_PASSWORD
```

如密钥不在默认位置，可另设 `LITTLEPIANO_STORE_FILE` 为密钥库的绝对路径。AAB 是提交 Google Play 的上传包；Play App Signing 可能使用不同于上传证书的应用签名证书，应在 Play Console 确认现有应用及跨渠道更新的签名策略。

隐私政策可在应用内「设置与帮助」中查看，也提供 [静态页面](docs/privacy-policy.html)。提交 Google Play 前需将该 HTML 部署到公开、稳定且无需登录的网址，在 Play Console 填写网址并核对数据安全表单。

连接测试设备后运行 `./gradlew connectedDebugAndroidTest`，可检查多指滑奏与取消、页面重建和后台切换、录制离开后的草稿恢复，以及 SoundPool 的加载与播放调用。自动化测试不会清除应用数据，也不能证明声音实际可听；音频设备拔插、蓝牙延迟、音频焦点竞争和 TalkBack 仍需要在设备上手动检查。

使用调试包在设备上测量冷启动与音频内存，可运行 `./tools/profile_audio.ps1 -Adb <adb路径> -Serial <设备序列号>`（只有一台设备时可省略 `-Serial`）。脚本会先强制停止本应用，随后启动并输出启动耗时、`dumpsys meminfo` 和调试音频日志；运行前请先停止录制。等待期间可切换音色，查看采样准备和切换耗时。`nativeHeapDelta` 是进程级粗略差值，受并发分配影响，应结合多次测量和设备内存分析工具判断。

## 维护曲谱和音色

- 原始曲名是历史记录的稳定标识。新增曲名、类别、地区和作曲家时同步更新 `CatalogNames.kt`。界面文案在 `res/values*/strings.xml`，音色署名在 `res/raw*/sample_credits.txt`。

- 在 [Encore.kt](app/src/main/java/com/hui/littlepiano/Encore.kt)、[WorldSongs.kt](app/src/main/java/com/hui/littlepiano/WorldSongs.kt) 或 [Repertoire.kt](app/src/main/java/com/hui/littlepiano/Repertoire.kt) 中添加曲目。音符、时值和歌词用空格分句，歌词为空时自动标唱名。每个时值数字对应一个音，以半拍为单位。例如 `345` 配 `224` 表示 mi、fa 各一拍，sol 两拍。
- `Performance.kt` 定义录音事件、回放时间线与作品文件格式。`Studio.kt` 处理自由弹奏录制和跟练，`PieceShelf.kt` 管理命名与作品列表。
- [MainActivity.kt](app/src/main/java/com/hui/littlepiano/MainActivity.kt) 管理示范、进度和曲库。首页在 [MusicHome.kt](app/src/main/java/com/hui/littlepiano/MusicHome.kt)，演奏布局、插画、琴键、谱面和音游画面分别在 `PianoLayout.kt`、`Artwork.kt`、`Keyboard.kt`、`ScoreView.kt` 和 `RhythmView.kt` 中。
- [PianoSamples.java](tools/PianoSamples.java) 仅生成鼓、八音盒与马林巴。[prepare_recordings.py](tools/prepare_recordings.py) 处理实录。WAV 已随项目打包，正常构建无需重新生成。
