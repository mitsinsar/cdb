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
private const val STDERR_TAIL_LINES = 40
private const val SAMPLE_MAIN_CLASS = "dev.cdb.sample.SampleAppKt"
private const val STDERR_FILE_NAME = "sample-app.stderr"
private const val STDOUT_FILE_NAME = "sample-app.stdout"
private const val READY_LINE = "cdb-sample: ready"

data class SampleAppOptions(
    val systemProperties: Map<String, String> = emptyMap(),
    val jvmArguments: List<String> = emptyList(),
)

class SampleAppProcess private constructor(
    private val process: Process,
    private val cdbHome: Path,
    val portFile: PortFile,
) : AutoCloseable {
    val client: AgentClient = AgentClient(portFile)
    val stdoutFile: Path = cdbHome.resolve(STDOUT_FILE_NAME)

    fun awaitReady() {
        val isReady = awaitCondition(STARTUP_TIMEOUT_MS, keepWaiting = process::isAlive) { hasReadyLine(stdoutFile) }
        check(isReady) {
            "Sample app printed no \"$READY_LINE\" within $STARTUP_TIMEOUT_MS ms. " +
                "Stderr:\n${readTail(cdbHome.resolve(STDERR_FILE_NAME))}"
        }
    }

    override fun close() {
        client.close()
        stop(process)
    }

    companion object {
        fun start(
            sample: SampleAppBuild,
            cdbHome: Path,
            options: SampleAppOptions = SampleAppOptions(),
        ): SampleAppProcess {
            val process = launch(LaunchCommand(sample, cdbHome, options))
            val portFile = awaitPortFile(process, cdbHome)
            if (portFile == null) {
                stop(process)
                error(
                    "Sample app on $sample wrote no port file. Stderr:\n${readTail(cdbHome.resolve(STDERR_FILE_NAME))}",
                )
            }
            return SampleAppProcess(process, cdbHome, portFile)
        }

        private fun launch(command: LaunchCommand): Process =
            ProcessBuilder(command.arguments())
                .redirectOutput(command.cdbHome.resolve(STDOUT_FILE_NAME).toFile())
                .redirectError(command.cdbHome.resolve(STDERR_FILE_NAME).toFile())
                .start()

        private fun awaitPortFile(
            process: Process,
            cdbHome: Path,
        ): PortFile? {
            val appDirectory = AppDirectory(cdbHome, ::isProcessAlive, System.err::println)
            return awaitValue(STARTUP_TIMEOUT_MS, keepWaiting = process::isAlive) {
                appDirectory.readLiveApps().firstOrNull { app -> app.pid == process.pid() }
            }
        }

        private fun stop(process: Process) {
            process.descendants().forEach(ProcessHandle::destroy)
            process.destroy()
            if (process.waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)) return
            process.descendants().forEach(ProcessHandle::destroyForcibly)
            process.destroyForcibly().waitFor(EXIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        }

        private fun hasReadyLine(stdoutFile: Path): Boolean =
            Files.exists(stdoutFile) && Files.readAllLines(stdoutFile).contains(READY_LINE)

        private fun readTail(file: Path): String {
            if (!Files.exists(file)) return ""
            return Files.readAllLines(file).takeLast(STDERR_TAIL_LINES).joinToString("\n")
        }
    }

    private data class LaunchCommand(
        val sample: SampleAppBuild,
        val cdbHome: Path,
        val options: SampleAppOptions,
    ) {
        fun arguments(): List<String> =
            listOf(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-javaagent:${System.getProperty("cdb.agentJar")}",
                "-Dcdb.home=$cdbHome",
            ) + hiddenSampleJvmArguments + options.jvmArguments + systemPropertyArguments() +
                listOf("-cp", sample.classpath, SAMPLE_MAIN_CLASS)

        private fun systemPropertyArguments(): List<String> =
            options.systemProperties.map { (name, value) -> "-D$name=$value" }
    }
}
