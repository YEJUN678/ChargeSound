# ChargeSound 관리자 백엔드 배포 가이드

Google 시트 + Apps Script로 관리자 페이지(사용자 목록·선물·공지)를 운영합니다.
별도 서버 비용은 없습니다. (Google 계정만 있으면 됩니다)

## 1. 스프레드시트 만들기

1. [sheets.google.com](https://sheets.google.com)에서 새 스프레드시트를 만듭니다.
   - 이름은 아무렇게나 (예: `ChargeSound Admin`)

## 2. Apps Script 붙여넣기

### 방법 A — 시트 안에서 열기 (정상일 때)

1. 시트 상단 **확장 프로그램 → Apps Script** 를 엽니다.
2. 기본으로 열린 `Code.gs` 의 내용을 **전부 지우고**
   `tools/admin-backend/Code.gs` 파일 내용을 **전부 붙여넣기** 합니다.

### 방법 B — 메뉴가 회색으로 비활성화됐을 때

`확장 프로그램 → Apps Script` 가 비활성화되는 원인:

- **조직(Google Workspace/학교) 계정** — 관리자가 Apps Script를 차단한 경우
- **공유 드라이브 안의 파일** — 컨테이너 바인딩이 지원되지 않음
- **편집 권한이 없는 문서** (열람 전용)
- 미성년(만 18세 미만) 계정의 일부 제한

이럴 때는 **시트와 상관없이 스크립트를 직접 만듭니다:**

1. [script.google.com](https://script.google.com) 접속 → **새 프로젝트**.
2. 기본 `Code.gs` 내용을 지우고 `tools/admin-backend/Code.gs` 를 붙여넣습니다.
3. 시트 URL 에서 `/d/` 와 `/edit` 사이의 **ID** 를 복사해
   `Code.gs` 맨 위 `SPREADSHEET_ID = '';` 안에 붙여넣습니다.
   (시트 ID: `https://docs.google.com/spreadsheets/d/**여기**/edit`)
4. 아래 3단계(배포)부터 동일하게 진행합니다.

### 공통 설정

1. 맨 위 `ADMIN_TOKEN` 값을 본인이 정한 비밀 문자열로 바꿉니다.
   (앱의 `AdminBackend.ADMIN_TOKEN` 과 **같아야 합니다** — 기본값은
   `chargesound-admin-2026` 입니다.)
2. **저장** (Ctrl+S).

## 3. 웹 앱으로 배포

1. 우측 상단 **배포 → 새 배포**.
2. 유형 선택(⚙)에서 **웹 앱** 을 고릅니다.
3. 구성:
   - **실행 계정**: 나
   - **액세스 권한**: **모든 사용자**
4. **배포** → 권한 승인(계정 선택 → "허용" → 고급 → ChargeSound(앱)으로 이동 → 허용)
5. 표시되는 **웹 앱 URL** 을 복사합니다.
   - 형태: `https://script.google.com/macros/s/XXXXXXXX/exec`

## 4. 앱에 URL 연결

1. `app/src/main/java/com/example/data/AdminBackend.kt` 를 엽니다.
2. `BACKEND_URL = ""` 을 방금 복사한 URL로 바꿉니다:

   ```kotlin
   const val BACKEND_URL = "https://script.google.com/macros/s/XXXXXXXX/exec"
   ```

3. 빌드하면 관리자 기능이 켜집니다. (`BACKEND_URL`이 비어 있으면
   관리자 페이지는 "백엔드가 설정되지 않았습니다"만 표시하고 요청을 보냅니다.)

## 5. 앱에서 관리자 페이지 열기

1. 앱 → ⋯ 메뉴 → **정보** 시트를 엽니다.
2. 시트 맨 위에 큰 글씨로 적힌 **앱 이름(ChargeSound)을 연속 7번**탭합니다.
3. **관리자 PIN** 입력창이 뜹니다. 기본 PIN: `9412`
   (`AdminBackend.ADMIN_PIN` 에서 변경 가능)

## 6. 관리자 페이지 기능

| 기능 | 설명 |
|---|---|
| 사용자 목록 | 총 사용자 수 · 폰 모델 · OS · 앱 버전 · 최근 접속 · 선물 상태 |
| 상세 로그 | 첫 등록/최근 접속 시각, 충전 세션 수, 프리미엄 여부, 광고 없는 시간 |
| 선물 지급 | 광고 없는 시간 1시간/1일/7일, **영구**(광고 없음+프리미엄) |
| 선물 회수 | 지급한 선물을 되돌림 (그 기기에서 "선물 해지" 반영) |
| 공지 보내기 | 전체 사용자 또는 특정 기기로 앱 내 팝업 공지 |

- 선물/공지는 기기가 **앱을 실행할 때** 전달됩니다(등록 요청과 함께).
- 시트의 `devices` 시트가 사용자 DB, `gifts` 가 지급 기록, `notices` 가 공지 기록입니다.

## 7. 시트 구조 (자동 생성)

- **devices**: deviceId, firstSeen, lastSeen, model, manufacturer, sdk, os,
  appVersion, locale, sessions, premium, adFreeMinutes, giftKind, giftUntil, giftAt
- **gifts**: time, deviceId, action(grant/revoke), kind, until, note
- **notices**: time, id, target(all|deviceId), text

## 보안 참고

- 관리자 액션은 `ADMIN_TOKEN` 으로 보호되지만, 토큰은 APK 안에 들어 있습니다.
  개인용 규모에서는 충분하지만, 공용으로 넓힐 때는 Apps Script에
  로그인 계정 제한이나 추가 토큰 검증을 붙이세요.
- 기기 식별자는 앱이 만든 UUID이며, 폰 정보 외 개인 식별 정보는 수집하지 않습니다.
