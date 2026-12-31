# Little Piano — 오프라인 Android 피아노 연습

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · 한국어 · [Français](README.fr.md) · [Deutsch](README.de.md) · [Español](README.es.md)

Little Piano는 초보자를 위한 오픈 소스 Android 피아노 앱입니다. 악보 따라 연주하기, 리듬 게임, 자유 연주와 녹음을 지원합니다. Android 7.0(API 24) 이상에서 오프라인으로 사용할 수 있으며 계정이나 마이크 권한이 필요하지 않습니다.

[프로젝트 홈페이지](https://liuyueyi.github.io/nursery-rhyme-music/) · [APK 다운로드](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [개인정보 처리방침](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![앱 홈 화면](../home34.png)

## 주요 기능

- 숫자 악보와 오선 악보를 보며 한 음씩 연습하고, 시범 재생과 속도 조절을 이용할 수 있습니다.
- 세 가지 속도의 리듬 게임과 기기에 저장되는 점수.
- 여러 악기 소리, 자유 연주 및 연주 기록. `.piano` 파일을 곡별로 가져오거나 내보낼 수 있습니다(파일당 최대 16 MiB).
- 곡명·작곡가·지역 검색, 즐겨찾기와 기기에 저장되는 연습 진도. 인터페이스는 8개 언어를 지원합니다.

## 설치와 빌드

[GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest)에서 서명된 APK를 받아 Android 7.0 이상에 설치하세요. 기기에서 해당 출처의 설치 허용을 요청할 수 있습니다.

빌드에는 JDK 21, Android SDK 36, NDK 28.2.13676358, CMake 3.22.1이 필요합니다. `./gradlew assembleDebug testDebugUnitTest lintDebug`를 실행하세요. 자세한 내용은 [개발 안내](../../README.md#构建和测试)를 참고하세요.

## 자주 묻는 질문

**인터넷이나 계정이 필요한가요?** 앱 자체는 오프라인으로 사용할 수 있고 계정이 필요 없습니다. 다운로드나 외부 서비스를 통한 공유에는 인터넷이 필요할 수 있습니다.

**마이크로 녹음하나요?** 아닙니다. 건반 입력과 시간을 기록합니다. 앱 삭제나 데이터 지우기로 기기 내 작품은 삭제되며, 백업과 내보낸 사본은 별도로 남을 수 있습니다.

**모든 곡과 음원도 MIT 라이선스인가요?** 아닙니다. 권한을 가진 기여자의 원본 코드에 MIT가 적용됩니다. 악보, 가사, 편곡, 샘플 등 제3자 콘텐츠의 권리는 따로 확인해야 합니다. 현재 곡 목록에는 전 세계 배포 권한을 입증하는 자료가 완비되어 있지 않습니다. [권리 검토](../copyright-review.md)와 [음원 출처](../recordings.md)를 참고하세요.

개발자: yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [문의](mailto:yihuihuiyi@gmail.com) · [MIT License](../../LICENSE)
