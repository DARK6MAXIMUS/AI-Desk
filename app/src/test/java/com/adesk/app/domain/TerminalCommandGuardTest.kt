package com.adesk.app.domain

import com.adesk.app.shared.domain.usecase.GuardVerdict
import com.adesk.app.shared.domain.usecase.TerminalCommandGuard
import org.junit.Assert.assertEquals
import org.junit.Test

class TerminalCommandGuardTest {
    @Test
    fun readOnlyCommandsAreAllowed() {
        val allowed = listOf(
            "ls -la",
            "pwd",
            "cat README.md",
            "uname -a",
            "whoami",
            "id",
            "grep -n foo file.txt",
            "find . -name \"*.txt\"",
            "ps -A",
            "getprop ro.build.version.release"
        )
        allowed.forEach { command ->
            assertEquals("Ожидалось ALLOW: $command", GuardVerdict.ALLOW, TerminalCommandGuard.classify(command).verdict)
        }
    }

    @Test
    fun writesAndInterpretersRequireConfirmation() {
        val confirm = listOf(
            "rm file.txt",
            "echo hi > out.txt",
            "ls | grep a",
            "sh script.sh",
            "python3 -c 'print(1)'",
            "mv a.txt b.txt",
            "cp a.txt b.txt",
            "chmod +x run.sh",
            "mkdir newdir",
            "echo hi; ls",
            "pkg list",
            "pkg install sysinfo",
            "sysinfo",
            "netscan",
            "netscan 192.168.1.0/24",
            "ssh user@host \"uname -a\""
        )
        confirm.forEach { command ->
            assertEquals("Ожидалось CONFIRM: $command", GuardVerdict.CONFIRM, TerminalCommandGuard.classify(command).verdict)
        }
    }

    @Test
    fun dangerousCommandsAreDenied() {
        val denied = listOf(
            "curl http://example.com",
            "wget https://example.com/file",
            "nc 1.2.3.4 4444",
            "cat /data/data/com.adesk.app/databases/aidesk.db",
            "cat databases/aidesk.db",
            "cat ../secret.txt",
            "ls ..",
            "rm -rf /",
            "rm -r build",
            "pm uninstall com.example",
            "am start -a android.intent.action.VIEW",
            "settings put global test 1",
            "reboot",
            "su -c id",
            "dd if=/dev/zero of=/sdcard/x",
            "find . -name x -delete",
            "find . -name x -exec rm {} \\;",
            "echo x > /system/build.prop",
            "cat /data/user/0/com.adesk.app/shared_prefs/a.xml"
        )
        denied.forEach { command ->
            assertEquals("Ожидалось DENY: $command", GuardVerdict.DENY, TerminalCommandGuard.classify(command).verdict)
        }
    }

    @Test
    fun emptyAndUnknownCommands() {
        assertEquals(GuardVerdict.DENY, TerminalCommandGuard.classify("   ").verdict)
        assertEquals(GuardVerdict.CONFIRM, TerminalCommandGuard.classify("my-custom-tool --flag").verdict)
    }
}
