package com.mitsinsar.cdb.gradle;

import java.util.Optional;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.tasks.JavaExec;

final class TaskNameCheck {
    private static final String LISTED = "cdb { taskNames } names ";

    enum TaskKind { MISSING, JAVA_EXEC, OTHER }

    private TaskNameCheck() {
    }

    static boolean isReleaseTask(String name) {
        return CdbPlugin.RELEASE_TASK_NAMES.contains(name) || name.startsWith(CdbPlugin.PACKAGE_TASK_PREFIX);
    }

    static Optional<String> refusalOf(String name, TaskKind kind, String projectPath) {
        if (isReleaseTask(name)) {
            return Optional.of(LISTED + name + ", a release or packaging task. cdb never adds its agent to those; "
                    + "run the release jar with cdb launch --jar, or cdb attach to it.");
        }
        if (kind == TaskKind.MISSING) {
            return Optional.of(LISTED + name + ", but project " + projectPath + " has no task by that name.");
        }
        if (kind == TaskKind.OTHER) {
            return Optional.of(LISTED + name + ", which is not a JavaExec task, "
                    + "so cdb cannot add a -javaagent argument to it.");
        }
        return Optional.empty();
    }

    static void checkListedTasks(Project project, Iterable<String> names) {
        for (String name : names) {
            TaskKind kind = kindOf(project.getTasks().findByName(name));
            Optional<String> refusal = refusalOf(name, kind, project.getPath());
            if (refusal.isPresent()) {
                throw new GradleException(refusal.get());
            }
        }
    }

    private static TaskKind kindOf(Task task) {
        if (task == null) {
            return TaskKind.MISSING;
        }
        if (task instanceof JavaExec) {
            return TaskKind.JAVA_EXEC;
        }
        return TaskKind.OTHER;
    }
}
