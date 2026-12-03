[Docs](README.md) › Gradle plugin

# Gradle plugin

The Gradle plugin `com.mitsinsar.cdb` loads the cdb agent into your app whenever you run `./gradlew run`, or another `JavaExec` task you list. It is the easiest way to have cdb available while you develop.

## Apply it

The plugin lives in this repository, in the `gradle-plugin` module. It will be published to the Gradle Plugin Portal as the plugin id `com.mitsinsar.cdb` (artifact `com.mitsinsar:cdb-gradle-plugin`); once it is, apply it with a version and no repository entry, since Gradle looks in the Plugin Portal by default:

```kotlin
plugins {
    id("com.mitsinsar.cdb") version "<version>"
}
```

It is not published yet. Until then, include this repository's build in your app's `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("/path/to/cdb")
}
```

This needs Gradle 9.3 or newer in the app's build: `includeBuild` makes the app's Gradle configure cdb's whole build, and cdb's build uses the Shadow plugin 9.6.1, which fails to configure on Gradle 9.0 and older (9.1 and 9.2 were not tried). The plugin itself works from Gradle 8.9 once it is published (see [Compatibility](#compatibility)).

Then apply the plugin in the app's `build.gradle.kts`:

```kotlin
plugins {
    id("com.mitsinsar.cdb")
}
```

That is all. Run the app as usual and check that cdb sees it:

```bash
./gradlew run
cdb devices
```

## Configure it

The plugin adds a `cdb { }` block. Every setting is optional:

```kotlin
cdb {
    enabled = false                       // default: the Gradle property cdb.enabled, else true
    appName = "MyApp"                     // default: not set, so the agent names the app from its main class
    taskNames = setOf("run", "runDemo")   // default: the Gradle property cdb.taskNames, else setOf("run")
}
```

| Property | Type | Meaning | Default |
| --- | --- | --- | --- |
| `enabled` | `Property<Boolean>` | When false, no listed task gets the agent | The Gradle property `cdb.enabled`, else `true` |
| `appName` | `Property<String>` | The name the app shows in `cdb devices` (sets `cdb.name`) | Not set: the agent uses the main class's simple name |
| `taskNames` | `SetProperty<String>` | The `JavaExec` tasks that get the agent | The Gradle property `cdb.taskNames` (comma-separated, for example `-Pcdb.taskNames=runDemo`), else `["run"]` |

`enabled = false` and `taskNames = setOf(…)` written as assignments need Gradle 8.2 or newer. On older Gradle write `enabled.set(false)` and `taskNames.set(setOf(…))`. In the Groovy DSL, `taskNames = ['run', 'runDemo']` works too.

### Which tasks: `taskNames`

Every `JavaExec` task whose name is in `taskNames` gets the agent, exactly as `run` does. List `run` too if you still want it: the list replaces the default. The list is checked once every project is evaluated (after Compose has registered its own tasks), and the build fails at configuration when:

| A listed name | Message |
| --- | --- |
| is a release or packaging task: `runRelease`, `runDistributable`, `runReleaseDistributable`, `createDistributable`, `createReleaseDistributable`, or any name starting with `package` | `cdb { taskNames } names runRelease, a release or packaging task. cdb never adds its agent to those; run the release jar with cdb launch --jar, or cdb attach to it.` |
| has no task in the project | `cdb { taskNames } names runDemo, but project :app has no task by that name.` |
| is a task that is not a `JavaExec` | `cdb { taskNames } names runHot, which is not a JavaExec task, so cdb cannot add a -javaagent argument to it.` |

The release check comes first, so a release name is refused even when the project has no such task. The check runs whether or not `enabled` is true, so a typo fails at once.

Set `taskNames` before you create a listed task. A `JavaExec` task is matched against the list when it is created or realized, so the plugin fixes the list the first time it is read; any `JavaExec` task created or realized before the `cdb { }` block, listed or not (Groovy's `tasks.create('runDemo', JavaExec)`, or a `tasks.withType(JavaExec) { … }` that realizes `run`), fixes the list at the default, and the later `taskNames = …` then fails the build with Gradle's `The value for extension 'cdb' property 'taskNames' is final and cannot be changed any further.` Move the `cdb { }` block up, or create the task with `tasks.register`.

**Compose Hot Reload.** Compose 1.12.2 registers a `runHot` task itself. It is a `ComposeHotRun` task, not a `JavaExec`, so `taskNames` cannot name it: listing it fails with the "not a JavaExec task" message above. To drive an app started by Hot Reload, start it as usual and [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach) to it. That has not been tried: Hot Reload's runtime was not in the offline Gradle cache when it was checked, only its Gradle plugin.

To turn the agent off for one run without editing the build:

```bash
./gradlew run -Pcdb.enabled=false
```

## What it changes

- **The listed tasks, and only those.** Every `JavaExec` task whose name is in `taskNames` (by default only `run`) gets the agent, whichever plugin was applied first. That covers the `application` plugin's `run`, Compose's `run` when the build configures `compose.desktop.application`, and a `JavaExec` task of your own that you list.
- **JVM arguments added to each listed task:**
  - `-javaagent:<project>/build/cdb/cdb-agent.jar`
  - `-Dcdb.name=<appName>`, when `appName` is set
  - `-Dcdb.home=<CDB_HOME>`, when the environment variable `CDB_HOME` is set for the Gradle invocation, so the app writes its port file where the CLI looks
- **One task, `cdbAgentJar`.** It copies the agent bundled inside the plugin to `build/cdb/cdb-agent.jar` before a listed task runs, writing only when the bytes differ. The agent always comes from the same build as the plugin, so their versions match.
- **Configuration cache.** The arguments are declared as task inputs, and `CDB_HOME` is read through Gradle's providers, so the listed tasks stay compatible with the configuration cache.

## What it never touches

Release and packaging tasks never get the agent, and there is no switch to change that: `runRelease`, `runDistributable`, `runReleaseDistributable`, `createDistributable`, `createReleaseDistributable` and every `package*` task. Listing one in `taskNames` fails the build, and the matching skips them even if one were listed. Packaged runtimes usually lack `java.instrument`, and a release build should not carry a debugging agent. Tasks that are not in `taskNames`, and tasks that are not `JavaExec`, are left alone too.

To drive a release build, run its jar with [`cdb launch --jar`](commands/apps-and-lifecycle.md#cdb-launch), or [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach) to it.

## Things to know

- An app started by the plugin cannot be restarted with `cdb restart`, since cdb did not start it. Run `./gradlew run` again. To get an app that can be restarted without changing the build, start it with [`cdb launch --gradle`](commands/apps-and-lifecycle.md#launching-through-gradle).
- Its logs come from the agent, from the first `cdb logcat` on. Start-up output is in Gradle's console.
- The project path and `CDB_HOME` must not contain `=`, which the JVM reads as the start of the agent's options. The plugin stops the build with a message saying so.
- The plugin is written in Java and brings no Kotlin standard library or other dependency into your build.

## Compatibility

The plugin uses only Gradle API available since Gradle 7.3. Its automated tests use Gradle 9.9.3 only, through Gradle TestKit, with a plain `run` task that stands in for Compose's.

Checked by hand:

- **Through `includeBuild`** (the only way to apply it until it is published): Gradle 9.3.1 to 9.9.3 work. Gradle 8.9 to 9.0 fail while configuring cdb's own build, because of the Shadow plugin cdb's build uses.
- **The plugin jar on its own**, as a published plugin will be used: Gradle 8.9 to 9.0 work, with Compose 1.5.12 and 1.12.2 apps.
- Compose's own `run` task from `compose.desktop.application` works, with and without the configuration cache.
- A listed custom `JavaExec` task running a Compose 1.5.12 and a 1.12.2 sample is covered by the integration tests. A listed task in a multi-project build, and Hot Reload, have not been tried.

Next: [Troubleshooting](troubleshooting.md)
