package com.mitsinsar.cdb.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mitsinsar.cdb.protocol.DecodeResult;
import com.mitsinsar.cdb.protocol.discovery.PortFile;
import com.mitsinsar.cdb.protocol.discovery.PortFileCodec;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CdbPluginTest {
    private static final String AGENT_ARGUMENT = "-javaagent:";
    private static final String DEMO_TASK = "runDemo";
    private static final String TASK_NAMES_PROPERTY = "-Pcdb.taskNames=runDemo";
    private static final String LISTING_DEMO = "cdb {\n    taskNames = ['run', 'runDemo']\n}\n";
    private static final String AGENT_JAR_IN_PROJECT = String.join(File.separator, "build", "cdb", "cdb-agent.jar");

    @TempDir
    Path projectDirectory;

    @TempDir
    Path cdbHome;

    private ThrowawayBuild build() {
        return new ThrowawayBuild(projectDirectory, cdbHome);
    }

    @Test
    @DisplayName("adds the agent to the run task")
    void addsTheAgentToTheRunTask() {
        BuildResult result = build().writeGroovyBuild("").run("run");

        List<String> agentArguments = linesWithPrefix(result, "arg: " + AGENT_ARGUMENT);
        assertEquals(1, agentArguments.size());
        assertTrue(agentArguments.get(0).endsWith(AGENT_JAR_IN_PROJECT), agentArguments.get(0));
        assertTrue(hasLine(result, "arg: -Dcdb.home=" + cdbHome));
        assertEquals("Probe", portFileOf(result).getName());
    }

    @Test
    @DisplayName("adds the agent to the application plugin's run task")
    void addsTheAgentToTheApplicationPluginsRunTask() {
        String script = "plugins {\n    id 'application'\n    id 'com.mitsinsar.cdb'\n}\napplication {\n    mainClass = 'Probe'\n}\n";

        BuildResult result = build().writeBuildScript("build.gradle", script).run("run");

        assertEquals("Probe", portFileOf(result).getName());
    }

    @Test
    @DisplayName("names the app when the extension sets a name")
    void namesTheAppWhenTheExtensionSetsAName() {
        BuildResult result = build().writeGroovyBuild("cdb {\n    appName = 'Notes'\n}\n").run("run");

        assertTrue(hasLine(result, "arg: -Dcdb.name=Notes"));
        assertEquals("Notes", portFileOf(result).getName());
    }

    @Test
    @DisplayName("leaves run alone when the extension turns the agent off")
    void leavesRunAloneWhenTheExtensionTurnsTheAgentOff() {
        BuildResult result = build().writeGroovyBuild("cdb {\n    enabled = false\n}\n").run("run");

        assertHasNoAgent(result);
    }

    @Test
    @DisplayName("leaves run alone when cdb.enabled is false")
    void leavesRunAloneWhenCdbEnabledIsFalse() {
        BuildResult result = build().writeGroovyBuild("").run("run", "-Pcdb.enabled=false");

        assertHasNoAgent(result);
    }

    @Test
    @DisplayName("leaves other JavaExec tasks alone")
    void leavesOtherJavaExecTasksAlone() {
        String otherTask =
                "tasks.register('runRelease', JavaExec) {\n    classpath = sourceSets.main.runtimeClasspath\n    mainClass = 'Probe'\n}\n";

        BuildResult result = build().writeGroovyBuild(otherTask).run("runRelease");

        assertHasNoAgent(result);
    }

    @Test
    @DisplayName("adds the agent to a listed task")
    void addsTheAgentToAListedTask() {
        String script = LISTING_DEMO + ThrowawayBuild.javaExecTask(DEMO_TASK);

        BuildResult result = build().writeGroovyBuild(script).run(DEMO_TASK);

        assertEquals(1, linesWithPrefix(result, "arg: " + AGENT_ARGUMENT).size());
        assertEquals("Probe", portFileOf(result).getName());
    }

    @Test
    @DisplayName("adds the agent to the tasks named by the cdb.taskNames property")
    void addsTheAgentToTheTasksNamedByTheTaskNamesProperty() {
        String script = ThrowawayBuild.javaExecTask(DEMO_TASK);

        BuildResult demo = build().writeGroovyBuild(script).run(DEMO_TASK, TASK_NAMES_PROPERTY);
        BuildResult run = build().writeGroovyBuild(script).run("run", TASK_NAMES_PROPERTY);

        assertEquals(1, linesWithPrefix(demo, "arg: " + AGENT_ARGUMENT).size());
        assertHasNoAgent(run);
    }

    @Test
    @DisplayName("prefers taskNames from the build over the cdb.taskNames property")
    void prefersTaskNamesFromTheBuildOverTheTaskNamesProperty() {
        String script = "cdb {\n    taskNames = ['run']\n}\n" + ThrowawayBuild.javaExecTask(DEMO_TASK);

        BuildResult demo = build().writeGroovyBuild(script).run(DEMO_TASK, TASK_NAMES_PROPERTY);
        BuildResult run = build().writeGroovyBuild(script).run("run", TASK_NAMES_PROPERTY);

        assertHasNoAgent(demo);
        assertEquals(1, linesWithPrefix(run, "arg: " + AGENT_ARGUMENT).size());
    }

    @Test
    @DisplayName("leaves an unlisted JavaExec task alone")
    void leavesAnUnlistedJavaExecTaskAlone() {
        BuildResult result = build().writeGroovyBuild(ThrowawayBuild.javaExecTask(DEMO_TASK)).run(DEMO_TASK);

        assertHasNoAgent(result);
    }

    @Test
    @DisplayName("fails when a release task is listed")
    void failsWhenAReleaseTaskIsListed() {
        String script = "cdb {\n    taskNames = ['run', 'runRelease']\n}\n" + ThrowawayBuild.javaExecTask("runRelease");

        BuildResult result = build().writeGroovyBuild(script).runAndFail("run");

        assertTrue(result.getOutput().contains("cdb { taskNames } names runRelease, a release or packaging task."),
                result.getOutput());
    }

    @Test
    @DisplayName("fails when a listed task is missing")
    void failsWhenAListedTaskIsMissing() {
        BuildResult result = build().writeGroovyBuild(LISTING_DEMO).runAndFail("run");

        assertTrue(result.getOutput().contains("cdb { taskNames } names runDemo, but project : has no task by that name."),
                result.getOutput());
    }

    @Test
    @DisplayName("fails when a listed task is not JavaExec")
    void failsWhenAListedTaskIsNotJavaExec() {
        String script = LISTING_DEMO + "tasks.register('runDemo')\n";

        BuildResult result = build().writeGroovyBuild(script).runAndFail("run");

        assertTrue(result.getOutput().contains("cdb { taskNames } names runDemo, which is not a JavaExec task"),
                result.getOutput());
    }

    @Test
    @DisplayName("fails when taskNames is set after a task it lists was created")
    void failsWhenTaskNamesIsSetAfterATaskItListsWasCreated() {
        String eagerTask = "tasks.create('runDemo', JavaExec) {\n"
                + "    classpath = sourceSets.main.runtimeClasspath\n    mainClass = 'Probe'\n}\n";

        BuildResult result = build().writeGroovyBuild(eagerTask + LISTING_DEMO).runAndFail(DEMO_TASK);

        assertTrue(result.getOutput().contains("property 'taskNames' is final"), result.getOutput());
    }

    @Test
    @DisplayName("works with the configuration cache for a listed task")
    void worksWithTheConfigurationCacheForAListedTask() {
        ThrowawayBuild build = build().writeGroovyBuild(LISTING_DEMO + ThrowawayBuild.javaExecTask(DEMO_TASK));

        BuildResult first = build.run(DEMO_TASK, "--configuration-cache");
        BuildResult second = build.run(DEMO_TASK, "--configuration-cache");

        assertTrue(second.getOutput().contains("Reusing configuration cache"), second.getOutput());
        assertFalse(linesWithPrefix(first, "arg: " + AGENT_ARGUMENT).isEmpty());
        assertFalse(linesWithPrefix(second, "arg: " + AGENT_ARGUMENT).isEmpty());
    }

    @Test
    @DisplayName("leaves out cdb.home when CDB_HOME is not set")
    void leavesOutCdbHomeWhenCdbHomeIsNotSet() {
        String isolatedHome = "tasks.named('run') {\n    jvmArgs('-Duser.home=" + groovyStringContent(cdbHome) + "')\n}\n";

        BuildResult result = build().writeGroovyBuild(isolatedHome).runWithoutCdbHome("run");

        assertEquals(1, linesWithPrefix(result, "arg: " + AGENT_ARGUMENT).size());
        assertTrue(linesWithPrefix(result, "arg: -Dcdb.home=").isEmpty());
    }

    @Test
    @DisplayName("works with the configuration cache")
    void worksWithTheConfigurationCache() {
        ThrowawayBuild build = build().writeGroovyBuild("");

        BuildResult first = build.run("run", "--configuration-cache");
        BuildResult second = build.run("run", "--configuration-cache");

        assertTrue(second.getOutput().contains("Reusing configuration cache"), second.getOutput());
        assertFalse(linesWithPrefix(first, "arg: " + AGENT_ARGUMENT).isEmpty());
        assertFalse(linesWithPrefix(second, "arg: " + AGENT_ARGUMENT).isEmpty());
    }

    @Test
    @DisplayName("turns off from the Kotlin DSL")
    void turnsOffFromTheKotlinDsl() {
        String script = String.join(
                "\n",
                "plugins {",
                "    java",
                "    id(\"com.mitsinsar.cdb\")",
                "}",
                "cdb {",
                "    enabled = false",
                "}",
                "tasks.register<JavaExec>(\"run\") {",
                "    classpath = sourceSets.main.get().runtimeClasspath",
                "    mainClass = \"Probe\"",
                "}",
                "");

        BuildResult result = build().writeBuildScript("build.gradle.kts", script).run("run");

        assertHasNoAgent(result);
    }

    @Test
    @DisplayName("refuses a project path with an equals sign")
    void refusesAProjectPathWithAnEqualsSign() throws IOException {
        Path equalsDirectory = Files.createDirectory(projectDirectory.resolve("with=equals"));

        BuildResult result = new ThrowawayBuild(equalsDirectory, cdbHome).writeGroovyBuild("").runAndFail("run");

        assertTrue(result.getOutput().contains("The agent jar path ") && result.getOutput().contains("with=equals" + File.separator + "build"), result.getOutput());
        assertTrue(result.getOutput().contains("enabled = false"), result.getOutput());
    }

    @Test
    @DisplayName("refuses a cdb home with an equals sign")
    void refusesACdbHomeWithAnEqualsSign() throws IOException {
        Path equalsHome = Files.createDirectory(cdbHome.resolve("with=equals"));

        BuildResult result = new ThrowawayBuild(projectDirectory, equalsHome).writeGroovyBuild("").runAndFail("run");

        assertTrue(result.getOutput().contains("The CDB_HOME path ") && result.getOutput().contains("with=equals"), result.getOutput());
    }

    // A Windows path's backslashes start escape sequences inside a Groovy string.
    private static String groovyStringContent(Path path) {
        return path.toString().replace("\\", "\\\\");
    }

    private static void assertHasNoAgent(BuildResult result) {
        assertTrue(linesWithPrefix(result, ThrowawayBuild.ARGUMENT_PREFIX + AGENT_ARGUMENT).isEmpty());
        assertTrue(linesWithPrefix(result, ThrowawayBuild.PORT_FILE_PREFIX).isEmpty());
    }

    private static boolean hasLine(BuildResult result, String line) {
        return result.getOutput().lines().anyMatch(line::equals);
    }

    private static List<String> linesWithPrefix(BuildResult result, String prefix) {
        return result.getOutput().lines().filter(line -> line.startsWith(prefix)).collect(Collectors.toList());
    }

    private static PortFile portFileOf(BuildResult result) {
        List<String> lines = linesWithPrefix(result, ThrowawayBuild.PORT_FILE_PREFIX);
        assertEquals(1, lines.size(), result.getOutput());
        String text = lines.get(0).substring(ThrowawayBuild.PORT_FILE_PREFIX.length());
        DecodeResult<PortFile> decoded = PortFileCodec.INSTANCE.decode(text);
        assertTrue(decoded instanceof DecodeResult.Decoded, decoded.toString());
        return ((DecodeResult.Decoded<PortFile>) decoded).getValue();
    }
}
