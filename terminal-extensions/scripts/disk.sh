#!/system/bin/sh
echo "Разделы:"
df -h 2>/dev/null
echo "Рабочая папка терминала:"
du -sh "$HOME" 2>/dev/null || echo "Не удалось оценить размер $HOME"
