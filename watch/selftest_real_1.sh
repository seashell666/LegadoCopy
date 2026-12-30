#!/system/bin/sh
# 真实守护：start → stop（TERM 后 -9）→ boot 不自启 → start 恢复；并测一次 tick 耗时
W=/data/adb/legadocopy_watch/watch.sh
echo "== cleanup leftovers =="
pkill -9 -f 'sleep 120' 2>/dev/null
pkill -9 -f 'watch.sh run' 2>/dev/null
sleep 1
rm -f /data/adb/legadocopy_watch/state/stopped /data/adb/legadocopy_watch/state/pid
ps -A -o PID,ARGS | grep -E 'watch.sh|sleep 120' | grep -v grep || echo "(clean)"

echo "== start =="
sh $W start
sleep 2
sh $W status
ps -A -o PID,TIME,ARGS | grep 'watch.sh run' | grep -v grep

echo "== stop while daemon is sleeping =="
sh $W stop
sleep 1
ps -A -o PID,ARGS | grep -E 'watch.sh|sleep 120' | grep -v grep || echo "(no watch process left)"
sh $W status

echo "== boot hook while stopped =="
sh /data/adb/service.d/legadocopy_watch_boot.sh
sleep 1
ps -A -o PID,ARGS | grep 'watch.sh run' | grep -v grep || echo "(still none)"

echo "== start again =="
sh $W start
sleep 2
sh $W status
tail -n 2 /data/adb/legadocopy_watch/log/heartbeat.log

echo "== tick cost (3 runs) =="
T=/data/local/tmp/wtest
i=0
while [ $i -lt 3 ]; do
  t0=$(date +%s%N)
  WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
  t1=$(date +%s%N)
  echo "tick ms = $(( (t1 - t0) / 1000000 ))"
  i=$((i + 1))
done

echo "== daemon.log tail =="
tail -n 14 /data/adb/legadocopy_watch/log/daemon.log
