# 🔮 한국형 만세력 운세 시스템

전통 사주팔자와 토정비결을 AI와 함께 제공하는 한국형 운세 시스템입니다.

## 📖 문서

개발자·사용자 가이드는 [`docs/reference/`](docs/reference/README.md)에 정리되어 있습니다.

| 문서 | 내용 |
|------|------|
| [설치 가이드](docs/reference/08-installation-guide.md) | JDK 21 설치·빌드·실행·트러블슈팅 |
| [사용자 가이드](docs/reference/09-user-guide.md) | 웹 UI로 사주·운세·토정비결 사용법 |
| [알림 연동 가이드](docs/reference/13-notifications-guide.md) | 이메일(Gmail·AWS SES)·텔레그램·Discord 설정 |
| [아키텍처](docs/reference/02-architecture.md) | 레이어 구조·요청 흐름·컴포넌트 |
| [사주 계산 방법론](docs/reference/03-saju-calculation-methodology.md) | 4주·십신·대운 산출 알고리즘과 검증 |
| [API 레퍼런스](docs/reference/05-api-reference.md) | REST 엔드포인트 전수 |
| [전체 문서 인덱스](docs/reference/README.md) | 01~12 목록 |

## ✨ 주요 기능

- **🔮 사주팔자 계산**: 전통 사주팔자 계산 및 오행 분석 (십신·지장간·12운성·대운 포함)
- **📅 오늘의 운세**: 생년월일 기반 맞춤 일일 운세
- **📜 토정비결**: 144괘(상8×중6×하3) 기반 연간 토정비결 운세
- **⭐ 개인화 서양 점성술**: 열대황도 Sun·Moon·Rising, 대상일 주요 transit·orb와 공개된 점수 산식
- **📆 간지달력**: 간지 달력 및 길일 조회 (실제 달력 형태 뷰잉)
- **📧 이메일 발송**: 운세 결과를 이메일로 발송
- **📱 텔레그램 발송**: 운세 결과를 텔레그램 봇으로 발송
- **📢 Discord 발송**: 운세 결과를 Discord 웹후크로 채널에 발송
- **⏰ 매일 운세 예약**: 화면과 같은 상세 오늘의 운세를 IANA 시간대 기준으로 영속 예약·중지·재개
- **🤖 AI 운세**: DeepSeek V4 Flash 기본 서술, 버전 기반 fact packet 검증과 규칙 기반 안전 폴백
- **🔍 시스템 모니터링**: Spring Boot Actuator 기반 모니터링

## 🚀 빠른 시작

### 1. 로컬 실행 (가장 간단)

```bash
# JAR 파일 빌드
./gradlew bootJar

# 애플리케이션 실행 (개발 모드 - H2 인메모리 DB 사용)
java -jar build/libs/korean-fortune-app.jar --spring.profiles.active=dev
```

브라우저에서 `http://localhost:18080` 또는 `http://localhost:18080/fortune-app.html` 로 접속합니다.

### 2. Gradle로 직접 실행

```bash
# 개발 환경으로 실행
./gradlew runDev

# AI 기능 활성화하고 실행 (DEEPSEEK_API_KEY 기본)
./gradlew runWithAI
```

### 3. Docker 단독 실행 (가장 간편한 배포)

```bash
# 이미 빌드된 이미지로 바로 실행
docker compose -f docker/docker-compose.standalone.yml up -d

# 접속: http://localhost:18080
```

### 4. Docker Compose 전체 스택 (운영 환경)

OpenBao bootstrap credential과 KV 값을 준비한 뒤 실행합니다.

```bash
docker compose \
  -f docker/docker-compose.yaml \
  -f docker/docker-compose.prod.yaml \
  -f docker/docker-compose.openbao.override.yml \
  up -d
```

상세 절차는 `ops/openbao/README.md`를 참고합니다.

## 🌐 접속 정보

애플리케이션 실행 후 다음 URL로 접속할 수 있습니다:

| 서비스 | URL | 설명 |
|--------|-----|------|
| 🔮 **운세 앱 (메인)** | http://localhost:18080/fortune-app.html | **사주팔자, 운세, 토정비결 GUI** |
| 🏠 홈페이지 | http://localhost:18080 | 랜딩 페이지 |
| 📚 API 문서 | http://localhost:18080/api/docs | REST API 문서 |
| 🧪 API 테스트 | http://localhost:18080/api/docs/test | 개발자용 API 테스트 |
| 📅 간지달력 | http://localhost:18080/api/calendar/view/current | 이번 달 간지달력 |
| 🔍 헬스체크 | http://localhost:18080/actuator/health | 시스템 상태 |

## 📚 API 엔드포인트

| 기능 | 메서드 | URL | 설명 |
|------|--------|-----|------|
| 사주팔자 계산 | POST | `/api/fortune/saju/calculate` | 전통 사주팔자 계산 |
| 사주팔자 발송 | POST | `/api/fortune/saju/calculate-and-send` | 계산 후 이메일/텔레그램 발송 |
| 오늘의 운세 | POST | `/api/fortune/daily/today` | 오늘의 운세 |
| 오늘의 운세 발송 | POST | `/api/fortune/daily/today-and-send` | 계산 후 발송 |
| 토정비결 | POST | `/api/fortune/tojeong` | 토정비결 144괘 운세 |
| 토정비결 발송 | POST | `/api/fortune/tojeong/calculate-and-send` | 계산 후 발송 |
| 별자리 운세 | POST | `/api/fortune/zodiac` | Sun·Moon·Rising 및 주요 transit 기반 개인화 운세 |
| 별자리 운세 발송 | POST | `/api/fortune/zodiac/calculate-and-send` | 계산 후 발송 |
| 알림 예약 목록/생성 | GET·POST | `/api/fortune/notification-schedules` | 내 매일 운세 예약 조회·생성 |
| 알림 예약 상태 | PATCH | `/api/fortune/notification-schedules/{id}/enabled` | 예약 중지·재개 |
| 알림 예약 삭제 | DELETE | `/api/fortune/notification-schedules/{id}` | 예약 삭제 |
| 출생 위치 검색 | GET | `/api/location/search?q={도시·지역·우편번호}` | WGS84 좌표와 IANA 시간대 조회 |
| 간지달력 API | GET | `/api/fortune/calendar/ganji/{year}/{month}` | 간지 달력 JSON 조회 |
| 간지달력 뷰 | GET | `/api/calendar/view/{year}/{month}` | 간지달력 HTML 뷰 |
| AI 사주 해석 | POST | `/api/fortune/ai/interpret-saju` | AI 기반 사주 해석 |
| 시스템 상태 | GET | `/api/system/status` | 시스템 상태 확인 |

## 🔐 OpenBao secret 관리

운영 자격증명은 `.env`나 Compose environment 값으로 보관하지 않습니다. `secret/projects/korean-fortune-system/<environment>`의 KV 문자열을 시작 시점에 공유 `tmpfs`로 렌더링하며, MySQL·Spring Boot·Grafana는 secret file을 직접 읽습니다.

운영 AI 기본 제공자는 DeepSeek이며 모델은 `deepseek-v4-flash`입니다.
`DEEPSEEK_API_KEY`와 `APP_FORTUNE_AI_*` 설정은 OpenBao에 저장합니다.
브라우저의 AI 제공자 목록은 현재 상태 안내이며, 제공자 변경은 서버 설정과
재배포를 통해 적용됩니다.

필수 key와 bootstrap 파일, 회전 절차는 `ops/openbao/README.md`에 있습니다.

## 📋 주요 Gradle 태스크

```bash
# 실행
./gradlew bootJar              # JAR 파일 빌드
./gradlew runDev               # 개발 환경 실행
./gradlew runWithAI            # AI 기능 활성화 실행

# 테스트
./gradlew test                 # 단위 테스트
./gradlew integrationTest      # 통합 테스트

# Docker
./gradlew dockerBuildProd      # 운영용 Docker 이미지 빌드
./gradlew dockerComposeUpProd  # 운영 환경 Docker Compose 시작
./gradlew dockerComposeDown    # Docker Compose 중지

# 배포
./gradlew deployProd           # 운영 환경 배포
./gradlew fullDeploy           # 전체 배포 (빌드 + Docker)
```

## 🛠️ 기술 스택

| 분류 | 기술 |
|------|------|
| **Framework** | Spring Boot 4.0.6 |
| **Language** | Java 21 (Amazon Corretto) |
| **Build** | Gradle 9.4.1 |
| **Security** | Spring Security, JWT |
| **Database** | H2 (개발), MySQL 8.0 · PostgreSQL (운영) |
| **ORM** | Spring Data JPA |
| **Cache** | Caffeine (기본) · Redis/Valkey (`valkey` 프로파일) |
| **사주 엔진** | lunar-java (cn.6tail:lunar) |
| **음양력(한국)** | Time4J KoreanCalendar |
| **AI** | OpenAI 호환 provider (Ports & Adapters + 폴백) |
| **Monitoring** | Spring Boot Actuator, Prometheus, Grafana |
| **Container** | Docker, Docker Compose |
| **CI/CD** | GitHub Actions |

## 🏗️ 시스템 아키텍처

```mermaid
flowchart TB
    subgraph client["클라이언트"]
        UI["웹 SPA<br/>fortune-app.html · PWA"]
        REST["REST 클라이언트"]
    end

    subgraph ctrl["Controller · com.fortune.controller"]
        FC["FortuneController<br/>(파사드: 계산 · 계산+발송)"]
        ETC["CalendarView · System · ApiDocs"]
    end

    subgraph svc["도메인 서비스 · com.fortune.service"]
        GANJI["GanjiCalculatorService<br/>4주 · 십신 · 12운성 · 대운"]
        OTHER["DailyFortune · TojeongBigyeol(144괘)<br/>Zodiac · Sinsal · GanjiCalendar"]
    end

    subgraph eng["계산 엔진 (라이브러리)"]
        LJ["lunar-java<br/>사주 EightChar · 절기"]
        T4J["Time4J KoreanCalendar<br/>음양력(윤달)"]
    end

    subgraph ai["AI · Ports & Adapters · com.fortune.ai"]
        FACADE["AiFortuneFacade"]
        PROV["OpenAiCompatibleFortuneProvider"]
        FB["FallbackFortuneInterpreter<br/>(규칙 기반)"]
    end

    subgraph notify["알림 서비스"]
        NOTI["Email · Telegram · Discord"]
    end

    subgraph data["데이터 · 캐시"]
        JPA["Spring Data JPA"]
        DB[("H2 / MySQL / PostgreSQL")]
        CACHE["CacheManager<br/>Caffeine(기본) / Redis·Valkey"]
    end

    subgraph ext["외부 서비스"]
        OPENAI(["OpenAI 호환 API"])
        SMTP(["SMTP · Gmail / AWS SES"])
        TG(["Telegram Bot"])
        DC(["Discord Webhook"])
    end

    UI --> FC
    REST --> FC
    REST --> ETC
    FC --> GANJI
    FC --> OTHER
    FC --> FACADE
    FC --> NOTI
    OTHER --> GANJI
    GANJI --> LJ
    GANJI --> T4J
    FACADE --> PROV
    FACADE -.->|비활성·실패 시| FB
    PROV --> OPENAI
    NOTI --> SMTP
    NOTI --> TG
    NOTI --> DC
    GANJI -.->|캐시| CACHE
    FACADE -.->|캐시| CACHE
    ETC --> JPA
    JPA --> DB
```

**횡단 관심사(cross-cutting)**

- **보안**: JWT (Spring Security), `app.fortune.security.enabled` 토글
- **관측성**: Micrometer + OpenTelemetry, Prometheus(`/actuator/prometheus`), 로그에 `traceId`/`spanId`
- **배포**: GitHub Actions 단일 파이프라인(`build-and-test → docker → deploy`) → GHCR 이미지 → Lenovo에서 digest 검증 후 앱 교체
- 상세: [docs/reference/02-architecture](docs/reference/02-architecture.md) · [03-계산 방법론](docs/reference/03-saju-calculation-methodology.md)

## 📁 프로젝트 구조

```
korean-fortune-system/
├── src/main/
│   ├── java/com/fortune/
│   │   ├── controller/      # REST API + HTML 뷰 컨트롤러
│   │   ├── service/         # 비즈니스 로직
│   │   ├── dto/             # 데이터 전송 객체
│   │   ├── entity/          # JPA 엔티티
│   │   └── config/          # 설정 (Security, Cache 등)
│   └── resources/
│       ├── static/          # 정적 파일 (fortune-app.html, sw.js 등)
│       ├── application.yml  # 기본 설정
│       ├── application-dev.yml
│       ├── application-prod.yml
│       └── application-docker.yml
├── docker/                  # Docker 관련 파일
│   ├── docker-compose.yaml         # 기본 컴포즈
│   ├── docker-compose.prod.yaml    # 운영 오버라이드
│   ├── docker-compose.openbao.override.yml # OpenBao secret 주입
│   ├── docker-compose.standalone.yml # 단독 실행
│   ├── nginx/               # Nginx 설정
│   ├── mysql/               # MySQL 초기화 스크립트
│   └── prometheus/          # Prometheus 설정
├── .github/workflows/       # GitHub Actions CI/CD
├── ops/openbao/             # OpenBao tmpfs renderer·운영 절차
├── .env.example             # 비밀이 아닌 OpenBao 선택자 안내
├── Dockerfile               # 멀티 스테이지 빌드
└── build.gradle             # Gradle 빌드 설정
```

## 🔄 최근 변경사항

### v3.1.4 (2026-07-28)
- ✅ **서양 점성술 출생 차트** — 출생일·시각·위치·IANA 시간대로 열대황도 Sun·Moon·Rising, 원소·양상·데칸·출생 달 위상 계산
- ✅ **대상일 transit와 점수 영수증** — 이동 태양·달과 출생 태양·달·상승궁의 합·육합·사각·삼합·충, orb 및 실제 분야별 가감값 표시
- ✅ **Swiss Ephemeris golden fixture** — 공식 v2.10.3final 기준 6건으로 Sun 0.02°·Moon 0.15°·Rising 0.05° 허용 오차 회귀 검증
- ✅ **AI fact packet v5** — 계산된 점성술 사실만 전달하고 출생시각·위치·시간대는 외부 AI payload에서 제외
- ✅ **PWA 캐시 v29** — 출생 위치 검색 UI가 배포 직후 반영되도록 정적 캐시 namespace 갱신

### v3.1.3 (2026-07-28)
- ✅ **한국 출생시각 정밀 보정** — `Asia/Seoul` tzdb로 역사적 서머타임과 표준 자오선을 반영하고, 출생지 경도·선택형 균시차·출생초 입력 지원
- ✅ **Golden fixture v2** — 서울·부산 경도/균시차, 1948·1960·1988 서머타임, 입춘 직전/경계 1초, 2023 윤2월을 포함한 12건으로 확대
- ✅ **AI 영수증 운영 정책** — 승인된 운영 90일 retention과 보호된 Actuator 기간·도메인 집계 추가(개발 기본 비활성)
- ✅ **Synthetic AI canary gate** — 개인정보 없는 고정 fixture, `fixture+engine` 성공 영수증 기반 운영 startup 1회 실행, 동시 실행 차단, 모델 원문 비노출
- ✅ **AI 엔진 캐시 v4** — 출생시각 정규화 계약 변경에 맞춰 engine/AI cache namespace 승격

### v3.1.2 (2026-07-28)
- ✅ **결정론 엔진 우선 계약** — 사주·일일·별자리·토정비결 엔진 결과를 버전이 있는 `fortune-fact-packet/v1`으로 AI 서술 계층에 전달
- ✅ **AI no-override 검증** — 일간·일주·종합 점수·괘 번호가 엔진 결과와 충돌하면 외부 응답을 폐기하고 로컬 규칙 기반 해석으로 전환
- ✅ **개인정보 최소 전송** — 이름·생년월일·보정 일시·역법·성별·알림 대상을 AI provider payload에서 제외
- ✅ **프롬프트·출력 경계 강화** — fact packet과 사용자 질문 구분자 이스케이프, 위험 HTML·빈 응답·과도한 길이 차단
- ✅ **AI 캐시 버전 분리** — fact packet 또는 엔진 계약 변경 시 이전 AI 서술 캐시를 재사용하지 않도록 namespace 적용
- ✅ **도메인 golden fixture** — 외부 교차 확인값, 진태양시 시각 경계, 한국 음력 설날 변환을 `saju-golden/v1`로 고정
- ✅ **개인정보 비포함 실행 영수증** — fact 원문·질문·응답을 저장하지 않고 SHA-256 fact hash와 버전·검증·fallback 상태만 감사 로그에 기록

### v3.1.1 (2026-07-27)
- ✅ **AI 운세 Markdown 표시 개선** — 제목, 굵은 강조, 번호·글머리표, 인라인 코드를 안전한 HTML로 렌더링
- ✅ **AI 출력 보안 강화** — 원문 HTML을 먼저 escape하고 허용된 Markdown 표현만 변환하여 XSS 방지
- ✅ **AI 응답 구조 개선** — `상세 N` 임의 제목을 제거하고 질문 요약·사주 해석·행동 제안·주의사항 구조를 그대로 표시
- ✅ **PWA 캐시 갱신** — Service Worker 캐시를 `korean-fortune-v27`로 올려 변경된 UI를 오프라인 캐시에도 반영

### v3.1.0 (2026-07-26)
- ✅ **Discord 알림 연동** — 채널 웹후크 발송(SSRF 방지 allowlist), `notificationType` `discord`·`all`, `POST /api/fortune/discord/test`
- ✅ **PostgreSQL 지원** — `postgres` 프로파일(비밀번호 env 필수, `ddl-auto`/`show-sql` override)
- ✅ **Redis/Valkey 캐시** — `spring.cache.type` 으로 Caffeine(기본)↔Redis/Valkey 선택(`valkey` 프로파일)
- ✅ **이메일 가이드** — Gmail 앱 비밀번호·AWS SES SMTP (`docs/reference/13-notifications-guide`)
- ✅ **CI/CD 통합** — `ci.yml`·`cd.yml` 중복 Docker 빌드를 단일 파이프라인(`build-and-test → docker → deploy`)으로 통합, `concurrency`, prod compose GHCR `image:`
- ✅ 코드리뷰(Copilot) 반영 — NPE 가드·HTTP 타임아웃·입력검증·자격증명 하드닝
- ⏸️ Spring AI 는 Spring Boot 4.0 호환 GA 부재로 보류(기존 OpenAI-compatible provider 유지)

### v3.0.0 (2026-07-12)
- ✅ 사주 계산 엔진을 `lunar-java`(cn.6tail:lunar) 위임으로 재작성 — 기존 4주(년·월·일·시) 오답을 정통 기준으로 정정 (검증: 1981-03-20 → 신유/신묘/정유/신축)
- ✅ 십신·지장간·12운성·대운 산출 추가, `Time4J KoreanCalendar` 음양력 변환(윤달 지원) 도입
- ✅ 토정비결 144괘(상8×중6×하3) 결정론 산식으로 교체, 일일운세·신살·간지달력 난수 제거
- ✅ JDK 17/25 혼재 → **21로 통일** (build.gradle·Dockerfile·CI/CD)
- ✅ `docs/reference/` 01~12 개발·사용자·아키텍처 가이드 신규
- ✅ 코드리뷰(Copilot·ultrareview) 지적 반영, 전체 33 테스트 통과

### v2.6.0 (2026-03-08)
- ✅ 웹 GUI 앱 추가 (`/fortune-app.html`) — 사주팔자, 오늘운세, 토정비결, 별자리, 간지달력, AI운세를 탭 인터페이스로 제공
- ✅ PWA(Progressive Web App) 지원 — 모바일 홈 화면에 앱처럼 설치 가능
- ✅ 서비스 워커 추가 — 정적 자산 오프라인 캐시
- ✅ GitHub Actions CI/CD 파이프라인 추가
- ✅ Dockerfile Java 버전 수정 (Amazon Corretto 17)
- ✅ Nginx 루트 경로 → `/fortune-app.html` 로 변경
- ✅ `CalendarViewController` String.format % 이스케이프 버그 수정
- ✅ OTLP 익스포터 시작 오류 수정

## 📄 라이선스

Apache License 2.0

## 🤝 기여하기

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📞 문의

- **이메일**: admin@jyha.net
- **GitHub**: https://github.com/nanamix/korean-fortune-system

---

**🔮 한국형 만세력 운세 시스템** - 전통과 현대가 만나는 운세 서비스


## 현재 기준

- **JDK**: Java 21 (Amazon Corretto 기준)
- **Spring**: Spring Boot 4.0.6
- **Build**: Gradle 9.4.1 Wrapper
- **AI**: DeepSeek V4 Flash 기본 OpenAI-compatible 포트 + 로컬 fallback 구조
- **기본 정책**: AI는 기본 비활성화, `ai` 프로파일과 `DEEPSEEK_API_KEY`가 있을 때 외부 모델 호출

## ✨ 주요 기능

- **📊 사주팔자 계산**: 전통 사주팔자 계산 및 분석
- **📅 일일/월별 운세**: 개인별 맞춤 운세 제공
- **📜 토정비결**: 144괘(상8×중6×하3) 기반 토정비결 운세
- **⭐ 개인화 서양 점성술**: 열대황도 Sun·Moon·Rising, 대상일 주요 transit·orb와 공개된 점수 산식
- **📆 간지달력**: 간지 달력 및 길일 조회 (실제 달력 형태 뷰잉)
- **📧 이메일 발송**: 운세 결과를 이메일로 발송
- **📱 텔레그램 발송**: 운세 결과를 텔레그램 봇으로 발송
- **🤖 AI 운세**: OpenAI-compatible API 기반 AI 운세 해석 및 로컬 fallback
- **🔍 시스템 모니터링**: Spring Boot Actuator 기반 모니터링

## 🚀 빠른 시작

### 1. 로컬 실행 (Docker 없이)

```bash
# JAR 파일 빌드
./gradlew bootJar

# 애플리케이션 실행
java -jar build/libs/korean-fortune-app.jar --spring.profiles.active=dev
```

### 2. Gradle로 직접 실행

```bash
# 개발 환경으로 실행 (AI 비활성화)
./gradlew runDev

# AI 기능 활성화하고 실행 (DEEPSEEK_API_KEY 기본)
./gradlew runWithAI

# JAR 파일 직접 실행
./gradlew startLocal
```

### 3. Docker 실행

```bash
# 개발용 Docker 이미지 빌드
./gradlew dockerBuildDev

# 운영용 Docker 이미지 빌드
./gradlew dockerBuildProd

# Docker Compose로 전체 서비스 시작 (개발 환경)
./gradlew dockerComposeUp

# Docker Compose로 전체 서비스 시작 (운영 환경)
./gradlew dockerComposeUpProd
```

## 🌐 접속 정보

애플리케이션 실행 후 다음 URL로 접속할 수 있습니다:

- **🏠 메인 홈페이지**: http://localhost:18080
- **📚 API 문서**: http://localhost:18080/api/docs
- **🧪 API 테스트**: http://localhost:18080/api/docs/test
- **📅 간지달력 보기**: http://localhost:18080/api/calendar/view/current
- **📊 Actuator**: http://localhost:18080/actuator
- **🔍 헬스체크**: http://localhost:18080/actuator/health

## 📚 API 문서화

SpringDoc/Swagger 대신 자체 API 문서화 시스템을 사용합니다:

### API 문서 확인
```bash
# JSON 형태의 API 문서
curl http://localhost:18080/api/docs

# 브라우저에서 확인
open http://localhost:18080/api/docs
```

### API 테스트
```bash
# 인터랙티브 테스트 페이지
open http://localhost:18080/api/docs/test
```

### 주요 API 엔드포인트

| 기능 | 메서드 | URL | 설명 |
|------|--------|-----|------|
| 사주팔자 계산 | POST | `/api/fortune/saju/calculate` | 전통 사주팔자 계산 |
| 사주팔자 발송 | POST | `/api/fortune/saju/calculate-and-send` | 사주팔자 계산 후 이메일/텔레그램 발송 |
| 오늘의 운세 | POST | `/api/fortune/daily/today` | 오늘의 운세 |
| 오늘의 운세 발송 | POST | `/api/fortune/daily/today-and-send` | 오늘의 운세 계산 후 이메일/텔레그램 발송 |
| 토정비결 | POST | `/api/fortune/tojeong` | 토정비결 144괘 운세 |
| 토정비결 발송 | POST | `/api/fortune/tojeong/calculate-and-send` | 토정비결 계산 후 이메일/텔레그램 발송 |
| 별자리 운세 | POST | `/api/fortune/zodiac` | Sun·Moon·Rising 및 주요 transit 기반 개인화 운세 |
| 별자리 운세 발송 | POST | `/api/fortune/zodiac/calculate-and-send` | 별자리 운세 계산 후 이메일/텔레그램 발송 |
| 간지달력 API | GET | `/api/fortune/calendar/ganji/{year}/{month}` | 간지 달력 JSON 조회 |
| 간지달력 뷰 | GET | `/api/calendar/view/{year}/{month}` | 간지달력 HTML 뷰 |
| AI 사주 해석 | POST | `/api/fortune/ai/interpret-saju` | AI 기반 사주 해석 |
| 시스템 상태 | GET | `/api/system/status` | 시스템 상태 확인 |

## 🔐 OpenBao secret 관리

개발·운영 자격증명은 `.env`, shell export, application secret 파일에 저장하지 않습니다. Compose에서는 `docker-compose.openbao.override.yml`을 포함하고, 로컬 JAR 실행에서는 승인된 secret source에서 프로세스 수명 동안만 주입합니다.

KV key 목록과 실행 절차는 `ops/openbao/README.md`를 참고합니다.

## 📋 주요 Gradle 태스크

```bash
# 애플리케이션 실행
./gradlew bootRun              # 기본 실행 (AI 비활성화)
./gradlew runDev               # 개발 환경으로 실행 (AI 비활성화)
./gradlew runWithAI            # AI 기능 활성화하고 실행 (DEEPSEEK_API_KEY 기본)
./gradlew runWithoutAI         # AI 없이 실행
./gradlew startLocal           # JAR 파일 직접 실행

# 빌드
./gradlew bootJar              # 실행 가능한 JAR 생성
./gradlew runLocalJar          # JAR 파일 실행 정보 출력

# 테스트
./gradlew test                 # 단위 테스트 실행
./gradlew integrationTest      # 통합 테스트 실행

# Docker
./gradlew dockerBuildDev       # 개발용 Docker 이미지 빌드
./gradlew dockerBuildProd      # 운영용 Docker 이미지 빌드
./gradlew dockerComposeUp      # Docker Compose 시작 (개발 환경)
./gradlew dockerComposeUpProd  # Docker Compose 시작 (운영 환경)
./gradlew dockerComposeDown    # Docker Compose 중지
./gradlew dockerComposeRestart # Docker Compose 재시작

# 배포
./gradlew deployDev            # 개발 환경 배포 (빌드 + Docker Compose)
./gradlew deployProd           # 운영 환경 배포 (빌드 + Docker Compose)
./gradlew fullDeploy           # 전체 배포 (빌드 + Docker 이미지 + Docker Compose)
./gradlew ciBuild              # CI 전체 빌드

# 문제 해결
./gradlew verifySpringDocRemoval    # SpringDoc 완전 제거 확인
./gradlew setupApiDocumentation     # API 문서화 대안 설정
./gradlew cleanDependencies         # Gradle 의존성 캐시 정리
```

## 🔧 문제 해결

### Docker 빌드 문제

만약 Docker 빌드에서 `./gradlew: not found` 오류가 발생한다면:

1. **Gradle Wrapper 실행 권한 확인**:
   ```bash
   chmod +x gradlew
   ```

2. **로컬 빌드 사용**:
   ```bash
   ./gradlew bootJar
   java -jar build/libs/korean-fortune-app.jar --spring.profiles.active=dev
   ```

3. **Docker 설치 확인**:
   ```bash
   docker --version
   ```

### Gradle 태스크 오류

만약 Gradle 태스크에서 오류가 발생한다면:

1. **Gradle 캐시 정리**:
   ```bash
   ./gradlew clean
   ```

2. **의존성 새로고침**:
   ```bash
   ./gradlew --refresh-dependencies
   ```

3. **Gradle Wrapper 업데이트**:
   ```bash
   ./gradlew wrapper --gradle-version 9.4.1 --distribution-type all
   ```

### SpringDoc 관련 문제

SpringDoc/Swagger 호환성 문제로 인해 자체 API 문서화 시스템을 사용합니다:

1. **API 문서 확인**:
   ```bash
   curl http://localhost:18080/api/docs
   ```

2. **API 테스트**:
   ```bash
   open http://localhost:18080/api/docs/test
   ```

## 📁 프로젝트 구조

```
korean-fortune-system/
├── src/                    # 소스 코드
│   ├── main/java/         # Java 소스
│   │   ├── com/fortune/
│   │   │   ├── controller/    # REST API 컨트롤러
│   │   │   ├── service/       # 비즈니스 로직
│   │   │   ├── dto/           # 데이터 전송 객체
│   │   │   ├── entity/        # JPA 엔티티
│   │   │   ├── repository/    # 데이터 접근 계층
│   │   │   ├── config/        # 설정 클래스
│   │   │   └── security/      # 보안 설정
│   │   └── resources/     # 설정 파일 및 정적 리소스
│   └── test/java/         # 테스트 코드
├── docker/                # Docker 관련 파일
├── database/              # 데이터베이스 스크립트
├── docs/                  # 문서
├── build.gradle           # Gradle 빌드 스크립트
├── Dockerfile             # Docker 이미지 빌드 파일
└── README.md              # 프로젝트 문서
```

## 🛠️ 기술 스택

### Backend
- **Framework**: Spring Boot 4.0.6
- **Language**: Java 21 (Amazon Corretto)
- **Build Tool**: Gradle 9.4.1
- **Security**: Spring Security, JWT
- **Database**: H2 (개발/테스트), MySQL (Docker/운영), PostgreSQL 드라이버 포함
- **ORM**: Spring Data JPA
- **Cache**: Caffeine
- **AI**: OpenAI-compatible API 포트, deterministic fallback

### Documentation & Testing
- **API Documentation**: Spring REST Docs, 자체 API 문서화
- **Testing**: JUnit 5, Spring Boot Test, TestContainers
- **Monitoring**: Spring Boot Actuator

### DevOps
- **Container**: Docker, Docker Compose
- **CI/CD**: Gradle 태스크 기반 자동화

## 🔄 최근 변경사항

### v3.0.0-modernization (2026-05-07)
- ✅ Java 21 환경에서 Gradle 9.4.1 Wrapper로 빌드 체계 전환
- ✅ Spring Boot 4.0.6 업그레이드 및 Boot 4 패키지 변경 대응
- ✅ Spring AI 의존성 제거, OpenAI-compatible AI 포트/Facade/fallback 구조 도입
- ✅ AI 기능을 기본 비활성화하고 `ai` 프로파일에서만 외부 모델 호출
- ✅ 컨트롤러 입력 검증과 전역 오류 응답 보강
- ✅ 테스트 스위트와 실행 가능한 JAR 빌드 검증

### v2.6.0~1 (2025-07-06)
- ✅ 개발 환경에서 이메일 발송 기능 활성화
- ✅ 개발 환경에서 텔레그램 발송 기능 활성화
- ✅ 환경변수 기반 설정으로 보안 강화
- ✅ 이메일 SMTP 설정 최적화 (타임아웃 추가)
- ✅ 텔레그램 봇 토큰 환경변수 지원
- ✅ README.md 환경변수 설정 가이드 추가

### v2.5.0 (2025-07-05)
- ✅ SpringDoc/Swagger 제거 및 자체 API 문서화 시스템 구현
- ✅ Spring Boot 3.5.3 호환성 문제 해결
- ✅ API 테스트 페이지 추가
- ✅ 홈페이지 개선 및 API 문서 링크 추가
- ✅ Gradle 태스크 자동화 개선
- ✅ Docker Compose 자동화 태스크 추가

### v2.4.0 (2025-06-24)
- ✅ AI 기반 운세 해석 기능 추가
- ✅ 토정비결 144괘(상8×중6×하3) 운세 구현
- ✅ 별자리 운세 기능 추가
- ✅ 간지달력 조회 기능 구현

## 📄 라이선스

Apache License 2.0

## 🤝 기여하기

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📞 문의

- **이메일**: admin@jyha.net
- **GitHub**: https://github.com/nanamix/korean-fortune-system

---

**🔮 한국형 만세력 운세 시스템** - 전통과 현대가 만나는 운세 서비스
