# 🚀 배포/운영/테스트 가이드

## 0. 사전 준비

OpenBao의 `korean-fortune-system` project policy/AppRole, KV 값, owner-only bootstrap directory를 준비합니다. 값은 `.env`나 명령행에 기록하지 않습니다. 상세 절차는 `ops/openbao/README.md`를 참고합니다.

## 1. 빠른 단독 실행 (가장 간단)

로컬에서 즉시 실행 — 외부 DB/Redis 없이 H2 인메모리로 동작합니다.

```bash
# 옵션 A: 로컬 JAR 실행
./gradlew bootJar
java -jar build/libs/korean-fortune-app.jar --spring.profiles.active=dev
# → http://localhost:18080/fortune-app.html

# 옵션 B: Docker 단독 실행
docker compose -f docker/docker-compose.standalone.yml up -d
# → http://localhost:18080/fortune-app.html
```

## 2. 환경별 도커 자동화

### 개발 환경
```bash
./gradlew dockerBuildDev
./gradlew dockerComposeUp   # docker-compose.yaml + docker-compose.dev.yaml
./gradlew dockerComposeDown
```

### 운영 환경
```bash
./gradlew dockerBuildProd
./gradlew dockerComposeUpProd   # base + prod + OpenBao override
./gradlew dockerComposeDown
```

## 3. 직접 Docker Compose 명령어

```bash
# 개발 환경 (MySQL + Redis + 앱)
docker compose -f docker/docker-compose.yaml -f docker/docker-compose.dev.yaml up -d

# 운영 환경 (MySQL + Redis + Nginx + 앱 × 2 replica)
docker compose -f docker/docker-compose.yaml -f docker/docker-compose.prod.yaml -f docker/docker-compose.openbao.override.yml up -d

# 단독 실행 (H2 인메모리)
docker compose -f docker/docker-compose.standalone.yml up -d

# 전체 중지
docker compose -f docker/docker-compose.yaml down
```

## 4. GitHub Actions CI/CD

`main` 대상 PR과 `develop` 푸시는 빌드와 테스트만 수행한다. `main` 푸시 또는 해당 브랜치 수동 실행은 성공한 빌드의 이미지를 GHCR에 게시하고 Lenovo의 배포 확인을 기다린다.
운영 호스트에서는 기존 Compose 프로젝트의 앱만 교체한다. [설치, 확인 및 복구](reference/12-cicd-and-operations.md)를 참고한다.

## 5. OpenBao 및 오버라이드

- 운영 Compose에는 `docker-compose.openbao.override.yml`을 항상 포함합니다.
- secret은 OpenBao KV에서 공유 `tmpfs`로만 렌더링됩니다.
- DeepSeek 기본 운영값은 `APP_FORTUNE_AI_ENABLED=true`,
  `APP_FORTUNE_AI_PROVIDER=deepseek`,
  `APP_FORTUNE_AI_MODEL=deepseek-v4-flash`,
  `APP_FORTUNE_AI_BASE_URL=https://api.deepseek.com`입니다.
- `DEEPSEEK_API_KEY`는 OpenBao에만 저장하며 로그·명령행·Compose 파일에 넣지 않습니다.
- Base Compose는 `APP_FORTUNE_AI_*`를 강제 주입하지 않으므로 OpenBao
  `configtree:` 값이 적용됩니다.
- 저장소나 Git history에 노출된 기존 값은 별도로 회전합니다.

## 6. 운영 팁

- **로그**: ELK 스택 또는 `/app/logs/` 볼륨 마운트
- **모니터링**: Prometheus (`http://localhost:9090`) + Grafana (`http://localhost:3000`)
- **헬스체크**: `http://localhost:18080/actuator/health`
- **로컬 개발**: DB/Redis만 도커로 띄우고 `./gradlew runDev` 사용
- **GUI**: `/fortune-app.html` — 사주팔자, 오늘운세, 토정비결, 별자리, 간지달력 탭 UI
