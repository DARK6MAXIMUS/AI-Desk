#!/system/bin/sh
if [ -z "$*" ]; then
  echo "Использование: calc 2+2*2"
  exit 1
fi
expr="$*"
clean=$(printf '%s' "$expr" | tr -cd '0-9+*/%(). -')
if [ -z "$clean" ]; then
  echo "Ошибка: используйте цифры и знаки + - * / % ( )"
  exit 1
fi
result=$(( $clean )) 2>/dev/null
if [ $? -ne 0 ]; then
  echo "Ошибка вычисления: $expr"
  exit 1
fi
echo "$expr = $result"
