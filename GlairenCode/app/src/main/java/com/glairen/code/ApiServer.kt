package com.glairen.code

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

object ApiServer {

    private const val PORT = 18777
    private var server: ServerSocket? = null
    private var running = false

    fun start(context: Context) {
        if (running) return
        running = true
        thread(name = "glairen-api-server") {
            try {
                server = ServerSocket(PORT, 5, InetAddress.getByName("127.0.0.1"))
                while (running) {
                    val client = server?.accept() ?: break
                    thread {
                        try {
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            val writer = PrintWriter(client.getOutputStream(), true)
                            val line = reader.readLine() ?: return@thread
                            val args = parseArgs(line)
                            val result = ApiHandler.handle(context, args)
                            writer.println(result)
                            writer.println("__END__")
                        } catch (_: Exception) {
                        } finally {
                            try { client.close() } catch (_: Exception) {}
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        running = false
        try { server?.close() } catch (_: Exception) {}
        server = null
    }

    private fun parseArgs(line: String): List<String> {
        val args = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var quoteChar = '"'
        for (c in line) {
            when {
                !inQuotes && (c == '"' || c == '\'') -> { inQuotes = true; quoteChar = c }
                inQuotes && c == quoteChar -> inQuotes = false
                !inQuotes && c == ' ' -> {
                    if (current.isNotEmpty()) { args.add(current.toString()); current.clear() }
                }
                else -> current.append(c)
            }
        }
        if (current.isNotEmpty()) args.add(current.toString())
        return args
    }
}
