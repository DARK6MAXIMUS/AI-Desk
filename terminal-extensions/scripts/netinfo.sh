#!/system/bin/sh
echo "Сетевые свойства:"
getprop 2>/dev/null | grep -iE 'wifi|net\.|dns|telephony|gsm' | head -n 25
echo "Интерфейсы:"
ifconfig 2>/dev/null || cat /proc/net/dev 2>/dev/null
