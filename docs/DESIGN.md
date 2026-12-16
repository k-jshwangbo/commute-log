# Commute Log 설계 문서

차량 블루투스 연결을 계기로 출퇴근 경로와 소요 시간을 기록하고 조회하는 Android 앱.

## 1. 기술 스택

| 영역 | 선택 | 이유 |
|---|---|---|
| 언어 / UI | Kotlin + Jetpack Compose (네이티브) | 블루투스 브로드캐스트, 포그라운드 서비스, 백그라운드 위치가 핵심이라 크로스플랫폼(Flutter/RN)을 써도 결국 네이티브 코드를 작성해야 함 |
| 지도 | Naver Map Android SDK + `naver-map-compose` | Compose에서 지도/경로(PathOverlay) 표시 |
| 위치 | Google Play Services `FusedLocationProviderClient` | 배터리/정확도 균형, 네이버 지도 `FusedLocationSource`와 호환 |
| 로컬 DB | Room | 주행(Trip)과 경로 좌표 저장 |
| 설정 저장 | DataStore (Preferences) | 등록 차량, 온보딩 상태 등 |
| DI | Hilt | Service / Receiver / ViewModel 주입 |
| 비동기 | Coroutines + Flow | |
| 화면 이동 | Navigation Compose | |
| 아키텍처 | 단일 모듈 MVVM (UI → ViewModel → Repository → Room/DataStore) | 앱 규모에 맞는 최소 구조 |

- `minSdk 26` (Android 8.0), `targetSdk` 최신.
- 서버 없음. 모든 데이터는 기기 내부에만 저장.
- 네이버 지도 키(NCP Key ID)는 `local.properties`에 두고 저장소에 커밋하지 않음.

## 2. 핵심 흐름

```
[차량 BT 연결]
   │  BluetoothDevice.ACTION_ACL_CONNECTED (Manifest 등록 Receiver)
   ▼
CarBluetoothReceiver ── 등록된 차량인가? / 이미 기록 중인가? / 중복 알림인가?
   │  통과 시 연결 시각(connectedAt) 저장
   ▼
알림: "출/퇴근을 기록하시겠습니까?"  [예] [아니오]
   │  [예] → PendingIntent.getForegroundService
   ▼
TripRecordingService (foreground, type=location)
   │  Trip 생성(startedAt = connectedAt), GPS 수집 시작
   │  위치 수신마다: 좌표 저장 + 집/회사까지 거리 계산
   ▼
등록 장소 50m 이내 진입 → 도착 처리
   │  arrivedAt 기록, 출근/퇴근 확정, 서비스 종료
   ▼
완료 알림: "출근 기록 완료 · 42분 · 18.3km"
```

### 2.1 블루투스 연결 감지

- `ACTION_ACL_CONNECTED`는 암시적 브로드캐스트 제한의 예외라서 **Manifest 등록 Receiver**로 앱이 꺼져 있어도 수신된다.
- 온보딩에서 페어링된 기기 목록(`BluetoothAdapter.bondedDevices`)을 보여주고 사용자가 차량을 선택 → MAC 주소 저장. Receiver는 이 주소와 일치할 때만 반응.
- Android 12+ 에서는 `BLUETOOTH_CONNECT` 런타임 권한 필요.
- 알림을 띄우지 않는 조건
  - 이미 기록 중인 Trip이 있음
  - 직전 알림 후 5분 이내 재연결 (시동 껐다 켜기, 연결 불안정)
- 알림은 10분 뒤 자동으로 사라짐(`setTimeoutAfter`). "아니오"는 알림만 닫음.

### 2.2 기록 (TripRecordingService)

- "예" 액션은 `PendingIntent.getForegroundService`로 서비스를 직접 시작한다. 알림 액션을 통한 시작은 Android 12+의 백그라운드 FGS 시작 제한 예외에 해당한다.
- 서비스는 `foregroundServiceType="location"`, 기록 중 상시 알림(경과 시간 + **[기록 종료]** 버튼) 표시.
- 위치 요청: `PRIORITY_HIGH_ACCURACY`, 간격 3초, 최소 이동 거리 10m.
- 저장 필터: 정확도(accuracy) 30m 초과 좌표는 버림. 1시간 주행 기준 대략 1,000개 내외의 좌표.
- **출발 시간 = 블루투스 연결 시각**, 경로는 "예"를 누른 시점부터 시작된다. 두 시각의 차이만큼 경로 앞부분이 비는 것은 의도된 동작.

### 2.3 도착 판정

- 서비스가 이미 고정밀 위치를 받고 있으므로 Geofencing API 대신 **수신 좌표마다 등록 장소(집/회사)와의 거리를 직접 계산**한다. (Geofencing API는 반경 100m 미만에서 정확도/지연이 좋지 않음)
- 조건: 등록 좌표 50m 이내 **그리고** 해당 좌표의 accuracy ≤ 30m.
- 출발지에서 곧바로 도착 처리되는 것을 막기 위해, 각 장소는 **한 번이라도 200m 밖으로 벗어난 뒤에만** 도착 후보가 된다. (집 주차장에서 시작 → 집은 200m 벗어나기 전까지 도착 대상 아님)

- **지하 주차장 보완**: 50m 안에 닿기 전에 GPS가 끊기는 경우를 위해, 차량 블루투스가 끊긴 시점에 마지막으로 얻은 좌표가 도착 후보 장소의 **150m 이내**면 도착으로 처리한다. 이때 도착 시각은 블루투스가 끊긴 시각이다.

### 2.4 출근 / 퇴근 구분

| 도착 장소 | 판정 |
|---|---|
| 회사 | 출근 |
| 집 | 퇴근 |

- 최종 판정은 **도착 장소** 기준. 출발 위치가 집/회사가 아닌 경우(예: 외근 후 귀가)에도 일관되게 동작한다.
- 기록 중에는 첫 GPS 좌표가 집 300m 이내면 "출근(추정)", 회사 300m 이내면 "퇴근(추정)"으로 표시하고 도착 시 확정.
- 집에서 출발해 집으로 돌아온 경우 등은 `UNKNOWN`으로 저장하고 목록에서 사용자가 수정/삭제 가능.

### 2.5 도착하지 못한 경우의 종료 처리

| 상황 | 처리 |
|---|---|
| 사용자가 [기록 종료] 누름 | `CANCELLED`로 저장 (목록에서 삭제 가능) |
| 차량 BT 연결 해제, 마지막 좌표가 등록 장소 150m 이내 | `COMPLETED` (2.3의 지하 주차장 보완) |
| 차량 BT 연결 해제 후 5분간 재연결 없음, 도착 전 | `INCOMPLETE`로 종료 (다른 곳에 주차한 경우) |
| 기록 3시간 초과 | `INCOMPLETE`로 자동 종료 |
| 프로세스 강제 종료/재부팅 | 앱 실행 시 `RECORDING` 상태로 남은 Trip을 `INCOMPLETE`로 정리 |

통계에는 `COMPLETED`만 포함한다.

## 3. 데이터 모델 (Room)

```kotlin
@Entity(tableName = "place")
data class PlaceEntity(
    @PrimaryKey val type: PlaceType,      // HOME, WORK
    val latitude: Double,
    val longitude: Double,
    val address: String?,                 // 표시용
)

@Entity(tableName = "trip")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TripType,                   // TO_WORK, TO_HOME, UNKNOWN
    val status: TripStatus,               // RECORDING, COMPLETED, INCOMPLETE, CANCELLED
    val startedAt: Long,                  // 차량 BT 연결 시각 (epoch ms)
    val recordingStartedAt: Long,         // "예" 누른 시각
    val arrivedAt: Long?,
    val distanceMeters: Double,           // 좌표 간 거리 누적
)

@Entity(
    tableName = "track_point",
    foreignKeys = [ForeignKey(TripEntity::class, ["id"], ["tripId"], onDelete = CASCADE)],
    indices = [Index("tripId")],
)
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val speed: Float?,
    val recordedAt: Long,
)
```

등록 차량(MAC, 이름), 마지막 알림 시각, 온보딩 완료 여부는 DataStore에 저장.

## 4. 화면

| 화면 | 내용 |
|---|---|
| 온보딩 | 권한 요청 → 차량 선택 → 집/회사 등록 |
| 홈 | 기록 중이면 진행 상태(지도 + 경과 시간), 아니면 최근 기록과 이번 주 평균 소요 시간 |
| 기록 목록 | 날짜별 Trip 리스트, 출근/퇴근 필터 |
| 기록 상세 | 네이버 지도에 경로(PathOverlay), 출발/도착 시각, 소요 시간, 거리. 유형 수정, 삭제 |
| 통계 | 출근/퇴근별 평균·최단·최장 소요 시간, 요일별 평균, 출발 시각대별 소요 시간 |
| 설정 | 차량 변경, 집/회사 위치 변경, 수동 기록 시작 |

### 장소 등록 방식

Naver Map SDK에는 주소 검색(지오코딩) 기능이 없다. 주소 검색은 NCP Geocoding API가 별도로 필요하고 Client Secret을 앱에 넣어야 하는 문제가 있다. 따라서 1차 버전은 **지도에서 핀을 움직여 위치를 지정**하는 방식(+ "현재 위치로 설정" 버튼)으로 한다. 50m 판정에는 주소 문자열보다 정확한 좌표(주차 위치)가 중요하므로 이 방식이 판정 정확도에도 유리하다.

## 5. 권한

| 권한 | 용도 | 비고 |
|---|---|---|
| `BLUETOOTH_CONNECT` | 페어링 기기 목록, 연결 이벤트의 기기 식별 | Android 12+ 런타임 |
| `POST_NOTIFICATIONS` | 기록 여부 알림 | Android 13+ 런타임 |
| `ACCESS_FINE_LOCATION` | 경로 기록 | 런타임 |
| `ACCESS_BACKGROUND_LOCATION` | 앱이 백그라운드인 상태에서 시작된 서비스의 위치 접근 보장 | "항상 허용", FINE 허용 후 별도 요청 |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION` | 기록 서비스 | |

알림 액션으로 시작한 서비스는 "사용 중에만 허용"으로도 위치 접근이 되는 예외에 해당하지만, 제조사별 동작 차이를 고려해 "항상 허용"을 권장 권한으로 요청한다. 실제 기기에서 "사용 중에만 허용" 상태 동작을 구현 단계에서 검증한다.

## 6. 패키지 구조

```
app/src/main/java/<package>/
├── CommuteLogApp.kt            // @HiltAndroidApp, 알림 채널 생성
├── MainActivity.kt
├── bluetooth/
│   └── CarBluetoothReceiver.kt
├── recording/
│   ├── TripRecordingService.kt
│   ├── ArrivalDetector.kt      // 50m/200m 판정 (순수 Kotlin, 단위 테스트 대상)
│   ├── TripClassifier.kt       // 출근/퇴근 판정 (순수 Kotlin, 단위 테스트 대상)
│   └── RecordingNotifier.kt
├── data/
│   ├── db/                     // Room entity, dao, database
│   ├── TripRepository.kt
│   ├── PlaceRepository.kt
│   └── SettingsStore.kt        // DataStore
├── ui/
│   ├── onboarding/
│   ├── home/
│   ├── trips/                  // 목록, 상세
│   ├── stats/
│   ├── settings/
│   └── theme/
└── di/
```

## 7. 구현 순서

1. 프로젝트 골격: Gradle, Hilt, Room 스키마, 네비게이션, 테마
2. 온보딩: 권한, 차량 선택, 집/회사 등록(네이버 지도 핀)
3. 블루투스 Receiver + 기록 여부 알림
4. 기록 서비스: 위치 수집, 도착 판정, 출퇴근 판정, 종료 처리
5. 기록 목록 / 상세(경로 표시)
6. 통계
7. 실기기 검증: 제조사별 백그라운드 제한, 권한 조합, 배터리 소모

## 8. 사전 준비 (사용자)

- NAVER Cloud Platform에서 Maps 애플리케이션 등록 후 **Key ID** 발급, Android 패키지명 등록
- 앱 패키지명 결정 (예: `com.<이름>.commutelog`)
