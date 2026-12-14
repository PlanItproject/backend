# 배포 (GitHub Actions + Docker, 블루-그린)

`main` 푸시 → 운영(:8082), `developer` 푸시 → 개발(:8081). PR 에서는 테스트만 실행합니다.

```
[외부 :8082] → planit-prod-proxy (nginx) → planit-prod-blue | planit-prod-green (:8080)
```

1. 테스트 (`./gradlew test`, H2 사용 — 외부 DB 불필요)
2. jar 빌드 → 이미지 빌드·푸시 (`:커밋SHA`, `:latest` 태그)
3. 서버에서 `deploy/deploy.sh` 실행
   - 쉬고 있는 색으로 새 버전 기동 → `/actuator/health` 가 UP 일 때만 nginx 전환
   - 헬스체크 실패·크래시 루프면 새 컨테이너를 지우고 기존 버전 유지, 단계는 **실패**로 표시
   - 이전 색은 graceful shutdown(최대 30초) 후 제거

## 필요한 GitHub Secrets

| 이름 | 용도 |
| --- | --- |
| `DOCKER_USERNAME`, `DOCKER_PASSWORD` | 이미지 푸시 (기존) |
| `HOST_PROD`, `HOST_DEV`, `USERNAME`, `PRIVATE_KEY` | SSH 배포 (기존) |
| `YML_PROD`, `YML_DEV` | 서버의 `application.yml` 내용 (기존과 같은 값). 이제 jar 에 넣지 않고 서버 파일로 마운트 |
| `JWT_SECRET` | 컨테이너 환경변수 (기존) |
| `FIREBASE_JSON` | **신규** — FCM 서비스 계정 키 JSON 전체. 없으면 앱이 기동하지 않음 |
| `AMADEUS_CLIENT_ID`, `AMADEUS_CLIENT_SECRET` | **신규** — 코드에서 하드코딩 제거됨 |

서버에는 `~/planit-<env>/` (권한 700) 아래 `application.yml`, `app.env`, `firebase.json`, `nginx.conf`, `active_color`, `deploy_history` 가 생깁니다.

## 이전 버전으로 되돌리기

`deploy_history` 에서 이전 이미지를 골라 서버에서 실행합니다 (무중단).

```bash
IMAGE=<user>/docker-test-prod:<이전 커밋 SHA> DEPLOY_ENV=prod PUBLIC_PORT=8082 DOCKER="sudo docker" \
  bash ~/planit-deploy/deploy.sh
```

## 최초 1회 전환

기존 방식(`docker run -p 8082:8082`)으로 떠 있는 컨테이너는 새 버전 헬스체크 통과 후 정지되고 nginx 가 포트를 넘겨받습니다.
같은 포트를 동시에 쓸 수 없어 이때만 약 1초 요청 실패가 있습니다 (로컬 검증: 3,467건 중 58건, 모두 같은 1초 안).

## 로컬 검증 결과 (Docker 29, 동시 5 워커가 50ms 간격으로 요청)

| 시나리오 | 요청 | 실패 | 결과 |
| --- | --- | --- | --- |
| 기존 스크립트 2회 배포 | - | - | 2차 배포가 포트 충돌로 실패, 그런데 종료 코드 0 (Actions 성공 표시), 구버전 유지 |
| v1 → v2 무중단 배포 | 3,133 | 0 | 헬스체크 39초 후 전환, 최대 지연 389ms |
| 잘못된 DB 설정 버전 배포 | 3,933 | 0 | 23초 만에 실패 판단, 종료 코드 1, 기존 버전 유지 |
| 이전 버전(태그)으로 롤백 | 4,009 | 0 | 무중단 |
| 기존 컨테이너에서 최초 전환 | 3,467 | 58 | 약 1초 (1회성) |
| 프록시 경유 채팅 WebSocket 검증 | - | - | 9/9 통과 |
