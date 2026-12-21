# 12. CI/CD 및 운영

> GitHub Actions 통합 CI/CD 파이프라인(`ci.yml`), 배포 흐름, 운영 점검(actuator/health, 로그)을 정리합니다.
> 관련 문서: [11. Docker 배포](./11-deployment-docker.md) · [07. 보안 및 관측성](./07-security-and-observability.md) · [README 인덱스](./README.md)

---

## 12.1 GitHub Actions

`main` 대상 PR과 `develop` 푸시에서 Java 21 Gradle 빌드와 테스트를 수행한다.
`main` 푸시와 해당 브랜치의 수동 실행에서는 검증한 JAR로 Dockerfile의 runtime-ci 이미지를 만들어 GHCR에 게시한다.
production 환경의 deploy 작업은 이미지 digest를 작업 이름으로 전달하고 실행 ID와 시도 번호별 커밋 상태를 기다린다.
기존 Discord 결과 알림은 배포 확인 후 실행된다.

## 12.2 Lenovo 설치

기존 Lenovo 사용자 계정에서 Docker Compose, gh 인증(작업 조회 및 커밋 상태 작성), GHCR 읽기, 사용자 systemd와 linger가 필요하다.
서비스 경로의 .env가 PostgreSQL과 OpenBao를 포함한 기존 Compose 파일을 선택해야 한다.
운영 설정과 인증 정보는 저장소에 넣지 않는다. 서버는 검토 후 설치한 로컬 스크립트만 실행한다.
스크립트와 unit을 변경하면 아래 설치를 다시 수행한다.

```bash
install -m 700 ops/lenovo/deploy.py ~/services/saju-20261219/deploy.py
install -m 644 ops/lenovo/saju-deploy.{service,timer} ~/.config/systemd/user/
python3 -I ~/services/saju-20261219/deploy.py --check
systemctl --user daemon-reload
systemctl --user enable --now saju-deploy.timer
journalctl --user -u saju-deploy.service -n 30
```

## 12.3 검증 및 복구

45초 간격으로 ci.yml의 실행 중인 main 배포를 조회한다. 빌드와 이미지 게시 성공, HEAD 일치, 배포 단계 실행 여부, 이미지 revision을 검사한다.
기존 앱 건강 상태와 Compose 설정을 확인한 후 digest를 docker/lenovo.yml에 기록하고 app만 재생성한다.
교체 중 접속이 잠시 끊길 수 있다. DB와 OpenBao 컨테이너는 유지한다.
Docker 상태와 Actuator UP 확인에 실패하면 docker/lenovo.previous의 이전 설정으로 앱을 복원한다.
배포 중 프로세스가 중단되면 다음 타이머 실행에서 GitHub 조회 전에 docker/lenovo.pending을 확인하고 이전 앱을 복원한다. 설정이나 백업 내용이 기록과 다르면 자동 덮어쓰기를 중단한다. 이 경우 타이머를 중지하고 변경 내용을 검토한다. --check는 복원을 실행하지 않는다.
실패 시 로그와 실제 앱 상태를 먼저 확인하고 같은 커밋의 전체 워크플로를 재실행한다.
자동 배포 중지는 `systemctl --user disable --now saju-deploy.timer`로 수행한다. 이미 진행 중인 교체가 끝났는지 확인한다.

## 12.4 운영 점검

### 헬스체크 / 상태

```bash
curl -f http://localhost:18080/actuator/health      # 시스템 상태
curl http://localhost:18080/actuator/info           # 빌드 정보
curl http://localhost:18080/api/system/status       # 애플리케이션 상태 API
```

노출된 Actuator 엔드포인트: `health`, `info`, `metrics`, `prometheus`, `caches`,
`aiNarrationReceipts`, `aiNarrationCanary`(운영 프로필 기준). health 외 엔드포인트는
보안 활성 시 `ROLE_ADMIN`이 필요합니다. 상세는
[07. 보안 및 관측성](./07-security-and-observability.md) 참고.

### 로그 위치

| 환경 | 경로 |
|------|------|
| 로컬 실행 | `logs/korean-fortune.log` |
| 운영(prod) | `/app/logs/korean-fortune.log` (max 100MB, 30일 보관) |
| Docker | 컨테이너 `/app/logs` (base 스택에서 `logs` 볼륨으로 마운트) |

로그 라인에는 `trace=<traceId> span=<spanId>` 가 포함되어 분산 추적과 연계됩니다.

```bash
# 로컬 로그 팔로우
tail -f logs/korean-fortune.log

# 컨테이너 로그
docker compose -f docker/docker-compose.yaml logs -f app
```

### 메트릭 / 대시보드

- Prometheus: `http://localhost:18080/actuator/prometheus` (Compose Prometheus가 5초 간격 스크레이프, job `korean-fortune-app`)
- Grafana: `http://localhost:3000` (관리자 비밀번호는 OpenBao의 `GRAFANA_PASSWORD`)
