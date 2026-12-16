package com.glairen.code

import android.content.Context
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Paths
import java.util.zip.GZIPInputStream

object RootfsInstaller {

    private const val ROOTFS_ASSET = "rootfs.tar.gz"
    private const val PROOT_ASSET = "proot"
    private const val LOADER_ASSET = "loader"
    private const val MARKER = ".glairen_installed_v4"

    fun isInstalled(context: Context): Boolean {
        val base = File(context.filesDir, "glairen")
        val root = File(base, "rootfs")
        val marker = File(base, MARKER)
        return marker.exists() && File(root, "bin/sh").exists()
    }

    fun ensureInstalled(context: Context, onStatus: ((String) -> Unit)? = null): File {
        val base = File(context.filesDir, "glairen")
        val root = File(base, "rootfs")
        val marker = File(base, MARKER)
        if (marker.exists() && File(root, "bin/sh").exists()) return root

        base.mkdirs()
        root.mkdirs()

        onStatus?.invoke("PRoot və loader hazırlanır...")
        extractProot(context, base)
        extractLoader(context, base)

        onStatus?.invoke("Alpine rootfs çıxarılır...")
        extractRootfs(context, root)

        onStatus?.invoke("Konfiqurasiya faylları yazılır...")
        writeDnsConfig(root)
        writeGpkgScript(root)
        writeGlairenApi(root)
        writeInitScript(root)

        marker.createNewFile()
        return root
    }

    fun prootPath(context: Context): File = File(context.filesDir, "glairen/proot")
    fun loaderPath(context: Context): File = File(context.filesDir, "glairen/loader")

    private fun extractProot(context: Context, base: File) {
        val proot = File(base, "proot")
        context.assets.open(PROOT_ASSET).use { input ->
            FileOutputStream(proot).use { it.write(input.readBytes()) }
        }
        proot.setExecutable(true, false)
    }

    private fun extractLoader(context: Context, base: File) {
        val loader = File(base, "loader")
        context.assets.open(LOADER_ASSET).use { input ->
            FileOutputStream(loader).use { it.write(input.readBytes()) }
        }
        loader.setExecutable(true, false)
    }

    private fun extractRootfs(context: Context, root: File) {
        if (File(root, ".alpine_v4").exists()) return
        val rootCanonical = root.canonicalPath
        context.assets.open(ROOTFS_ASSET).use { input ->
            GZIPInputStream(input).use { gz ->
                TarArchiveInputStream(gz).use { tar ->
                    var entry: TarArchiveEntry? = tar.nextTarEntry
                    while (entry != null) {
                        val out = File(root, entry.name)
                        if (out.canonicalPath.startsWith(rootCanonical)) {
                            when {
                                entry.isDirectory -> out.mkdirs()
                                entry.isSymbolicLink -> {
                                    out.parentFile?.mkdirs()
                                    if (out.exists()) out.delete()
                                    try {
                                        Files.createSymbolicLink(Paths.get(out.absolutePath), Paths.get(entry.linkName))
                                    } catch (_: Exception) {}
                                }
                                entry.isLink -> {
                                    val target = File(root, entry.linkName)
                                    out.parentFile?.mkdirs()
                                    if (out.exists()) out.delete()
                                    if (target.exists()) {
                                        try {
                                            Files.createLink(Paths.get(out.absolutePath), Paths.get(target.absolutePath))
                                        } catch (_: Exception) {
                                            target.copyTo(out, overwrite = true)
                                        }
                                    }
                                }
                                else -> {
                                    out.parentFile?.mkdirs()
                                    FileOutputStream(out).use { o -> tar.copyTo(o) }
                                    if (entry.mode and 0b001_001_001 != 0) out.setExecutable(true)
                                }
                            }
                        }
                        entry = tar.nextTarEntry
                    }
                }
            }
        }
        File(root, ".alpine_v4").createNewFile()
    }

    private fun writeDnsConfig(root: File) {
        val resolv = File(root, "etc/resolv.conf")
        resolv.parentFile?.mkdirs()
        resolv.writeText("nameserver 8.8.8.8\nnameserver 1.1.1.1\nnameserver 8.8.4.4\n")
    }

    private fun writeGpkgScript(root: File) {
        val gpkg = File(root, "usr/local/bin/gpkg")
        gpkg.parentFile?.mkdirs()
        gpkg.writeText("""
            #!/bin/sh
            if [ "${'$'}1" = "update" ]; then
                apk update
            elif [ "${'$'}1" = "install" ]; then
                shift
                apk add --no-cache "${'$'}@"
            elif [ "${'$'}1" = "remove" ]; then
                shift
                apk del "${'$'}@"
            elif [ "${'$'}1" = "search" ]; then
                shift
                apk search "${'$'}@"
            elif [ "${'$'}1" = "list" ]; then
                apk info
            else
                echo "Glairen gpkg:"
                echo "  gpkg update"
                echo "  gpkg install <paket>"
                echo "  gpkg remove <paket>"
                echo "  gpkg search <söz>"
                echo "  gpkg list"
            fi
        """.trimIndent())
        gpkg.setExecutable(true, false)
    }

    private fun writeGlairenApi(root: File) {
        val api = File(root, "usr/local/bin/glairen-api")
        api.parentFile?.mkdirs()
        api.writeText("""
            #!/bin/sh
            if ! command -v nc >/dev/null 2>&1; then
                echo "Xəta: nc tapılmadı. 'apk add netcat-openbsd' işlət."
                exit 1
            fi
            echo "${'$'}*" | nc 127.0.0.1 18777 | sed '/__END__/d'
        """.trimIndent())
        api.setExecutable(true, false)
    }

    private fun writeInitScript(root: File) {
        val init = File(root, "usr/local/bin/glairen-init")
        init.parentFile?.mkdirs()
        init.writeText("""
            #!/bin/sh
            MARKER="/.glairen_init_done"
            if [ -f "${'$'}MARKER" ]; then
                exit 0
            fi
            echo "[Glairen] İlk qurulum başlayır..."
            echo "nameserver 8.8.8.8" > /etc/resolv.conf
            echo "nameserver 1.1.1.1" >> /etc/resolv.conf
            apk update >/dev/null 2>&1
            apk add --no-cache \
                ca-certificates openssl curl wget git openssh \
                netcat-openbsd bash nano >/dev/null 2>&1
            update-ca-certificates >/dev/null 2>&1
            git config --global init.defaultBranch main >/dev/null 2>&1
            git config --global --add safe.directory '*' >/dev/null 2>&1
            touch "${'$'}MARKER"
            echo "[Glairen] Qurulum tamamlandı."
        """.trimIndent())
        init.setExecutable(true, false)
    }
}
