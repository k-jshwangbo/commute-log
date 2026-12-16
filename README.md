# Commute Log

차량 블루투스 연결을 계기로 출퇴근 경로와 소요 시간을 기록하고 조회하는 Android 앱입니다.

차에 타서 블루투스가 연결되면 "출/퇴근을 기록하시겠습니까?" 알림이 뜨고, **예**를 누르면 GPS 경로를 기록합니다. 등록해 둔 집이나 회사에 도착하면 자동으로 기록을 마치고 출근인지 퇴근인지 구분해 저장합니다.

모든 데이터는 기기 안에만 저장되며 서버로 전송되지 않습니다.

## 기능

- **차량 연결 감지**: 등록한 차량의 블루투스가 연결되면 앱이 꺼져 있어도 알림을 보냅니다.
- **경로 기록**: 포그라운드 서비스로 GPS 경로와 이동 거리를 기록합니다.
- **자동 도착 처리**: 집 또는 회사 50m 이내에 들어오면 기록을 완료합니다.
- **출근/퇴근 구분**: 도착한 장소를 기준으로 자동 분류합니다.
- **기록 조회**: 날짜별 목록, 지도 위 경로, 출발·도착 시각, 소요 시간, 거리.
- **통계**: 평균·최단·최장 소요 시간, 요일별·출발 시각대별 평균.

## 동작 방식

| 항목 | 기준 |
|---|---|
| 출발 시간 | 차량 블루투스가 연결된 시각 |
| 경로 시작 | 알림에서 **예**를 누른 시점 |
| 도착 | 등록 장소 50m 이내 진입 (정확도 30m 이하인 좌표만 사용) |
| 지하 주차장 | 블루투스가 끊긴 시점의 마지막 좌표가 등록 장소 150m 이내면 도착 |
| 출근 / 퇴근 | 회사에 도착하면 출근, 집에 도착하면 퇴근 |
| 미완료 | 블루투스가 끊긴 뒤 5분간 재연결이 없거나 기록이 3시간을 넘은 경우 |

출발지에서 곧바로 도착 처리되지 않도록, 각 장소는 200m 밖으로 한 번 벗어난 뒤에만 도착 대상이 됩니다.

자세한 설계는 [docs/DESIGN.md](docs/DESIGN.md)를 참고하세요.

## 기술 스택

- Kotlin, Jetpack Compose (Material 3)
- Hilt, Room, DataStore, Coroutines/Flow, Navigation Compose
- Naver Map Android SDK, [naver-map-compose](https://github.com/fornewid/naver-map-compose)
- Google Play Services Location

## 빌드

### 요구 사항

- JDK 17 이상
- Android SDK Platform 37.2, Build-Tools 36
- Android 8.0 (API 26) 이상 기기

### 네이버 지도 키 설정

1. [NAVER Cloud Platform](https://www.ncloud.com/) 콘솔에서 Maps 애플리케이션을 등록합니다.
2. Android 앱 패키지 이름에 `com.jshwangbo.commutelog`를 추가합니다.
3. 발급된 Key ID를 프로젝트 루트의 `local.properties`에 넣습니다. 이 파일은 저장소에 커밋되지 않습니다.

```properties
NAVER_MAP_KEY_ID=발급받은_Key_ID
```

키가 없어도 빌드는 되지만 지도가 표시되지 않습니다.

### 실행

```bash
./gradlew assembleDebug
```

```bash
./gradlew installDebug
```

### 테스트

```bash
./gradlew testDebugUnitTest
```

단위 테스트는 알림 조건, 거리 계산, 도착 판정, 출퇴근 구분, 통계 계산을 대상으로 합니다.

## 릴리스

`v`로 시작하는 태그를 push하면 GitHub Actions가 서명된 APK를 빌드해 [Releases](../../releases)에 올립니다.

### 최초 1회: 키스토어와 Secrets 준비

서명 키스토어를 만듭니다. 이 파일과 비밀번호를 잃어버리면 기존 설치 위에 업데이트할 수 없으므로 안전한 곳에 보관하세요. 저장소에는 커밋하지 않습니다.

```bash
keytool -genkeypair -v -keystore release.jks -alias commute-log -keyalg RSA -keysize 2048 -validity 10000
```

키스토어를 Base64 문자열로 바꿉니다.

```bash
base64 -w 0 release.jks
```

저장소의 **Settings → Secrets and variables → Actions**에서 아래 값을 등록합니다.

| Secret | 값 |
|---|---|
| `NAVER_MAP_KEY_ID` | NCP에서 발급받은 Key ID |
| `KEYSTORE_BASE64` | 위에서 만든 Base64 문자열 |
| `KEYSTORE_PASSWORD` | 키스토어 비밀번호 |
| `KEY_ALIAS` | 키 별칭 (위 예시에서는 `commute-log`) |
| `KEY_PASSWORD` | 키 비밀번호 |

### 릴리스하기

```bash
git tag v0.1.0
```

```bash
git push origin v0.1.0
```

태그 이름에서 `v`를 뺀 값이 앱 버전 이름이 됩니다.

## 처음 사용하기

앱을 처음 실행하면 세 단계를 거칩니다.

1. **권한 허용**: 근처 기기(블루투스), 알림, 정확한 위치. "위치 항상 허용"은 권장 사항입니다.
2. **차량 선택**: 휴대폰과 페어링된 블루투스 기기 중 차량을 고릅니다. 차량과 먼저 페어링되어 있어야 합니다.
3. **집과 회사 등록**: 지도에서 핀을 움직여 위치를 지정합니다. 실제 주차하는 위치로 맞추면 가장 정확합니다.

차량과 위치는 설정 탭에서 언제든 바꿀 수 있습니다. 홈의 **지금 기록 시작**으로 차량 연결 없이 기록을 시작할 수도 있습니다.

## 권한

| 권한 | 용도 |
|---|---|
| 근처 기기 (`BLUETOOTH_CONNECT`) | 페어링된 기기 목록 조회, 차량 연결 감지 |
| 알림 (`POST_NOTIFICATIONS`) | 기록 여부 확인, 기록 중 표시, 결과 알림 |
| 위치 (`ACCESS_FINE_LOCATION`) | 경로 기록, 도착 판정 |
| 백그라운드 위치 (`ACCESS_BACKGROUND_LOCATION`) | 앱을 열지 않은 상태에서의 기록 보장 (권장) |
| 포그라운드 서비스 (`FOREGROUND_SERVICE_LOCATION`) | 기록 서비스 실행 |

## 프로젝트 구조

```
app/src/main/java/com/jshwangbo/commutelog/
├── bluetooth/    차량 연결 수신, 알림 조건, 페어링 기기 조회
├── recording/    기록 서비스, 도착 판정, 출퇴근 구분, 알림
├── location/     좌표와 거리 계산, 현재 위치 조회
├── stats/        소요 시간 통계 계산
├── data/         Room DB, 저장소, 설정(DataStore)
├── di/           Hilt 모듈
└── ui/           화면 (온보딩, 홈, 기록, 통계, 설정)
```

## 알려진 제한

- 일부 제조사의 배터리 최적화가 백그라운드 알림이나 기록을 막을 수 있습니다. 알림이 오지 않으면 앱의 배터리 사용을 "제한 없음"으로 설정해 보세요.
- 주차장 진입로가 길어 GPS가 일찍 끊기면 도착이 미완료로 남을 수 있습니다. 이 경우 집·회사 핀을 주차장 입구 쪽으로 옮기면 됩니다.
- 장소는 주소가 아니라 좌표로 저장되고 표시됩니다.

## 라이선스

[MIT](LICENSE)
