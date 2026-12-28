# Shadow Sound (실제 Android AI 위험 소리 감지 앱)

청각장애인을 위한 실시간 위험 소리 감지·진동·화면 플래시 보조 Android 앱입니다.  
Google **MediaPipe Audio Classifier (`yamnet.tflite`)** 모델이 앱 내부(`assets/yamnet.tflite`)에 포함되어 인터넷 없이도 온디바이스로 실시간 AI 소리 분류를 수행합니다.

## 포함된 주요 기능
- **실시간 온디바이스 AI 감지**: `AudioRecord`(16 kHz 모노) + 포그라운드 서비스 + `yamnet.tflite`
  - **사이렌** (`Siren`, `Civil defense siren`, `Police car (siren)`, `Ambulance (siren)`, `Fire engine, fire truck (siren)`)
  - **화재 경보기** (`Smoke detector, smoke alarm`, `Fire alarm`, `Alarm`, `Car alarm`, `Buzzer`)
  - **유리 파손** (`Glass`, `Shatter`)
  - **고함 · 비명** (`Screaming`, `Shout`, `Yell`, `Children shouting`)
  - **초인종 · 노크** (`Doorbell`, `Knock`)
- **소리 종류별 하드웨어 진동 패턴**: `VibrationEffect.createWaveform`
- **전체 화면 플래시 시각 알림 & 도움 요청 전체화면 카드 + 119 문자신고 연동**
- **민감도(임계값) 조절, 최근 감지 기록 저장, 조용한 환경용 시연 테스트 버튼**

## 빌드된 APK
- `app/build/outputs/apk/debug/app-debug.apk`

## 스마트폰 설치 및 시연 방법
1. APK 파일을 Android 스마트폰으로 복사해 설치하거나, USB 디버깅 연결 후 실행:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
2. 앱 실행 → `감지 시작` 터치 → **마이크 / 알림 권한 허용**
3. 다른 스마트폰이나 스피커에서 사이렌·화재 경보기·유리 깨짐·비명·초인종 음원을 재생하면 실시간 확률 상승과 함께 **화면 플래시 + 고유 진동 패턴 + 상단 알림**이 작동합니다.
4. 위급 시 알림 카드의 **`도움 요청 카드`**를 눌러 큰 글씨 안내 화면 및 `119 문자 신고 앱 열기`를 시연할 수 있습니다.
