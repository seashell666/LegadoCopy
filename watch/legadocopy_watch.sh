#!/system/bin/sh
# =============================================================================
# 抄书证道 · 后台诊断守护  legadocopy_watch.sh   v1.0 (2026-12-30)
#
# 目的：万一再出现「重启后抄书证道失效 / 其它模块被自动关闭 / Vector 要多次软重启」，
#       能拿出当时到底发生了什么的证据（心跳时间线 + 异常快照 + 初步判读）。
#
# 省电：每 120 秒只读几个很小的文件（/proc/uptime、boot_id、电池容量、模块目录、logcat crash
#       缓冲）；不持 wakelock、不常驻 logcat / dumpsys 之类的重进程。
# 可停：sh watch.sh stop  → 立即停，并留下 stopped 标记：重启后也不会自启，直到手动 start。
# 寿命：从首次 start 起固定 7 天（604800 秒）。到期后脚本和证据都还在盘上，但不再运行；
#       开机入口也会检查有效期，过期不启动。
#
# 用法（root）：
#   sh /data/adb/legadocopy_watch/watch.sh status   看状态 / 到期时间 / 最近心跳 / 异常列表
#   sh /data/adb/legadocopy_watch/watch.sh report   看最近一次异常的摘要与初步判读
#   sh /data/adb/legadocopy_watch/watch.sh stop     立刻停（重启也不复活）
#   sh /data/adb/legadocopy_watch/watch.sh start    重新开始跑
#   sh /data/adb/legadocopy_watch/watch.sh renew    手动重置一个新的 7 天周期
# 开机自启：/data/adb/service.d/legadocopy_watch_boot.sh 调 `watch.sh boot`
#
# 目录：
#   $DIR/watch.sh                 本脚本
#   $DIR/started_at               首次启动时间（7 天倒计时的起点，写一次不再改）
#   $DIR/log/daemon.log           守护自己的事件日志
#   $DIR/log/heartbeat.log        每 120 秒一行心跳（时间/uptime/boot_id/电量/进程/disable 数）
#   $DIR/log/boot.log             每次检测到重启记一行（含 bootreason）
#   $DIR/log/crash-<ts>.txt       crash 缓冲变化时的快照
#   $DIR/incidents/<时间>-<类型>/ 异常快照：summary / modules / ps / crash / dmesg / Vector 日志尾
#   $DIR/state/                   运行状态（pid、stopped、cool_*、上次观测值）
# =============================================================================

DIR=${WATCH_DIR:-/data/adb/legadocopy_watch}
MODDIR=${WATCH_MODULES_DIR:-/data/adb/modules}
LSPD=${WATCH_LSPD_DIR:-/data/adb/lspd}
LIFETIME=604800
TICK=${WATCH_TICK:-120}
STATE="$DIR/state"
LOG="$DIR/log"
INC="$DIR/incidents"
SELF="$0"
case "$SELF" in
  /*) ;;
  *) SELF="$(cd "$(dirname "$0")" 2>/dev/null && pwd)/$(basename "$0")" ;;
esac

log() { echo "$(date '+%F %T') $*" >> "$LOG/daemon.log" 2>/dev/null; }

ensure_dirs() { mkdir -p "$STATE" "$LOG" "$INC"; }
ensure_started() { [ -s "$DIR/started_at" ] || date +%s > "$DIR/started_at"; }
expire_at() { echo $(( $(cat "$DIR/started_at") + LIFETIME )); }

alive() {
  _ap=${1:-}
  [ -n "$_ap" ] || return 1
  [ -d "/proc/$_ap" ] || return 1
  tr '\0' ' ' < "/proc/$_ap/cmdline" 2>/dev/null | grep -q 'watch.sh'
}

# --- 异常快照 ---------------------------------------------------------------
snapshot() {
  tag=$1; why=$2
  now=$(date +%s)
  ts=$(date '+%Y%m%d-%H%M%S')
  d="$INC/$ts-$tag"
  mkdir -p "$d"
  bootid=$(cat /proc/sys/kernel/random/boot_id 2>/dev/null)
  read up _ < /proc/uptime
  up=${up%%.*}
  cp_batt=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)
  st_batt=$(cat /sys/class/power_supply/battery/status 2>/dev/null)
  {
    echo "时间: $(date '+%F %T %z')  (epoch $now)"
    echo "异常类型: $tag"
    echo "说明: $why"
    echo "开机时长: ${up}s   boot_id: $bootid"
    echo "电池: ${cp_batt}% / ${st_batt}"
    echo "vectord pid: $(pidof vectord 2>/dev/null)"
    echo "lspd pid: $(pidof lspd 2>/dev/null)"
    echo "legadovox pid: $(pidof io.github.autsunset.legadovox 2>/dev/null)"
    echo "启动原因 ro.boot.bootreason: $(getprop ro.boot.bootreason)"
    echo "启动原因 sys.boot.reason: $(getprop sys.boot.reason)"
    echo "启动原因 persist.sys.boot.reason: $(getprop persist.sys.boot.reason)"
    echo "系统版本: $(getprop ro.build.version.release) / $(getprop ro.build.version.incremental)"
  } > "$d/summary.txt"
  {
    echo "--- 模块目录 ---"
    ls -1 "$MODDIR" 2>/dev/null
    echo "--- 被写了 disable / remove 标记的模块（mtime + 路径）---"
    for f in "$MODDIR"/*/disable "$MODDIR"/*/remove; do
      [ -e "$f" ] && stat -c '%y %n' "$f" 2>/dev/null
    done
    echo "--- 全部模块目录内容 ---"
    for m in "$MODDIR"/*; do
      [ -d "$m" ] && echo "$(basename "$m"): $(ls "$m" 2>/dev/null | tr '\n' ' ')"
    done
  } > "$d/modules.txt" 2>&1
  ps -A -o PID,NAME,ARGS 2>/dev/null | grep -Ei 'lsp|vector|legado|zygisk|magisk' | grep -v grep > "$d/ps.txt" 2>&1
  logcat -b crash -d 2>/dev/null | tail -n 200 > "$d/logcat_crash.txt" 2>&1
  dmesg 2>/dev/null | tail -n 120 > "$d/dmesg_tail.txt" 2>&1
  {
    echo "--- $LSPD/log ---"
    ls -la "$LSPD/log" 2>&1
    echo "--- $LSPD/log.old ---"
    ls -la "$LSPD/log.old" 2>&1
  } > "$d/vector_logs.txt" 2>&1
  cf=$(ls -t "$LSPD"/log/*crash* 2>/dev/null | head -n 1)
  if [ -n "$cf" ]; then
    echo "源文件: $cf" > "$d/vector_crash_tail.txt"
    tail -c 40000 "$cf" >> "$d/vector_crash_tail.txt" 2>/dev/null
  fi
  vf=$(ls -t "$LSPD"/log/verbose_*.log 2>/dev/null | head -n 1)
  if [ -n "$vf" ]; then
    echo "源文件: $vf" > "$d/vector_verbose_tail.txt"
    tail -c 12000 "$vf" >> "$d/vector_verbose_tail.txt" 2>/dev/null
  fi
  modn=$(ls -1 "$MODDIR"/*/disable "$MODDIR"/*/remove 2>/dev/null | wc -l | tr -d ' ')
  {
    echo "--- 初步判读（脚本自动生成）---"
    if [ -n "$cf" ]; then
      echo "* Vector daemon 崩溃留档存在: $(basename "$cf")（内容尾巴见 vector_crash_tail.txt）"
      grep -m 3 -E 'exited unexpectedly|tried to kill lspd|Connection refused|System.exit' "$d/vector_crash_tail.txt" 2>/dev/null
    else
      echo "* Vector 日志目录里没有 daemon-*-crash 留档"
    fi
    if [ -s "$d/logcat_crash.txt" ] && grep -qiE 'lspd|vectord|vector|legado|zygisk|magisk' "$d/logcat_crash.txt"; then
      echo "* logcat crash 缓冲里有 Vector / LegadoCopy / Zygisk 相关崩溃（见 logcat_crash.txt）"
    fi
    echo "* 当前带 disable/remove 标记的模块数: $modn（明细见 modules.txt，含标记文件时间）"
    case "$(getprop ro.boot.bootreason)" in
      reboot,userrequested|'') ;;
      *) echo "* 本次开机不是常规重启: $(getprop ro.boot.bootreason)" ;;
    esac
  } >> "$d/summary.txt"
  cnt=$(ls -1 "$INC" 2>/dev/null | wc -l | tr -d ' ')
  while [ "$cnt" -gt 15 ]; do
    old=$(ls -1 "$INC" | sort | head -n 1)
    rm -rf "$INC/$old"
    cnt=$((cnt - 1))
  done
  log "INCIDENT $tag -> $d ($why)"
}

# 同类异常 cooldown 秒内不重复拍快照（避免频繁写盘）
incident() {
  tag=$1; why=$2; cool=${3:-600}
  cf="$STATE/cool_$tag"
  lt=0
  [ -s "$cf" ] && lt=$(cat "$cf" 2>/dev/null)
  case "$lt" in ''|*[!0-9]*) lt=0 ;; esac
  if [ $(( $(date +%s) - lt )) -lt "$cool" ]; then
    log "suppressed $tag ($why)"
    return
  fi
  date +%s > "$cf"
  snapshot "$tag" "$why"
}

# --- 一次巡检 ----------------------------------------------------------------
tick() {
  ensure_dirs
  ensure_started
  now=$(date +%s)
  bootid=$(cat /proc/sys/kernel/random/boot_id 2>/dev/null)
  read up _ < /proc/uptime
  up=${up%%.*}
  batt=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)
  vpid=$(pidof vectord 2>/dev/null)
  [ -n "$vpid" ] || vpid=$(pidof lspd 2>/dev/null)
  apid=$(pidof io.github.autsunset.legadovox 2>/dev/null)

  # 1) Magisk 模块目录里的 disable / remove 标记（“其它模块被自动关闭”的直接证据）
  modlist=""
  for f in "$MODDIR"/*/disable "$MODDIR"/*/remove; do
    [ -e "$f" ] && modlist="$modlist $(basename "${f%/*}"):$(basename "$f")"
  done
  modlist=$(echo $modlist)
  set -- $modlist
  modcount=$#

  # 2) Vector 日志目录的文件清单（出现新文件 = 新一次崩溃/轮转）
  lsig="$(ls -1 "$LSPD/log" 2>/dev/null | tr '\n' ',')|$(ls -1 "$LSPD/log.old" 2>/dev/null | tr '\n' ',')"

  # 3) logcat crash 缓冲行数
  cb=$(logcat -b crash -d 2>/dev/null | wc -l | tr -d ' ')

  prev_boot=""
  [ -s "$STATE/bootid" ] && prev_boot=$(cat "$STATE/bootid" 2>/dev/null)

  # 首次运行：只建基线
  if [ -z "$prev_boot" ]; then
    echo "$bootid" > "$STATE/bootid"
    echo "$modlist" > "$STATE/modlist"
    echo "$lsig" > "$STATE/lsig"
    echo "$cb" > "$STATE/crash_lines"
    echo "$up" > "$STATE/uptime"
    echo 0 > "$STATE/vdown"
    echo "$now $(date '+%F %T') up=${up}s boot=${bootid} bat=${batt}% vector=${vpid:-none} legado=${apid:-none} dis=$modcount cb=$cb [baseline]" >> "$LOG/heartbeat.log"
    log "baseline: dis=$modcount vector=${vpid:-none} cb=$cb"
    return
  fi

  # A) 重启检测（boot_id 变化 或 uptime 回绕）
  prev_up=$(cat "$STATE/uptime" 2>/dev/null)
  case "$prev_up" in ''|*[!0-9]*) prev_up=0 ;; esac
  reb=0
  [ "$bootid" != "$prev_boot" ] && reb=1
  [ "$up" -lt $((prev_up - 30)) ] && reb=1
  if [ "$reb" = 1 ]; then
    echo "$bootid" > "$STATE/bootid"
    echo "$up" > "$STATE/uptime"
    echo 0 > "$STATE/vdown"
    br=$(getprop ro.boot.bootreason)
    echo "$now $(date '+%F %T') boot_id=$bootid bootreason=$br prev_boot=$prev_boot dis=$modcount" >> "$LOG/boot.log"
    log "REBOOT detected: bootreason=$br dis=$modcount vector=${vpid:-none}"
    incident "boot" "检测到设备重启：boot_id ${prev_boot} -> ${bootid}；启动原因 ${br}；带 disable/remove 标记的模块 ${modcount} 个" 60
  else
    echo "$up" > "$STATE/uptime"
  fi

  # B) Vector 守护进程连续 2 次看不见
  if [ -z "$vpid" ]; then
    vd=0
    [ -f "$STATE/vdown" ] && vd=$(cat "$STATE/vdown" 2>/dev/null)
    case "$vd" in ''|*[!0-9]*) vd=0 ;; esac
    vd=$((vd + 1))
    echo $vd > "$STATE/vdown"
    if [ "$vd" -eq 2 ]; then
      incident "vector-down" "连续两次巡检看不到 vectord / lspd 进程：Vector 守护进程掉线" 600
    fi
  else
    echo 0 > "$STATE/vdown"
  fi

  # C) 模块 disable/remove 标记列表变化
  prev_mod=$(cat "$STATE/modlist" 2>/dev/null)
  if [ "$modlist" != "$prev_mod" ]; then
    added=""; removed=""
    for t in $modlist; do
      case " $prev_mod " in *" $t "*) ;; *) added="$added $t" ;; esac
    done
    for t in $prev_mod; do
      case " $modlist " in *" $t "*) ;; *) removed="$removed $t" ;; esac
    done
    log "MODFLAG changed added='$added' removed='$removed'"
    echo "$modlist" > "$STATE/modlist"
    if [ -n "$added" ]; then
      incident "modflag" "模块目录新增 disable/remove 标记：${added}（疑似模块被关闭/自动禁用）" 60
    fi
  fi

  # D) Vector 日志目录文件清单变化
  prev_lsig=$(cat "$STATE/lsig" 2>/dev/null)
  if [ "$lsig" != "$prev_lsig" ]; then
    echo "$lsig" > "$STATE/lsig"
    log "VECTORLOG listing changed"
    incident "vectorlog" "Vector 日志目录出现新文件或发生轮转（疑似 Vector/daemon 重启或崩溃）" 600
  fi

  # E) logcat crash 缓冲变化
  prev_cb=$(cat "$STATE/crash_lines" 2>/dev/null)
  case "$prev_cb" in ''|*[!0-9]*) prev_cb=0 ;; esac
  if [ "$cb" != "$prev_cb" ]; then
    echo "$cb" > "$STATE/crash_lines"
    logcat -b crash -d 2>/dev/null > "$LOG/crash-$now.txt"
    if grep -qiE 'lspd|vectord|vector|legado|zygisk|magisk|system_server' "$LOG/crash-$now.txt" 2>/dev/null; then
      incident "crashbuf" "logcat crash 缓冲新增含 Vector/LegadoCopy/Zygisk/system_server 关键字的崩溃（已存 log/crash-$now.txt）" 600
    else
      log "crashbuf changed $prev_cb -> $cb (unrelated)"
    fi
    ncr=$(ls -1 "$LOG"/crash-*.txt 2>/dev/null | wc -l | tr -d ' ')
    while [ "$ncr" -gt 5 ]; do
      rm -f "$(ls -1 "$LOG"/crash-*.txt | sort | head -n 1)"
      ncr=$((ncr - 1))
    done
  fi

  # 心跳 + 日志裁剪
  echo "$now $(date '+%F %T') up=${up}s boot=${bootid} bat=${batt}% vector=${vpid:-none} legado=${apid:-none} dis=$modcount cb=$cb" >> "$LOG/heartbeat.log"
  hn=$(wc -l < "$LOG/heartbeat.log" 2>/dev/null | tr -d ' ')
  if [ "$hn" -gt 2000 ]; then
    tail -n 1000 "$LOG/heartbeat.log" > "$LOG/hb.tmp" && mv "$LOG/hb.tmp" "$LOG/heartbeat.log"
  fi
  dn=$(wc -l < "$LOG/daemon.log" 2>/dev/null | tr -d ' ')
  if [ "$dn" -gt 1000 ]; then
    tail -n 500 "$LOG/daemon.log" > "$LOG/dn.tmp" && mv "$LOG/dn.tmp" "$LOG/daemon.log"
  fi
}

# --- 守护循环 ----------------------------------------------------------------
run_daemon() {
  ensure_dirs
  ensure_started
  echo $$ > "$STATE/pid"
  exp=$(expire_at)
  log "daemon start pid=$$ tick=${TICK}s expire=$(date -d @$exp '+%F %T' 2>/dev/null)"
  while :; do
    if [ -f "$STATE/stopped" ]; then log "stopped flag -> exit"; break; fi
    now=$(date +%s)
    if [ "$now" -ge "$exp" ]; then
      echo "$now" > "$STATE/expired"
      log "EXPIRED: 7-day lifetime over, stop running (files stay)"
      break
    fi
    tick
    sleep "$TICK"
  done
  rm -f "$STATE/pid"
  log "daemon exit"
}

# --- 用户命令 ----------------------------------------------------------------
cmd_start() {
  ensure_dirs
  ensure_started
  rm -f "$STATE/stopped" "$STATE/expired"
  now=$(date +%s)
  exp=$(expire_at)
  if [ "$now" -ge "$exp" ]; then
    echo "EXPIRED: 7-day lifetime is over ($(date -d @$exp '+%F %T')). Script stays on disk, not running."
    echo "To start a fresh 7-day window run: sh $SELF renew"
    return 1
  fi
  p=$(cat "$STATE/pid" 2>/dev/null)
  if alive "$p"; then
    echo "already running pid=$p"
    return 0
  fi
  nohup /system/bin/sh "$SELF" run >/dev/null 2>&1 &
  sleep 1
  p=$(cat "$STATE/pid" 2>/dev/null)
  if alive "$p"; then
    echo "started pid=$p  expires $(date -d @$exp '+%F %T')"
  else
    echo "start attempted; check $LOG/daemon.log"
  fi
}

cmd_stop() {
  ensure_dirs
  date +%s > "$STATE/stopped"
  p=$(cat "$STATE/pid" 2>/dev/null)
  if alive "$p"; then
    # 先把它的子进程（sleep）收掉再 -9 主循环：这台机器没有 /proc/<pid>/task/<pid>/children，用 ps 查
    for c in $(ps -A -o PID,PPID 2>/dev/null | awk -v pp="$p" '$2 == pp {print $1}'); do
      kill -9 "$c" 2>/dev/null
    done
    kill -9 "$p" 2>/dev/null
    sleep 1
  fi
  pkill -f "$SELF run" 2>/dev/null
  rm -f "$STATE/pid"
  log "STOP by user"
  echo "stopped (flag written: will NOT auto-start after reboot until 'sh $SELF start')"
}

cmd_renew() {
  ensure_dirs
  rm -f "$STATE/stopped" "$STATE/expired"
  date +%s > "$DIR/started_at"
  exp=$(expire_at)
  log "RENEW started_at reset, expire=$(date -d @$exp '+%F %T')"
  echo "7-day window reset: expires $(date -d @$exp '+%F %T')"
  cmd_start
}

cmd_status() {
  ensure_dirs
  echo "== legadocopy_watch ($DIR) =="
  started=$(cat "$DIR/started_at" 2>/dev/null)
  now=$(date +%s)
  if [ -n "$started" ]; then
    exp=$((started + LIFETIME))
    left=$((exp - now))
    echo "started_at : $(date -d @$started '+%F %T')"
    echo "expires_at : $(date -d @$exp '+%F %T')  (left ${left}s)"
  else
    echo "started_at : (not started yet)"
  fi
  p=$(cat "$STATE/pid" 2>/dev/null)
  if alive "$p"; then
    echo "daemon     : RUNNING pid=$p"
  elif [ -f "$STATE/stopped" ]; then
    echo "daemon     : STOPPED by user (stopped flag present)"
  elif [ -f "$STATE/expired" ]; then
    echo "daemon     : EXPIRED (files stay, not running)"
  else
    echo "daemon     : not running"
  fi
  echo "latest hb  : $(tail -n 1 "$LOG/heartbeat.log" 2>/dev/null)"
  echo "incidents  : $(ls -1 "$INC" 2>/dev/null | wc -l | tr -d ' ') 份"
  ls -1 "$INC" 2>/dev/null | sort | tail -n 5 | sed 's/^/  - /'
}

cmd_report() {
  ensure_dirs
  last=$(ls -1 "$INC" 2>/dev/null | sort | tail -n 1)
  if [ -z "$last" ]; then
    echo "no incidents recorded so far"
    tail -n 3 "$LOG/heartbeat.log" 2>/dev/null
    return 0
  fi
  echo "latest incident: $INC/$last"
  cat "$INC/$last/summary.txt" 2>/dev/null
}

cmd_boot() {
  ensure_dirs
  if [ -f "$STATE/stopped" ]; then log "boot: stopped flag present -> not starting"; return 0; fi
  ensure_started
  now=$(date +%s)
  exp=$(expire_at)
  if [ "$now" -ge "$exp" ]; then
    echo "$now" > "$STATE/expired"
    log "boot: EXPIRED -> not starting"
    return 0
  fi
  p=$(cat "$STATE/pid" 2>/dev/null)
  if alive "$p"; then return 0; fi
  nohup /system/bin/sh "$SELF" run >/dev/null 2>&1 &
  log "boot: launched from service.d"
}

usage() {
  echo "usage: sh $SELF {start|stop|status|report|renew|tick}"
}

case "$1" in
  start)  cmd_start ;;
  stop)   cmd_stop ;;
  status) cmd_status ;;
  report) cmd_report ;;
  renew)  cmd_renew ;;
  boot)   cmd_boot ;;
  run)    run_daemon ;;
  tick)   tick ;;
  *)      usage ;;
esac
