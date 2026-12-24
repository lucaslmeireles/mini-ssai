#!/usr/bin/env bash
# Sobe o ambiente do mini-ssai: servidor de arquivos, FFmpeg, ad-service e stitcher.
#
# Uso:
#   ./run.sh start             sobe tudo em segundo plano (padrão)
#   ./run.sh stop              derruba tudo e libera as portas
#   ./run.sh restart           reinicia todos os serviços
#   ./run.sh status            mostra o que está no ar
#   ./run.sh logs [servico]    acompanha os logs (todos ou: serve | ffmpeg | ad-service | stitcher)
#
# Logs: $LOG_DIR/<servico>.log   |   PIDs: $LOG_DIR/<servico>.pid

set -u

# ======================= AJUSTE AQUI =======================
BASE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
STITCHER_DIR="$BASE_DIR/stitcher"
AD_SERVICE_DIR="$BASE_DIR/ad-service"

# Pasta servida pelo Python (canal.m3u8, segmentos e ads/). O FFmpeg grava aqui.
SERVE_DIR="$BASE_DIR/live"
SERVE_PORT=8000
SERVE_CMD="python3 -m http.server $SERVE_PORT"

# O FFmpeg roda a partir de ~/mini-ssai e grava em live/canal.m3u8.
FFMPEG_DIR="$BASE_DIR"
FFMPEG_CMD='ffmpeg -re -f lavfi -i "testsrc=size=1280x720:rate=25" \
  -f lavfi -i "sine=frequency=440:sample_rate=48000" \
  -vf format=yuv420p \
  -c:v libx264 -preset veryfast -g 50 -sc_threshold 0 \
  -c:a aac -b:a 128k \
  -f hls -hls_time 4 -hls_list_size 6 \
  -hls_flags delete_segments \
  live/canal.m3u8'

AD_PORT=8081
STITCHER_PORT=8080

LOG_DIR="$BASE_DIR/logs"
SERVICES=(serve ffmpeg ad-service stitcher)
# ===========================================================

mkdir -p "$LOG_DIR" "$SERVE_DIR"

pid_file() { echo "$LOG_DIR/$1.pid"; }

is_running() {
  local f; f="$(pid_file "$1")"
  if [[ -f "$f" ]]; then
    local pid; pid="$(cat "$f")"
    if [[ -n "$pid" ]] && kill -0 "$pid" 2>/dev/null; then
      return 0
    fi
    rm -f "$f"
  fi
  return 1
}

launch() {
  local name="$1" dir="$2" cmd="$3"
  if is_running "$name"; then
    echo "  [$name] já está no ar (pid $(cat "$(pid_file "$name")"))"
    return 0
  fi
  if [[ ! -d "$dir" ]]; then
    echo "  [$name] ERRO: pasta não existe: $dir"
    return 1
  fi
  (
    cd "$dir" && \
    setsid bash -c "exec $cmd" > "$LOG_DIR/$name.log" 2>&1 &
    echo $! > "$(pid_file "$name")"
  )
  echo "  [$name] iniciado (pid $(cat "$(pid_file "$name")")), log: $LOG_DIR/$name.log"
}

wait_port() {
  local name="$1" port="$2" tries="${3:-60}"
  for ((i = 1; i <= tries; i++)); do
    if ! is_running "$name"; then
      echo "  [$name] ERRO: processo encerrou antes de abrir a porta $port. Veja $LOG_DIR/$name.log"
      return 1
    fi
    if (exec 3<>"/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
      exec 3>&-
      echo "  [$name] porta $port respondendo"
      return 0
    fi
    sleep 1
  done
  echo "  [$name] AVISO: porta $port não respondeu em ${tries}s. Veja $LOG_DIR/$name.log"
  return 1
}

warmup() {
  local name="$1" url="$2"
  if curl -fsS --max-time 5 "$url" > /dev/null 2>&1; then
    echo "  [$name] warm-up concluído ($url)"
  else
    echo "  [$name] AVISO: warm-up falhou em $url"
  fi
}

start_all() {
  echo "Subindo serviços..."
  # Ordem: arquivos -> FFmpeg -> ad-service (+ warm-up) -> stitcher
  launch serve      "$SERVE_DIR"      "$SERVE_CMD" || return 1
  wait_port serve "$SERVE_PORT" 15 || return 1

  if ! is_running ffmpeg; then
    rm -f "$SERVE_DIR/canal.m3u8" "$SERVE_DIR"/canal*.ts
  fi
  launch ffmpeg     "$FFMPEG_DIR"     "$FFMPEG_CMD" || return 1

  launch ad-service "$AD_SERVICE_DIR" "./mvnw spring-boot:run" || return 1
  wait_port ad-service "$AD_PORT" 120 || return 1
  warmup ad-service "http://127.0.0.1:$AD_PORT/ads?channel=warmup&maxDuration=10&viewerId=00000000-0000-0000-0000-000000000000"

  launch stitcher   "$STITCHER_DIR"   "./mvnw spring-boot:run" || return 1
  wait_port stitcher "$STITCHER_PORT" 120 || return 1

  echo
  echo "Pronto. Conferências rápidas:"
  echo "  curl \"http://localhost:$AD_PORT/ads?channel=canal1&maxDuration=32&viewerId=11111111-1111-1111-1111-111111111111\""
  echo "  curl \"http://localhost:$STITCHER_PORT/live/canal/manifest.m3u8?viewerId=11111111-1111-1111-1111-111111111111\""
  echo "Parar: $0 stop  |  Reiniciar: $0 restart  |  Logs: $0 logs"
}

stop_all() {
  echo "Parando serviços..."
  # Ordem inversa da subida
  for ((idx=${#SERVICES[@]}-1; idx>=0; idx--)); do
    local name="${SERVICES[$idx]}"
    local f; f="$(pid_file "$name")"
    if [[ -f "$f" ]]; then
      local pid; pid="$(cat "$f")"
      if kill -0 "$pid" 2>/dev/null; then
        kill -TERM -- "-$pid" 2>/dev/null || kill -TERM "$pid" 2>/dev/null
        for ((i = 1; i <= 20; i++)); do
          kill -0 "$pid" 2>/dev/null || break
          sleep 0.25
        done
        if kill -0 "$pid" 2>/dev/null; then
          kill -KILL -- "-$pid" 2>/dev/null || kill -KILL "$pid" 2>/dev/null
        fi
        echo "  [$name] parado (pid $pid)"
      else
        echo "  [$name] já estava parado"
      fi
      rm -f "$f"
    else
      echo "  [$name] já estava parado"
    fi
  done

  # Garante a parada do FFmpeg, mesmo que o PID registrado tenha ficado inválido.
  local ffmpeg_pids
  ffmpeg_pids=$(pgrep -f '[f]fmpeg .*live/canal\.m3u8' || true)
  if [[ -n "$ffmpeg_pids" ]]; then
    kill -TERM $ffmpeg_pids 2>/dev/null || true
    for ((i = 1; i <= 20; i++)); do
      ffmpeg_pids=$(pgrep -f '[f]fmpeg .*live/canal\.m3u8' || true)
      [[ -z "$ffmpeg_pids" ]] && break
      sleep 0.25
    done
    ffmpeg_pids=$(pgrep -f '[f]fmpeg .*live/canal\.m3u8' || true)
    if [[ -n "$ffmpeg_pids" ]]; then
      kill -KILL $ffmpeg_pids 2>/dev/null || true
    fi
  fi
  rm -f "$SERVE_DIR"/canal*.ts

  fuser -k "$STITCHER_PORT/tcp" "$AD_PORT/tcp" "$SERVE_PORT/tcp" 2>/dev/null || true
}

status_all() {
  for name in "${SERVICES[@]}"; do
    if is_running "$name"; then
      echo "  [$name] no ar (pid $(cat "$(pid_file "$name")"))"
    else
      echo "  [$name] parado"
    fi
  done
}

show_logs() {
  local target="${1:-}"
  if [[ -n "$target" ]]; then
    touch "$LOG_DIR/$target.log"
    tail -n 30 -F "$LOG_DIR/$target.log"
  else
    for name in "${SERVICES[@]}"; do
      touch "$LOG_DIR/$name.log"
    done
    tail -n 20 -F "$LOG_DIR"/*.log
  fi
}

case "${1:-start}" in
  start)   start_all ;;
  stop)    stop_all ;;
  restart) stop_all && start_all ;;
  status)  status_all ;;
  logs)    show_logs "${2:-}" ;;
  *)       echo "Uso: $0 {start|stop|restart|status|logs [servico]}"; exit 1 ;;
esac
