# DAY 1 개발일지 - 3개 앱 웹 시연 · Android 네이티브 앱 구현 및 GitHub Pages 배포

**날짜**: 2026년 12월 28일  
**목표**: Shadow Sound, 빛나길, ScrollStop의 웹 시연 및 실제 Android 앱(Kotlin)을 구현하고, GitHub Pages와 APK 직접 다운로드 환경을 구축한다.

---

## 📋 오늘의 목표

1. 통합 쇼케이스 포털 및 3개 앱(Shadow Sound, 빛나길, ScrollStop)의 인터랙티브 웹 시연 구현
2. Shadow Sound Android 앱 구현 (MediaPipe YAMNet 온디바이스 AI 위험 소리 감지 + 진동/플래시/도움 요청 카드)
3. ScrollStop Android 앱 구현 (`VpnService` 로컬 DNS 필터 + IPv4/UDP/DNS 패킷 코덱 + JUnit 단위 테스트)
4. 빌드된 Android APK(`v1.0.0`)를 GitHub Pages(`docs/downloads/`)에 직접 호스팅하고 포털·README 링크 정비

---

## ✅ 완료 작업

### 1. 통합 쇼케이스 포털 및 웹 시연 3종 구축 (`6aa89f7`)

- **통합 포털 (`docs/index.html`)**: 3개 앱 소개 카드, 라이브 웹 시연 진입 버튼, Android APK 다운로드 링크, GitHub 저장소 링크 구성
- **Shadow Sound 웹 시연 (`docs/shadow-sound/index.html`)**:
  - 실시간 dB 미터, 방향 레이더, `Canvas 2D` 파형, 5종 위험 소리 시연 트리거
  - 실제 마이크 연동(`getUserMedia` + `AudioContext`), 화면 플래시 오버레이, 도움 요청 전체화면 모달 및 119 문자신고 문구 복사
- **빛나길 웹 앱 (`docs/bitnagil/index.html`)**:
  - 마음 날씨 체크인, 7단계 디딤돌 SVG 빛 경로, 일일 미션 완료 및 소감 모달, 나만의 미션 추가
  - 자유 활동 기록 타임라인, 자기돌봄·사회기여 균형 차트, 8종 성취 배지, 4-4-6 마음 진정 호흡 가이드, 라이트/다크 모드 및 `localStorage` 영속화
- **ScrollStop 웹 시연 (`docs/scrollstop/index.html`)**:
  - 보호 대시보드(일반 집중 / 엄격 디톡스 / 수면 보호), 앱 접속 차단 시연 모달(10초 마인드풀 대기), 집중 세션 타이머
  - 차단 앱·도메인 토글, 커스텀 도메인 추가, DNS/VPN 로그 뷰어, 시간대별 차단 추이 및 서비스별 비중 리포트

### 2. Shadow Sound Android 네이티브 앱 구현 (`6aa89f7`)

- **온디바이스 AI 파이프라인 (`SoundMonitorService.kt`)**:
  - `AudioRecord`(16 kHz 모노, PCM 16-bit)와 15,600샘플 링 버퍼(0.975초 윈도우, 7,800샘플 홉) 구성
  - MediaPipe `AudioClassifier` + `assets/yamnet.tflite` 모델 로드 (`noCompress += "tflite"`, `useLegacyPackaging = true`)
  - `DangerSound.kt`에 5개 카테고리(사이렌, 화재 경보기, 유리 파손, 고함·비명, 초인종·노크)별 YAMNet 라벨과 고유 진동 파형 정의
  - 오탐·중복 알림 방지를 위한 연속 감지 횟수(`requiredStreak`) 및 4.5초 쿨다운(`COOLDOWN_MS`) 적용
- **UI 및 상태 관리 (`MainActivity.kt`, `SoundEventStore.kt`, `WaveformView.kt`)**:
  - `StateFlow<MonitorUiState>` 기반 실시간 dB·파형·확률 막대·감지 기록(최대 40건 `SharedPreferences` 저장) 연동
  - `ObjectAnimator` 기반 전체 화면 플래시 오버레이, 도움 요청 다이얼로그(`dialog_help_card.xml`) 및 `smsto:119` 문자신고 인텐트 연동

### 3. ScrollStop Android 네이티브 앱 및 단위 테스트 구현 (`6aa89f7`)

- **로컬 DNS/VPN 필터 (`DnsPacketCodec.kt`, `ScrollStopVpnService.kt`)**:
  - `VpnService.Builder`로 로컬 주소 `10.111.222.1/32`, 로컬 DNS `10.111.222.2/32` 설정 및 `addDisallowedApplication(packageName)`으로 자체 트래픽 루프 방지
  - IPv4/UDP/RFC 1035 DNS 패킷 파서와 `NXDOMAIN`(RCODE=3) 응답 빌더, IPv4 헤더 체크섬 계산 함수 구현
  - 비차단 질의는 8개 스레드 풀에서 `protect(socket)`된 `DatagramSocket`으로 `1.1.1.1`(폴백 `8.8.8.8`)에 포워딩
- **규칙·모드·UI (`BlockRuleStore.kt`, `MainActivity.kt`)**:
  - 기본 7개 차단 그룹(Instagram, TikTok, X, Threads, Facebook, Reddit, 커뮤니티) 및 커스텀 도메인 추가/삭제
  - `일반 집중` / `엄격 디톡스` / `수면 보호` 모드와 25분 집중 세션 타이머(`CountDownTimer`), 실시간 DNS 쿼리 로그 표시
- **단위 테스트 (`DnsPacketCodecTest.kt`)**:
  - `i.instagram.com` 쿼리 파싱 → `NXDOMAIN` 생성 → IPv4 체크섬 검증 테스트
  - 서브도메인 차단(`graph.instagram.com`, `api16-normal-c.tiktokv.com`), 비차단 도메인 허용(`developer.android.com`), 수면 모드 전체 차단(`old.reddit.com`) 테스트

### 4. APK 직접 호스팅 및 다운로드 링크 정비 (`a03449e`, `0d9c7eb`)

- `docs/downloads/` 경로에 `ShadowSound-v1.0.0-debug.apk`(18 MB), `ScrollStop-v1.0.0-debug.apk`(5.6 MB) 추가
- `.gitignore`에 `!docs/downloads/*.apk` 예외 규칙을 추가해 배포용 APK만 버전 관리 대상으로 포함
- `README.md`와 `docs/index.html`의 APK 다운로드 및 푸터 링크를 GitHub Releases 경로에서 GitHub Pages(`docs/downloads/`) 및 저장소 폴더 링크로 통일

---

## 🛠 기술 스택 선정

### Android Native
- **Kotlin 1.9.24 / AGP 8.5.2 (SDK 26~35)**: 최신 Android 포그라운드 서비스 타입(`microphone`, `specialUse`) 및 코루틴 `StateFlow` 지원
- **MediaPipe Tasks Audio 0.10.14 + YAMNet (`yamnet.tflite`)**: 네트워크 없이 기기 내부에서 즉시 실행 가능한 경량 오디오 분류 모델
- **Android `VpnService` + 커스텀 `DnsPacketCodec`**: 루팅 없이 기기 전체 DNS 질의를 가로채고 차단할 수 있는 표준 Android API
- **JUnit 4.13.2**: 바이너리 DNS 패킷 파싱 및 도메인 매칭 로직 검증

### Web Demo & Hosting
- **HTML5 + Vanilla JS + Tailwind CSS (CDN)**: 별도 번들러 없이 GitHub Pages(`docs/.nojekyll`)에서 즉시 서빙 가능한 구조

---

## 🐛 주요 이슈 및 해결

### 이슈 1: APK 배포 링크 및 `.gitignore` 예외 처리 (`a03449e`, `0d9c7eb`)
**문제**:  
- 초기 커밋에서는 APK 링크가 GitHub Releases(`releases/download/v1.0.0/...`)를 가리키고 있었고, `.gitignore`의 `*.apk` 규칙으로 인해 배포용 APK를 `docs/downloads/`에 포함할 수 없었습니다.

**해결 과정**:
1. `.gitignore`에 `!docs/downloads/*.apk` 예외를 추가해 빌드 산출물 APK는 계속 무시하면서 배포용 APK 2종만 추적하도록 변경
2. `docs/downloads/`에 APK 파일을 배치하고 `README.md`와 `docs/index.html`의 다운로드 링크 및 푸터 링크를 수정

### 이슈 2: Android VPN 루프 방지 및 업스트림 DNS 장애 대비
**문제**:  
- `VpnService`가 기기의 DNS 트래픽을 가로채는 상태에서 앱 자체가 외부 DNS 서버(`1.1.1.1`)로 보내는 소켓까지 TUN 인터페이스로 다시 라우팅되면 무한 루프가 발생합니다.

**해결 과정**:
1. `VpnService.Builder`에서 `addDisallowedApplication(packageName)`을 호출해 ScrollStop 앱 자체를 VPN 라우팅에서 제외
2. 업스트림 포워딩용 `DatagramSocket` 생성 시 `protect(socket)`을 호출하고, `1.1.1.1` 타임아웃(2.5초) 시 `8.8.8.8`로 자동 폴백하도록 구현

---

## 📝 코드 구조

```text
project-showcase/
├── android/
│   ├── ShadowSound/    # Kotlin Android 앱 (MediaPipe YAMNet)
│   └── ScrollStop/     # Kotlin Android 앱 (VpnService + JUnit 테스트)
├── docs/
│   ├── index.html      # 통합 쇼케이스 포털
│   ├── shadow-sound/   # Shadow Sound 웹 시연
│   ├── bitnagil/       # 빛나길 독립 웹 앱
│   ├── scrollstop/     # ScrollStop 웹 시연
│   └── downloads/      # ShadowSound & ScrollStop APK (v1.0.0)
├── .gitignore
└── README.md
```

---

## 💡 배운 점

1. **온디바이스 AI 추론의 실전 제약**: 모델 파일 압축 해제 방지(`noCompress += "tflite"`)와 슬라이딩 윈도우·연속 감지·쿨다운 설계가 실사용 안정성에 직결됨
2. **저수준 DNS 패킷 구현과 테스트**: RFC 1035 도메인 라벨 파싱, IPv4 헤더 체크섬 계산을 순수 Kotlin 코드로 분리해 JVM 단위 테스트(`DnsPacketCodecTest`)로 검증할 수 있음
3. **정적 호스팅 기반 쇼케이스 운영**: 웹 시연과 실제 APK 다운로드를 하나의 GitHub Pages(`docs/`)로 통합하면 별도 인프라 비용 없이 즉시 체험 가능한 포트폴리오를 제공할 수 있음

---

## 📊 작업 통계

- **총 커밋 수**: 3건 (`6aa89f7`, `a03449e`, `0d9c7eb`)
- **추가/수정된 파일 수**: 초기 구축 45개 파일 + APK 2종 호스팅 및 링크 수정(중복 제외 총 47개 파일)
- **코드 변경량 (`git show --shortstat` 합계)**: `+6,866` insertions / `-5` deletions
- **단위 테스트**: `DnsPacketCodecTest` 2개 테스트 케이스 작성

---

## 🎯 향후 계획

1. ScrollStop에서 DNS로 분리할 수 없는 `youtube.com/shorts/*` 경로별 차단을 위한 접근성 서비스 또는 브라우저 확장 연계 검토
2. 빛나길 웹 앱의 PWA 오프라인 지원 및 Android 래퍼(TWA) 확장 검토
3. 포트폴리오 문서화(README, 모듈/API 문서, 개발일지, 트러블슈팅, 스크린샷) 보강

---
