# 📱 Project Showcase — Shadow Sound · 빛나길 · ScrollStop

> **"일상의 안전·회복·집중을 돕는 3개 앱의 인터랙티브 웹 시연 및 실제 Android APK 쇼케이스"**

청각장애인을 위한 온디바이스 AI 위험 소리 감지 앱(**Shadow Sound**), 은둔·고립 청년의 일상 회복 웹 앱(**빛나길**), SNS 과몰입을 방지하는 로컬 DNS/VPN 차단 앱(**ScrollStop**)을 하나의 쇼케이스로 모았습니다.  
브라우저에서 바로 체험할 수 있는 GitHub Pages 웹 시연과 실제 Android 스마트폰에 설치 가능한 APK(`v1.0.0`)를 함께 제공합니다.

🌐 **라이브 웹 시연**: [통합 포털](https://ykim453.github.io/project-showcase/) · [Shadow Sound](https://ykim453.github.io/project-showcase/shadow-sound/) · [빛나길](https://ykim453.github.io/project-showcase/bitnagil/) · [ScrollStop](https://ykim453.github.io/project-showcase/scrollstop/)  
📦 **실제 Android APK (`v1.0.0`)**: [ShadowSound-v1.0.0-debug.apk (18 MB)](https://ykim453.github.io/project-showcase/downloads/ShadowSound-v1.0.0-debug.apk) · [ScrollStop-v1.0.0-debug.apk (5.6 MB)](https://ykim453.github.io/project-showcase/downloads/ScrollStop-v1.0.0-debug.apk)

![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-SDK_26~35-3DDC84?logo=android&logoColor=white)
![MediaPipe](https://img.shields.io/badge/MediaPipe-0.10.14-0097A7?logo=google&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-CDN-06B6D4?logo=tailwindcss&logoColor=white)
![GitHub Pages](https://img.shields.io/badge/GitHub_Pages-Live-222222?logo=github&logoColor=white)

<p align="center">
  <img src="./screenshot/ps-portal.png" width="49%" alt="통합 쇼케이스 포털" />
  <img src="./screenshot/ps-shadow-sound.png" width="48%" alt="Shadow Sound 웹 시연" />
</p>

---

## 💡 프로젝트 소개

**Project Showcase**는 서로 다른 사회적·일상적 문제를 해결하는 3개의 앱을 웹 인터랙티브 프로토타입과 실제 동작하는 Android 네이티브 앱(Kotlin)으로 구현해 한곳에서 시연할 수 있도록 구성한 통합 저장소입니다.

### 핵심 컨셉

- **Shadow Sound (안전 보조)**: 인터넷 없이도 기기 내부에서 `yamnet.tflite` 모델로 사이렌·화재 경보기·유리 파손·고함·초인종을 분류하고, 고유 진동 패턴·화면 플래시·도움 요청 카드로 알립니다.
- **빛나길 (일상 회복)**: 은둔·고립 청년이 부담 없이 하루를 시작할 수 있도록 7단계 디딤돌 경로, 마음 날씨 체크인, 자기돌봄·사회기여 기록, 8종 성취 배지, 4-4-6 호흡 가이드를 제공합니다.
- **ScrollStop (디지털 디톡스)**: Android `VpnService` 기반 로컬 DNS 필터(`10.111.222.2`)에서 IPv4/UDP/DNS 패킷을 직접 파싱해 차단 대상 SNS 도메인에 `NXDOMAIN`을 응답함으로써 실제 접속을 차단합니다.
- **즉시 체험 가능한 배포 구조**: GitHub Pages(`docs/`)로 웹 시연 4종과 설치용 APK 2종을 별도 서버 없이 정적 호스팅합니다.

---

## 🎯 프로젝트 특징

### 기술적 특징

| 특징 | 설명 |
| --- | --- |
| **온디바이스 AI 오디오 분류** | MediaPipe `AudioClassifier` + 내장 `yamnet.tflite`로 16 kHz 모노 PCM 스트림을 오프라인 실시간 분류 |
| **로컬 VPN / RFC 1035 DNS 필터** | Android `VpnService` TUN 인터페이스와 커스텀 `DnsPacketCodec`으로 IPv4/UDP DNS 질의 파싱 및 `NXDOMAIN` 응답 생성 |
| **Coroutines `StateFlow` 상태 관리** | 포그라운드 서비스와 UI(`MainActivity`) 간 실시간 상태 동기화 및 `SharedPreferences` JSON 영속화 |
| **단위 테스트 검증** | JUnit 4 기반 `DnsPacketCodecTest`로 DNS 파싱, IPv4 체크섬, 서브도메인·수면 모드 매칭 검증 |
| **무설치 단일 HTML 웹 시연** | 별도 빌드 단계 없이 `Canvas 2D`, `SVG`, `Web Audio API`, `localStorage`만으로 동작하는 정적 웹 앱 |

### 사용자 경험 특징

- **다중 감각 접근성 알림**: 소리를 듣지 못해도 화면 플래시, 소리별 고유 진동 패턴(`VibrationEffect`), 큰 글씨 도움 요청 카드와 119 문자신고 연동으로 즉각 대응
- **부담 없는 따뜻한 인터페이스**: 빛나길의 라이트/다크 모드 전환과 연속 기록이 끊기지 않는 격려형 UX
- **실시간 투명성**: Shadow Sound의 실시간 파형·dB·AI 원시 분류 라벨과 ScrollStop의 실시간 DNS 쿼리 로그(`BLOCKED`/`ALLOWED`) 제공
- **집중 보호 잠금**: ScrollStop 엄격 디톡스 모드 및 25분 집중 세션 중 차단 해제 방지

---

## ⏱️ 개발 기간

**2026.12.28 (1일 집중 구현 및 배포)**

---

## 🛠 사용 기술

### Android Native (Shadow Sound · ScrollStop)

| 기술명 | 설명 |
| --- | --- |
| ![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white) | Kotlin 1.9.24 (JVM Target 17) — Android 네이티브 앱 로직 구현 |
| ![Android](https://img.shields.io/badge/Android_Gradle_Plugin-3DDC84?logo=android&logoColor=white) | AGP 8.5.2, compileSdk/targetSdk 35, minSdk 26 (Android 8.0+) |
| ![AndroidX](https://img.shields.io/badge/AndroidX-3DDC84?logo=android&logoColor=white) | `core-ktx` 1.13.1, `appcompat` 1.7.0, `material` 1.12.0, `constraintlayout` 2.1.4, `lifecycle-runtime-ktx` 2.8.4 |
| ![Coroutines](https://img.shields.io/badge/Coroutines-7F52FF?logo=kotlin&logoColor=white) | `kotlinx-coroutines-android` 1.8.1 — `StateFlow` 기반 비동기 UI 상태 구독 |
| ![MediaPipe](https://img.shields.io/badge/MediaPipe_Tasks_Audio-0097A7?logo=google&logoColor=white) | `com.google.mediapipe:tasks-audio:0.10.14` + `yamnet.tflite` (Shadow Sound) |
| ![Android VPN](https://img.shields.io/badge/Android_VpnService-0F9D58?logo=android&logoColor=white) | 로컬 TUN 인터페이스 + RFC 1035 IPv4/UDP DNS 코덱 직접 구현 (ScrollStop) |
| ![JUnit](https://img.shields.io/badge/JUnit-25A162?logo=junit5&logoColor=white) | JUnit 4.13.2 — DNS 패킷 코덱 및 도메인 차단 규칙 단위 테스트 |

### Web Demo & Hosting

| 기술명 | 설명 |
| --- | --- |
| ![HTML5](https://img.shields.io/badge/HTML5-E34F26?logo=html5&logoColor=white) | 단일 파일 독립 웹 앱 구조 (`docs/index.html` 및 각 앱 `index.html`) |
| ![JavaScript](https://img.shields.io/badge/Vanilla_JS-F7DF1E?logo=javascript&logoColor=black) | `Web Audio API`, `Canvas 2D`, `SVG`, `localStorage` 기반 인터랙티브 시연 |
| ![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-06B6D4?logo=tailwindcss&logoColor=white) | CSS 변수 테마 토큰(다크/라이트 모드) + 반응형 유틸리티 스타일링 |
| ![GitHub Pages](https://img.shields.io/badge/GitHub_Pages-222222?logo=github&logoColor=white) | `docs/` 디렉터리 기반 정적 웹 시연 및 APK 파일(`docs/downloads/`) 배포 |

---

## 📄 주요 기능

### 🏠 통합 쇼케이스 포털

- **3개 앱 원클릭 진입**: Shadow Sound, 빛나길, ScrollStop 각각의 라이브 웹 시연 링크 제공
- **Android APK 직접 다운로드**: `docs/downloads/`에 호스팅된 `ShadowSound-v1.0.0-debug.apk` 및 `ScrollStop-v1.0.0-debug.apk` 바로 받기
- **저장소 및 APK 폴더 연결**: 하단 푸터에서 GitHub 저장소와 APK 폴더로 즉시 이동

<details>
<summary>📸 스크린샷 보기</summary>

#### 통합 쇼케이스 포털

![통합 쇼케이스 포털](./screenshot/ps-portal.png)

</details>

### 🚨 Shadow Sound — 청각장애인 위험 소리 감지 (Web + Android AI)

- **실시간 온디바이스 AI 감지 (Android)**: `AudioRecord`(16 kHz 모노, 0.975초 윈도우 / 약 0.49초 홉) + 포그라운드 서비스(`SoundMonitorService`) + `yamnet.tflite`로 5개 카테고리 분류
  - **사이렌** (`Siren`, `Police car (siren)`, `Ambulance (siren)`, `Fire engine, fire truck (siren)`, `Civil defense siren`)
  - **화재 경보기** (`Smoke detector, smoke alarm`, `Fire alarm`, `Alarm`, `Car alarm`, `Buzzer`, `Alarm clock`)
  - **유리 파손** (`Glass`, `Shatter`)
  - **고함 · 비명** (`Screaming`, `Shout`, `Yell`, `Children shouting`)
  - **초인종 · 노크** (`Doorbell`, `Knock`)
- **다중 감각 알림**: 소리별 고유 진동 파형(`VibrationEffect.createWaveform`), 전체 화면 플래시 오버레이, 상단 긴급 알림
- **도움 요청 카드 & 119 문자신고 연동**: 큰 글씨 안내 모달과 `smsto:119` 문자신고 인텐트(웹에서는 문구 복사) 지원
- **민감도 조절 및 시연 테스트**: 감지 임계값(10%~80%) 조절, 최근 감지 기록(최대 40건 저장), 조용한 환경용 5종 테스트 트리거 및 웹 마이크(`getUserMedia`) 연동

<details>
<summary>📸 스크린샷 보기</summary>

#### Shadow Sound 웹 시연

![Shadow Sound 웹 시연](./screenshot/ps-shadow-sound.png)

</details>

### 🌱 빛나길 — 은둔·고립 청년 일상 회복 (Web App)

- **오늘의 길 (일일 미션 & 7단계 디딤돌)**: 자기돌봄·아주 작은 발걸음·바깥으로 한 걸음·사회기여 영역별 미션 완료, 소감 기록, 나만의 작은 미션 추가, SVG 디딤돌 빛 경로 시각화
- **마음 날씨 체크인**: 5단계 기분 선택과 그에 맞춘 따뜻한 피드백 제공
- **활동 기록 & 균형 차트**: 자유 활동·돌봄 기록 타임라인, 최근 7일 빛 기록, 자기돌봄·사회기여 균형 차트(`Canvas`)
- **성취 배지 8종 & 쉼·연결**: 진행도 모달이 포함된 8종 배지, 4-4-6 마음 진정 호흡 가이드, 라이트/다크 모드 전환 및 `localStorage` 자동 저장

<details>
<summary>📸 스크린샷 보기</summary>

#### 빛나길 웹 앱

![빛나길 웹 앱](./screenshot/ps-bitnagil.png)

</details>

### 🛡️ ScrollStop — SNS 과몰입 방지 DNS/VPN 차단 (Web + Android VPN)

- **실제 로컬 DNS/VPN 필터링 (Android)**: `ScrollStopVpnService`가 `10.111.222.1/32` · DNS `10.111.222.2`로 TUN 인터페이스를 열고, `DnsPacketCodec`으로 DNS 질의를 파싱해 차단 대상(서브도메인 포함)에 `NXDOMAIN`(RCODE=3) 즉시 응답
- **정상 질의 업스트림 포워딩**: 비차단 질의는 `protect()`된 `DatagramSocket`으로 `1.1.1.1`(실패 시 `8.8.8.8` 폴백)에 전달
- **기본 차단 그룹 & 커스텀 도메인**: Instagram, TikTok, X(Twitter), Threads, Facebook, Reddit, 커뮤니티(디시/에펨/루리웹) 토글 및 사용자 도메인 추가/삭제
- **모드 잠금 & 25분 집중 타이머**: `일반 집중` / `엄격 디톡스`(차단 해제 잠금) / `수면 보호`(전체 SNS 차단) 및 집중 세션 타이머, 실시간 DNS 쿼리 로그(`A`/`AAAA`/`HTTPS`, `BLOCKED`/`ALLOWED`)
- **웹 시연 확장 기능**: 앱 접속 차단 테스트 오버레이(10초 마인드풀 대기), 자동 시간표 스케줄, 시간대별 차단 추이·서비스별 비중 리포트

<details>
<summary>📸 스크린샷 보기</summary>

#### ScrollStop 웹 시연

![ScrollStop 웹 시연](./screenshot/ps-scrollstop.png)

</details>

---

## 🎨 UI/UX 특징

### 앱 성격에 맞춘 테마 설계

- **Shadow Sound & ScrollStop (다크 하이콘트라스트)**: `#0B0F17` 배경과 `#141B29` 카드 위에 긴급(`#EF4444`), 주의(`#F59E0B`), 안전(`#22C55E`), 강조(`#4F8CFF`) 색상을 명확히 구분해 시인성을 높였습니다.
- **빛나길 (따뜻한 라이트 / 차분한 다크 모드)**: `#FBF8F3` 크림 배경과 `#3E6B5C` 딥 그린 포인트(다크 모드 `#14171A` / `#63B097`)로 심리적 안정감을 전달합니다.

### 반응형 및 실기기 최적화

- **반응형 웹 시연**: 모바일과 데스크톱 모두에서 탭 탐색과 카드 그리드가 자연스럽게 배치되도록 CSS Grid/Flexbox 적용
- **Android 네이티브 Material 3 UI**: ViewBinding과 MaterialSwitch·SeekBar·커스텀 `WaveformView`로 직관적인 조작성 구현

---

## 🚀 시작하기

### 필수 요구사항

- **웹 시연**: 최신 웹 브라우저 (별도 설치 불필요)
- **Android APK 설치**: Android 8.0(API 26) 이상 스마트폰
- **Android 소스 빌드**: Android Studio(또는 Gradle) + JDK 17 + Android SDK 35

### 1. 웹 시연 바로 실행

- GitHub Pages 라이브 접속: https://ykim453.github.io/project-showcase/
- 또는 저장소 클론 후 `docs/index.html`을 브라우저로 열기

```bash
git clone https://github.com/ykim453/project-showcase.git
cd project-showcase
```

### 2. Android APK 설치 및 실기기 시연 참고

다운로드한 APK를 스마트폰에 설치하거나 USB 디버깅 연결 후 `adb`로 설치할 수 있습니다.

```bash
adb install -r docs/downloads/ShadowSound-v1.0.0-debug.apk
adb install -r docs/downloads/ScrollStop-v1.0.0-debug.apk
```

- **Shadow Sound**: 마이크·알림 권한 허용 후 다른 기기에서 사이렌·화재 경보기·유리 깨짐 음원을 재생하면 즉시 감지됩니다. (`arm64-v8a`, `armeabi-v7a` 실제 기기 권장)
- **ScrollStop**: 시연 전 휴대폰의 **프라이빗 DNS**와 브라우저 **보안 DNS(DoH)**를 `끄기/자동`으로 두고 `보호 시작` → VPN 권한 허용 후 `instagram.com` 등 접속 시 실제 차단 및 `BLOCKED` 로그가 기록됩니다. *(DNS 특성상 `youtube.com/shorts/*` 경로별 분리는 별도 확장/접근성 서비스 필요)*

### 3. Android 프로젝트 빌드 및 단위 테스트

각 앱 폴더(`android/ShadowSound`, `android/ScrollStop`)를 Android Studio로 열어 빌드하거나, Gradle 환경에서 테스트를 실행합니다.

```bash
# ScrollStop DNS 패킷 코덱 / 도메인 매처 단위 테스트 (Android Studio 또는 Gradle 설치 환경)
cd android/ScrollStop
gradle testDebugUnitTest
```

> 별도의 서버 API 키나 `.env` 환경 변수는 필요하지 않습니다.

---

## 📁 프로젝트 구조

```text
project-showcase/
├── android/
│   ├── ShadowSound/                        # Kotlin Android 앱 (MediaPipe YAMNet)
│   │   ├── app/src/main/
│   │   │   ├── assets/yamnet.tflite        # 온디바이스 AI 소리 분류 모델 (내장)
│   │   │   ├── java/com/example/shadowsound/
│   │   │   │   ├── DangerSound.kt          # 5종 위험 소리 정의 및 YAMNet 라벨·진동 패턴
│   │   │   │   ├── SoundMonitorService.kt  # AudioRecord + YAMNet 포그라운드 서비스
│   │   │   │   ├── SoundEventStore.kt      # StateFlow 상태 관리 및 기록 영속화
│   │   │   │   ├── WaveformView.kt         # 실시간 오디오 파형 커스텀 뷰
│   │   │   │   └── MainActivity.kt         # 메인 UI, 플래시 오버레이, 도움 요청 카드
│   │   │   └── res/                        # 레이아웃, 테마, 드로어블 리소스
│   │   └── README.md
│   └── ScrollStop/                         # Kotlin Android 앱 (VpnService DNS 필터)
│       ├── app/src/main/java/com/example/scrollstop/
│       │   ├── DnsPacketCodec.kt           # IPv4/UDP/RFC 1035 DNS 파서 및 NXDOMAIN 빌더
│       │   ├── ScrollStopVpnService.kt     # 로컬 TUN VPN 서비스 및 업스트림 포워더
│       │   ├── BlockRuleStore.kt           # 차단 그룹·모드·로그 StateFlow 저장소
│       │   └── MainActivity.kt             # 메인 UI, 집중 타이머, 실시간 DNS 로그
│       ├── app/src/test/java/com/example/scrollstop/
│       │   └── DnsPacketCodecTest.kt       # DNS 패킷 및 도메인 매칭 JUnit 테스트
│       └── README.md
├── docs/                                   # GitHub Pages 정적 웹 시연 & 프로젝트 문서
│   ├── index.html                          # 통합 쇼케이스 포털
│   ├── shadow-sound/index.html             # Shadow Sound 웹 시연
│   ├── bitnagil/index.html                 # 빛나길 독립 웹 앱
│   ├── scrollstop/index.html               # ScrollStop 웹 시연
│   ├── downloads/                          # 배포용 Android APK (v1.0.0)
│   ├── API.md                              # 앱 구성 · 모듈 및 시스템/브라우저 API 문서
│   ├── DAY1_개발일지.md                     # 개발일지
│   ├── 개발일지 요약.md                      # 개발일지 요약
│   └── 트러블슈팅.md                        # 주요 트러블슈팅 정리
├── screenshot/                             # 포트폴리오 스크린샷
└── README.md
```

---

## ✨ 주요 기능 요약

| 앱 / 영역 | 플랫폼 | 핵심 기능 및 기술적 특징 |
| --- | --- | --- |
| **통합 포털** | Web (GitHub Pages) | 3개 앱 웹 시연 연결, `docs/downloads/` APK 직접 다운로드 |
| **Shadow Sound** | Web + Android (Kotlin) | MediaPipe YAMNet 온디바이스 AI 감지, 5종 위험 소리 진동 패턴, 화면 플래시, 119 문자신고 도움 요청 카드 |
| **빛나길** | Web App | 마음 날씨 체크인, 7단계 디딤돌 경로, 자기돌봄·사회기여 균형 차트, 8종 성취 배지, 4-4-6 호흡 가이드 |
| **ScrollStop** | Web + Android (Kotlin) | Android `VpnService` 로컬 DNS 필터(`NXDOMAIN` 차단), RFC 1035 패킷 코덱, 엄격/수면 모드, 25분 집중 타이머, 실시간 DNS 로그 |

---

## 📚 상세 문서

- [앱 구성 및 모듈/API 문서](./docs/API.md) — Android 서비스·코덱·스토어 및 웹 브라우저 API 상세 설명
- [개발일지](./docs/DAY1_개발일지.md) — 구현 및 배포 과정 상세 기록
- [개발일지 요약](./docs/개발일지%20요약.md) — 전체 구현 요약 및 기술 정리
- [트러블 슈팅](./docs/트러블슈팅.md) — 주요 기술적 이슈 및 해결 과정

---

## 🎯 프로젝트 성과

- ✅ 3개 프로젝트의 인터랙티브 웹 시연(GitHub Pages) 및 통합 포털 배포 완료
- ✅ 오프라인 온디바이스 AI(`yamnet.tflite`) 기반 Shadow Sound Android APK(`v1.0.0`) 빌드 및 배포
- ✅ Android `VpnService` + 커스텀 IPv4/UDP DNS 코덱 기반 ScrollStop Android APK(`v1.0.0`) 빌드 및 배포
- ✅ `DnsPacketCodecTest` 단위 테스트로 DNS 패킷 파싱·IPv4 체크섬·도메인 매칭 검증

---

## 💡 배운 점

- **온디바이스 AI 파이프라인 설계**: 16 kHz PCM 링 버퍼 구성, 슬라이딩 윈도우(`15,600` 샘플 / `7,800` 홉), 연속 감지 횟수와 쿨다운을 통한 오탐·중복 알림 제어
- **저수준 네트워크 패킷 처리**: Android `VpnService` TUN 인터페이스에서 IPv4/UDP/DNS 바이너리 패킷을 직접 파싱하고 `NXDOMAIN` 응답 및 IPv4 헤더 체크섬을 생성하는 구조
- **VPN 루프 방지와 포그라운드 서비스 제약**: `addDisallowedApplication`, `protect(socket)`, Android 14+(API 34+) 포그라운드 서비스 타입(`microphone`, `specialUse`) 대응
- **접근성과 사용자 중심 UI**: 청각장애인을 위한 다중 감각 피드백과 은둔·고립 청년을 위한 비압박형 인터페이스를 도메인 특성에 맞게 설계하는 경험

---

**개발 기간**: 2026년 12월 28일  
**버전**: 1.0.0
