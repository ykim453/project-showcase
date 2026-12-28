# ScrollStop (실제 Android `VpnService` DNS 차단 앱)

Android `VpnService`를 이용해 기기 내부 로컬 DNS 필터(`10.111.222.2`)를 구성하고, SNS 도메인 질의에 `NXDOMAIN`을 즉시 응답하여 실제 접속을 차단하는 디지털 디톡스 앱입니다.

## 포함된 주요 기능
- **실제 로컬 DNS/VPN 필터링**: `ScrollStopVpnService` + `DnsPacketCodec`(IPv4/UDP/RFC 1035 DNS 파서 및 응답 빌더)
  - 차단 대상이 아닌 모든 DNS 질의는 `protect()`된 소켓으로 `1.1.1.1`(백업 `8.8.8.8`)에 정상 전달
  - 차단 대상(서브도메인 포함)은 즉시 `NXDOMAIN` 반환 및 알림 표시
- **기본 차단 그룹**: Instagram, TikTok, X(Twitter), Threads, Facebook, Reddit, 커뮤니티(디시/에펨/루리웹)
- **커스텀 도메인 추가/삭제**
- **모드 및 잠금**: `일반 집중` / `엄격 디톡스`(차단 해제 잠금) / `수면 보호`(전체 SNS 차단) / `25분 집중 세션 타이머`
- **실시간 DNS 쿼리 로그**: 실제 가로챈 도메인, 쿼리 유형(`A`/`AAAA`/`HTTPS`), `BLOCKED`/`ALLOWED` 표시

> **참고**: DNS 기반 차단은 `youtube.com/shorts/*` 경로만 일반 유튜브와 분리할 수 없습니다. YouTube Shorts 경로별 차단은 브라우저 확장 또는 Android 접근성 서비스와 병행하는 구조를 권장합니다.

## 빌드된 APK
- `app/build/outputs/apk/debug/app-debug.apk`

## 스마트폰 설치 및 실제 차단 시연 방법
1. APK 파일을 Android 스마트폰에 설치하거나 USB 디버깅 연결 후 실행:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
2. **중요 (우회 방지 설정)**:
   - Android `설정 → 연결 → 기타 연결 설정 → 프라이빗 DNS`를 **`끄기` 또는 `자동`**으로 변경
   - Chrome 브라우저 시연 시 `설정 → 개인정보 보호 및 보안 → 보안 DNS 사용`을 끄기
3. ScrollStop 실행 → **`보호 시작`** → 시스템 VPN 연결 권한 허용
4. 이제 실제로 **Instagram 앱**을 열거나 브라우저에서 `instagram.com`, `tiktok.com`에 접속하면 **접속이 차단**되고, ScrollStop의 `실시간 DNS 쿼리 로그`에 `BLOCKED`가 기록됩니다.
