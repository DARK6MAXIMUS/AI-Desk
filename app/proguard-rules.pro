# Правила R8 для AI Desk.
# Consumer-правила Room, kotlinx.serialization, OkHttp и Coil подключаются библиотеками.

-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# PDFBox ссылается на опциональный JPEG2000-декодер, которого нет в проекте.
-dontwarn com.gemalto.jp2.**

# Termux terminal-emulator и terminal-view: JNI-методы libtermux.so и View-клиенты.
-keep class com.termux.terminal.** { *; }
-keep class com.termux.view.** { *; }

# JSch (SSH-клиент): не вырезать классы аутентификации и алгоритмов.
-keep class com.jcraft.jsch.** { *; }
-dontwarn com.jcraft.jsch.**
