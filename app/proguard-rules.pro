# Правила R8 для AI Desk.
# Consumer-правила Room, kotlinx.serialization, OkHttp и Coil подключаются библиотеками.

-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# PDFBox ссылается на опциональный JPEG2000-декодер, которого нет в проекте.
-dontwarn com.gemalto.jp2.**
