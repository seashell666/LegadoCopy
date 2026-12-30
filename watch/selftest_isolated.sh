#!/system/bin/sh
# 隔离测试 legadocopy_watch.sh 的异常检测与生命周期（全部在 /data/local/tmp 下，不碰真实守护状态）
W=/data/adb/legadocopy_watch/watch.sh
T=/data/local/tmp/wtest
rm -rf $T /data/local/tmp/wtest2 /data/local/tmp/wtest3
mkdir -p $T/mods/A $T/mods/B

echo "=== T1 baseline ==="
WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
echo "incidents=$(ls $T/incidents 2>/dev/null | wc -l)"
cat $T/log/heartbeat.log

echo "=== T2 modflag added ==="
touch $T/mods/B/disable
WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
ls $T/incidents
cat $T/log/daemon.log

echo "=== T3 boot detected (fake old bootid) ==="
echo old-boot-id > $T/state/bootid
WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
ls $T/incidents
cat $T/log/boot.log

echo "=== T4 vector down x2 ==="
mkdir -p $T/bin
printf '#!/system/bin/sh\nexit 1\n' > $T/bin/pidof
chmod 755 $T/bin/pidof
PATH=$T/bin:/system/bin:/system/xbin WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
PATH=$T/bin:/system/bin:/system/xbin WATCH_DIR=$T WATCH_MODULES_DIR=$T/mods sh $W tick
ls $T/incidents
grep INCIDENT $T/log/daemon.log

echo "=== T5 expired: start refused / boot refused ==="
mkdir -p /data/local/tmp/wtest2
echo $(( $(date +%s) - 604801 )) > /data/local/tmp/wtest2/started_at
WATCH_DIR=/data/local/tmp/wtest2 sh $W start; echo "start rc=$?"
WATCH_DIR=/data/local/tmp/wtest2 sh $W boot; echo "boot rc=$?"
cat /data/local/tmp/wtest2/log/daemon.log
echo "wtest2 state: $(ls /data/local/tmp/wtest2/state 2>/dev/null | tr '\n' ' ')"

echo "=== T6 runtime expiry: tick=2s, expires in ~3s ==="
mkdir -p /data/local/tmp/wtest3
echo $(( $(date +%s) - 604797 )) > /data/local/tmp/wtest3/started_at
WATCH_DIR=/data/local/tmp/wtest3 WATCH_TICK=2 sh $W start
sleep 8
WATCH_DIR=/data/local/tmp/wtest3 sh $W status
cat /data/local/tmp/wtest3/log/daemon.log

echo "=== T7 snapshot content (latest incident in wtest) ==="
last=$(ls -1 $T/incidents | sort | tail -n 1)
ls -la $T/incidents/$last
echo "---- summary.txt ----"
cat $T/incidents/$last/summary.txt
echo "---- modules.txt (head) ----"
head -n 20 $T/incidents/$last/modules.txt

echo "=== T8 stop: real daemon ==="
sh $W status
sh $W stop
sleep 1
sh $W status
echo "--- boot after stop must NOT launch ---"
sh $W boot
sleep 1
sh $W status
ps -A -o PID,ARGS | grep 'watch.sh run' | grep -v grep || echo "(no watch.sh run process)"
