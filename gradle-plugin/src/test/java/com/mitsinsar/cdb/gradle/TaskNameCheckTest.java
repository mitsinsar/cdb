package com.mitsinsar.cdb.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mitsinsar.cdb.gradle.TaskNameCheck.TaskKind;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TaskNameCheckTest {
    private static final String PROJECT_PATH = ":app";

    @Test
    @DisplayName("refuses runRelease")
    void refusesRunRelease() {
        Optional<String> refusal = TaskNameCheck.refusalOf("runRelease", TaskKind.JAVA_EXEC, PROJECT_PATH);

        String expected = "cdb { taskNames } names runRelease, a release or packaging task. cdb never adds its agent "
                + "to those; run the release jar with cdb launch --jar, or cdb attach to it.";
        assertEquals(Optional.of(expected), refusal);
    }

    @Test
    @DisplayName("refuses a package task")
    void refusesAPackageTask() {
        Optional<String> refusal = TaskNameCheck.refusalOf("packageDmg", TaskKind.OTHER, PROJECT_PATH);

        String expected = "cdb { taskNames } names packageDmg, a release or packaging task. cdb never adds its agent "
                + "to those; run the release jar with cdb launch --jar, or cdb attach to it.";
        assertEquals(Optional.of(expected), refusal);
    }

    @Test
    @DisplayName("refuses a task that is not JavaExec")
    void refusesATaskThatIsNotJavaExec() {
        Optional<String> refusal = TaskNameCheck.refusalOf("runHot", TaskKind.OTHER, PROJECT_PATH);

        String expected = "cdb { taskNames } names runHot, which is not a JavaExec task, "
                + "so cdb cannot add a -javaagent argument to it.";
        assertEquals(Optional.of(expected), refusal);
    }

    @Test
    @DisplayName("refuses a missing task")
    void refusesAMissingTask() {
        Optional<String> refusal = TaskNameCheck.refusalOf("runDemo", TaskKind.MISSING, PROJECT_PATH);

        assertEquals(Optional.of("cdb { taskNames } names runDemo, but project :app has no task by that name."), refusal);
    }

    @Test
    @DisplayName("accepts a JavaExec task")
    void acceptsAJavaExecTask() {
        Optional<String> refusal = TaskNameCheck.refusalOf("runDemo", TaskKind.JAVA_EXEC, PROJECT_PATH);

        assertEquals(Optional.empty(), refusal);
    }
}
