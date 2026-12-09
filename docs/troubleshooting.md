[Docs](README.md) › Troubleshooting

# Troubleshooting

Common failures, the message cdb prints, and what to do. Every message names what was tried and what to do next, so start by reading it.

## No app found

```
No app with the cdb agent is running. Looked in /Users/me/.cdb/apps. Start the app with the cdb agent loaded, or set CDB_HOME if the agent uses another folder.
```

Exit 3. cdb found no port file of a running app.

Under the message, cdb adds a line for each likely cause it finds:

```
The last launch of <name> (<HH:mm>) exited: see its log <path>
<name> (pid <pid>) is running without the agent: cdb attach <pid>
Removed <n> port files of apps that are gone.
Start an app with cdb launch, or add the Gradle plugin.
```

The first appears when the last `cdb launch`, in the past ten minutes, has exited; the line after it is the last error in its log, if there is one. The second names each Java app running without the agent. The third counts the port files cdb removed because their app had quit. The last appears when cdb finds neither a failed launch nor an app without the agent. These lines go to stderr, and into the text of an MCP tool's failure.

- **The agent is not loaded.** Start the app with `cdb launch`, the Gradle plugin, `cdb attach`, or `-javaagent` ([four ways](getting-started.md#load-the-agent-into-your-app)).
- **The agent did not start.** It prints one line to the app's stderr, starting with `cdb:`. Look in the app's output, or in `cdb logcat` for a launched app.
- **Different cdb homes.** The CLI reads `CDB_HOME`; the agent reads the system property `cdb.home`. If you set `CDB_HOME` and added `-javaagent` by hand, also pass `-Dcdb.home=<same folder>` to the app. `cdb launch`, `cdb attach` and the Gradle plugin do this for you.

## Several apps are running

```
Several apps are running: SampleAppKt (pid 59267), MyApp (pid 60291). Pick one with -a <name or pid>.
```

Exit 3. Add `-a <name or pid>`. A name that matches nothing lists what is running:

```
No running app is named "Foo" or has that pid. Running: SampleAppKt (pid 59267). Pick one with -a <name or pid>.
```

## An element is not found

```
No element "Incremnt" in SampleAppKt (pid 59267). Closest: "Increment", "Animate", "Line 1"
```

Exit 1. A text matches the element's whole name, exactly and with case, by default.

- Check the closest matches: a typo, or different case.
- Use `--contains` for part of a name, or `--regex` for a pattern.
- Run `cdb dump --compact` or `cdb find --contains <part>` to see what the app exposes.
- An element with no name shows up as `unknown`. Give it a `contentDescription` or `Modifier.testTag("…")` in your app, and select it with `--tag`.
- The element may not exist yet. Commands wait up to 2 s for it; see below for longer waits.
- A row scrolled out of its list is not showing. Element commands scroll it into view first (see [`--no-scroll`](commands/input.md#scrolling-the-target-into-view)), and `cdb scroll --to "<text>"` does it alone. In a lazy list, rows far from the viewport do not exist in the tree at all. Use `cdb scroll --until "<text>"`.

When several elements match, cdb lists them with indexes. Add `--index <n>`, or narrow with `--role`.

## An element is scrolled out

`"Save" is scrolled out and 50 steps did not bring it into view` means the element is in the tree, inside a scroll pane, and wheeling the pane did not bring it fully into view: the pane stopped moving, or `--max-steps` ran out. Nothing was pressed.

- Run `cdb dump` and check the element's scroll pane: a custom scroller that ignores the wheel cannot be driven.
- Raise the limit with `cdb scroll --to "Save" --max-steps 200`, then act.
- A numbered element (`--mark`) is never scrolled for: a scrolled-out one is a miss, and `scroll --to-mark` refuses one that is not fully in view. Use its text instead.
- `--no-scroll` turns the scrolling off, for an app where the wheel does something else.

## "No element" right after a screen change

```
No element "Continue" in SampleAppKt (pid 59267) after waiting 2s. Closest: "Get started"
```

Exit 1. The previous step changed the screen, and the element did not appear within the command's wait. Element commands (`tap`, `double-tap`, `right-click`, `hover`, `long-press`, `drag`, `scroll --in`, and `type`, `key`, `paste` with a target) wait up to 2 s for their target before they give up.

- If the next screen takes longer, give the command more time: `cdb tap Continue --wait 10s` (at most `60s`).
- For a slow load you want to check on its own, use `cdb wait "Continue" --timeout 30s`, then the command.
- If the closest matches show the old screen, the step before may not have done what you expected: read its output, or take a `cdb screenshot`.
- A numbered element (`--mark`) never waits: take a new numbered screenshot after the screen changes.

If the message has no "after waiting" and stderr adds `…'s agent cannot wait for elements; ran without waiting. Update cdb in the app to wait.`, the app runs an agent from an older cdb, which ignores the wait. Restart the app with the current cdb (see [The agent is too old](#the-agent-is-too-old)).

## The app was too busy

```
SampleAppKt (pid 59267) did not finish in time: <reason>
```

Exit 1. The agent reads the tree on the app's UI thread in short steps, and gives up rather than freeze the app. The UI thread was busy for seconds, or the tree was very large. Retry, or narrow the read with `-w <window>`. A `dump` that could only read part of the tree still prints it, with a warning, and exits 0.

## The agent was busy

```
Could not reach SampleAppKt (pid 59267): the agent stayed busy with other connections until the timeout
```

Exit 3. The agent runs up to 4 commands at once and holds up to 16 more connections waiting, so a guest in the app never takes more than that. A connection past the limit gets a busy answer, and the CLI and the client library send the command again with a growing pause until its timeout. This message means the agent stayed that busy for the whole timeout: send fewer commands at once, for example from fewer parallel scripts or threads.

## `cdb attach` is refused

Each refusal names its cause and exits 3. The most common ones:

| Message starts with | Cause | What to do |
| --- | --- | --- |
| `… does not allow agents loaded after start (-XX:-EnableDynamicAgentLoading)` | The JVM forbids agents loaded at run time | Restart the app with `-XX:+EnableDynamicAgentLoading`, or start it with `cdb launch` |
| `… does not accept attach: it was started with -XX:+DisableAttachMechanism` | Attach is turned off, or the JVM is not HotSpot | Use `cdb launch` or the Gradle plugin |
| `… runs on a Java runtime without the java.instrument module` | A packaged app's slimmed runtime | Start the app with `cdb launch -- MyApp.app`, which runs it on your JDK, or run its jar with `cdb launch --jar` |
| `… belongs to the user …, and cdb runs as …` | Another user's process | Run cdb as that user |
| `Process … is not a JVM of yours that cdb can see` | The pid is not a JVM, or the JVM was started with `-XX:-UsePerfData`, which keeps it out of the JDK's list. This also happens after a stale port file: cdb removes it and then attaches only to a pid the JDK lists, so a live JVM started with `-XX:-UsePerfData` is refused | Check the pid with `cdb attach` alone, which lists the attachable JVMs. For a JVM started with `-XX:-UsePerfData`, restart it without that flag, or start it with `cdb launch` or the Gradle plugin |
| `… runs Java 8, and the cdb agent needs Java 11 or newer` | The app's JVM is too old | Run the app on JDK 11 or newer |
| `This cdb runs on …, which has no jdk.attach module` | cdb itself runs on a slimmed runtime | Point `JAVA_HOME` at a full JDK |
| `Loaded the agent into …, but it wrote no port file` | The agent is already in the app under another cdb home, or failed to start | Look for a `cdb:` line in the app's stderr; check `CDB_HOME` |
| `… already has a cdb agent, but it did not answer` | The existing agent is stuck, or the app is frozen | Check that the app is responsive |

An attach that takes longer than `--timeout` (15 s by default) exits 1. The JVM may be busy or paused in a debugger; run `cdb devices` to see whether the agent came up anyway.

## The JDK warns about a dynamically loaded agent

```
WARNING: A Java agent has been loaded dynamically (…/cdb-agent.jar)
WARNING: If a serviceability tool is in use, please run with -XX:+EnableDynamicAgentLoading to hide this warning
```

This appears in the app's own stderr after `cdb attach`, on JDK 21 and newer. It is expected and harmless. Start the app with `-XX:+EnableDynamicAgentLoading` to hide it. A future JDK may refuse dynamic agents unless that flag is set; `cdb launch` and the Gradle plugin load the agent at start-up and are not affected.

## Packaged apps

A packaged app is a `MyApp.app` or the folder from `createDistributable`. Launch it with `cdb launch -- MyApp.app`; see [Launching a packaged app](commands/apps-and-lifecycle.md#launching-a-packaged-app). All of these exit 2 before anything starts, unless noted.

- **`MyApp was built for Java 21; … is Java 17. Give a newer JDK with --java.`** cdb runs the app's jars on a full JDK, and that JDK is older than the app's own runtime. Give a newer one with `--java`, or set `JAVA_HOME`.
- **`Cannot read which Java java is, so cdb cannot check it runs MyApp…`** (stderr; the launch goes on). cdb could not read the JDK's version, often because `java` on the `PATH` is not a real JDK. Give the JDK with `--java` or set `JAVA_HOME`.
- **`MyApp's runtime has no java.instrument, so the agent cannot load into it.`** You gave `--own-runtime`, and the app's slimmed runtime lacks `java.instrument`. Drop `--own-runtime` to run the app on a full JDK, or add `modules("java.instrument")` to `nativeDistributions` and package again.
- **`--jvm-arg cannot be combined with --own-runtime`** (also `--java`, `--copy`, `--data-dir`, `--inject`, `--locale`, `--time-zone`, `--scale`). The app's launcher starts its own JVM, so cdb cannot change how. Drop the flag, or drop `--own-runtime`.
- **`This app is a modular app (app.mainmodule)`**. cdb launches an app from its classpath only. Run it from your Gradle project with `cdb launch --gradle`.
- **`… has no single launch config (.cfg) in its app folder`**. The app folder holds none, or several and none named after the app. Package again, or give the app folder of a complete build.
- **`No app at /Applications/MyAp.app.`** The path names a packaged app (a `.app`, a path through one, or an `.exe`) but nothing is there. Check the spelling, or give the app's installed location or the `createDistributable` folder.
- **`MyApp.dmg is an installer, not an app.`** Install it, then give cdb the installed app, such as `/Applications/MyApp.app`.
- **`The app recorded at … is no longer there.`** `cdb restart` found the bundle moved or deleted. Launch it again with its new location.
- **`--own-runtime` cannot attach.** cdb loads the agent the way `cdb attach` does, so cdb itself must run on a full JDK with `jdk.attach`: point `JAVA_HOME` at one.
- **The app exits at start, exit 3.** The log tail in the message shows why. A packaged app often needs files next to it that a bare run misses; `--own-runtime` starts it exactly as its users do.

## `cdb launch --gradle` fails

Exit 2 when cdb refuses the launch before running anything, such as when no `gradlew` is in the project folder or above it. Exit 3 when cdb could not run Gradle (a `gradlew` that cannot be executed, or an init script or log file that cannot be written), or when Gradle ran and ended before the app was ready. Exit 1 when the app was not ready in time (300s, 5 minutes, by default).

- **`No gradlew in /Users/me/code or above it. Run cdb launch --gradle in your Gradle project, or give the project with --cwd.`** cdb looks for `gradlew` (`gradlew.bat` on Windows) in the project folder and each folder above it. Run the command in the project, or give it with `--cwd`.
- **`no JavaExec task named run`** (in the log tail, under `What went wrong`). The project has no `JavaExec` task with that name. Give the task with `--task`, as a name or a path such as `:desktopApp:run`. `./gradlew tasks --all` lists the tasks.
- **`… applies the cdb plugin, but its cdb { taskNames } does not list run. Add it there.`** The build applies the cdb plugin itself, and that copy decides which tasks get the agent. Add the task to `cdb { taskNames }`, or remove the plugin from the build and let `--gradle` supply it.
- **`The app exited with code 1 before it was ready.`** The code is Gradle's own exit code. Gradle failed before the app started: a compile error, a missing dependency, an offline build without cached artifacts. The last lines of the log follow, with Gradle's `What went wrong`. The whole output is in the log file the message names. Pass Gradle flags with `--gradle-arg`, such as `--gradle-arg --offline`.
- **`The app was not ready within 300s: …`** The default wait with `--gradle` is 5 minutes, and a cold build can be slow. Raise `--timeout`. cdb stops the Gradle build it started unless you pass `--keep-on-failure`.
- **`--task: "desktopApp:run" is a relative task path. Start it with a colon, as in :desktopApp:run.`** Give the path from the root project, with a leading colon.
- **A release or packaging task** (`runRelease`, `package*`) is refused with the plugin's message, as in [The Gradle plugin refuses a task](#the-gradle-plugin-refuses-a-task).

## `cdb launch` times out

```
The app was not ready within 30s: the agent came up, but the app's UI did not start.
```

Exit 1, with the last lines of the app's output on stderr. The message says how far the app got:

| Reached | Likely cause |
| --- | --- |
| `the process started, but its agent never came up` | The agent did not load: a JVM without `java.instrument`, or a start script that does not pass `JDK_JAVA_OPTIONS` on. Try `--inject javaagent` with a `java` command line |
| `the agent came up, but the app's UI did not start` | The app is slow to start, or waits for something. Raise `--timeout`, or use `--until agent` |
| `the UI started, but no window opened` | The app has no window (a tray app), or opens it later |

cdb stops what it started unless you pass `--keep-on-failure`, which leaves the app running so you can look at it.

`The command exited with code 0 and no app came up within 30s; is another copy already running?` means the command handed off and ended without an app appearing. Single-instance apps do this when a copy is already running.

## Stale port files

A port file is left behind when an app is killed without running its shutdown hooks. You do not need to clean up:

- Every command ignores and deletes a port file whose process no longer exists.
- `cdb devices` also deletes one whose port refuses connections.
- `cdb kill` checks that the pid still belongs to the app that wrote the file, and removes the file instead of signalling a process that reused the pid.

A file cdb cannot read is never deleted, only skipped with a warning:

```
Warning: skipped the port file /Users/me/.cdb/apps/4812.json, which could not be read: <reason>. A newer cdb agent may have written it; use a cdb that matches the agent.
```

## The agent is too old

```
The agent in MyApp (pid 4812) is older and doesn't support logs; relaunch it with cdb launch
```

Exit 3. The app was started with an agent from an older cdb. Restart the app so it loads the current agent. A JVM cannot unload an agent, so `cdb attach` cannot replace an old one.

## A protocol or token mismatch

```
MyApp (pid 4812) refused the token from its port file. Restart the app so it writes a new one.
MyApp (pid 4812) speaks protocol version 2, but this cdb speaks version 1. Use a cdb that matches the agent in the app.
```

Exit 3. Restart the app, or use the cdb that matches its agent.

## Typing goes nowhere

```
SampleAppKt (pid 59267) rejected the request: No element has keyboard focus; name an element to type into
```

Exit 2. Name the field: `cdb type "text" --into "Search"`. If the element is found but does not take focus (`… did not take keyboard focus`), it is not a text field, or something covers it.

## Screenshots

- **Blank image error** (`screenshot blank; on macOS grant Screen Recording to the app's process`): the in-process capture failed and the screen capture came back blank. On macOS, give the app's process Screen Recording permission in System Settings, and make sure the window is visible.
- **"this is a capture of the screen" warning:** the in-process capture failed and cdb captured the screen instead. The image shows whatever covers the window.
- **A popup is missing from the image:** popups and in-window dialogs are drawn into the window's picture, so a missing one has one of two causes:
  - The app runs with `compose.layers.type=WINDOW`, so each popup is a window of its own. Find it with `cdb windows` (a window with an owner) and capture it with `cdb screenshot -w <index>`.
  - The window holds two Compose panels: only the first one's surface is captured.
- **No font to draw the numbers** (`screenshot --marks`, exit 2):

  ```
  Could not draw the numbers, because Java found no font on this machine (<reason>). Install fontconfig and a font, for example fonts-dejavu.
  ```

  The CLI draws the numbers itself, headless, and needs one font. A minimal Linux (a container, a CI image) often has none: install `fontconfig` and a font package such as `fonts-dejavu`. Not seen on macOS.
- **An element screenshot says the element moved** (`The element unknown moved or changed between finding it and taking the picture. Run the command again.`, exit 1): cdb found the element, then captured its window and could not find it again, with the same role, name, test tag and place, in the capture's tree. It was animating, scrolling or changing. Wait for it to settle (`cdb wait --idle`) and run the command again. An element that never stops moving cannot be captured alone; capture its window instead.
- **A comparison fails on another machine:** baselines are per display scale (the message says so when the sizes differ), and another GPU or font rendering can move edges by a shade. Raise `--threshold` a little, allow a `--tolerance` such as `0.1%`, or mask what changes with `--mask` or `--mask-tag` (a clock, a blinking caret in a focused field).

## A numbered element is refused

```
Element 2 (label "Count: 0") is no longer where the numbered screenshot showed it in SampleAppKt (pid 19487): the screen changed. Now there: "Count: 1", "groupbox", "unknown". Take a new numbered screenshot: cdb screenshot --marks
```

Exit 1.

A number belongs to the last numbered screenshot of that app, and it is accepted only while its element is still there: same role, name, test tag and window, within one logical pixel of the same place ([the validity rule](commands/reading.md#numbered-screenshots)). The screen changed since the picture: take a new one with `cdb screenshot --marks` and use its numbers. cdb never acts on another element in its place.

## A script variable has no value

```
login.cdb:4: ${EMAIL} has no value. Pass --var EMAIL=… or set the environment variable EMAIL.
```

Exit 2, before any step runs. Every `${NAME}` in the script needs a value from `--var NAME=…`, `--secret NAME` (read from the environment) or an environment variable of that name. Check the spelling, which is case-sensitive on macOS and Linux. For a literal `${`, write `\${` outside quotes or `'${'` ([Variables](commands/scripting.md#variables)).

A `--secret` whose environment variable is not set is refused the same way: `--secret PASSWORD needs the environment variable PASSWORD, which is not set.` Export it in the shell or the CI job before `cdb run`.

## The Gradle plugin refuses a task

```
cdb { taskNames } names runRelease, a release or packaging task. cdb never adds its agent to those; run the release jar with cdb launch --jar, or cdb attach to it.
```

The build fails at configuration. `taskNames` may list only `JavaExec` tasks that exist and are not release or packaging tasks ([Which tasks](gradle-plugin.md#which-tasks-tasknames)):

- **A release or packaging task:** remove it from the list. Start the release jar with `cdb launch --jar`, or `cdb attach` to it.
- **`… but project :app has no task by that name.`** Check the spelling, and that the task is created in that project in this configuration.
- **`… which is not a JavaExec task …`** cdb can only add `-javaagent` to a `JavaExec` task. For Compose Hot Reload's `runHot`, start it as usual and `cdb attach` to the app (not tried: Hot Reload's runtime was not available offline when this was written).
- **`The value for extension 'cdb' property 'taskNames' is final and cannot be changed any further.`** Any `JavaExec` task created or realized before the `cdb { }` block set the list fixes it, listed or not (an eager `tasks.create(…, JavaExec)`, or a Groovy `tasks.withType(JavaExec) { … }` that realizes `run`). Move the block above it, or create the task with `tasks.register`.

## `cdb info` says the Compose version is unknown

```
Compose   unknown, Skiko unknown
```

`cdb info` reads the versions from the names of the jars that hold Compose's `ComposeWindow` and Skiko's `Version`. A fat jar or a jar renamed by a packager has no version in its name, so the line reads `unknown`. Nothing else is affected, and the rest of `cdb info` is still right.

## `cdb info` cannot read the process

```
This app's Java runtime has no java.management module, so cdb cannot read its memory, threads or CPU. Add the module to the runtime (in Compose's nativeDistributions: modules("java.management")).
```

Exit 4. The app runs on a trimmed runtime, usually a packaged app built with `jlink`, and that runtime left out `java.management`. Add `modules("java.management")` to `nativeDistributions` and package again. The other commands work without it.

## `cdb quit` does not quit

```
SampleAppKt (pid 4812) is still running 10s after its windows were asked to close. It may be asking something, such as whether to save: run cdb dump -a 4812 to see. cdb kill -a 4812 stops it, and so does cdb quit --force, even then.
```

Exit 1. The app's close logic ran and did not exit: it may show a dialog, or hide its window on close. Look with `cdb dump`, answer the dialog with `cdb tap`, or stop the process with `cdb kill` or `cdb quit --force`, which stop it even while it asks to save.

## `cdb quit` says the app keeps running

```
All windows of SampleAppKt (pid 4812) closed; the app keeps running (it may live in the menu bar, or still be shutting down). Use cdb kill -a 4812, or cdb quit --force -a 4812.
```

Exit 1. Every window closed and the process stayed alive for a second. The app may live in the menu bar or the tray, keep a background service, or just be slow to shut down. Run `cdb quit` again to see whether it exits, stop it with `cdb quit --force` or `cdb kill`, or, over MCP, call `quit` with `force`. `--json` then shows `"keptRunning":true`.

## A file dialog is open

```
"Open" is a native file dialog; cdb cannot read inside it. Answer it with cdb dialog choose <path> or cdb dialog cancel.
```

The app opened a native `FileDialog`. It is not part of the app's UI tree, and `cdb windows` lists it with `file-dialog open` or `file-dialog save`. What each command does:

- `dump` prints the hint on stderr and exits 0.
- An element miss (`tap`, `find`, ...) prints the usual not-found message, then `The window is a native file dialog; cdb cannot read inside it. Answer it with cdb dialog choose <path> or cdb dialog cancel.`, with the miss's exit code (1). This also happens when no window is named and the dialog's owner is searched beside it.
- `key`, `type` and `paste` with no element named, when no element has focus and a file dialog is open, print `No focused element in <app>.` and the same hint, and exit 1.
- `window close` on a file dialog is refused with the hint naming the dialog, as above, and exits 2.

Answer it with `cdb dialog choose <path>` (several paths for a dialog that allows several) or `cdb dialog cancel`. On macOS the native panel stays on screen until the app quits; the app has its answer and cdb can keep driving it. Answering is verified on macOS only.

## A menu item can't be tapped

```
SampleAppKt (pid 4812) rejected the request: "Work" is in the macOS menu bar; use cdb menu "View" "Work"
```

Exit 2. With the macOS screen menu bar, `cdb dump` lists the menu items (marked `in menu bar`), but they are not in the window, so a pointer command cannot reach them. Choose the item with `cdb menu "View" "Work"`; `cdb menu` lists what there is. `cdb key` with the item's shortcut works too. See [`cdb menu`](commands/input.md#cdb-menu).

`cdb menu` exits 1 with `No menu bar` when no showing window has one, and cannot read a menu the app fills only when it is opened: such a menu lists as empty.

## A window does not take focus

```
Window 0 "cdb sample" of SampleAppKt (pid 4812) did not get keyboard focus: the system did not let SampleAppKt bring it to the front. Click the window once, then try again.
```

Exit 1. `cdb window focus` asks the system to bring the app forward, then asks the window to come to the front and take keyboard focus. On macOS 26 this works for an app that is not active, also one without a Dock icon. Other systems, and other macOS versions, may still refuse; the command always says when focus did not move. Click the window once, then try again. `focus` also refuses a popup that cannot take focus (exit 2).

When the app shows a modal dialog, the dialog keeps the focus, and the message names it instead:

```
Window 0 "cdb sample" of SampleAppKt (pid 4812) did not get keyboard focus: window 1 "Save changes?" is a modal dialog, and it keeps the focus until it is answered or closed. Run cdb windows -a 4812 to see it.
```

Answer or close the dialog (`cdb tap`, `cdb window close -w 1`), then focus the window again.

## A window is not the size I asked

```
Window 0 "cdb sample" of SampleAppKt (pid 4812) is 400x300, not 200x100: the app or the system kept it at that size, for example because of a minimum size.
```

Exit 1. cdb reads the window back after the change, and something kept it as it is: a minimum size the app set, the system keeping a title bar on screen (`is at 0,25, not -100,-100`), or an app that holds its window size in its own state. Ask for a size the window allows, or change the app's limits. `cdb windows` shows the window as it is.

## Logs are empty for an attached app

The agent records nothing until the first `cdb logcat`, and keeps nothing from before. Run `cdb logcat` once to start recording, then again (or `--follow`). For output from start-up on, start the app with `cdb launch`, which writes everything to its launch log.

## The inspector

- **The browser does not open.**

  ```
  Could not open a browser (open exited with 1). Open the address above yourself.
  ```

  `cdb inspect` keeps running. Copy the address it printed on stdout into a browser. Over SSH, in a container, or on a machine without a desktop, pass `--no-open` and open the address where a browser can reach `127.0.0.1` on that machine.
- **The page says the token is missing:** `This address is missing its token or has an old one. Open the address cdb inspect printed.` The address lost its `#token=…` part, or it is from an earlier run (the token changes every time). Open the exact address the running `cdb inspect` printed. If the browser was opened by cdb and still lands here, the browser command dropped the part after `#`; paste the address by hand, in the same tab or a new one.
- **The page says the inspector has stopped:** `The inspector has stopped. Run cdb inspect again.` The `cdb inspect` process ended (Ctrl-C, a closed terminal). Run it again and open its new address; the old one will not work again.
- **The page shows an app's failure instead of the window:** the app exited, restarted under another name, or another app with the same name started. The message is the one the same `cdb` command would print. Press Refresh or Retry once the app is back.

## `cdb state` says the app registers no state

```
MyApp (pid 4812) registers no state. An app exposes state with cdb-hooks: see docs/hooks.md.
```

Exit 0. Check `cdb --json state`: `"hasHooks":false` means the agent found no `cdb-hooks` in the app at all; `true` means it found the library but nothing is registered right now.

- **Nothing registered yet:** a registration made in a composable exists only while that composable is showing. Open the screen that registers it, or register app-wide state where the app starts.
- **The app registers state, but cdb sees none:** the agent looks for `cdb-hooks` in the app's system class loader, and, when that holds no registrations, in the class loader of the app's Compose windows. An app that loads `cdb-hooks` in another class loader (a plugin system, an app server, Compose Hot Reload) with no Compose window from it is reported as having no hooks. Put `cdb-hooks` on the app's main classpath, beside Compose.

`cdb open` says the same for routes: `MyApp (pid 4812) registers no routes and no link handler.`

## A state reader or a route handler times out

```
Could not read state "orders" in MyApp (pid 4812): the app's UI thread did not answer within 5000 ms.
```

Readers and handlers run on the app's UI thread with the agent's 5 s timeout. A reader that does slow work (a database query, a network call, a large copy) times out, and every state after it in the same command is reported as timed out without being read. Keep readers to reading values the app already holds; do slow work elsewhere and register its last result. The same applies to a route or link handler: it should start the navigation, not wait for it. A busy UI thread (the app is stuck) times out every reader; `cdb info --threads` shows what the UI thread is doing.

## Known limits

- Tested on macOS. On Linux the test suite passes under Xvfb, but cdb has not been tried on a Linux desktop. Windows is untested, and its scroll step size is not measured.
- Apps that use two Compose versions in separate class loaders: test tags are read only for the windows of the first.

Next: [Architecture](architecture.md)
