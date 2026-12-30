#!/system/bin/sh
# 抄书证道 · 诊断守护开机入口（Magisk late_start service.d）
# 只做转发：过期 / 手动 stop 的判断都在 watch.sh boot 里（过期或已停都不会启动）。
W=/data/adb/legadocopy_watch/watch.sh
[ -f "$W" ] && /system/bin/sh "$W" boot
