#!/system/bin/sh
W=/data/adb/legadocopy_watch/watch.sh
echo "== stop old instance (old script in memory) =="
sh $W stop
sleep 1
echo "== start new =="
sh $W start
sleep 2
ps -A -o PID,ARGS | grep -E 'watch.sh run|sleep 120' | grep -v grep
echo "== stop new (should also take its sleep child) =="
sh $W stop
sleep 1
ps -A -o PID,ARGS | grep -E 'watch.sh run|sleep 120' | grep -v grep || echo "(clean: no watch.sh run, no sleep 120)"
echo "== start again (leave running) =="
sh $W start
sleep 2
sh $W status
ps -A -o PID,ARGS | grep -E 'watch.sh run|sleep 120' | grep -v grep
