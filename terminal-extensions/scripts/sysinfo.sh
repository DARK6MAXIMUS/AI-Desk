#!/system/bin/sh
echo "Модель: $(getprop ro.product.model 2>/dev/null)"
echo "Производитель: $(getprop ro.product.brand 2>/dev/null)"
echo "Android: $(getprop ro.build.version.release 2>/dev/null) (SDK $(getprop ro.build.version.sdk 2>/dev/null))"
echo "Архитектура: $(getprop ro.product.cpu.abi 2>/dev/null)"
echo "Ядро: $(uname -a)"
echo "Имя пользователя: $(id)"
echo "Время работы, сек: $(cat /proc/uptime 2>/dev/null | cut -d' ' -f1)"
echo "Память:"
grep -E 'MemTotal|MemAvailable' /proc/meminfo 2>/dev/null
echo "Хранилище терминала:"
df -h "$HOME" 2>/dev/null
