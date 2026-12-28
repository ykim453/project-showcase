# 앱 구성 · 모듈 및 시스템/브라우저 API 문서

Project Showcase는 별도의 백엔드 서버 없이 **정적 웹 앱(GitHub Pages)**과 **온디바이스 Android 네이티브 앱(Kotlin)**으로 구성되어 있습니다.  
본 문서는 서버 REST API 대신 각 Android 앱의 핵심 모듈·서비스 인터페이스, 로컬 DNS 패킷 처리 규격, 웹 시연 브라우저 API 및 정적 배포 엔드포인트를 정리합니다.

---

## 🌐 정적 배포 엔드포인트 (GitHub Pages)

| 경로 | 설명 |
| --- | --- |
| `https://ykim453.github.io/project-showcase/` | 통합 쇼케이스 포털 (`docs/index.html`) |
| `https://ykim453.github.io/project-showcase/shadow-sound/` | Shadow Sound 인터랙티브 웹 시연 (`docs/shadow-sound/index.html`) |
| `https://ykim453.github.io/project-showcase/bitnagil/` | 빛나길 독립 웹 앱 (`docs/bitnagil/index.html`) |
| `https://ykim453.github.io/project-showcase/scrollstop/` | ScrollStop 인터랙티브 웹 시연 (`docs/scrollstop/index.html`) |
| `https://ykim453.github.io/project-showcase/downloads/ShadowSound-v1.0.0-debug.apk` | Shadow Sound Android APK (18 MB) |
| `https://ykim453.github.io/project-showcase/downloads/ScrollStop-v1.0.0-debug.apk` | ScrollStop Android APK (5.6 MB) |

---

## 🚨 Shadow Sound Android 모듈 (`com.example.shadowsound`)

### 1. 핵심 컴포넌트 구성

| 파일 | 역할 | 주요 메서드 / 상수 |
| --- | --- | --- |
| `DangerSound.kt` | 5종 위험 소리 메타데이터, YAMNet 라벨 매핑, 진동 패턴 정의 | `SIREN`, `ALARM`, `GLASS`, `SHOUT`, `DOORBELL`, `fromId(id)` |
| `SoundMonitorService.kt` | 마이크 포그라운드 서비스 + MediaPipe YAMNet 분류 워커 | `ACTION_START`, `ACTION_STOP`, `triggerVibration(context, sound)` |
| `SoundEventStore.kt` | `StateFlow<MonitorUiState>` 전역 상태 관리 및 `SharedPreferences` 저장 | `loadPrefs`, `saveSettings`, `setMonitoring`, `updateLiveAudio`, `emitAlert`, `dismissAlert`, `clearHistory` |
| `WaveformView.kt` | `Canvas` 기반 실시간 오디오 파형 커스텀 뷰 | `updateWaveform(newSamples, accentColor)`, `downsampleFromPcm(pcm, points)` |
| `MainActivity.kt` | 권한 요청, 상태 구독, 플래시 애니메이션, 도움 요청 모달 | `requestPermissionsAndStart`, `simulateAlert`, `showHelpDialog` |

### 2. 오디오 분류 파이프라인 규격 (`SoundMonitorService`)

- **입력 포맷**: `AudioRecord` (`MediaRecorder.AudioSource.MIC`, `16,000 Hz`, `CHANNEL_IN_MONO`, `ENCODING_PCM_16BIT`)
- **슬라이딩 윈도우**:
  - `WINDOW_SAMPLES = 15600` (YAMNet 0.975초 윈도우)
  - `HOP_SAMPLES = 7800` (약 0.49초마다 추론 수행)
- **MediaPipe 설정**:
  - 모델 에셋: `assets/yamnet.tflite` (`androidResources { noCompress += "tflite" }`)
  - `RunningMode.AUDIO_CLIPS`, `maxResults = 8`, `scoreThreshold = 0.05f`
- **알림 트리거 조건**:
  - 사용자 설정 임계값(`confidenceThreshold`, 기본 `0.35f`, 10%~80% 조절 가능) 이상
  - 연속 감지 기준: 유리 파손(`GLASS`)은 1회, 그 외 4종은 2회 연속(`requiredStreak = 2`)
  - 쿨다운: `COOLDOWN_MS = 4500L` (4.5초)

### 3. Android 시스템 권한 및 외부 연동

- **권한**: `RECORD_AUDIO`, `VIBRATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, `POST_NOTIFICATIONS`, `WAKE_LOCK`
- **포그라운드 서비스 타입**: `android:foregroundServiceType="microphone"`
- **진동 API**: API 31+ `VibratorManager`, API 26+ `VibrationEffect.createWaveform(timings, amps, -1)`
- **119 문자신고 연동**: `Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:119"))` + `sms_body` 자동 입력

---

## 🛡️ ScrollStop Android 모듈 (`com.example.scrollstop`)

### 1. 핵심 컴포넌트 구성

| 파일 | 역할 | 주요 메서드 / 상수 |
| --- | --- | --- |
| `DnsPacketCodec.kt` | IPv4/UDP/RFC 1035 DNS 쿼리 파서 및 `NXDOMAIN` 응답 패킷 빌더 | `parseIpv4UdpDnsQuery`, `buildNxDomainDnsResponse`, `wrapDnsResponseInIpv4Udp`, `ipv4HeaderChecksum`, `buildTestIpv4UdpDnsQuery` |
| `ScrollStopVpnService.kt` | `VpnService` TUN 인터페이스 루프 및 업스트림 DNS 포워더 | `ACTION_START`, `ACTION_STOP`, `forwardDnsQuery` |
| `BlockRuleStore.kt` | 차단 그룹·모드·잠금·DNS 로그 `StateFlow<ScrollStopUiState>` 저장소 | `load`, `matchBlockedRule`, `setMode`, `setFocusLocked`, `toggleRule`, `addCustomRule`, `removeCustomRule`, `recordDnsEvent` |
| `MainActivity.kt` | VPN/알림 권한 요청, 25분 집중 타이머(`CountDownTimer`), 실시간 로그 UI | `startVpnWithPermission`, `startFocusSession`, `stopFocusSession` |
| `DnsPacketCodecTest.kt` | JUnit 4 단위 테스트 | `parsesInstagramQueryAndBuildsNxDomainResponse`, `domainMatcherBlocksSubdomainsAndAllowsUnrelatedDomains` |

### 2. 로컬 VPN / DNS 패킷 처리 규격

- **VPN 인터페이스 설정 (`VpnService.Builder`)**:
  - 로컬 주소: `10.111.222.1/32`
  - 로컬 DNS 서버 및 라우트: `10.111.222.2/32`
  - MTU: `1500`
  - 루프 방지: `addDisallowedApplication(packageName)`
- **차단 도메인 응답 (`NXDOMAIN`)**:
  - Transaction ID 및 Question 섹션 유지
  - DNS Flags: `QR=1`, `RD` 복사, `RA=1`, `RCODE=3` (`0x80 | rdBit`, `0x83`)
  - 송신/수신 IP 및 UDP 포트 스왑 후 IPv4 헤더 체크섬 재계산하여 TUN 인터페이스에 기록
- **허용 도메인 업스트림 포워딩**:
  - 8개 스레드 풀(`Executors.newFixedThreadPool(8)`)에서 `DatagramSocket` 생성 후 `protect(socket)` 호출
  - 1차 업스트림 `1.1.1.1:53`, 실패 시 `8.8.8.8:53` 폴백 (소켓 타임아웃 `2500ms`)
- **기본 차단 그룹 (`defaultGroups`)**:
  - Instagram (`instagram.com`, `cdninstagram.com`, `ig.me`)
  - TikTok (`tiktok.com`, `tiktokv.com`, `tiktokcdn.com`, `musical.ly`)
  - X (`x.com`, `twitter.com`, `twimg.com`, `t.co`)
  - Threads (`threads.net`)
  - Facebook (`facebook.com`, `fbcdn.net`, `fb.com`)
  - Reddit (`reddit.com`, `redd.it`, `redditmedia.com` — 기본 비활성)
  - 커뮤니티 (`dcinside.com`, `fmkorea.com`, `ruliweb.com` — 기본 비활성)
- **도메인 매칭 규칙**: 정확 일치(`normalized == target`) 또는 서브도메인 일치(`normalized.endsWith(".$target")`). `sleep` 모드에서는 비활성 그룹 포함 전체 차단.

### 3. Android 시스템 권한

- **권한**: `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `BIND_VPN_SERVICE`
- **포그라운드 서비스 타입**: `android:foregroundServiceType="specialUse"`

---

## 💻 웹 시연 브라우저 API 활용

| 웹 앱 | 사용 브라우저 API 및 기술 |
| --- | --- |
| **Shadow Sound** (`docs/shadow-sound/index.html`) | `navigator.mediaDevices.getUserMedia({ audio: true })`, `AudioContext` / `AnalyserNode` (실제 마이크 연동 및 파형 분석), `Canvas 2D` (실시간 파형 렌더링), `navigator.clipboard` (119 문자 신고 문구 복사) |
| **빛나길** (`docs/bitnagil/index.html`) | `localStorage` (미션·기록·배지·테마 영속화), `SVG` (7단계 디딤돌 빛 경로), `Canvas 2D` (자기돌봄·사회기여 균형 차트), CSS 변수 기반 라이트/다크 모드 |
| **ScrollStop** (`docs/scrollstop/index.html`) | `localStorage` (규칙·로그·통계 저장), `Canvas 2D` (시간대별 차단 추이 차트), 타이머 기반 마인드풀 10초 대기 및 집중 세션 시뮬레이션 |

---
