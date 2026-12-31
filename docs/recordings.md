# 童谣小钢琴 2.4 音源

安装包内的 [署名和授权说明](../app/src/main/assets/recordings.txt) 也可在应用帮助中查阅。日常构建直接读取 `app/src/main/res/raw`。只有更换或重新处理录音时才需要准备原文件。

## 原始录音

以下文件名对应本地 `build/sources`。保留原始采样率，无需提前转换。

- 钢琴选自 [Versilian Community Sample Library](https://github.com/sgossner/VCSL) 的 Steinway B 近场无延音踏板录音，[CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)。在 `Chordophones/Zithers/Grand Piano, Steinway B/NoSus` 下取 `JHPiano_NoSus_Close_{note}_vl3_rr1.wav`，音名依次为 C4、D4、E4、F#4、G#4、A#4、C5。本地文件名前加 `new_`。F4 和 G4 共用 F#4，分别移调半音。
- [吉他](https://theremin.music.uiowa.edu/misguitar.html)和[小提琴](https://theremin.music.uiowa.edu/misviolin.html)来自 Lawrence Fritts 与爱荷华大学电子音乐工作室的 [Musical Instrument Samples](https://theremin.music.uiowa.edu/mis.html)。各截取八个不同的音。吉他用 `Guitar.mf.sulB.C4B4.mono.aif` 和 `Guitar.mf.sulB.C5Gb5.mono.aif`，本地文件名前加 `iowa_`。小提琴用 `Violin.arco.mf.sulG.B3B4.aiff` 和 `Violin.arco.mf.sulG.C5G5.aiff`。
- 唢呐、笛子、箫选自 Zhen Li、Hao Zhou、Shusong Xing 和 Binhui Wang（2023）的 [FolkMusic](https://zenodo.org/records/8012071)，使用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 授权。按音高选择独奏片段，短片段用波形匹配和交叉淡化延长。源文件为各目录下的 audio_编号.mp3，解压后改名为 目录名_编号.wav。suona 选用 1013、1133、358、250、1127、1128，dizi 选用 1293、377、579，dongxiao 选用 641、1011、1013、64、1010、637、1015。逐键切点和音高详见 tools/prepare_recordings.py 的 winds 表。低音区仍需移调。

## 处理和验证

从项目根目录运行以下命令，需要 Python、NumPy 以及 PATH 中的 FFmpeg。第一个命令会更新 48 个实录 WAV。鼓、八音盒和马林巴仍由 PianoSamples.java 生成。

```powershell
python tools/prepare_recordings.py build/sources
python tools/preview.py
.\gradlew.bat testDebugUnitTest
```

处理脚本裁剪起音前的静音，校准音高，调整响度和淡入淡出，离线生成 48 kHz 单声道 PCM16 文件。音域为 C4 到 C5，依次对应 1、2、3、4、5、6、7、i。试听文件由处理后的录音直接渲染，每件乐器演奏四秒。

## 响应时间

应用在后台线程预载音频。按键按下时先把音符交给 [Oboe](https://developer.android.com/games/sdk/oboe/low-latency-audio) 混音，再更新界面。优先请求低延迟独占流，设备不支持时可使用共享流，原生引擎不可用时用 SoundPool 播放。

调试版使用 `adb logcat -s LittlePiano` 查看音频流参数和 `touch-to-mix`，单位为微秒。该值从 Android 触摸事件时间戳算到混音回调取走音符，约每 350 毫秒报告最近一条。它不包括后续输出缓冲、硬件或蓝牙传输时间。要比较手机实际发声延迟，需在同一设备、同一输出路径下同时记录触键和扬声器声音，并分别统计首次和连续弹奏。




## 2.4 逐键录音

笛子 6、7 取自 Gorgoroth6669 的 [DiZi Chinese Flute Sample 2.aif](https://freesound.org/people/Gorgoroth6669/sounds/108242/)（CC0）。将[高质量 MP3](https://cdn.freesound.org/previews/108/108242_1169296-hq.mp3) 保存为 build/sources/fs108.mp3。其余编号对应 FolkMusic。表中数字为处理脚本使用的移调量，单位为半音，负数表示降调。音高为片段估计值，保留演奏中的自然波动。

| 键 | 唢呐片段 | 移调 | 笛子片段 | 移调 |
|---|---|---:|---|---:|
| 1 | 1013 | −4.04 | 1293 | −2.34 |
| 2 | 1013 | −2.04 | 1293 | −0.34 |
| 3 | 1013 | −0.04 | 1293 另一音 | −0.54 |
| 4 | 1133 | −0.32 | 377 | −0.28 |
| 5 | 358 | −0.27 | 1293 另一音 | −0.32 |
| 6 | 250 | 0 | Freesound 13.68 秒 | −0.17 |
| 7 | 1127 | −0.03 | Freesound 2.25 秒 | −0.23 |
| i | 1128 | −0.36 | 579 | −0.11 |

## C4、D4 低音复查

运行 `python tools/find_low_notes.py` 可复查 build/sources 中的录音，也可在命令后传入一个或多个 WAV、MP3 路径。依赖 NumPy 和 FFmpeg。脚本只列出待复核的时间段。容差为正负 50 音分，谐波重合、多音叠加都可能产生误报。需另行核查基频、乐器和授权。

本次本地检查包括 FolkMusic 的 77 段唢呐、44 段笛子和 7 段 Freesound MP3。未找到可确认并分发的三个缺失原音。以下是排除依据。

- 唢呐 25 的候选仅有很短的高次泛音，缺乏稳定低音证据。35、793 的强峰更符合高八度音，1014 的强峰不能确认 D4。
- 笛子 579 在 2.26 秒附近主要为 525 Hz。[CarlosCarty 的 339357](https://freesound.org/people/CarlosCarty/sounds/339357/) 在 5.3 秒附近的强峰约 1050、1320 Hz，不能确认是 C4 独奏。
- [Hypnotriod 的 C 调笛采样包](https://freesound.org/people/Hypnotriod/packs/21613/) 最低编号为 MIDI 67。[CTIS](https://huggingface.co/datasets/ccmusic-database/CTIS) 有中音加键唢呐，标注 CC BY-NC-ND 4.0，未用于改编分发。
