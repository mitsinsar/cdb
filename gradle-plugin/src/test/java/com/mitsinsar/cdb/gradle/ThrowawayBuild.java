package com.mitsinsar.cdb.gradle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;

final class ThrowawayBuild {
    static final String ARGUMENT_PREFIX = "arg: ";
    static final String PORT_FILE_PREFIX = "portfile: ";
    static final String CDB_HOME_VARIABLE = "CDB_HOME";

    static final String PLUGINS = "plugins {\n    id 'java'\n    id 'com.mitsinsar.cdb'\n}\n";
    static final String RUN_TASK = javaExecTask("run");

    private static final String PROBE_SOURCE = String.join(
            "\n",
            "import java.lang.management.ManagementFactory;",
            "import java.nio.file.Files;",
            "import java.nio.file.Path;",
            "",
            "public class Probe {",
            "    public static void main(String[] arguments) throws Exception {",
            "        for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {",
            "            System.out.println(\"arg: \" + argument);",
            "        }",
            "        String home = System.getProperty(\"cdb.home\", System.getProperty(\"user.home\") + \"/.cdb\");",
            "        Path portFile = Path.of(home, \"apps\", ProcessHandle.current().pid() + \".json\");",
            "        if (Files.exists(portFile)) {",
            "            System.out.println(\"portfile: \" + Files.readString(portFile).replace(\"\\n\", \" \"));",
            "        }",
            "    }",
            "}",
            "");

    static String javaExecTask(String name) {
        return "tasks.register('" + name + "', JavaExec) {\n"
                + "    classpath = sourceSets.main.runtimeClasspath\n    mainClass = 'Probe'\n}\n";
    }

    private final Path projectDirectory;
    private final Path cdbHome;

    ThrowawayBuild(Path projectDirectory, Path cdbHome) {
        this.projectDirectory = projectDirectory;
        this.cdbHome = cdbHome;
    }

    Path cdbHome() {
        return cdbHome;
    }

    ThrowawayBuild writeBuildScript(String fileName, String content) {
        write(projectDirectory.resolve(fileName), content);
        write(projectDirectory.resolve("settings.gradle"), "rootProject.name = 'throwaway'\n");
        write(projectDirectory.resolve("gradle.properties"), "org.gradle.daemon=false\n");
        write(projectDirectory.resolve("src/main/java/Probe.java"), PROBE_SOURCE);
        return this;
    }

    ThrowawayBuild writeGroovyBuild(String extraScript) {
        return writeBuildScript("build.gradle", PLUGINS + RUN_TASK + extraScript);
    }

    BuildResult run(String... arguments) {
        return runner(environmentWithCdbHome(), arguments).build();
    }

    BuildResult runAndFail(String... arguments) {
        return runner(environmentWithCdbHome(), arguments).buildAndFail();
    }

    BuildResult runWithoutCdbHome(String... arguments) {
        Map<String, String> environment = new HashMap<>(System.getenv());
        environment.remove(CDB_HOME_VARIABLE);
        return runner(environment, arguments).build();
    }

    private Map<String, String> environmentWithCdbHome() {
        Map<String, String> environment = new HashMap<>(System.getenv());
        environment.put(CDB_HOME_VARIABLE, cdbHome.toString());
        return environment;
    }

    private GradleRunner runner(Map<String, String> environment, String... arguments) {
        List<String> allArguments = new ArrayList<>(List.of(arguments));
        allArguments.add("--offline");
        return GradleRunner.create()
                .withProjectDir(projectDirectory.toFile())
                .withPluginClasspath()
                .withEnvironment(environment)
                .withArguments(allArguments);
    }

    private static void write(Path file, String content) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
