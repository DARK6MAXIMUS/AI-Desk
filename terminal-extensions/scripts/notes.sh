#!/system/bin/sh
NOTES="$HOME/notes.txt"
case "$1" in
  add)
    shift
    if [ -z "$*" ]; then
      echo "Использование: notes add текст"
      exit 1
    fi
    printf '%s %s\n' "$(date '+%Y-%m-%d %H:%M')" "$*" >> "$NOTES"
    echo "Заметка добавлена"
    ;;
  list | "")
    if [ -f "$NOTES" ]; then cat "$NOTES"; else echo "Заметок пока нет"; fi
    ;;
  clear)
    : > "$NOTES"
    echo "Заметки очищены"
    ;;
  *)
    echo "Использование: notes [add текст | list | clear]"
    exit 1
    ;;
esac
