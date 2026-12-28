# Project Showcase — Shadow Sound · 빛나길 · ScrollStop

인터랙티브 웹 시연 데모와 실제 Android 스마트폰에 설치 가능한 네이티브 앱(APK) 모음입니다.

## 라이브 웹 시연 (GitHub Pages)
- **통합 포털**: https://ykim453.github.io/project-showcase/
- **Shadow Sound (위험 소리 감지 앱)**: https://ykim453.github.io/project-showcase/shadow-sound/
- **빛나길 (은둔·고립 청년 지원 앱)**: https://ykim453.github.io/project-showcase/bitnagil/
- **ScrollStop (SNS 과몰입 방지 앱)**: https://ykim453.github.io/project-showcase/scrollstop/

## 실제 Android APK 다운로드 (`v1.0.0`)
- [ShadowSound-v1.0.0-debug.apk (18 MB)](https://github.com/ykim453/project-showcase/releases/download/v1.0.0/ShadowSound-v1.0.0-debug.apk) — MediaPipe YAMNet 온디바이스 AI 위험 소리 감지(`yamnet.tflite` 내장) + 진동·플래시·도움 요청 카드
- [ScrollStop-v1.0.0-debug.apk (5.6 MB)](https://github.com/ykim453/project-showcase/releases/download/v1.0.0/ScrollStop-v1.0.0-debug.apk) — Android `VpnService` 로컬 DNS 필터(`NXDOMAIN` 실제 차단) + 실시간 쿼리 로그 + 집중 타이머

## 저장소 구조
```text
.
├── docs/                        # GitHub Pages 정적 웹 시연
│   ├── index.html               # 통합 쇼케이스 포털
│   ├── bitnagil/index.html      # 빛나길 독립 웹 앱
│   ├── shadow-sound/index.html  # Shadow Sound 웹 시연
│   └── scrollstop/index.html    # ScrollStop 웹 시연
└── android/
    ├── ShadowSound/             # 실제 Kotlin Android 프로젝트 (MediaPipe YAMNet)
    └── ScrollStop/              # 실제 Kotlin Android 프로젝트 (VpnService + JUnit 테스트)
```

## Android 실기기 시연 참고
- **Shadow Sound**: 마이크·알림 권한 허용 후 다른 기기에서 사이렌·화재 경보기·유리 깨짐 음원을 재생하면 즉시 감지됩니다. (`arm64-v8a`, `armeabi-v7a` 실제 기기 권장)
- **ScrollStop**: 시연 전 휴대폰의 **프라이빗 DNS**와 브라우저 **보안 DNS(DoH)**를 `끄기/자동`으로 두고 `보호 시작` → VPN 권한 허용 후 `instagram.com` 등 접속 시 실제 차단 및 `BLOCKED` 로그가 기록됩니다. *(DNS 특성상 `youtube.com/shorts/*` 경로별 분리는 별도 확장/접근성 서비스 필요)*
