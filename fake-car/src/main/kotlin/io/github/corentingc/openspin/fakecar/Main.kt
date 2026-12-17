// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.fakecar

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.system.exitProcess

private const val DEFAULT_PORT = 7070

private val usage = """
    fake-car serve [--port $DEFAULT_PORT] [--scenario normal] [--frames 30] [--size 800x480] [--out captures/frames]
        Waits for the phone on localhost, plays a scenario, saves the frames. Runs until Ctrl-C.
        Scenarios: ${Scenario.entries.joinToString { it.name.lowercase() }}
    fake-car decode <journal.jsonl>
        Prints a short summary of a journal shared by the app.
""".trimIndent()

fun main(args: Array<String>) {
    when (args.firstOrNull()) {
        "serve" -> serve(options(args.drop(1)))
        "decode" -> File(args.getOrNull(1) ?: fail()).useLines { println(JournalSummary.of(it)) }
        else -> fail()
    }
}

private fun serve(options: Map<String, String>) {
    val port = options["port"]?.toInt() ?: DEFAULT_PORT
    val scenario = Scenario.valueOf((options["scenario"] ?: "normal").uppercase())
    val frames = options["frames"]?.toInt() ?: 30
    val (width, height) = (options["size"] ?: "800x480").split("x").map(String::toInt)
    val folder = options["out"]?.let(::File)?.apply { mkdirs() }

    ServerSocket(port, 1, InetAddress.getLoopbackAddress()).use { server ->
        println("Fake car ($scenario) on localhost:$port. On the computer: adb reverse tcp:$port tcp:$port")
        while (true) {
            server.accept().use { phone ->
                println("Phone connected.")
                val car = FakeCar(phone.getInputStream(), phone.getOutputStream(), scenario, width, height) { index, jpeg ->
                    folder?.resolve("frame-%03d.jpg".format(index))?.writeBytes(jpeg)
                }
                runCatching { car.run(frames) }
                    .onSuccess { println("Done, $it frames received.") }
                    .onFailure { println("Ended: ${it.message}") }
            }
        }
    }
}

private fun options(args: List<String>): Map<String, String> = args.chunked(2).associate { pair ->
    if (pair.size != 2 || !pair[0].startsWith("--")) fail()
    pair[0].removePrefix("--") to pair[1]
}

private fun fail(): Nothing {
    System.err.println(usage)
    exitProcess(2)
}
