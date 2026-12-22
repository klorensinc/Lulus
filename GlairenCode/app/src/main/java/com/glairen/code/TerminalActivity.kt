package com.glairen.code

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import kotlin.concurrent.thread

class TerminalActivity : AppCompatActivity(), TerminalViewClient, TerminalSessionClient {

    private lateinit var terminalView: TerminalView
    private lateinit var extraKeys: ExtraKeysView
    private var session: TerminalSession? = null
    private var sessionStarted = false
    private var installing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_terminal)

        terminalView = findViewById(R.id.terminal_view)
        extraKeys = findViewById(R.id.extra_keys)
        terminalView.setTerminalViewClient(this)

        extraKeys.onKey = { key ->
            if (key.startsWith("__KEY__")) {
                val code = key.removePrefix("__KEY__").toInt()
                terminalView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                terminalView.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            } else {
                session?.write(key)
            }
        }

        if (!StorageManager.hasStorageAccess(this)) {
            StorageManager.requestStorageAccess(this)
        } else {
            prepareAndStartShell()
        }

    }

    private fun prepareAndStartShell() {
        if (sessionStarted || installing) return
        if (RootfsInstaller.isInstalled(this)) {
            startShell()
            return
        }

        installing = true
        Toast.makeText(this, "Mühit quraşdırılır, zəhmət olmasa gözləyin...", Toast.LENGTH_SHORT).show()

        thread(name = "rootfs-installer") {
            try {
                RootfsInstaller.ensureInstalled(this) { status ->
                    runOnUiThread {
                        Toast.makeText(this, status, Toast.LENGTH_SHORT).show()
                    }
                }
                runOnUiThread {
                    installing = false
                    startShell()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    installing = false
                    Toast.makeText(this, "Quraşdırma xətası: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun startShell() {
        if (sessionStarted) return
        sessionStarted = true

        val cmd = ShellManager.shellCommand(this)
        val cwd = ShellManager.homePath(this)
        val env = ShellManager.environment(this)
        val executable = cmd[0]
        val args = cmd.drop(1).toTypedArray()

        session = TerminalSession(executable, cwd, args, env, 2000, this)
        terminalView.attachSession(session)
        terminalView.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        if (!sessionStarted && StorageManager.hasStorageAccess(this)) {
            prepareAndStartShell()
        }
    }

    override fun onDestroy() {
        session?.finishIfRunning()
        super.onDestroy()
    }

    // TerminalViewClient
    override fun onScale(scale: Float): Float = scale.coerceIn(0.6f, 2.5f)
    override fun onSingleTapUp(e: MotionEvent?) { terminalView.requestFocus() }
    override fun shouldBackButtonBeMappedToEscape(): Boolean = false
    override fun shouldEnforceCharBasedInput(): Boolean = true
    override fun shouldUseCtrlSpaceWorkaround(): Boolean = false
    override fun isTerminalViewSelected(): Boolean = true
    override fun copyModeChanged(copyMode: Boolean) {}
    override fun onKeyDown(keyCode: Int, e: KeyEvent?, session: TerminalSession?): Boolean = false
    override fun onKeyUp(keyCode: Int, e: KeyEvent?): Boolean = false
    override fun onLongPress(event: MotionEvent?): Boolean = false
    override fun readControlKey(): Boolean = false
    override fun readAltKey(): Boolean = false
    override fun readShiftKey(): Boolean = false
    override fun readFnKey(): Boolean = false
    override fun onEmulatorSet() {}
    override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession?): Boolean = false

    // TerminalSessionClient
    override fun onTextChanged(changedSession: TerminalSession) {
        terminalView.onScreenUpdated()
    }

    override fun onTitleChanged(changedSession: TerminalSession) {}

    override fun onSessionFinished(finishedSession: TerminalSession) {
        runOnUiThread { finish() }
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String?) {
        if (!text.isNullOrEmpty()) {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("glairen", text))
        }
    }

    override fun onPasteTextFromClipboard(session: TerminalSession?) {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cm.primaryClip?.getItemAt(0)?.text?.toString()
        if (!txt.isNullOrEmpty()) {
            session?.write(txt)
        }
    }

    override fun onBell(session: TerminalSession) {}
    override fun onColorsChanged(session: TerminalSession) {}
    override fun onTerminalCursorStateChange(state: Boolean) {}
    override fun getTerminalCursorStyle(): Int? = null
    override fun logError(tag: String?, message: String?) {}
    override fun logWarn(tag: String?, message: String?) {}
    override fun logInfo(tag: String?, message: String?) {}
    override fun logDebug(tag: String?, message: String?) {}
    override fun logVerbose(tag: String?, message: String?) {}
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) {}
    override fun logStackTrace(tag: String?, e: Exception?) {}
}
