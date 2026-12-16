package com.glairen.code

import android.content.Context
import java.io.File

object ShellManager {

    fun shellCommand(context: Context): Array<String> {
        val root = RootfsInstaller.ensureInstalled(context)
        val proot = RootfsInstaller.prootPath(context)
        val loader = RootfsInstaller.loaderPath(context)
        val home = homePath(context)

        val cmd = mutableListOf(
            proot.absolutePath,
            "--link2symlink",
            "-0",
            "-r", root.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "/dev/urandom:/dev/random",
            "-b", "${context.filesDir.absolutePath}:/host",
            "-b", "$home:/root",
            "-w", "/root",
            "-l", loader.absolutePath
        )

        if (StorageManager.hasStorageAccess(context)) {
            val ext = StorageManager.externalRoot()
            cmd.add("-b")
            cmd.add("${ext.absolutePath}:/mnt/sdcard")
            File(root, "mnt/sdcard").mkdirs()
        }

        cmd.add("/bin/sh")
        cmd.add("-l")
        cmd.add("-c")
        cmd.add("glairen-init; exec /bin/sh -l")
        return cmd.toTypedArray()
    }

    fun homePath(context: Context): String {
        val home = File(context.filesDir, "glairen/home")
        if (!home.exists()) home.mkdirs()
        return home.absolutePath
    }

    fun environment(context: Context): Array<String> {
        return arrayOf(
            "HOME=/root",
            "PREFIX=/usr",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "TERM=xterm-256color",
            "LANG=C.UTF-8",
            "GLAIREN=true",
            "TMPDIR=/tmp"
        )
    }
}
