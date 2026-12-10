[Docs](../README.md) › [Commands](README.md) › Apps and lifecycle

# Apps and lifecycle

Find apps, load the agent, and start, stop and restart them.

- [`cdb devices`](#cdb-devices): list apps that have the agent
- [`cdb info`](#cdb-info): show the app's memory, threads, CPU and Java
- [`cdb launch`](#cdb-launch): start an app with the agent
- [`cdb attach`](#cdb-attach): load the agent into a running app
- [`cdb quit`](#cdb-quit): close the app as a user would
- [`cdb kill`](#cdb-kill): stop the process
- [`cdb restart`](#cdb-restart): stop an app cdb launched and start it again

`quit`, `kill` and `restart` side by side:

| | Goes through | The app's close logic runs | Forces |
| --- | --- | --- | --- |
| `quit` | The app: closes its windows like the close button | Yes, including "Save changes?" | Only with `--force`, and only if the app keeps running |
| `kill` | The OS: SIGTERM, then force after a timeout | No (JVM shutdown hooks do run) | After `--timeout` |
| `restart` | `kill`, then `launch` again | No | After `--stop-timeout` |

---

## `cdb devices`

List running apps that have the cdb agent.

```
cdb devices [--json]
```

```
$ cdb devices
SampleAppKt  pid 59267  1 window  v0.1.0-SNAPSHOT
```

Columns: name, pid, window count, agent version. An app that does not answer in time is still listed, with `? windows` and a warning on stderr. Port files of processes that no longer exist, or whose port refuses connections, are deleted.

`--json` prints a list:

```json
[{"name":"SampleAppKt","pid":59267,"windowCount":1,"agentVersion":"0.1.0-SNAPSHOT"}]
```

`windowCount` is `null` when the app did not answer.

**Exit codes:** 0 at least one app listed; 3 no app is running (`--json` still prints `[]`).

```
No app with the cdb agent is running. Looked in /Users/me/.cdb/apps. Start the app with the cdb agent loaded, or set CDB_HOME if the agent uses another folder.
```

---

## `cdb info`

Show the app's process: memory, threads, CPU, Java and uptime.

```
cdb info [-a <app>] [--threads] [--json]
```

```bash
cdb info
cdb info -a MyApp --threads
cdb info --json
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a`, `--app <app>` | App, by name or pid | the only running app |
| `--threads` | Add a thread dump: each thread's state, lock and top 32 stack frames | off |
| `--json` | Print JSON | text |

It answers "is my app leaking memory or stuck?": run it twice and compare the heap, or add `--threads` to see what the UI thread is waiting on. It takes at least half a second, because the agent measures CPU over 0.5 s before it answers. Nothing is printed to stderr when it succeeds.

```
$ cdb info
App       MyApp (pid 19265), agent 0.1.0-SNAPSHOT
Uptime    7s, since 2026-12-02T21:57:54Z
Java      21.0.11 (JetBrains s.r.o.), OpenJDK 64-Bit Server VM 21.0.11+10-b1163.116
System    Mac OS X 26.6.2 aarch64, 14 processors
Compose   1.12.2, Skiko 0.150.2
Heap      17.8 MiB used, 64.0 MiB committed, 12.0 GiB max
Non-heap  42.7 MiB used, 44.8 MiB committed, no max
Threads   23 live, 20 daemon, 23 peak
CPU       0.2% of one processor over the last 0.5s, 1.4s in total
```

- **Uptime** is the JVM's, with its start time in UTC.
- **Heap** and **Non-heap** use binary units (KiB, MiB, GiB). A max the JVM leaves undefined reads `no max`.
- **CPU** is the recent share of one processor, as `top` shows it, so `250%` means two and a half processors busy. It is measured by the agent over about 0.5 s, so it is a snapshot, not an average. The second figure is all the CPU time the process has used.
- A value the app or platform does not give reads `unknown`.

### Compose version

`Compose` and `Skiko` are read from the names of the jars that hold `ComposeWindow` and Skiko's `Version`, because Compose has no version constant. They read `unknown` when the jar's name has no version: a fat jar, or a jar renamed by a packager. A jar renamed to a misleading version shows that version. The other lines do not depend on it.

### Threads

`--threads` adds one block per thread after an empty line: the event thread first, then the others in the JVM's order.

```
"AWT-EventQueue-0" event thread, waiting on java.util.concurrent.locks.AbstractQueuedSynchronizer$ConditionObject@39d9fbbc
    at java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)
    at java.base@21.0.11/java.util.concurrent.locks.LockSupport.park(LockSupport.java:371)
    ...
"Finalizer" daemon, waiting on java.lang.ref.NativeReferenceQueue$Lock@2f954a04
    at java.base@21.0.11/java.lang.Object.wait0(Native Method)
    ...
"Signal Dispatcher" daemon, runnable
```

A heading is the thread's name, `event thread` or `daemon`, its state (`new`, `runnable`, `blocked`, `waiting`, `timed waiting`, `terminated`, `unknown`), `on <lock>` when it waits for one, and `owned by "<thread>"` when another thread holds that lock. A thread is the event thread when its name starts with `AWT-EventQueue-`. A stack deeper than 32 frames is cut, and the block ends with `(more frames not shown)`. cdb's own threads (`cdb-agent-*`) are listed like any other.

The dump briefly pauses the app's threads. On a sample app with 23 threads the whole command took about 1 s. It lists locks but does not look for deadlock cycles.

### Output

`--json` prints one object. Values the app or platform did not give are `null`, and every field is always present, except `threadDump`, which is there only with `--threads`:

```json
{"name":"MyApp","pid":19265,"agentVersion":"0.1.0-SNAPSHOT","uptimeMs":9281,"startedAt":"2026-12-02T21:57:54Z","java":{"version":"21.0.11","vendor":"JetBrains s.r.o.","vmName":"OpenJDK 64-Bit Server VM","vmVersion":"21.0.11+10-b1163.116","vmVendor":"JetBrains s.r.o."},"system":{"name":"Mac OS X","version":"26.6.2","arch":"aarch64","processors":14},"compose":{"version":"1.12.2","skikoVersion":"0.150.2"},"memory":{"heap":{"usedBytes":18622440,"committedBytes":67108864,"maxBytes":12884901888},"nonHeap":{"usedBytes":45053224,"committedBytes":47251456,"maxBytes":null}},"threads":{"live":23,"daemon":20,"peak":23},"cpu":{"recentPercent":0.3,"sampleMs":506,"totalMs":1482}}
```

JSON uses bytes and milliseconds. `recentPercent` is the share of one processor over `sampleMs` (the sample's real length), to one decimal; `totalMs` is the process's CPU time since it started.

With `--threads`, `threadDump` is an array in the same order as the text:

```json
"threadDump":[{"id":25,"name":"AWT-EventQueue-0","state":"waiting","isDaemon":false,"isEventThread":true,"lock":"java.util.concurrent.locks.AbstractQueuedSynchronizer$ConditionObject@39d9fbbc","lockOwner":null,"frames":["java.base@21.0.11/jdk.internal.misc.Unsafe.park(Native Method)"],"isStackCut":false}]
```

`state` is one of `new`, `runnable`, `blocked`, `waiting`, `timed_waiting`, `terminated`, `unknown`. `lock` and `lockOwner` are `null` when there is none.

### Failures

**Exit codes:** 0 done; 2 bad usage; 3 no app, several apps, the app not reachable, or an agent too old; 4 the agent hit an internal error.

An agent older than this command says so:

```
The agent in MyApp (pid 4812) is older and doesn't support process; relaunch it with cdb launch
```

An app whose Java runtime was trimmed to leave out `java.management` (a packaged app with a `jlink` runtime) cannot be read, and exits 4:

```
This app's Java runtime has no java.management module, so cdb cannot read its memory, threads or CPU. Add the module to the runtime (in Compose's nativeDistributions: modules("java.management")).
```

`cdb info` is also a step in a [`cdb run`](scripting.md) script and a command in `cdb shell`.

---

## `cdb launch`

Start an app with the cdb agent loaded and wait until it is ready.

```
cdb launch --jar <file> [--arg <value>]... [options]
cdb launch --classpath <cp> --main <class> [--arg <value>]... [options]
cdb launch [options] -- <command>...
cdb launch --gradle [--task <name>] [--gradle-arg <arg>]... [options]
cdb launch [--own-runtime | --copy] [options] -- <MyApp.app or app folder>
```

Give exactly one of `--jar`, `--classpath` with `--main`, `--gradle`, a packaged app after `--` (see [Launching a packaged app](#launching-a-packaged-app)), or a command after `--`.

```bash
cdb launch --jar build/compose/jars/MyApp.jar
cdb launch --classpath "lib/*" --main com.example.MainKt --arg --demo
cdb launch --gradle
cdb launch --gradle --task :desktopApp:run --gradle-arg --offline
cdb launch -- ./build/install/MyApp/bin/MyApp
cdb launch -- build/compose/binaries/main/app/MyApp.app
cdb launch --own-runtime -- build/compose/binaries/main/app/MyApp.app
cdb launch -- java -Xmx2g -cp app.jar com.example.MainKt
cdb launch --jar MyApp.jar --env API_URL=http://localhost:8080 --data-dir /tmp/fresh --name MyApp
cdb launch --jar MyApp.jar --locale de-DE --time-zone Asia/Tokyo --scale 1
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `--jar <path>` | Jar to run | |
| `-cp`, `--classpath <cp>` | Classpath to run `--main` from | |
| `--main <class>` | Main class to run from `--classpath` | |
| `--gradle` | Run the Gradle project's task with the agent, through its `gradlew`. See [Launching through Gradle](#launching-through-gradle) | |
| `--task <name>` | `JavaExec` task to run with `--gradle`, as a name or a path such as `:desktopApp:run` | `run` |
| `--gradle-arg <arg>` | Argument passed to Gradle itself, with `--gradle`, such as `--offline`. Repeatable | none |
| `-- <command>...` | Any command: a java command line or the app's start script | |
| `--arg <value>` | Argument passed to the app, with `--jar`, `--main`, `--gradle` or a packaged app. Repeatable | none |
| `--java <path>` | Java executable for `--jar`, `--main` and a packaged app | `$JAVA_HOME/bin/java`, else `java` on `PATH` |
| `--jvm-arg <arg>` | Extra JVM argument. Repeatable | none |
| `--env KEY=VALUE` | Set an environment variable for the app. Repeatable | inherit |
| `--unset-env KEY` | Remove a variable from the app's environment. Repeatable | |
| `--cwd <path>` | Working directory for the app. Relative `--jar`, `--classpath`, `--agent` and `--data-dir` paths are still read from the current one. With `--gradle`, the Gradle project to run instead: the app runs in the task's own working directory, and a relative `--data-dir` is still read from the current one | the current one |
| `--name <text>` | Name the app shows in `cdb devices` (sets `cdb.name`) | the jar or main class name; the bundle's name for a packaged app |
| `--data-dir <path>` | Sets the system property `cdb.dataDir`, for apps that read it | not set |
| `--agent <path>` | Agent jar to load | the one bundled with cdb |
| `--inject javaagent\|env` | How to load the agent: `javaagent` inserts `-javaagent:` after `java`, `env` sets `JDK_JAVA_OPTIONS` | automatic |
| `--until agent\|window` | When the app counts as ready: once its agent is up, or once a window shows | `window` |
| `--timeout <duration>` | How long to wait for the app to be ready | `30s`; with `--gradle`, `5m` |
| `--copy` | Run a packaged app from a copy of its app folder, so rebuilding it in place cannot change the running app. See [Launching a packaged app](#launching-a-packaged-app) | |
| `--own-runtime` | Run a packaged app with its own launcher and runtime, and load the agent after it starts. Needs `java.instrument` in the app's runtime | |
| `--attach` | Stay attached: stream the app's output and exit with its exit code | detached |
| `--log <path>` | File for the app's output | `<cdb home>/logs/<launch id>.log` when detached; none when attached |
| `--keep-on-failure` | Leave the app running when it does not become ready in time | stop it |
| `--locale <tag>` | Language and region for the app, as a language tag such as `de-DE`. `system` means the machine's own. See [Simulating the environment](windows-and-environment.md#simulating-the-environment) | the machine's own |
| `--time-zone <id>` | Time zone for the app, such as `Asia/Tokyo` or `UTC` | the machine's own |
| `--scale <n>` | Display scale the app draws at, from 1 to 4. Whole numbers only on macOS | the machine's own |
| `--json` | Print the result as JSON | |

### How it works

- **Loading the agent.** For `--jar` and `--main`, and for a command after `--` that starts with a `java` executable, cdb adds `-javaagent:` right after `java`. For anything else, such as a start script, it sets `JDK_JAVA_OPTIONS` (adding to any value already there), so whatever `java` the script runs loads the agent. `--inject` overrides the choice. With `env`, every JVM the command starts gets the agent; `launch` reports the first one that becomes ready and names the others on stderr.
- **Ready.** cdb waits for a port file carrying this launch's id. With `--until window` (the default), it also waits until the app's UI has started and a window shows.
- **Detached by default.** The app keeps running after the terminal closes (through `nohup`), and everything it prints goes to the log file from the first byte. Log files are readable only by you.
- **`--attach`** streams the app's output through cdb's stdout and stderr, passes Ctrl-C to the app, and exits with the app's exit code. It cannot be combined with `--json`.
- **Launch records.** Once the app is ready, cdb saves how it was started in `<cdb home>/launches/<launch id>.json`: the arguments as given and the directory cdb ran in, and `locale`, `timeZone` and `scale` as given (`null` when not set; a record written before these fields existed reads them as `null`). Values given with `--env` are never stored, only the variable names (a `--gradle` launch kept by `--keep-on-failure` leaves them in its init script; see below). `cdb restart` and `cdb logcat` read these records.
- **Installers are refused.** A `.dmg`, `.pkg`, `.msi`, `.deb`, `.rpm` or a standalone `.exe` is not an app; install it and give cdb the installed app. A packaged app itself is launched as described next.

### Launching through Gradle

`--gradle` runs your Gradle project's `JavaExec` task with the agent loaded, and changes nothing in the build.

```bash
cdb launch --gradle --cwd ~/code/MyApp
```

- **The project.** `--cwd`, or the current folder. cdb looks for `gradlew` (`gradlew.bat` on Windows) there and in each folder above it, and runs the nearest one with `-p <project> <task>`. A project without a wrapper is refused.
- **The task.** `run` unless `--task` names another, as a task name or a path such as `:desktopApp:run`. A relative path such as `desktopApp:run` is refused; start it with a colon. The task must be a `JavaExec` task.
- **The agent.** cdb gives Gradle an init script that applies its bundled [Gradle plugin](../gradle-plugin.md) to the build for this one run. The script, in `<cdb home>/gradle/`, holds the `--env` and `--jvm-arg` values; cdb deletes it once the app is ready or the launch fails, and keeps it only when `--keep-on-failure` leaves Gradle running. A build that already applies the plugin keeps its own copy, so the task must be listed in its `cdb { taskNames }`. cdb passes `-Pcdb.enabled=true`, so `cdb.enabled=false` in `gradle.properties` does not stop the agent, but `enabled = false` in the build's own `cdb { }` block still does.
- **Release and packaging tasks** (`runRelease`, `package*` and the like) are refused with the plugin's message. Run the release jar with `--jar`, or [`cdb attach`](#cdb-attach) to it.
- **Refused with `--gradle`:** `--jar`, `--classpath`, `--main`, a command after `--`, `--java`, `--inject` and `--agent`. Gradle starts the build's own task, with the build's Java, and the agent comes from the bundled plugin. `--task` and `--gradle-arg` need `--gradle`.
- **The wait.** A build can be slow, so the default `--timeout` is 5 minutes. Gradle's output goes to the log file. If Gradle ends before the app is ready, cdb prints the last lines of that log, which hold Gradle's `What went wrong`.
- **Several apps.** If the build starts more than one app, cdb uses one and warns on stderr: `2 apps came up for this launch: SampleAppKt, OtherAppKt. cdb uses SampleAppKt. Give a task path, such as --task :desktopApp:run, to start one.`
- **`--attach`** exits with Gradle's exit code.
- **`cdb restart`** stops the app and runs Gradle again in the recorded project folder, with the same task and arguments.
- **The Gradle daemon keeps running** after the app stops, as it does for any build. Stop it with `./gradlew --stop`, or start with `--gradle-arg --no-daemon`.

### Launching a packaged app

A packaged app is a `MyApp.app` (macOS), or the app folder that Compose's `createDistributable` writes on Linux and Windows. Give it as the command, alone, with or without `--` before it; the path may also point inside it, such as `MyApp.app/Contents/MacOS/MyApp`. A relative path is read from the current folder, not from `--cwd`, as for `--jar`.

```bash
cdb launch /Applications/MyApp.app
cdb launch -- build/compose/binaries/main/app/MyApp.app
cdb launch --copy MyApp.app
cdb launch --own-runtime MyApp.app
cdb launch --java ~/jdks/jdk-21/bin/java --arg --demo MyApp.app
```

- **A path that is not there.** A command that names a packaged app (ending in `.app`, a path through a `.app` folder, or an `.exe`) that does not exist is refused before anything starts, with exit 2: `No app at /Applications/MyAp.app. Give the path of an installed .app or a createDistributable folder.`

- **On a JDK (the default).** The app's own runtime is usually slimmed and has no `java.instrument`, so cdb reads the launch config in the app folder (`Contents/app/*.cfg` in a `.app`), takes its classpath, main class and JVM options, and runs the app's jars with the agent on a full JDK: `--java`, else `JAVA_HOME`, else `java` on the `PATH`. The `$APPDIR`, `$ROOTDIR` and `$BINDIR` placeholders in the config are filled in. Your `--jvm-arg` values come after the config's options, so yours win. The app shows in `cdb devices` under the bundle's name (`MyApp`), unless `--name` says otherwise.
- **The JDK's version.** cdb compares the JDK with the `JAVA_VERSION` in the app's runtime `release` file and refuses a JDK that is older. When either side cannot be read, cdb says so on stderr and goes ahead.
- **`--own-runtime`.** cdb starts the app's own launcher, as its users do, and loads the agent into it once it is up, the way `cdb attach` does. The runtime must include `java.instrument`, and the JDK that runs cdb must include `jdk.attach`. The JVM is started by the launcher, so `--java`, `--copy`, `--jvm-arg`, `--data-dir`, `--inject`, `--locale`, `--time-zone` and `--scale` are refused. If the launcher exits or the JVM never accepts the agent, cdb prints the end of the log and stops what it started.
- **`--copy`.** (JDK only.) cdb copies the app folder to `<cdb home>/copies/<launch id>/` and runs from there, so rebuilding the app in place does not change the running app. A later `--copy` launch deletes copies that no running app uses and that are older than a minute.
- **Refused with a packaged app:** `--jar`, `--classpath`, `--main`, `--gradle`, `--task`, `--gradle-arg` and `--inject`. cdb runs the app's own jars and main class from its launch config, and chooses how to load the agent itself.
- **Not supported.** A modular app (`app.mainmodule` in the config) is refused; an installer is refused (see above).
- **`cdb restart`** rereads the config from the bundle, so a rebuilt app starts as it is now, and refuses a bundle that is no longer there.

### Output

```
$ cdb launch --classpath "lib/*" --main com.mitsinsar.cdb.sample.SampleAppKt
Launched SampleAppKt (pid 59267). Log: /Users/me/.cdb/logs/f4cd9472-3f91-4fea-9986-219fd92a3035.log
```

The pid is always the app JVM's, not that of a start script. `--json`:

```json
{"name":"SampleAppKt","pid":59267,"launchId":"f4cd9472-3f91-4fea-9986-219fd92a3035","logFile":"/Users/me/.cdb/logs/f4cd9472-3f91-4fea-9986-219fd92a3035.log","agentVersion":"0.1.0-SNAPSHOT"}
```

`logFile` is `null` when there is no log.

### Failures

When the app is not ready in time, or exits early, cdb prints what it reached and the last lines of the app's output on stderr. By default it then stops everything this launch started, so nothing is left half-started; `--keep-on-failure` leaves it running. The same applies if cdb is stopped with Ctrl-C while waiting.

| Case | Message | Exit |
| --- | --- | --- |
| Not ready in time | `The app was not ready within 30s: the agent came up, but the app's UI did not start.` | 1 |
| Exited before ready | `The app exited with code 1 before it was ready.` | 3 |
| Exited before ready, with `java.instrument not found` in the log | `dist/bin/myapp looks like a packaged app. Packaged apps usually ship a runtime without the java.instrument module, so the agent cannot load into them. Launch the packaged app instead, and cdb runs it on a full JDK: cdb launch <MyApp.app or app folder>.` | 3 |
| Exited with 0, no app | `The command exited with code 0 and no app came up within 30s; is another copy already running?` | 1 |
| Installer | `MyApp.dmg is an installer, not an app. Install the app, then give cdb the installed app: cdb launch <MyApp.app or app folder>.` | 2 |
| JDK older than the app | `MyApp was built for Java 21; /usr/lib/jvm/java-17/bin/java is Java 17. Give a newer JDK with --java.` | 2 |
| JDK's version unreadable | `Cannot read which Java java is, so cdb cannot check it runs MyApp, built for Java 21. Going ahead. Give the JDK with --java or set JAVA_HOME to check it.` (stderr; the launch goes on) | |
| Packaged app that is not there | `No app at /Applications/MyAp.app. Give the path of an installed .app or a createDistributable folder.` | 2 |
| Packaged app with another way to start, or `--inject` | `A packaged app cannot be combined with --jar: cdb runs the app's own jars and main class from its launch config.` (names the flag given) | 2 |
| Packaged app with arguments | `Give a packaged app alone in a command after --; pass arguments to the app with --arg.` | 2 |
| No launch config | `/path/MyApp.app looks like a packaged app but has no single launch config (.cfg) in its app folder, or several and none named after the app.` | 2 |
| Modular app | `/path/MyApp.app/Contents/app/MyApp.cfg: This app is a modular app (app.mainmodule), which cdb cannot launch from its jars yet.` | 2 |
| Launch config without a main class | `/path/MyApp.app/Contents/app/MyApp.cfg: The launch config has no app.mainclass, so there is no class to start.` | 2 |
| `--own-runtime` without `java.instrument` | `MyApp's runtime has no java.instrument, so the agent cannot load into it. Run it on a full JDK: drop --own-runtime.` | 2 |
| `--own-runtime` with a JVM flag | `--jvm-arg cannot be combined with --own-runtime: the app's own launcher starts its JVM, and cdb only loads the agent into it afterwards. Drop --jvm-arg, or drop --own-runtime to run the app on a full JDK.` | 2 |
| `--copy` without a packaged app | `--copy copies a packaged app's folder, so it needs a packaged app to launch.` | 2 |
| `--own-runtime` without a packaged app | `--own-runtime starts a packaged app's own launcher, so it needs a packaged app to launch.` | 2 |
| No agent jar | `No agent jar found next to this cdb. Give one with --agent <cdb-agent.jar>, or reinstall cdb.` | 2 |
| `--attach` with `--json` | `--attach streams the app's own output to stdout, so it cannot be combined with --json.` | 2 |
| No target | `Give exactly one of --jar, --classpath with --main, --gradle, or a command after --.` | 2 |
| `--gradle` with another way to start | `--gradle cannot be combined with --jar: Gradle starts the build's own task, with the build's Java and the agent from cdb's bundled Gradle plugin.` | 2 |
| `--task` or `--gradle-arg` without `--gradle` | `Give --task only with --gradle.` (names whichever flag was given, such as `--gradle-arg`) | 2 |
| Relative task path | `--task: "desktopApp:run" is a relative task path. Start it with a colon, as in :desktopApp:run.` | 2 |
| No wrapper | `No gradlew in /Users/me/code or above it. Run cdb launch --gradle in your Gradle project, or give the project with --cwd.` | 2 |
| Gradle failed before the app was ready | `The app exited with code <Gradle's exit code> before it was ready.`, then the last lines of the log | 3 |

**Exit codes:** 0 ready; 1 not ready in time; 2 bad usage; 3 the app exited early or could not be started; 4 agent error. With `--attach`, the app's own exit code.

---

## `cdb attach`

Load the cdb agent into a running app, found by name or pid.

```
cdb attach <app> [--name <text>] [--agent <path>] [--timeout <duration>] [--json]
```

```bash
cdb attach              # no app: lists the JVMs it can attach to
cdb attach SampleAppKt
cdb attach 4812 --json
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `<app>` or `-a <app>` | The JVM to attach to, by name or pid. Give it once | required |
| `--name <text>` | Name the app shows in `cdb devices` | derived from its command, as for `launch` |
| `--agent <path>` | Agent jar to load | the one bundled with cdb |
| `--timeout <duration>` | How long to wait for the attach and for the agent's answer | `15s` |
| `--json` | Print the result as JSON | |

### How it works

- **Finding the JVM.** A pid must belong to a JVM in the JDK's list of running JVMs; any other process is refused before cdb tries to attach, since the JDK's attach signals the process and would end most programs that are not JVMs. A name is matched exactly against the names cdb derives from the JDK's list of running JVMs (the same rule `devices` uses: `SampleAppKt` for `com.mitsinsar.cdb.sample.SampleAppKt`). Only JVMs of your own user can be attached. cdb never opens the attach mechanism of a JVM it is not going to load into.
- **Already attached.** If the app already has an agent that answers, cdb loads nothing and says so, with exit 0. A second agent is never started in one process: the agent itself refuses to start twice.
- **The JDK warning.** On JDK 21 and newer the app prints a warning that an agent was loaded dynamically. That is expected. Start the app with `-XX:+EnableDynamicAgentLoading` to hide it. A future JDK may refuse dynamic agents unless that flag is set.
- **Afterwards** the app works with every command, including `kill`. `restart` refuses it, since cdb does not know how it was started.

### Output

```
$ cdb attach 60148
Attached to SampleAppKt (pid 60148).
```

When stderr is a terminal, cdb first prints `Attaching to SampleAppKt (pid 60148)…` on stderr. When the agent is already there: `SampleAppKt (pid 60148) already has the cdb agent.` `--json`:

```json
{"name":"SampleAppKt","pid":60148,"agentVersion":"0.1.0-SNAPSHOT","alreadyAttached":true}
```

### Failures

| Case | Message | Exit |
| --- | --- | --- |
| No app given | `Name the app to attach to: cdb attach <name or pid>. Attachable: java (pid 28450), SampleAppKt (pid 60148), GradleDaemon (pid 6598).` | 2 |
| No match | `No running JVM is named "Nope" or has that pid. Attachable: …. Pick one: cdb attach <pid>.` | 3 |
| Several match | `Several JVMs are named "MainKt": MainKt (pid 1), MainKt (pid 2). Pick one: cdb attach <pid>.` | 3 |
| No such pid | `No process with pid 999 is running.` | 3 |
| Not a JVM | `Process 4321 is not a JVM of yours that cdb can see, so cdb does not attach to it. Attachable: …. Pick one: cdb attach <pid>.` | 3 |
| Another user's JVM | `<app> belongs to the user build, and cdb runs as me. The JDK attaches only to JVMs of the same user: run cdb as build.` | 3 |
| Dynamic agents turned off | `<app> does not allow agents loaded after start (-XX:-EnableDynamicAgentLoading). Restart it with -XX:+EnableDynamicAgentLoading, or start it with cdb launch.` | 3 |
| Attach turned off | `<app> does not accept attach: it was started with -XX:+DisableAttachMechanism, or it is not a HotSpot JVM. Start it with cdb launch, or add the Gradle plugin com.mitsinsar.cdb.` | 3 |
| No `java.instrument` | `<app> runs on a Java runtime without the java.instrument module, as packaged apps usually do, so the agent cannot load into it. Run the app's jar with cdb launch --jar <app.jar> instead.` | 3 |
| JVM older than 11 | `<app> runs Java 8, and the cdb agent needs Java 11 or newer. Run the app on a newer JDK.` | 3 |
| cdb runs without `jdk.attach` | `This cdb runs on <java.home>, which has no jdk.attach module, so it cannot attach. Point JAVA_HOME at a full JDK and run cdb again.` | 3 |
| Not finished in time | `Attaching to <app> did not finish within 15s. The JVM may be busy or paused in a debugger, and the agent may still load: run cdb devices.` | 1 |

Here `<app>` stands for `name (pid n)`. See [Troubleshooting](../troubleshooting.md#cdb-attach-is-refused) for more.

**Exit codes:** 0 attached, or already attached; 1 not finished within `--timeout`; 2 bad usage; 3 no JVM found or attach refused; 4 the agent answered with an internal error.

---

## `cdb quit`

Ask an app to close its windows, as a user would, and wait for it to exit. It stops the app only with `--force`.

```
cdb quit [-a <app>] [--timeout <duration>] [--force] [--json]
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App to act on, by name or pid | the only running app |
| `--timeout <duration>` | How long to wait for the app to exit | `10s` |
| `--force` | Stop the app as `cdb kill` does if it keeps running after its windows closed, or is still running at the timeout | |
| `--json` | Print the result as JSON | |

The agent posts a window-closing event to every showing top-level window, which is what the close button does. A Compose `Window(onCloseRequest = …)` runs its `onCloseRequest`, so the app can save, ask, or refuse. cdb only waits. An app that hides on close, or has no window (a tray-only app), cannot be quit this way.

```
$ cdb quit
SampleAppKt (pid 60038) quit.
```

`--json`:

```json
{"name":"SampleAppKt","pid":60038,"closedWindows":1,"keptRunning":false,"forced":false}
```

`closedWindows` is `null` when the connection dropped before the agent answered (the app may already have been closing). `keptRunning` is true when the app was still running after its windows closed; `forced` is true when `--force` then stopped it.

With `--json`, an app that kept running prints this JSON on stdout and exits 1; an app that is still running at the timeout, or has no window, prints only its failure message on stderr and exits 1.

While it waits, cdb watches the app's windows. When every window has been gone for a second and the process is still alive, the app is not shutting down the way a window-closing app does: it may live in the menu bar or the tray. cdb stops waiting then, and says so, instead of waiting out the timeout. An app that is slow to exit also looks like this for a moment, so the message says that too.

With `--force`, an app that keeps running after its windows closed, or that is still running at the timeout, is stopped with the same steps as `cdb kill`: it is asked to quit, then forced after `kill`'s default timeout. An app that quit on its own is left alone, and one that is waiting on an unsaved-changes prompt is stopped anyway, without saving. Without `--force`, nothing is ever stopped.

```
$ cdb quit --force
Closed 1 window of SampleAppKt (pid 60038); it kept running, so cdb stopped it.
```

`--json` prints `"keptRunning":true,"forced":true`.

An app that was still running at the timeout and then stopped with `--force` gets its own line, because its windows were not necessarily gone.

```
$ cdb quit --force --timeout 2s
SampleAppKt (pid 60038) was still running after 2s, so cdb stopped it.
```

`--json` prints `"keptRunning":false,"forced":true`.

| Case | Message | Exit |
| --- | --- | --- |
| Windows closed, app keeps running | `All windows of SampleAppKt (pid 4812) closed; the app keeps running (it may live in the menu bar, or still be shutting down). Use cdb kill -a 4812, or cdb quit --force -a 4812.` | 1 |
| Still running at the timeout | `SampleAppKt (pid 4812) is still running 10s after its windows were asked to close. It may be asking something, such as whether to save: run cdb dump -a 4812 to see. cdb kill -a 4812 stops it, and so does cdb quit --force, even then.` | 1 |
| No window to close | `SampleAppKt (pid 4812) has no open window to close, so it cannot be asked to quit the way a user would. Stop it with cdb kill -a 4812.` | 1 |

**Exit codes:** 0 the app exited, or `--force` stopped it; 1 it did not exit in time, kept running, had no window, or `--force` could not stop it; 2 bad usage; 3 no app, not reachable, or agent too old; 4 agent error.

---

## `cdb kill`

Stop an app: ask it to quit, then force it after a timeout.

```
cdb kill [-a <app> | --all] [--timeout <duration> | --force] [--no-force] [--json]
```

```bash
cdb kill
cdb kill -a MyApp --timeout 10s
cdb kill -a 4812 --force
cdb kill --all
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | App to act on, by name or pid | the only running app |
| `--all` | Stop every running app that has the cdb agent | |
| `--timeout <duration>` | How long to wait for the app to quit before forcing it | `5s` |
| `--force` | Force the app to stop at once, without asking it to quit first | |
| `--no-force` | Only ask; leave the app running if it has not quit by the timeout | |
| `--json` | Print the result as JSON | |

`--force` with `--no-force`, `--force` with `--timeout`, and `--all` with `-a` are refused (exit 2).

The first step is SIGTERM on macOS and Linux, so the JVM's shutdown hooks run. Windows has no way to ask a process to quit, so there `kill` forces the app at once, and `--no-force` leaves it running (exit 1); `cdb quit` asks the app itself instead. `kill` only stops apps it found through a port file, and first checks that the pid still belongs to the app that wrote it, so a reused pid is never signalled. A port file that fails that check is removed as stale. After a forced stop, cdb removes the app's port file.

```
$ cdb kill
Stopped SampleAppKt (pid 60071)
```

After forcing: `Forced SampleAppKt (pid 60071) to stop after 5s`. `--json` is a list, one entry per app; `how` is `graceful`, `forced` or `still_running`:

```json
[{"name":"SampleAppKt","pid":60107,"how":"graceful"}]
```

| Case | Message | Exit |
| --- | --- | --- |
| `--no-force` and still running | `<app> did not quit in time. Run cdb kill -a <pid> without --no-force to force it.` | 1 |
| Pid reused by another process | `Did not stop <app>: the process with pid <pid> is not the app that wrote its port file, so the port file was stale. Removed it.` | 3 |
| Process gone | `Did not stop <app>: no process with pid <pid> is running, so its port file was stale. Removed it.` | 3 |

**Exit codes:** 0 every selected app stopped; 1 an app is still running; 2 bad usage; 3 no app found, or an app could not be verified or was stale. When both 1 and 3 apply, 3 wins.

---

## `cdb restart`

Stop an app that `cdb launch` started and start it again the same way.

```
cdb restart [-a <app>] [--env KEY=VALUE]... [--locale <tag>] [--time-zone <id>] [--scale <n>] [--stop-timeout <duration>] [--timeout <duration>] [--keep-on-failure] [--json]
```

| Flag | Meaning | Default |
| --- | --- | --- |
| `-a <app>` | A running app by name or pid; if none runs, a launch by name, pid or launch id | the only running app, else the newest launch |
| `--env KEY=VALUE` | The value of a variable the app was launched with. Repeat it for each variable | none |
| `--locale <tag>`, `--time-zone <id>`, `--scale <n>` | Replace the recorded value for this and later restarts; `system` drops it. See [Simulating the environment](windows-and-environment.md#simulating-the-environment) | the recorded value |
| `--stop-timeout <duration>` | How long to wait for the app to quit before forcing it | `5s` |
| `--timeout <duration>` | How long to wait for the new app to be ready | `30s`; for a `--gradle` launch, `5m` |
| `--keep-on-failure` | Leave the new app running when it does not become ready in time | stop it |
| `--json` | Print the result as JSON | |

### How it works

1. It finds the app. If none is running, it looks in the launch records, so an app that crashed can be started again.
2. It checks that it can start the app again before stopping anything.
3. It stops the app the way `kill` does (SIGTERM, force after `--stop-timeout`), together with any other JVM of the same launch.
4. It starts it again from the launch record: the same arguments, resolved from the same working directory, with a new launch id, detached. A `--locale`, `--time-zone` or `--scale` given replaces the recorded one, and the new record keeps it.
5. Once the new app is ready, it forgets the old record. The old log file stays.

`--env` values are never stored, so an app launched with `--env` needs them again: `cdb restart --env API_URL=…`. Only variables the launch had are accepted.

### Output

```
$ cdb restart
Restarted SampleAppKt: pid 59267 stopped, pid 60029 started. Log: /Users/me/.cdb/logs/0b8435af-8326-4b34-9d01-02a944c96c03.log
```

When it was not running: `Started SampleAppKt again (pid 4901); it was not running. Log: …`. `--json` is `launch`'s JSON plus `previousPid` and `stopped` (`graceful`, `forced` or `not_running`):

```json
{"name":"SampleAppKt","pid":60038,"launchId":"9a23e734-2065-46ac-b3d9-7c24bf1cd65e","logFile":"/Users/me/.cdb/logs/9a23e734-2065-46ac-b3d9-7c24bf1cd65e.log","agentVersion":"0.1.0-SNAPSHOT","previousPid":60029,"stopped":"graceful"}
```

### Apps it cannot restart

These are refused with exit 2, before anything is stopped:

| Case | Message |
| --- | --- |
| Attached | `SampleAppKt (pid 60148) was attached with cdb attach, so cdb does not know how it was started. Quit it with cdb quit, start it the way you did, and attach again.` |
| Gradle plugin or `-javaagent` | `MyApp (pid 60291) was not started by cdb launch: it loaded the agent through the Gradle plugin or -javaagent, so cdb does not know how to start it again. Restart it the way you started it, for example ./gradlew run.` |
| Record missing | `SampleAppKt (pid 4812) was started by cdb launch, but its launch record <file> is missing, so cdb cannot start it the same way. Stop it with cdb kill -a 4812 and launch it again.` |
| Env values missing | `SampleAppKt was launched with --env API_URL, DEBUG, and cdb does not store environment values. Give them again: cdb restart -a SampleAppKt --env API_URL=… --env DEBUG=…` |
| Packaged app gone | `The app recorded at /path/MyApp.app is no longer there. Launch it again with cdb launch, giving the packaged app's new location.` |
| Unknown `--env` | `--env FOO was not given when SampleAppKt was launched, and restart starts it the same way. Launch it again with cdb launch to change its environment.` |

Nothing matching at all exits 3:

```
No running app and no launch matches "Nope". Launched before: SampleAppKt (d38aa749-c920-4576-acd9-da9d95fc807f).
```

**Exit codes:** 0 restarted; 1 the old app did not stop, or the new one was not ready in time; 2 bad usage, or the app cannot be restarted; 3 no app or launch matches, or the new app exited early; 4 agent error.

Next: [Windows and environment](windows-and-environment.md)
