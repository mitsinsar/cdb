[Docs](../README.md) › [Commands](README.md) › Windows and environment

# Windows and environment

List an app's windows and dialogs, change one of them, and start an app in another language, time zone or display scale.

- [`cdb windows`](#cdb-windows): list the app's windows and dialogs
- [`cdb window`](#cdb-window): focus, move, resize, minimise, restore or close one window
- [`cdb dialog`](#cdb-dialog): answer a native file dialog with paths, or cancel it
- [Simulating the environment](#simulating-the-environment): `--locale`, `--time-zone` and `--scale` on `launch` and `restart`

Windows are counted among the app's showing windows, the same indexes `dump` and `screenshot` use. A window the app has hidden cannot be listed or brought back.

---

## `cdb windows`

List the app's windows and dialogs, with their position, size, scale and state.

```
cdb windows [-a <app>] [--json]
```

```
$ cdb windows
0  frame  "cdb sample"  -20000,-20000 900x400  scale 2
1  frame  "Dialog"      -20000,-20000 300x200  scale 2  resizable
```

A native file dialog shows `file-dialog open` or `file-dialog save` after the states, before `owner`:

```
2  dialog  "Open"  0,30 0x0  scale 2  focused modal  file-dialog open  owner 0
```

Columns, aligned: index, kind (`frame`, `dialog`, or `window` for a popup), the title in quotes (`""` when untitled), `x,y widthxheight` in screen points, `scale <n>`, then the states in the order `minimised`, `maximised`, `focused`, `resizable`, `modal`, `file-dialog <mode>` for a native file dialog, and `owner <index>` for a window another showing window owns.

`--json`:

```json
{"name":"SampleAppKt","pid":4812,"windows":[{"index":0,"title":"cdb sample","kind":"frame","bounds":{"x":-20000,"y":-20000,"width":900,"height":400},"scale":2,"states":[],"owner":null,"fileDialog":null}]}
```

`owner` is the owning window's index, or `null`. `fileDialog` is `null` for an ordinary window; for a native file dialog it is `{"mode":"open","directory":"/Users/me/","file":null,"allowsSeveral":true}` (`mode` is `open`, `save` or `unknown`), and the window's `kind` stays `dialog`. An app with no showing window, for example one whose UI has not started yet, prints nothing on stdout, `SampleAppKt (pid 4812) has no showing window.` on stderr, and exits 0 (`--json` still prints `"windows":[]`).

**Exit codes:** 0 listed (also none); 2 bad usage; 3 no app, not reachable, or agent too old; 4 agent error.

---

## `cdb window`

Change one of the app's windows.

```
cdb window focus    [<window>] [-w <window>] [-a <app>] [--json]
cdb window move     [<window>] <x>,<y> | <x> <y> [-w <window>] [-a <app>] [--json]
cdb window resize   [<window>] <width>x<height> | <width> <height> [-w <window>] [-a <app>] [--json]
cdb window minimise [<window>] [-w <window>] [-a <app>] [--json]
cdb window restore  [<window>] [-w <window>] [-a <app>] [--json]
cdb window close    [<window>] [-w <window>] [--timeout <duration>] [-a <app>] [--json]
```

```bash
cdb window move 0 100,80
cdb window move -w Dialog -- -19000,-19500
cdb window resize 1280x800
cdb window resize 1 1600 1000
cdb window minimise -w Settings
cdb window restore -w Settings
cdb window focus -w Settings
cdb window close -w "Save changes?"
```

| Subcommand | What it does |
| --- | --- |
| `focus` | Bring a window to the front and give it keyboard focus. This is the only cdb command that takes focus from other apps |
| `move [<window>] <x>,<y>` or `<x> <y>` | Move a window so its top-left corner is at x,y in screen points |
| `resize [<window>] <width>x<height>` or `<width> <height>` | Resize a window to width x height in screen points |
| `minimise` (or `minimize`) | Minimise a window to the Dock or taskbar |
| `restore` | Restore a minimised or maximised window to its normal size |
| `close` | Ask a window to close, as its close button does, and wait until it is gone |

`cdb window` alone prints this list and exits 2.

| Flag | Meaning | Default |
| --- | --- | --- |
| `-w`, `--window <title or index>` | Window to change, the same as the positional `<window>`. A number is an index | the app's only showing window |
| `--timeout <duration>` | `close` only: how long to wait for the window to go, at most `1m` | `5s` |
| `-a <app>` | App to act on, by name or pid | the only running app |
| `--json` | Print the result as JSON | |

- **The window** can be the first argument or `-w`, with the same meaning: `cdb window close 1` is `cdb window close -w 1`. A word of digits is an index, so a window titled with a number only is not reachable by title. Giving it both ways exits 2, naming both.
- **Two numbers.** `move` and `resize` also take the numbers apart: `cdb window resize 1600 1000`, `cdb window resize 1 1600 1000` (window 1), `cdb window move Dialog 100 80`. With two words, the second one holding `,` (move) or `x` (resize) is the geometry and the first is the window; otherwise both are numbers. `cdb window resize 800x600 600` exits 2.
- **Positions and sizes** are integers in screen points, written as `dump` writes bounds: `100,80` and `1280x800`. A position is within 100000 points of `0,0`; a size is from `1x1` to `16384x16384`.
- **A negative position** must come after `--`, and everything after `--` is read as the position, so `-w` goes before it: `cdb window move -w Dialog -- -19000,-19500`, or `cdb window move Dialog -- -19000 -19500`.
- **Read back.** Every change is read back once the app has settled, and the command reports the window as it is afterwards. `minimise` and `restore` also wait, up to 2 seconds, until the system reports the change: macOS minimises and restores at the end of its animation, so a `restore` sent right after `minimise` still works. When the window did not end up as asked, the command says what it is now and exits 1.
- **Focus** is the only command that raises a window or activates the app. It asks the system to bring the app forward first, because macOS does not let a window of an inactive app take focus otherwise. `move`, `resize`, `minimise`, `restore` and `close` never do.
- **Close** posts the same event as the window's close button, so a Compose `onCloseRequest` runs and the app can save, ask or refuse. cdb never disposes a window. While it waits, cdb prints `Waiting for window "Dialog" of SampleAppKt (pid 4812) to close…` on stderr when stderr is a terminal.
- **Minimise and restore** apply to frames only. A dialog or popup is refused.

### Output

```
$ cdb window move -w Dialog -- -19000,-19500
Moved window 1 "Dialog" of SampleAppKt (pid 4812) to -19000,-19500.
$ cdb window resize 400x250 -w Dialog
Resized window 1 "Dialog" of SampleAppKt (pid 4812) to 400x250.
$ cdb window minimise
Minimised window 0 "cdb sample" of SampleAppKt (pid 4812).
$ cdb window restore
Restored window 0 "cdb sample" of SampleAppKt (pid 4812).
$ cdb window focus -w 0
Focused window 0 "cdb sample" of SampleAppKt (pid 4812).
$ cdb window close -w Dialog
Closed window 1 "Dialog" of SampleAppKt (pid 4812).
```

An untitled window is named without quotes: `window 2`. `--json` is the window as it is after the change, in the form `windows` uses:

```json
{"name":"SampleAppKt","pid":4812,"window":{"index":1,"title":"Dialog","kind":"frame","bounds":{"x":-19000,"y":-19500,"width":300,"height":200},"scale":2,"states":["resizable"],"owner":null,"fileDialog":null}}
```

`close` adds `"closed"` and `"appExited"`. Its `window` is the window as it was before closing, or `null` when the app exited before it answered.

**Closing the last window.** An app that exits when its last window closes may drop the connection before it answers. cdb then waits up to `--timeout` for the process to exit, removes its port file if the agent left one, and says `Closed window 0 of SampleAppKt (pid 4812); the app exited.` (`"window":null,"closed":true,"appExited":true`). A process that has removed its own port file is already shutting down and counts as exited, so `--timeout 0` still reports the close. Without `-w` the window is named `the only window`. `"appExited":false` only means the agent answered before the app went away; it does not mean the app is still running.

### When the change did not happen as asked

The message goes to stderr and the command exits 1. With `--json`, the window's JSON is still printed on stdout.

| Case | Message |
| --- | --- |
| Size differs | `Window 0 "cdb sample" of SampleAppKt (pid 4812) is 400x300, not 200x100: the app or the system kept it at that size, for example because of a minimum size.` |
| Position differs | `Window 0 "cdb sample" of SampleAppKt (pid 4812) is at 0,25, not -100,-100: the system kept it there, for example to keep it on a screen.` |
| Not minimised | `Window 0 "cdb sample" of SampleAppKt (pid 4812) is not minimised: the system did not minimise it.` |
| Still minimised or maximised after `restore` | `Window 0 "cdb sample" of SampleAppKt (pid 4812) is still minimised: the system did not restore it.` |
| Not focused | `Window 0 "cdb sample" of SampleAppKt (pid 4812) did not get keyboard focus: the system did not let SampleAppKt bring it to the front. Click the window once, then try again.` |
| Kept by a modal dialog | `Window 0 "cdb sample" of SampleAppKt (pid 4812) did not get keyboard focus: window 1 "Save changes?" is a modal dialog, and it keeps the focus until it is answered or closed. Run cdb windows -a 4812 to see it.` |
| Still open after `--timeout` | `Window 1 "Dialog" of SampleAppKt (pid 4812) is still open 5s after it was asked to close. It may be asking something, such as whether to save: run cdb windows -a 4812 to see what it shows.` |

With `--json`, a window still open after `close` prints `{"…","window":{…},"closed":false,"appExited":false}` and exits 1.

### Refusals

The window exists, but the change does not apply to it. Exit 2.

| Case | Message |
| --- | --- |
| Minimise or restore a dialog | `Window 1 "Save changes?" of SampleAppKt (pid 4812) is a dialog, and only frames can be minimised or restored. Minimise window 0, which owns it.` (without an owner the sentence ends after `restored.`) |
| The system cannot minimise | `This system does not let Java minimise windows, so window 0 "cdb sample" of SampleAppKt (pid 4812) was left as it was.` |
| Focus a popup | `Window 2 of SampleAppKt (pid 4812) is a popup that cannot take keyboard focus.` |

### Which window

With several windows showing and no `-w`, nothing changes; cdb lists them on stderr and exits 1:

```
SampleAppKt (pid 4812) has 2 windows; name one with -w:
  0  frame  "cdb sample"
  1  frame  "Dialog"
```

A title that several windows share: `2 windows of SampleAppKt (pid 4812) are titled "Untitled"; name one by index with -w:` and the same list. A title no window has: `No window "Foo" in SampleAppKt (pid 4812). Closest: "cdb sample", "Dialog"`, listing every showing title.

### Bad usage

Exit 2:

| Case | Message |
| --- | --- |
| Malformed position | `Error: invalid value for <x,y>: Give the position as x,y in screen points, such as 100,80, not "100".` |
| Malformed size | `Error: invalid value for <widthxheight>: Give the size as widthxheight in screen points, such as 1280x800, not "1280".` |
| Size out of range | `Error: invalid value for <widthxheight>: The size must be from 1x1 to 16384x16384, not 0x600.` |
| Position out of range | `Error: invalid value for <x,y>: The position must be within 100000 points of 0,0, not 200000,0.` |
| `--timeout` too long | `Error: invalid value for --timeout: --timeout needs a duration of at most 1m, not 2m.` |

**Exit codes:** 0 done; 1 no such window, several windows, the change did not happen as asked, or still open after `--timeout`; 2 bad usage or a refused change; 3 no app, not reachable, or agent too old; 4 agent error.

---

## `cdb dialog`

Answer a native file dialog the app has open (a `java.awt.FileDialog`, which Compose Desktop apps open directly or through `AwtWindow`; Compose has no file dialog of its own). cdb cannot read inside such a dialog, so it sets the answer for the app directly, as if the person had picked it.

```
cdb dialog choose <path>... [-w <window>] [-a <app>] [--json]
cdb dialog cancel [-w <window>] [-a <app>] [--json]
```

```bash
cdb dialog choose ~/notes.txt
cdb dialog choose ./a.png ./b.png
cdb dialog cancel -w "Save as"
```

```
$ cdb dialog choose /tmp/report.pdf
Chose /tmp/report.pdf in "Save as"
$ cdb dialog cancel
Cancelled "Open"
```

Relative paths are resolved against the directory cdb runs in, and `..` is normalised; symlinks are left as written. Several paths are printed joined by `, `. Without `-w`, the open file dialog is used; with several, name one with `-w`, as for other window commands. Several paths need a dialog that allows several files. After answering, cdb brings the app forward and focuses the window that owns the dialog, so the app takes keyboard focus from the app you were using.

After success, a note goes to stderr:

- macOS: `The macOS panel stays on screen until the app quits; cdb can keep driving the app.`
- elsewhere: `The system's dialog may stay on screen until closed by hand.`

When the app's `FileDialog.getFiles()` cannot be set, cdb also says `Apps that read FileDialog.getFiles() see no files; getFile() and getDirectory() hold the answer.` The command still exits 0.

`--json`:

```json
{"name":"SampleAppKt","pid":4812,"window":{"index":1,"title":"Open","kind":"dialog","bounds":{"x":0,"y":30,"width":0,"height":0},"scale":2,"states":["focused","modal"],"owner":0,"fileDialog":{"mode":"open","directory":null,"file":null,"allowsSeveral":true}},"title":"Open","mode":"open","action":"chose","paths":["/tmp/report.pdf"],"filesSet":true}
```

`action` is `chose` or `cancelled`. `cancel` prints `"paths":[]` and has no `filesSet`.

**macOS only so far.** Answering a file dialog is verified on macOS only. On Windows and Linux the commands are present but untested.

### No file dialog

Exit 1, on stderr, naming the windows that are showing:

```
No file dialog open in SampleAppKt (pid 4812). Showing: "cdb sample", "Dialog"
```

### Bad usage

Exit 2. A path the app's dialog cannot take is refused with the agent's message after the rejected-request prefix. The CLI makes paths absolute before sending, so the relative-path case only shows with an older or other client.

| Case | Message |
| --- | --- |
| No path | `Error: missing argument '<paths>'` |
| A relative path reaches the agent | `SampleAppKt (pid 4812) rejected the request: Paths must be absolute: notes.txt` |
| Open dialog, the file is missing | `SampleAppKt (pid 4812) rejected the request: No file at /tmp/missing.txt` |
| Save dialog, the folder is missing | `SampleAppKt (pid 4812) rejected the request: No folder /tmp/missing for "Save as"` |
| Several paths for a single-file dialog | `SampleAppKt (pid 4812) rejected the request: "Open" takes one file; got 2` |
| `-w` names a window that is not a file dialog | `SampleAppKt (pid 4812) rejected the request: Window 0 "cdb sample" is not a file dialog` |

**Exit codes:** 0 answered; 1 no file dialog open, or several and none named; 2 bad usage or a refused path; 3 no app, not reachable, or agent too old; 4 agent error.

---

## Simulating the environment

`cdb launch` and `cdb restart` can start an app in another language, time zone or display scale, the way a machine set up that way would run it.

```bash
cdb launch --jar MyApp.jar --locale de-DE --time-zone Asia/Tokyo --scale 1
cdb restart --locale fr-FR          # keeps the time zone and scale
cdb restart --scale system          # back to the machine's own scale
```

| Flag | Meaning | Sets |
| --- | --- | --- |
| `--locale <tag>` | Language and region, as a language tag such as `de-DE`, `pt-BR` or `zh-Hant-TW` (`de_DE` is read as `de-DE`) | `-Duser.language`, `-Duser.country`, and `-Duser.script`, `-Duser.variant` when the tag has them |
| `--time-zone <id>` | Time zone, such as `Asia/Tokyo` or `UTC` | `-Duser.timezone` |
| `--scale <n>` | Display scale the app draws at, from 1 to 4. Whole numbers only on macOS | `-Dsun.java2d.uiScale` |

- **They reach every kind of launch.** The properties join the agent's own JVM options: right after `java` for `--jar`, `--main` and a java command, and in `JDK_JAVA_OPTIONS` for a start script.
- **`system`** means the machine's own setting. On `launch` it is the same as leaving the flag out; on `restart` it drops a recorded value.
- **On `restart`**, a flag given replaces the recorded value for this and later restarts, a flag left out keeps it, and `system` drops it.
- **Stored.** The launch record keeps them as `locale`, `timeZone` and `scale` (see [Launch records](apps-and-lifecycle.md#how-it-works)).
- `cdb windows` shows each window's scale, so a script can check the scale in effect.

What each item of the environment can do:

| Item | Can it be changed? | How |
| --- | --- | --- |
| Window size | While the app runs | `cdb window resize 1280x800` (and `move`) |
| Scale and density | At launch | `--scale 1`, `--scale 3`. Whole numbers only on macOS, which ignores fractions. Fractions such as 1.25 are allowed elsewhere, unverified |
| Light or dark | No | Compose reads the system appearance, and no launch option changes it. An app can read its own setting, for example a system property given with `--jvm-arg` |
| Locale and language | At launch | `--locale de-DE`. Compose's `Locale.current` follows it |
| Time zone | At launch | `--time-zone Asia/Tokyo` |
| Fake clock | No | Needs the app's own `java.time.Clock` |
| Font size and fonts | No | Needs the app's own `LocalDensity` |
| Slower animations, animations off | No | Compose Desktop has no global animation scale; `cdb wait --idle` waits for animations |

None of them can change while the app runs: the JDK and Compose read them at start, so cdb changes them with a restart.

### Failures

Each is checked before anything starts (exit 2):

| Case | Message |
| --- | --- |
| Not a language tag | `--locale needs a language tag such as de-DE or pt-BR, not "german".` |
| A tag with an extension or a private-use part | `--locale takes a language with an optional script and country, such as de-DE or zh-Hant-TW, not "ja-JP-u-ca-japanese": extensions and private-use parts cannot be set at launch.` |
| Not a time zone ID | `--time-zone needs a time zone ID such as Europe/Berlin or UTC, not "CET+1".` Offsets such as `+02:00` are refused too, because the JDK silently falls back to GMT for some of them; use an ID such as `Etc/GMT-2` |
| Scale out of range | `--scale needs a number from 1 to 4, such as 2, not "0.5".` |
| Fraction on macOS | `macOS draws windows only at whole scales, so --scale 1.5 would be ignored. Use 1, 2, 3 or 4.` |
| Also given with `--jvm-arg` | `Give the time zone once: --time-zone, or --jvm-arg -Duser.timezone=…, not both.` (and the same for the locale and the scale). `restart` checks the recorded `--jvm-arg` values too, and adds `The app was launched with --jvm-arg -Duser.timezone=UTC; relaunch it with cdb launch to change it.` |

Next: [Reading the screen](reading.md)
