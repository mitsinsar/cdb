package dev.cdb.integration

import dev.cdb.cli.client.AgentClient
import dev.cdb.cli.discovery.AppDirectory
import dev.cdb.cli.discovery.isProcessAlive
import dev.cdb.protocol.discovery.PortFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

const val STARTUP_TIMEOUT_MS = 30_000L
private const val EXIT_TIMEOUT_MS = 10_000L
private const val POLL_INTERVAL_MS = 50L
private const val STDERR_TAIL_LINES = 40
private const val SAMPLE_MAIN_CLASS = "dev.cdb.sample.SampleAppKt"
private const val STDERR_FILE_NAME = "sample-app.stderr"

class SampleAppProcess private constructor(
    private val process: Process,
    val portFile: PortFile,
) : AutoCloseable {
    val client: AgentClient = AgentClient(portFile)

    override fun close() {
        client.close()
        stop(process)
    }

    companion object {
        fun start(
            sample: SampleAppBuild,
            cdbHome: Path,
            systemProperties: Map<String, String> = emptyMap(),
        ): SampleAppProcess {
            val stderrFile = cdbHome.resolve(STDERR_FILE_NAME)
            val process = launch(LaunchCommand(sample, cdbHome, systemProperties), stderrFile)
            val portFile = awaitPortFile(process, cdbHome)
            if (portFile == null) {
                stop(process)
                error("Sample app on $sample wrote no port file. Stderr:\n${readTail(stderrFile)}")
            }
            return SampleAppProcess(process, portFile)
        }

        private fun launch(
            command: LaunchCommand,
            stderrFile: Path,
        ): Process =
            ProcessBuilder(command.arguments())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(stderrFile.toFile())
                .start()

        private fun awaitPortFile(
            process: Process,
            cdbHome: Path,
        ): PortFile? {
            val appDirectory = AppDirectory(cdbHome, ::isProcessAlive)
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STARTUP_TIMEOUT_MS)
            while (process.isAlive && System.nanoTime() < deadline) {
                val portFile = appDirectory.readLiveApps().firstOrNull { app -> app.pid == process.pid() }
                if (portFile != null) return portFile
                Thread.sleep(POLL_INTERVAL_MS)
            }
            return null
        }

        private fun stop(process: Process) {
            process.descendants().forEach(ProcessHandle::destroy)
            process.destroy()
            if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
            process.descendants().forEach(ProcessHandle::destroyForcibly)
            process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }

        private fun readTail(file: Path): String {
            if (!Files.exists(file)) return ""
            return Files.readAllLines(file).takeLast(STDERR_TAIL_LINES).joinToString("\n")
        }
    }

    private data class LaunchCommand(
        val sample: SampleAppBuild,
        val cdbHome: Path,
        val systemProperties: Map<String, String>,
    ) {
        fun arguments(): List<String> =
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-javaagent:${System.getProperty("cdb.agentJar")}",
                "-Dcdb.home=$cdbHome",
                "-Dapple.awt.UIElement=true",
            ) + systemProperties.map { (name, value) -> "-D$name=$value" } +
                listOf("-cp", sample.classpath, SAMPLE_MAIN_CLASS)
    }
}
