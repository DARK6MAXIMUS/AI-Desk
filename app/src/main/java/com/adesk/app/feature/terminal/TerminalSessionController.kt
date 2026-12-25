package com.adesk.app.feature.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import com.adesk.app.core.util.AppLogger
import com.termux.terminal.TerminalColors
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import java.io.File
import kotlin.math.roundToInt

/**
 * Интерактивная сессия терминала на движке Termux (terminal-emulator + terminal-view):
 * настоящий PTY, полноэкранные программы, цвета ANSI, прокрутка и выделение текста.
 * Оболочка /system/bin/sh работает с правами приложения в filesDir/terminal,
 * профиль расширений подключается через переменную ENV.
 */
class TerminalSessionController(
    context: Context,
    private val envPathProvider: () -> String,
    initialFontSizeSp: Float = FONT_SP
) {
    private val appContext = context.applicationContext
    private val workDir = File(appContext.filesDir, "terminal").apply { mkdirs() }

    @Volatile
    private var view: TerminalView? = null

    @Volatile
    var session: TerminalSession? = null
        private set

    @Volatile
    private var ctrlPressed: Boolean = false

    @Volatile
    private var fontSizeSp: Float = initialFontSizeSp.coerceIn(MIN_FONT_SP, MAX_FONT_SP)

    var onCtrlChanged: ((Boolean) -> Unit)? = null
    var onSessionFinished: (() -> Unit)? = null
    var onFontSizeChanged: ((Float) -> Unit)? = null

    fun setFontSize(sp: Float) {
        val safe = sp.coerceIn(MIN_FONT_SP, MAX_FONT_SP)
        if (safe == fontSizeSp) return
        fontSizeSp = safe
        view?.let { applyTextSize(it) }
    }

    fun attach(v: TerminalView) {
        view = v
        v.setTerminalViewClient(viewClient)
        v.isFocusable = true
        v.isFocusableInTouchMode = true
        ensureSession()
        session?.let { current ->
            if (v.currentSession !== current) v.attachSession(current)
        }
        applyTextSize(v)
        v.requestFocusFromTouch()
        v.post {
            if (view === v) {
                v.requestFocus()
                showKeyboard()
            }
        }
    }

    private fun applyTextSize(v: TerminalView) {
        val metrics = appContext.resources.displayMetrics
        val fontScale = appContext.resources.configuration.fontScale
        v.setTextSize((fontSizeSp * metrics.density * fontScale).roundToInt())
    }

    fun showKeyboard() {
        val v = view ?: return
        if (!v.isAttachedToWindow) return
        v.requestFocus()
        if (!v.isFocused) v.requestFocusFromTouch()
        val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
    }

    fun detach(v: TerminalView) {
        if (view === v) view = null
    }

    fun finish() {
        val current = session
        session = null
        runCatching { current?.finishIfRunning() }
    }

    fun restart() {
        val old = session
        session = null
        runCatching { old?.finishIfRunning() }
        val v = view ?: return
        ensureSession()
        session?.let { v.attachSession(it) }
        v.requestFocusFromTouch()
        v.post { if (view === v) showKeyboard() }
    }

    fun toggleCtrl(): Boolean {
        ctrlPressed = !ctrlPressed
        onCtrlChanged?.invoke(ctrlPressed)
        return ctrlPressed
    }

    fun sendText(text: String) {
        val current = session ?: return
        val bytes = text.toByteArray(Charsets.UTF_8)
        current.write(bytes, 0, bytes.size)
    }

    fun applyColors(background: Int, foreground: Int, cursor: Int) {
        val defaults = TerminalColors.COLOR_SCHEME.mDefaultColors
        if (defaults.size > 258) {
            palette.forEachIndexed { index, color ->
                if (index < 16) defaults[index] = color
            }
            defaults[256] = foreground
            defaults[257] = background
            defaults[258] = cursor
        }
        view?.setBackgroundColor(background)
        session?.onColorsChanged()
    }

    private fun ensureSession() {
        if (session != null) return
        val home = workDir.absolutePath
        val env = arrayOf(
            "HOME=$home",
            "PWD=$home",
            "TMPDIR=${appContext.cacheDir.absolutePath}",
            "TERM=xterm-256color",
            "LANG=C.UTF-8",
            "ENV=${envPathProvider()}",
            "PATH=/system/bin:/system/xbin:$home/bin"
        )
        session = TerminalSession(
            "/system/bin/sh",
            home,
            arrayOf("/system/bin/sh"),
            env,
            null,
            sessionClient
        )
    }

    private fun requestKeyboard(v: TerminalView) {
        v.post {
            if (view === v) showKeyboard()
        }
    }

    private val sessionClient = object : TerminalSessionClient {
        override fun onTextChanged(session: TerminalSession) {
            view?.onScreenUpdated()
        }

        override fun onTitleChanged(session: TerminalSession) = Unit

        override fun onSessionFinished(session: TerminalSession) {
            if (this@TerminalSessionController.session === session) onSessionFinished?.invoke()
        }

        override fun onCopyTextToClipboard(session: TerminalSession, text: String) {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Терминал", text))
        }

        override fun onPasteTextFromClipboard(session: TerminalSession?) {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(appContext)?.toString()
            if (session != null && !text.isNullOrEmpty()) {
                val bytes = text.toByteArray(Charsets.UTF_8)
                session.write(bytes, 0, bytes.size)
            }
        }

        override fun onBell(session: TerminalSession) = Unit

        override fun onColorsChanged(session: TerminalSession) {
            view?.onScreenUpdated()
        }

        override fun onTerminalCursorStateChange(enabled: Boolean) = Unit

        override fun setTerminalShellPid(session: TerminalSession, pid: Int) = Unit

        override fun getTerminalCursorStyle(): Int? = null

        override fun logError(tag: String, message: String) = AppLogger.error(tag, message)

        override fun logWarn(tag: String, message: String) = AppLogger.warn(tag, message)

        override fun logInfo(tag: String, message: String) = AppLogger.info(tag, message)

        override fun logDebug(tag: String, message: String) = AppLogger.debug(tag, message)

        override fun logVerbose(tag: String, message: String) = AppLogger.debug(tag, message)

        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) =
            AppLogger.error(tag, message, e)

        override fun logStackTrace(tag: String, e: Exception) = AppLogger.error(tag, "Ошибка терминала", e)
    }

    private val viewClient = object : TerminalViewClient {
        override fun onScale(scale: Float): Float {
            val v = view ?: return 1f
            if (scale > 1.12f && fontSizeSp < MAX_FONT_SP) {
                fontSizeSp = (fontSizeSp + 1f).coerceAtMost(MAX_FONT_SP)
                applyTextSize(v)
                onFontSizeChanged?.invoke(fontSizeSp)
            } else if (scale < 0.88f && fontSizeSp > MIN_FONT_SP) {
                fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(MIN_FONT_SP)
                applyTextSize(v)
                onFontSizeChanged?.invoke(fontSizeSp)
            }
            return 1f
        }

        override fun onSingleTapUp(e: MotionEvent) {
            view?.let { requestKeyboard(it) }
        }

        override fun shouldBackButtonBeMappedToEscape(): Boolean = false

        override fun shouldEnforceCharBasedInput(): Boolean = false

        override fun shouldUseCtrlSpaceWorkaround(): Boolean = false

        override fun isTerminalViewSelected(): Boolean = true

        override fun copyModeChanged(copyMode: Boolean) = Unit

        override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession?): Boolean = false

        override fun onKeyUp(keyCode: Int, e: KeyEvent?): Boolean {
            if (ctrlPressed) {
                ctrlPressed = false
                onCtrlChanged?.invoke(false)
            }
            return false
        }

        override fun onLongPress(e: MotionEvent?): Boolean = false

        override fun readControlKey(): Boolean = ctrlPressed

        override fun readAltKey(): Boolean = false

        override fun readShiftKey(): Boolean = false

        override fun readFnKey(): Boolean = false

        override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession?): Boolean {
            if (ctrlPressed) {
                ctrlPressed = false
                onCtrlChanged?.invoke(false)
            }
            return false
        }

        override fun onEmulatorSet() = Unit

        override fun logError(tag: String, message: String) = AppLogger.error(tag, message)

        override fun logWarn(tag: String, message: String) = AppLogger.warn(tag, message)

        override fun logInfo(tag: String, message: String) = AppLogger.info(tag, message)

        override fun logDebug(tag: String, message: String) = AppLogger.debug(tag, message)

        override fun logVerbose(tag: String, message: String) = AppLogger.debug(tag, message)

        override fun logStackTraceWithMessage(tag: String, message: String, e: Exception) =
            AppLogger.error(tag, message, e)

        override fun logStackTrace(tag: String, e: Exception) = AppLogger.error(tag, "Ошибка терминала", e)
    }

    companion object {
        private const val FONT_SP = 14f
        private const val MIN_FONT_SP = 10f
        private const val MAX_FONT_SP = 22f

        private val palette = intArrayOf(
            0xFF1E1E22.toInt(), 0xFFE06C75.toInt(), 0xFF98C379.toInt(), 0xFFE5C07B.toInt(),
            0xFF61AFEF.toInt(), 0xFFC678DD.toInt(), 0xFF56B6C2.toInt(), 0xFFD7DAE0.toInt(),
            0xFF5C6370.toInt(), 0xFFFF7B86.toInt(), 0xFFB5E890.toInt(), 0xFFFFD68A.toInt(),
            0xFF8CC8FF.toInt(), 0xFFE0A3F5.toInt(), 0xFF7FD6E0.toInt(), 0xFFFFFFFF.toInt()
        )
    }
}
