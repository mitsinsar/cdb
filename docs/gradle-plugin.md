[Docs](README.md) › Gradle plugin

# Gradle plugin

The Gradle plugin `dev.cdb` loads the cdb agent into your app whenever you run `./gradlew run`. It is the easiest way to have cdb available while you develop.

## Apply it

The plugin lives in this repository, in the `gradle-plugin` module, and is not published yet. Include this repository's build in your app's `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("/path/to/cdb")
}
```

This needs Gradle 9.3 or newer in the app's build: `includeBuild` makes the app's Gradle configure cdb's whole build, and cdb's build uses the Shadow plugin 9.6.1, which fails to configure on Gradle 9.0 and older (9.1 and 9.2 were not tried). The plugin itself works from Gradle 8.9 once it is published (see [Compatibility](#compatibility)).

Then apply the plugin in the app's `build.gradle.kts`:

```kotlin
plugins {
    id("dev.cdb")
}
```

That is all. Run the app as usual and check that cdb sees it:

```bash
./gradlew run
cdb devices
```

## Configure it

The plugin adds a `cdb { }` block. Both settings are optional:

```kotlin
cdb {
    enabled = false      // default: the Gradle property cdb.enabled, else true
    appName = "MyApp"    // default: not set, so the agent names the app from its main class
}
```

| Property | Type | Meaning | Default |
| --- | --- | --- | --- |
| `enabled` | `Property<Boolean>` | When false, `run` gets no agent | The Gradle property `cdb.enabled`, else `true` |
| `appName` | `Property<String>` | The name the app shows in `cdb devices` (sets `cdb.name`) | Not set: the agent uses the main class's simple name |

`enabled = false` written as an assignment needs Gradle 8.2 or newer. On older Gradle write `enabled.set(false)`.

To turn the agent off for one run without editing the build:

```bash
./gradlew run -Pcdb.enabled=false
```

## What it changes

- **The `run` task, and only that.** Every `JavaExec` task named `run` gets the agent, however it was created and whichever plugin was applied first. That covers the `application` plugin's `run`, and Compose's `run` when the build configures `compose.desktop.application`.
- **JVM arguments added to `run`:**
  - `-javaagent:<project>/build/cdb/cdb-agent.jar`
  - `-Dcdb.name=<appName>`, when `appName` is set
  - `-Dcdb.home=<CDB_HOME>`, when the environment variable `CDB_HOME` is set for the Gradle invocation, so the app writes its port file where the CLI looks
- **One task, `cdbAgentJar`.** It copies the agent bundled inside the plugin to `build/cdb/cdb-agent.jar` before `run`, writing only when the bytes differ. The agent always comes from the same build as the plugin, so their versions match.
- **Configuration cache.** The arguments are declared as task inputs, and `CDB_HOME` is read through Gradle's providers, so `run` stays compatible with the configuration cache.

## What it never touches

Release and packaging tasks never get the agent, and there is no switch to change that: `runRelease`, `runDistributable`, `createDistributable`, every `package*` task, and any other task not named `run`. Packaged runtimes usually lack `java.instrument`, and a release build should not carry a debugging agent.

To drive a release build, run its jar with [`cdb launch --jar`](commands/apps-and-lifecycle.md#cdb-launch), or [`cdb attach`](commands/apps-and-lifecycle.md#cdb-attach) to it. A custom `JavaExec` task with another name needs `-javaagent` added by hand (see [Getting started](getting-started.md#d--javaagent-by-hand)).

## Things to know

- An app started by the plugin cannot be restarted with `cdb restart`, since cdb did not start it. Run `./gradlew run` again.
- Its logs come from the agent, from the first `cdb logcat` on. Start-up output is in Gradle's console.
- The project path and `CDB_HOME` must not contain `=`, which the JVM reads as the start of the agent's options. The plugin stops the build with a message saying so.
- The plugin is written in Java and brings no Kotlin standard library or other dependency into your build.

## Compatibility

The plugin uses only Gradle API available since Gradle 7.3. Its automated tests use Gradle 9.9.3 only, through Gradle TestKit, with a plain `run` task that stands in for Compose's.

Checked by hand:

- **Through `includeBuild`** (the only way to apply it until it is published): Gradle 9.3.1 to 9.9.3 work. Gradle 8.9 to 9.0 fail while configuring cdb's own build, because of the Shadow plugin cdb's build uses.
- **The plugin jar on its own**, as a published plugin will be used: Gradle 8.9 to 9.0 work, with Compose 1.5.12 and 1.12.2 apps.
- Compose's own `run` task from `compose.desktop.application` works, with and without the configuration cache.

Next: [Troubleshooting](troubleshooting.md)
