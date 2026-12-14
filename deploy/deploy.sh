#!/usr/bin/env bash
# PlanIt 블루-그린 배포 (단일 서버, Docker)
#
#   [외부:PUBLIC_PORT] -> planit-<env>-proxy (nginx) -> planit-<env>-blue | planit-<env>-green (:8080)
#
# 1) 새 버전을 쉬고 있는 색(blue/green)으로 띄운다
# 2) /actuator/health 가 UP 이 될 때까지 기다린다. 실패하면 새 컨테이너를 지우고 종료(기존 버전 그대로 서비스)
# 3) nginx 설정을 새 색으로 바꾸고 reload (연결 끊김 없이 전환), 프록시 경유로 다시 확인. 실패하면 이전 색으로 되돌림
# 4) 이전 색 컨테이너를 정리
# 어느 단계든 실패하면 0 이 아닌 코드로 끝나 GitHub Actions 단계도 실패로 표시된다.
#
# 필수 환경변수: IMAGE(예: user/planit-prod:abc123), DEPLOY_ENV(prod|dev), PUBLIC_PORT(예: 8082)
# 선택: APP_CONFIG(application.yml 내용), APP_ENV(KEY=VALUE 줄들), FIREBASE_JSON(FCM 서비스 계정 키),
#       HEALTH_TIMEOUT(초, 기본 120), BASE_DIR
set -Eeuo pipefail

: "${IMAGE:?IMAGE 가 필요합니다}"
: "${DEPLOY_ENV:?DEPLOY_ENV 가 필요합니다}"
: "${PUBLIC_PORT:?PUBLIC_PORT 가 필요합니다}"
HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-120}"
BASE_DIR="${BASE_DIR:-$HOME/planit-$DEPLOY_ENV}"
DOCKER="${DOCKER:-docker}"
APP_PORT=8080
NET="planit-$DEPLOY_ENV-net"
PROXY="planit-$DEPLOY_ENV-proxy"
PREFIX="planit-$DEPLOY_ENV"
PROXY_IMAGE="nginx:1.27-alpine"
PROBE_IMAGE="busybox:1.36"

log() { echo "[deploy $(date +%H:%M:%S)] $*"; }

mkdir -p "$BASE_DIR"
chmod 700 "$BASE_DIR"

# 설정·비밀값은 서버 파일로만 둔다 (이미지에 넣지 않음).
# 디렉터리는 700(서버의 다른 사용자 접근 차단), 파일은 컨테이너의 비root 사용자가 읽을 수 있게 644
if [[ -n "${APP_CONFIG:-}" ]]; then printf '%s\n' "$APP_CONFIG" > "$BASE_DIR/application.yml"; fi
if [[ -n "${APP_ENV:-}" ]]; then printf '%s\n' "$APP_ENV" > "$BASE_DIR/app.env"; fi
if [[ -n "${FIREBASE_JSON:-}" ]]; then printf '%s\n' "$FIREBASE_JSON" > "$BASE_DIR/firebase.json"; fi
touch "$BASE_DIR/application.yml" "$BASE_DIR/app.env"
chmod 644 "$BASE_DIR/application.yml" "$BASE_DIR/app.env"
FIREBASE_ARGS=()
if [[ -s "$BASE_DIR/firebase.json" ]]; then
  chmod 644 "$BASE_DIR/firebase.json"
  FIREBASE_ARGS=(-v "$BASE_DIR/firebase.json:/config/firebase.json:ro" -e FIREBASE_CREDENTIALS=file:/config/firebase.json)
fi

$DOCKER network inspect "$NET" >/dev/null 2>&1 || $DOCKER network create "$NET" >/dev/null

# 현재 서비스 중인 색 판단 (nginx 설정 기준)
ACTIVE=""
if [[ -f "$BASE_DIR/active_color" ]] && $DOCKER ps --format '{{.Names}}' | grep -qx "$PROXY"; then
  ACTIVE="$(cat "$BASE_DIR/active_color")"
fi
if [[ "$ACTIVE" == "blue" ]]; then NEXT="green"; else NEXT="blue"; fi
NEW="$PREFIX-$NEXT"
OLD="$PREFIX-$ACTIVE"
log "image=$IMAGE active=${ACTIVE:-none} next=$NEXT"

probe() { # $1 = url, 성공 시 응답 본문 출력
  $DOCKER run --rm --network "$NET" "$PROBE_IMAGE" wget -qO- -T 3 "$1" 2>/dev/null
}

$DOCKER pull -q "$IMAGE" >/dev/null
$DOCKER pull -q "$PROXY_IMAGE" >/dev/null
$DOCKER pull -q "$PROBE_IMAGE" >/dev/null

# 1) 새 색 기동
$DOCKER rm -f "$NEW" >/dev/null 2>&1 || true
$DOCKER run -d --name "$NEW" --network "$NET" --restart unless-stopped \
  --env-file "$BASE_DIR/app.env" \
  -v "$BASE_DIR/application.yml:/config/application.yml:ro" \
  "${FIREBASE_ARGS[@]}" \
  -v "$PREFIX-uploads:/app/uploads" \
  ${EXTRA_RUN_ARGS:-} \
  "$IMAGE" >/dev/null
log "started $NEW"

# 2) 헬스체크
start=$SECONDS
deadline=$((SECONDS + HEALTH_TIMEOUT))
until probe "http://$NEW:$APP_PORT/actuator/health" | grep -q '"status":"UP"'; do
  # 시간 초과, 컨테이너 종료, 또는 기동 중 재시작(크래시 루프)이면 즉시 실패
  if (( SECONDS >= deadline )) \
     || [[ "$($DOCKER inspect -f '{{.State.Running}}' "$NEW" 2>/dev/null)" != "true" ]] \
     || (( $($DOCKER inspect -f '{{.RestartCount}}' "$NEW" 2>/dev/null || echo 0) > 0 )); then
    log "health check FAILED for $NEW, keeping ${ACTIVE:-previous} in service"
    $DOCKER logs --tail 50 "$NEW" 2>&1 | sed 's/^/  | /' || true
    $DOCKER rm -f "$NEW" >/dev/null 2>&1 || true
    exit 1
  fi
  sleep 2
done
log "$NEW is healthy ($((SECONDS - start))s)"

# 3) 트래픽 전환
write_conf() {
  cat > "$BASE_DIR/nginx.conf" <<NGINX
upstream planit_app { server $1:$APP_PORT; }
server {
  listen 80;
  client_max_body_size 20m;
  location / {
    proxy_pass http://planit_app;
    proxy_http_version 1.1;
    proxy_set_header Host \$host;
    proxy_set_header X-Real-IP \$remote_addr;
    proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
    proxy_set_header Upgrade \$http_upgrade;     # WebSocket(/ws)
    proxy_set_header Connection \$connection_upgrade;
    proxy_read_timeout 3600s;
  }
}
map \$http_upgrade \$connection_upgrade { default upgrade; '' close; }
NGINX
}
write_conf "$NEW"

if $DOCKER ps --format '{{.Names}}' | grep -qx "$PROXY"; then
  $DOCKER exec "$PROXY" nginx -t -q
  $DOCKER exec "$PROXY" nginx -s reload
  log "proxy reloaded -> $NEW"
else
  # 최초 전환: 기존 방식(docker run -p PORT:PORT)으로 떠 있는 컨테이너가 포트를 잡고 있으면 정리
  legacy="$($DOCKER ps -q --filter "publish=$PUBLIC_PORT")"
  if [[ -n "$legacy" ]]; then
    log "stopping legacy container(s) on :$PUBLIC_PORT -> $(echo $legacy | tr '\n' ' ')"
    $DOCKER stop $legacy >/dev/null
  fi
  $DOCKER rm -f "$PROXY" >/dev/null 2>&1 || true
  $DOCKER run -d --name "$PROXY" --network "$NET" --restart unless-stopped \
    -p "$PUBLIC_PORT:80" -v "$BASE_DIR/nginx.conf:/etc/nginx/conf.d/default.conf:ro" \
    "$PROXY_IMAGE" >/dev/null
  log "proxy started on :$PUBLIC_PORT -> $NEW"
fi

# 프록시 경유 확인. 실패하면 이전 색으로 되돌린다
ok=""
for _ in $(seq 1 10); do
  if probe "http://$PROXY/actuator/health" | grep -q '"status":"UP"'; then ok=1; break; fi
  sleep 1
done
if [[ -z "$ok" ]]; then
  log "check through proxy FAILED"
  if [[ -n "$ACTIVE" ]] && $DOCKER ps --format '{{.Names}}' | grep -qx "$OLD"; then
    write_conf "$OLD"; $DOCKER exec "$PROXY" nginx -s reload || true
    log "rolled back proxy -> $OLD"
  fi
  $DOCKER rm -f "$NEW" >/dev/null 2>&1 || true
  exit 1
fi
echo "$NEXT" > "$BASE_DIR/active_color"
echo "$IMAGE" >> "$BASE_DIR/deploy_history"

# 4) 이전 색 정리 (graceful shutdown 이 진행 중인 요청을 마무리)
if [[ -n "$ACTIVE" ]] && $DOCKER ps -a --format '{{.Names}}' | grep -qx "$OLD"; then
  $DOCKER stop -t 30 "$OLD" >/dev/null && $DOCKER rm "$OLD" >/dev/null
  log "removed $OLD"
fi
$DOCKER image prune -f >/dev/null 2>&1 || true
log "deployed $IMAGE as $NEXT"
